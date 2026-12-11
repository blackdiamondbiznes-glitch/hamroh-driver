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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uz.hamroh.app.data.local.EncryptedSessionStore
import uz.hamroh.app.data.local.StoredSession
import uz.hamroh.app.data.remote.SupabaseApi
import uz.hamroh.app.data.repository.HamrohRepository
import uz.hamroh.app.data.repository.RIDE_REQUESTS_SELECT_COLUMNS
import uz.hamroh.app.data.repository.RepoResult
import uz.hamroh.app.data.repository.TRIPS_SELECT_COLUMNS
import uz.hamroh.app.data.repository.rideRequestFlexibility
import uz.hamroh.app.data.repository.tripDepartureCondition
import uz.hamroh.app.domain.ListingAnswers

/** Runs the real [HamrohRepository] against a local HTTP stub that mirrors the live column grants. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TripListingRepositoryTest {

  private data class Recorded(val method: String, val path: String, val query: Map<String, String>, val prefer: String?, val body: String)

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
    store.saveSession(StoredSession("test-token", "test-refresh", "d1", System.currentTimeMillis() / 1000L + 3600L))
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
    requests += Recorded(ex.requestMethod, ex.requestURI.path, query, ex.requestHeaders.getFirst("Prefer"), ex.requestBody.readBytes().decodeToString())
    val (status, payload) = responses["${ex.requestMethod} ${ex.requestURI.path}"] ?: (200 to "[]")
    val bytes = payload.toByteArray()
    ex.responseHeaders.add("Content-Type", "application/json")
    ex.sendResponseHeaders(status, bytes.size.toLong())
    ex.responseBody.use { it.write(bytes) }
    ex.close()
  }

  private fun answers(tripTime: String?, dateOnly: Boolean) =
    ListingAnswers(
      isDriver = true,
      fromRegion = "Namangan viloyati",
      fromDistrict = "Namangan shahri",
      toRegion = "Qashqadaryo viloyati",
      toDistrict = "Kitob tumani",
      tripDate = "2026-12-12",
      tripTime = tripTime,
      departureCondition = if (dateOnly) "date_only" else "scheduled",
      flexibility = if (dateOnly) "date_only" else "exact_time",
      seats = 3,
      pricePerSeat = 50000,
      offeredTotalPrice = 150000,
      luggage = "small",
      luggageOk = true,
      fromPoint = "",
      toPoint = "",
      pickupNotes = "",
      note = "",
    )

  private fun assertReadableSelect(recorded: Recorded, expected: String) {
    assertEquals(expected, recorded.query["select"])
    val selected = recorded.query["select"].orEmpty().split(",")
    assertFalse("from_point" in selected)
    assertFalse("to_point" in selected)
    assertFalse("*" in selected)
  }

  @Test
  fun createTrip_kelishiladiSendsEmptyTimeWhenFullAndReadableSelect() = runTest {
    responses["POST /rest/v1/trips"] = 201 to """[{"id":"t1","driver_id":"d1","trip_time":"","departure_condition":"when_full"}]"""

    val result = repo.createTrip("d1", answers(null, dateOnly = true))

    assertTrue(result.toString(), result is RepoResult.Ok)
    assertEquals("t1", (result as RepoResult.Ok).data.id)
    val post = requests.single { it.method == "POST" }
    assertEquals("return=representation", post.prefer)
    assertReadableSelect(post, TRIPS_SELECT_COLUMNS)
    val body = Json.parseToJsonElement(post.body).jsonObject
    assertEquals("d1", body["driver_id"]?.jsonPrimitive?.content)
    assertEquals("", body["trip_time"]?.jsonPrimitive?.content)
    assertEquals("when_full", body["departure_condition"]?.jsonPrimitive?.content)
    listOf("from_region", "to_region", "trip_date").forEach {
      assertTrue("$it must be sent", body[it]?.jsonPrimitive?.content?.isNotBlank() == true)
    }
  }

  @Test
  fun createTrip_scheduledKeepsChosenTime() = runTest {
    responses["POST /rest/v1/trips"] = 201 to """[{"id":"t2","driver_id":"d1"}]"""

    repo.createTrip("d1", answers("09:30", dateOnly = false))

    val body = Json.parseToJsonElement(requests.single { it.method == "POST" }.body).jsonObject
    assertEquals("09:30", body["trip_time"]?.jsonPrimitive?.content)
    assertEquals("scheduled", body["departure_condition"]?.jsonPrimitive?.content)
  }

  @Test
  fun tripAndRequestReads_selectOnlyReadableColumns() = runTest {
    responses["GET /rest/v1/trips"] = 200 to """[{"id":"t1","driver_id":"d1","status":"active"}]"""
    responses["GET /rest/v1/ride_requests"] = 200 to """[{"id":"r1","passenger_id":"p1","status":"active"}]"""

    repo.fetchTrips()
    repo.fetchMyTrips("d1")
    repo.fetchRideRequests()
    repo.fetchMyRideRequests("d1")

    val gets = requests.filter { it.method == "GET" }
    assertEquals(4, gets.size)
    gets.filter { it.path.endsWith("/trips") }.forEach { assertReadableSelect(it, TRIPS_SELECT_COLUMNS) }
    gets.filter { it.path.endsWith("/ride_requests") }.forEach { assertReadableSelect(it, RIDE_REQUESTS_SELECT_COLUMNS) }
  }

  @Test
  fun mappings_matchDatabaseCheckConstraints() {
    val departures = setOf("now", "scheduled", "when_full")
    assertEquals("when_full", tripDepartureCondition("date_only"))
    assertEquals("scheduled", tripDepartureCondition("scheduled"))
    listOf("date_only", "", "weird").forEach { assertTrue(tripDepartureCondition(it) in departures) }

    val flex = setOf("exact", "before", "after", "any")
    assertEquals("any", rideRequestFlexibility("date_only"))
    assertEquals("exact", rideRequestFlexibility("exact_time"))
    listOf("date_only", "exact_time", "scheduled", "").forEach { assertTrue(rideRequestFlexibility(it) in flex) }
  }
}
