package uz.hamroh.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import uz.hamroh.app.BuildConfig
import uz.hamroh.app.data.model.AuthResponseDto
import uz.hamroh.app.data.model.MessageDto

object SupabaseConfig {
  val url: String
    get() = BuildConfig.VITE_SUPABASE_URL.trim().trimEnd('/')

  val anonKey: String
    get() = BuildConfig.VITE_SUPABASE_ANON_KEY.trim()

  fun isConfigured(): Boolean =
    url.isNotEmpty() &&
      anonKey.isNotEmpty() &&
      !url.contains("DEFAULT_VALUE") &&
      !anonKey.contains("DEFAULT_VALUE") &&
      !anonKey.startsWith("YOUR_") &&
      (url.startsWith("https://") || url.startsWith("http://"))
}

@Serializable
data class PostgrestErrorDto(
  val code: String? = null,
  val message: String? = null,
  val details: String? = null,
  val hint: String? = null,
)

open class SupabaseHttpException(
  val statusCode: Int,
  val errorCode: String?,
  override val message: String,
  val rawBody: String,
) : RuntimeException(message)

class MissingRpcException(
  statusCode: Int,
  errorCode: String?,
  message: String,
  rawBody: String,
) : SupabaseHttpException(statusCode, errorCode, message, rawBody)

