package uz.hamroh.app.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.WizardDraft

private const val TAG = "DriverAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class WizardAiSuggestion(
  val suggestedPricePerSeat: Int,
  val minPrice: Int,
  val maxPrice: Int,
  val suggestedNote: String,
  val rationale: String,
)

data class RequestPriorityHighlight(
  val requestId: String,
  val badge: String,
  val reason: String,
)

interface DriverAiDataSource {
  suspend fun suggestWizardPriceAndNote(
    draft: WizardDraft,
    distanceKm: Int?,
    carInfo: String,
    language: AppLanguage,
  ): WizardAiSuggestion

  suspend fun rankPassengerRequests(
    requests: List<PassengerRequestItem>,
    preferredFromDist: String,
    preferredToDist: String,
    carInfo: String,
    language: AppLanguage,
  ): List<RequestPriorityHighlight>

  suspend fun translateMessage(
    messageText: String,
    targetLanguage: AppLanguage,
  ): String

  suspend fun suggestChatReplies(
    route: String,
    bookingStatus: String,
    recentMessages: List<String>,
    targetLanguage: AppLanguage,
  ): List<String>

  suspend fun streamDriverEarningsInsight(
    completedTrips: Int,
    grossEarningsSum: Int,
    commissionPaidOrDue: Int,
    netEarningsSum: Int,
    walletDebt: Int,
    topRoutesSummary: String,
    language: AppLanguage,
    onChunk: (String) -> Unit,
  ): String
}

class FirebaseDriverAiService : DriverAiDataSource {

  private fun languageInstruction(language: AppLanguage): String =
    when (language) {
      AppLanguage.UZ -> "Write all natural-language text strictly in Uzbek (Latin script, concise and friendly)."
      AppLanguage.RU -> "Write all natural-language text strictly in Russian (concise and polite)."
      AppLanguage.KK -> "Write all natural-language text strictly in Karakalpak (Latin script, concise and polite)."
    }

  private fun systemPrompt() = content {
    text(
      "You are the smart copilot inside Hamroh Driver, an intercity ridesharing app in Uzbekistan. " +
        "Currency is UZS (so‘m). Keep outputs practical, brief, and directly useful for an intercity driver."
    )
  }

