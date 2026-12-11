package uz.hamroh.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uz.hamroh.app.data.local.EncryptedSessionStore
import uz.hamroh.app.data.local.StoredSession
import uz.hamroh.app.data.remote.SupabaseApi
import uz.hamroh.app.data.repository.DRIVER_VERIFICATION_LOAD_ERROR
import uz.hamroh.app.data.repository.DRIVER_VERIFICATION_SELECT_COLUMNS
import uz.hamroh.app.data.repository.HamrohRepository
import uz.hamroh.app.data.repository.RepoResult

/** Runs the real [HamrohRepository] against a local HTTP stub that mirrors the live PostgREST contract. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DriverVerificationRepositoryTest {

  private data class Recorded(
    val method: String,
    val path: String,
    val query: Map<String, String>,
    val prefer: String?,
    val body: String,
  )

  private lateinit var server: HttpServer
  private val requests = CopyOnWriteArrayList<Recorded>()
  private val responses = HashMap<String, Pair<Int, String>>()
  private lateinit var repo: HamrohRepository

  @Before
  fun setUp() {
    server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/") { ex -> handle(ex) }
    server.start()
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = EncryptedSessionStore(context)
    store.saveSession(StoredSession("test-token", "test-refresh", "u1", System.currentTimeMillis() / 1000L + 3600L))
    val api = SupabaseApi(baseUrlProvider = { "http://127.0.0.1:${server.address.port}" }, anonKeyProvider = { "anon" })
    repo = HamrohRepository(context, api = api, sessionStore = store)
  }

  @After
  fun tearDown() {
    server.stop(0)
  }

  private fun handle(ex: HttpExchange) {
    val query =
      ex.requestURI.rawQuery.orEmpty().split("&").filter { it.isNotEmpty() }.associate {
        URLDecoder.decode(it.substringBefore("="), "UTF-8") to URLDecoder.decode(it.substringAfter("=", ""), "UTF-8")
      }
    val body = ex.requestBody.readBytes().decodeToString()
    requests += Recorded(ex.requestMethod, ex.requestURI.path, query, ex.requestHeaders.getFirst("Prefer"), body)
    val (status, payload) = responses["${ex.requestMethod} ${ex.requestURI.path}"] ?: (404 to "{}")
    val bytes = payload.toByteArray()
    ex.responseHeaders.add("Content-Type", "application/json")
    if (bytes.isEmpty()) ex.sendResponseHeaders(status, -1) else ex.sendResponseHeaders(status, bytes.size.toLong())
    if (bytes.isNotEmpty()) ex.responseBody.use { it.write(bytes) }
    ex.close()
  }

  @Test
  fun signUp_flipsDefaultPassengerProfileToDriver() = runTest {
    responses["GET /rest/v1/profiles"] = 200 to """[{"id":"u1","mode":"passenger"}]"""
    responses["PATCH /rest/v1/profiles"] = 200 to """[{"id":"u1","mode":"driver"}]"""

    val profile = repo.ensureDriverModeAfterSignUp("u1", "test-token")

    assertEquals("driver", profile?.mode)
    val patch = requests.single { it.method == "PATCH" }
    assertEquals("eq.u1", patch.query["id"])
    assertEquals("driver", Json.parseToJsonElement(patch.body).jsonObject["mode"]?.jsonPrimitive?.content)
  }

  @Test
  fun signUp_keepsExistingDriverProfileWithoutPatch() = runTest {
    responses["GET /rest/v1/profiles"] = 200 to """[{"id":"u1","mode":"driver"}]"""

    val profile = repo.ensureDriverModeAfterSignUp("u1", "test-token")

    assertEquals("driver", profile?.mode)
    assertTrue(requests.none { it.method == "PATCH" })
  }

  @Test
  fun signUp_doesNotTouchAdminProfiles() = runTest {
    responses["GET /rest/v1/profiles"] = 200 to """[{"id":"u1","mode":"admin","admin_role":"super_admin"}]"""

    val profile = repo.ensureDriverModeAfterSignUp("u1", "test-token")

    assertEquals("admin", profile?.mode)
    assertTrue(requests.none { it.method == "PATCH" })
  }

  @Test
  fun fetchMyDriverVerification_filtersByUserIdAndSelectsOnlyReadableColumns() = runTest {
    responses["GET /rest/v1/driver_verifications"] =
      200 to
        """[{"id":"dv1","user_id":"u1","doc_type":"id_card","status":"approved","car_model":"Cobalt","vin":"1M8GDM9AXKP042788"}]"""

    val result = repo.loadMyDriverVerification("u1")

    val dto = (result as RepoResult.Ok).data
    assertNotNull(dto)
    assertEquals("u1", dto!!.userId)
    assertEquals("approved", dto.status)
    val get = requests.single()
    assertEquals("eq.u1", get.query["user_id"])
    assertFalse(get.query.containsKey("driver_id"))
    val selected = get.query["select"].orEmpty().split(",")
    assertEquals(DRIVER_VERIFICATION_SELECT_COLUMNS, get.query["select"])
    listOf("reviewed_by", "reviewed_at", "id_doc_url", "license_doc_url", "car_doc_url", "car_photo_url", "*").forEach {
      assertFalse("select must not include $it", it in selected)
    }
  }

  @Test
  fun fetchMyDriverVerification_returnsNullWhenNoApplicationExists() = runTest {
    responses["GET /rest/v1/driver_verifications"] = 200 to "[]"

    assertEquals(RepoResult.Ok(null), repo.loadMyDriverVerification("u1"))
    assertNull(repo.fetchMyDriverVerification("u1"))
  }

  @Test
  fun fetchMyDriverVerification_reportsErrorInsteadOfPretendingNoApplication() = runTest {
    responses["GET /rest/v1/driver_verifications"] =
      401 to """{"code":"42501","message":"permission denied for table driver_verifications"}"""

    val result = repo.loadMyDriverVerification("u1")

    assertEquals(DRIVER_VERIFICATION_LOAD_ERROR, (result as RepoResult.Err).message)
  }

  @Test
  fun submitDriverVerification_postsRealColumnsWithMinimalReturn() = runTest {
    responses["POST /rest/v1/driver_verifications"] = 201 to ""

    val result =
      repo.submitDriverVerification(
        userId = "u1",
        carModel = "Chevrolet Cobalt",
        carColor = "Oq",
        carPlate = "70 A 452 BA",
        licenseNumber = "AA1234567",
        docType = "id_card",
        pinfl = "31501900123456",
        drivingLicense = "AB123456",
        registrationCert = "TA123456",
        vin = "1M8GDM9AXKP042788",
      )

    assertTrue(result is RepoResult.Ok)
    val post = requests.single { it.method == "POST" }
    assertEquals("return=minimal", post.prefer)
    val body = Json.parseToJsonElement(post.body).jsonObject
    assertEquals(
      setOf(
        "user_id", "doc_type", "license_number", "pinfl", "driving_license",
        "registration_certificate", "vin", "car_model", "car_color", "car_plate",
      ),
      body.keys,
    )
    assertEquals("u1", body["user_id"]?.jsonPrimitive?.content)
    assertEquals("id_card", body["doc_type"]?.jsonPrimitive?.content)
    assertEquals("1M8GDM9AXKP042788", body["vin"]?.jsonPrimitive?.content)
    listOf("driver_id", "driver_name", "phone", "status", "id", "reviewed_by").forEach {
      assertFalse("insert must not send $it", body.containsKey(it))
    }
  }
}