class SupabaseApi(
  private val baseUrlProvider: () -> String = { SupabaseConfig.url },
  private val anonKeyProvider: () -> String = { SupabaseConfig.anonKey },
) {
  val json: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    coerceInputValues = true
  }

  private val client: HttpClient by lazy {
    HttpClient(OkHttp) {
      engine {
        config {
          connectTimeout(15, TimeUnit.SECONDS)
          readTimeout(25, TimeUnit.SECONDS)
          writeTimeout(25, TimeUnit.SECONDS)
        }
      }
      install(ContentNegotiation) {
        json(json)
      }
      install(WebSockets)
    }
  }

  private fun baseUrl(): String = baseUrlProvider().trim().trimEnd('/')

  private fun anonKey(): String = anonKeyProvider().trim()

  private fun encodeQueryValue(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

  private fun buildQuery(params: List<Pair<String, String>>): String =
    if (params.isEmpty()) ""
    else "?" + params.joinToString("&") { (k, v) -> "$k=${encodeQueryValue(v)}" }

  private suspend fun parseErrorAndThrow(response: HttpResponse): Nothing {
    val raw = response.bodyAsText()
    val status = response.status.value
    val pgErr = runCatching { json.decodeFromString<PostgrestErrorDto>(raw) }.getOrNull()
    val authErr = runCatching { json.decodeFromString<AuthResponseDto>(raw) }.getOrNull()
    val code = pgErr?.code ?: authErr?.errorCode ?: authErr?.error
    val msg =
      pgErr?.message
        ?: authErr?.errorDescription
        ?: authErr?.msg
        ?: authErr?.message
        ?: raw.ifBlank { "HTTP $status" }
    val lowered = "$code $msg $raw".lowercase()
    val isMissingRpc =
      status == 404 ||
        code == "42883" ||
        code == "PGRST202" ||
        code == "PGRST205" ||
        code == "42P01" ||
        lowered.contains("function does not exist") ||
        lowered.contains("could not find the function") ||
        lowered.contains("could not find the table") ||
        (lowered.contains("relation") && lowered.contains("does not exist"))
    if (isMissingRpc) {
      throw MissingRpcException(status, code, msg, raw)
    }
    throw SupabaseHttpException(status, code, msg, raw)
  }

  private suspend fun executeAndDecodeText(response: HttpResponse): String {
    if (response.status.value !in 200..299) {
      parseErrorAndThrow(response)
    }
    return response.bodyAsText()
  }

  // ---- GoTrue Auth ----

  suspend fun signUp(
    email: String,
    password: String,
    fullName: String,
    phoneE164: String,
  ): AuthResponseDto {
    val payload =
      buildJsonObject {
        put("email", email)
        put("password", password)
        put(
          "data",
          buildJsonObject {
            put("full_name", fullName)
            put("phone", phoneE164)
            put("mode", "driver")
          },
        )
      }
    val response =
      client.post("${baseUrl()}/auth/v1/signup") {
        header("apikey", anonKey())
        contentType(ContentType.Application.Json)
        setBody(payload.toString())
      }
    val text = executeAndDecodeText(response)
    return json.decodeFromString(text)
  }

  suspend fun signInWithPassword(email: String, password: String): AuthResponseDto {
    val payload =
      buildJsonObject {
        put("email", email)
        put("password", password)
      }
    val response =
      client.post("${baseUrl()}/auth/v1/token?grant_type=password") {
        header("apikey", anonKey())
        contentType(ContentType.Application.Json)
        setBody(payload.toString())
      }
    val text = executeAndDecodeText(response)
    return json.decodeFromString(text)
  }

  suspend fun refreshToken(refreshToken: String): AuthResponseDto {
    val payload =
      buildJsonObject {
        put("refresh_token", refreshToken)
      }
    val response =
      client.post("${baseUrl()}/auth/v1/token?grant_type=refresh_token") {
        header("apikey", anonKey())
        contentType(ContentType.Application.Json)
        setBody(payload.toString())
      }
    val text = executeAndDecodeText(response)
    return json.decodeFromString(text)
  }

  suspend fun getAuthUser(accessToken: String): String {
    val response =
      client.get("${baseUrl()}/auth/v1/user") {
        header("apikey", anonKey())
        header(HttpHeaders.Authorization, "Bearer $accessToken")
      }
    return executeAndDecodeText(response)
  }

  suspend fun signOut(accessToken: String) {
    runCatching {
      client.post("${baseUrl()}/auth/v1/logout") {
        header("apikey", anonKey())
        header(HttpHeaders.Authorization, "Bearer $accessToken")
      }
    }
  }

  // ---- PostgREST ----

  suspend fun restGet(
    table: String,
    query: List<Pair<String, String>> = emptyList(),
    accessToken: String? = null,
  ): String {
    val bearer = accessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    val response =
      client.get("${baseUrl()}/rest/v1/$table${buildQuery(query)}") {
        header("apikey", anonKey())
        header(HttpHeaders.Authorization, "Bearer $bearer")
        header("Accept", "application/json")
      }
    return executeAndDecodeText(response)
  }

  suspend fun restPost(
    table: String,
    body: JsonObject,
    accessToken: String,
    preferReturn: Boolean = true,
    query: List<Pair<String, String>> = emptyList(),
  ): String {
    val response =
      client.post("${baseUrl()}/rest/v1/$table${buildQuery(query)}") {
        header("apikey", anonKey())
        header(HttpHeaders.Authorization, "Bearer $accessToken")
        header("Prefer", if (preferReturn) "return=representation" else "return=minimal")
        contentType(ContentType.Application.Json)
        setBody(body.toString())
      }
    return executeAndDecodeText(response)
  }

  suspend fun restPatch(
    table: String,
    query: List<Pair<String, String>>,
    body: JsonObject,
    accessToken: String,
    preferReturn: Boolean = true,
  ): String {
    val response =
      client.patch("${baseUrl()}/rest/v1/$table${buildQuery(query)}") {
        header("apikey", anonKey())
        header(HttpHeaders.Authorization, "Bearer $accessToken")
        if (preferReturn) header("Prefer", "return=representation")
        contentType(ContentType.Application.Json)
        setBody(body.toString())
      }
    return executeAndDecodeText(response)
  }

  suspend fun rpc(
    fnName: String,
    params: JsonObject = buildJsonObject {},
    accessToken: String? = null,
  ): String {
    val bearer = accessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    val response =
      client.post("${baseUrl()}/rest/v1/rpc/$fnName") {
        header("apikey", anonKey())
        header(HttpHeaders.Authorization, "Bearer $bearer")
        contentType(ContentType.Application.Json)
        setBody(params.toString())
      }
    return executeAndDecodeText(response)
  }

  // ---- Realtime WebSocket for Messages ----

  fun observeBookingMessages(
    bookingId: String,
    accessToken: String,
  ): Flow<MessageDto> = flow {
    val httpBase = baseUrl()
    if (httpBase.isEmpty() || accessToken.isBlank()) return@flow
    val wsBase =
      when {
        httpBase.startsWith("https://") -> "wss://" + httpBase.removePrefix("https://")
        httpBase.startsWith("http://") -> "ws://" + httpBase.removePrefix("http://")
        else -> return@flow
      }
    val wsUrl = "$wsBase/realtime/v1/websocket?apikey=${encodeQueryValue(anonKey())}&vsn=1.0.0"
    var attempt = 0
    while (attempt < 5) {
      try {
        client.webSocket(wsUrl) {
          val topic = "realtime:public:messages:booking_id=eq.$bookingId"
          val joinPayload =
            buildJsonObject {
              put("topic", topic)
              put("event", "phx_join")
              put("ref", "1")
              put(
                "payload",
                buildJsonObject {
                  put(
                    "config",
                    buildJsonObject {
                      put(
                        "postgres_changes",
                        JsonArray(
                          listOf(
                            buildJsonObject {
                              put("event", "*")
                              put("schema", "public")
                              put("table", "messages")
                              put("filter", "booking_id=eq.$bookingId")
                            }
                          )
                        ),
                      )
                    },
                  )
                  put("access_token", accessToken)
                },
              )
            }
          send(Frame.Text(joinPayload.toString()))

          val heartbeatJob =
            launch {
              var ref = 2
              while (isActive) {
                delay(25_000)
                val hb =
                  buildJsonObject {
                    put("topic", "phoenix")
                    put("event", "heartbeat")
                    put("ref", (ref++).toString())
                    put("payload", buildJsonObject {})
                  }
                send(Frame.Text(hb.toString()))
              }
            }

          try {
            for (frame in incoming) {
              if (frame is Frame.Text) {
                val parsed = runCatching { json.parseToJsonElement(frame.readText()).jsonObject }.getOrNull() ?: continue
                val event = parsed["event"]?.jsonPrimitive?.content ?: continue
                if (event == "postgres_changes") {
                  val recordEl =
                    parsed["payload"]
                      ?.jsonObject
                      ?.get("data")
                      ?.jsonObject
                      ?.get("record")
                      ?: continue
                  val msg = runCatching { json.decodeFromJsonElement<MessageDto>(recordEl) }.getOrNull()
                  if (msg != null && msg.bookingId == bookingId) {
                    emit(msg)
                  }
                }
              }
            }
          } finally {
            heartbeatJob.cancel()
          }
        }
        attempt = 0
      } catch (_: Throwable) {
        attempt++
        delay(2500L * attempt)
      }
    }
  }
}