  private val wizardSuggestionSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "suggestedPricePerSeat" to Schema.integer(description = "Recommended fair price per seat in UZS, rounded to nearest 5000"),
        "minPrice" to Schema.integer(description = "Minimum reasonable price per seat in UZS"),
        "maxPrice" to Schema.integer(description = "Maximum reasonable price per seat in UZS"),
        "suggestedNote" to Schema.string(description = "Short, welcoming driver trip note mentioning luggage/pickup clarity"),
        "rationale" to Schema.string(description = "One-sentence explanation of the recommended fare"),
      )
    )
  }

  private val requestRankSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "highlights" to Schema.array(
          items = Schema.obj(
            properties = mapOf(
              "requestId" to Schema.string(description = "Exact ID of the passenger request"),
              "badge" to Schema.string(description = "2-word badge like 'Top taklif' or 'Eng qulay'"),
              "reason" to Schema.string(description = "Brief 1-sentence reason why this request fits the driver best"),
            )
          ),
          description = "Top 1 to 3 highest-value passenger requests ordered best first",
        )
      )
    )
  }

  private val quickRepliesSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "replies" to Schema.array(
          items = Schema.string(),
          description = "3 short, polite, ready-to-send driver chat replies",
        )
      )
    )
  }

  private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = systemPrompt(),
      generationConfig = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = systemPrompt(),
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private val primaryWizardModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, wizardSuggestionSchema) }
  private val fallbackWizardModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, wizardSuggestionSchema) }

  private val primaryRankModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, requestRankSchema) }
  private val fallbackRankModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, requestRankSchema) }

  private val primaryRepliesModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quickRepliesSchema) }
  private val fallbackRepliesModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quickRepliesSchema) }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  private suspend fun collectStreamedText(
    model: GenerativeModel,
    prompt: String,
    onDelta: ((String) -> Unit)? = null,
  ): String {
    val buffer = StringBuilder()
    model.generateContentStream(prompt).collect { chunk ->
      val delta = chunk.text
      if (!delta.isNullOrEmpty()) {
        buffer.append(delta)
        onDelta?.invoke(buffer.toString())
      }
    }
    return buffer.toString()
  }

  override suspend fun suggestWizardPriceAndNote(
    draft: WizardDraft,
    distanceKm: Int?,
    carInfo: String,
    language: AppLanguage,
  ): WizardAiSuggestion {
    val distLabel = distanceKm?.let { "$it km" } ?: "unknown distance"
    val prompt =
      """
      Suggest a realistic Uzbekistan intercity rideshare seat price and driver note.
      Route: ${draft.fromReg} (${draft.fromDist}) -> ${draft.toReg} (${draft.toDist}), approx $distLabel.
      Date: ${draft.dateISO}, time: ${draft.time}, seats available: ${draft.seats}, luggage: ${draft.luggage}.
      Pickup point: ${draft.pickup.ifBlank { "not specified" }}, dropoff: ${draft.dropoff.ifBlank { "not specified" }}.
      Car: ${carInfo.ifBlank { "Sedan" }}. Current draft price: ${draft.price} UZS.
      ${languageInstruction(language)}
      """.trimIndent()

    val rawJson = runWithFallback(primaryWizardModel, fallbackWizardModel) { model ->
      collectStreamedText(model, prompt)
    }
    if (rawJson.isBlank()) throw IllegalStateException("AI bo‘sh javob qaytardi.")
    val json = JSONObject(rawJson)
    val suggested = json.optInt("suggestedPricePerSeat", draft.price.coerceAtLeast(30000))
    val minP = json.optInt("minPrice", (suggested * 0.8).toInt())
    val maxP = json.optInt("maxPrice", (suggested * 1.2).toInt())
    return WizardAiSuggestion(
      suggestedPricePerSeat = suggested.coerceAtLeast(10_000),
      minPrice = minP.coerceAtLeast(5_000),
      maxPrice = maxP.coerceAtLeast(suggested),
      suggestedNote = json.optString("suggestedNote").trim(),
      rationale = json.optString("rationale").trim(),
    )
  }

  override suspend fun rankPassengerRequests(
    requests: List<PassengerRequestItem>,
    preferredFromDist: String,
    preferredToDist: String,
    carInfo: String,
    language: AppLanguage,
  ): List<RequestPriorityHighlight> {
    if (requests.isEmpty()) return emptyList()
    val summaryList =
      requests.take(20).joinToString("\n") { r ->
        "- id=${r.id} | route=${r.route} | date=${r.dateLabel} ${r.time} | party=${r.party} | totalPrice=${r.totalPrice} UZS | luggage=${r.luggage} | rating=${r.rating}"
      }
    val prompt =
      """
      Evaluate these active passenger ride requests for an intercity driver.
      Driver preferred route: ${preferredFromDist.ifBlank { "Any" }} -> ${preferredToDist.ifBlank { "Any" }}.
      Driver car: ${carInfo.ifBlank { "Sedan" }}.
      Select up to 3 top requests balancing route fit, price per seat/total price, party size, and passenger rating.
      ${languageInstruction(language)}
      Requests:
      $summaryList
      """.trimIndent()

    val rawJson = runWithFallback(primaryRankModel, fallbackRankModel) { model ->
      collectStreamedText(model, prompt)
    }
    if (rawJson.isBlank()) throw IllegalStateException("AI so‘rovlarni saralay olmadi.")
    val json = JSONObject(rawJson)
    val arr = json.optJSONArray("highlights") ?: return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val reqId = obj.optString("requestId").trim()
        if (reqId.isNotEmpty()) {
          add(
            RequestPriorityHighlight(
              requestId = reqId,
              badge = obj.optString("badge").trim().ifBlank { "Top" },
              reason = obj.optString("reason").trim(),
            )
          )
        }
      }
    }
  }

  override suspend fun translateMessage(
    messageText: String,
    targetLanguage: AppLanguage,
  ): String {
    val prompt =
      """
      Translate the following passenger message accurately and naturally.
      ${languageInstruction(targetLanguage)}
      Return ONLY the translated sentence without quotes or extra commentary.
      Message: $messageText
      """.trimIndent()
    val translated = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      collectStreamedText(model, prompt)
    }.trim()
    if (translated.isBlank()) throw IllegalStateException("Tarjima natijasi bo‘sh.")
    return translated
  }

  override suspend fun suggestChatReplies(
    route: String,
    bookingStatus: String,
    recentMessages: List<String>,
    targetLanguage: AppLanguage,
  ): List<String> {
    val msgContext = recentMessages.takeLast(6).joinToString("\n").ifBlank { "No messages yet." }
    val prompt =
      """
      Generate 3 short, polite quick-reply messages for a driver in this intercity booking chat.
      Route: $route. Status: $bookingStatus.
      Recent messages:
      $msgContext
      ${languageInstruction(targetLanguage)}
      """.trimIndent()
    val rawJson = runWithFallback(primaryRepliesModel, fallbackRepliesModel) { model ->
      collectStreamedText(model, prompt)
    }
    if (rawJson.isBlank()) throw IllegalStateException("Tezkor javoblar bo‘sh.")
    val json = JSONObject(rawJson)
    val arr = json.optJSONArray("replies") ?: return emptyList()
    return (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
  }

  override suspend fun streamDriverEarningsInsight(
    completedTrips: Int,
    grossEarningsSum: Int,
    commissionPaidOrDue: Int,
    netEarningsSum: Int,
    walletDebt: Int,
    topRoutesSummary: String,
    language: AppLanguage,
    onChunk: (String) -> Unit,
  ): String {
    val prompt =
      """
      Give a concise, encouraging performance & earnings summary (3-4 short bullet points, plain text without markdown **) for an intercity driver in Uzbekistan:
      - Completed bookings: $completedTrips
      - Gross earnings: $grossEarningsSum UZS
      - Estimated platform commission: $commissionPaidOrDue UZS
      - Net earnings: $netEarningsSum UZS
      - Current commission debt: $walletDebt UZS
      - Top routes: ${topRoutesSummary.ifBlank { "No completed routes yet" }}
      ${languageInstruction(language)}
      Include 1 practical tip to boost net earnings or keep commission debt clear.
      """.trimIndent()
    val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      collectStreamedText(model, prompt) { partial -> onChunk(partial) }
    }.trim()
    if (result.isBlank()) throw IllegalStateException("Tahlil natijasi bo‘sh.")
    return result
  }
}
