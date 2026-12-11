package uz.hamroh.app.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.WizardDraft

private const val TAG = "DriverAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_STREAM_TIMEOUT_MS = 20_000L
private const val FALLBACK_UNARY_TIMEOUT_MS = 20_000L
internal const val DEFAULT_AI_ERROR_UZ = "AI xizmati vaqtincha javob bermadi. Qayta urinib ko‘ring."

class AiServiceException(
  override val message: String,
  cause: Throwable? = null,
) : RuntimeException(message, cause)

internal interface AiModelCaller {
  fun stream(prompt: String): Flow<String>

  suspend fun generate(prompt: String): String
}

private class FirebaseAiModelCaller(
  private val model: GenerativeModel,
) : AiModelCaller {
  override fun stream(prompt: String): Flow<String> =
    model.generateContentStream(prompt).map { chunk -> chunk.text.orEmpty() }

  override suspend fun generate(prompt: String): String =
    model.generateContent(prompt).text.orEmpty()
}

internal class AiFallbackExecutor(
  private val primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
  private val fallbackStreamTimeoutMs: Long = FALLBACK_STREAM_TIMEOUT_MS,
  private val fallbackUnaryTimeoutMs: Long = FALLBACK_UNARY_TIMEOUT_MS,
  private val logWarning: (String, Throwable) -> Unit = { msg, err -> Log.w(TAG, msg, err) },
  private val logError: (String, Throwable) -> Unit = { msg, err -> Log.e(TAG, msg, err) },
) {
  suspend fun execute(
    primary: AiModelCaller,
    fallback: AiModelCaller,
    prompt: String,
    onDelta: ((String) -> Unit)? = null,
  ): String {
    var lastError: Throwable? = null

    // 1. Primary model (gemini-4-hydrogen) streaming
    try {
      val primaryText =
        withTimeout(primaryTimeoutMs) {
          collectStream(primary, prompt, onDelta)
        }
      if (primaryText.isNotBlank()) return primaryText
      lastError = IllegalStateException("Primary streamed response was blank")
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      lastError = e
      logWarning("Primary AI stream timed out; retrying with $FALLBACK_MODEL", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      lastError = e
      logWarning("Primary AI stream failed; retrying with $FALLBACK_MODEL", e)
    }

    // 2. Fallback model (gemini-3.5-flash-lite) streaming
    try {
      val fallbackStreamText =
        withTimeout(fallbackStreamTimeoutMs) {
          collectStream(fallback, prompt, onDelta)
        }
      if (fallbackStreamText.isNotBlank()) return fallbackStreamText
      lastError = IllegalStateException("Fallback streamed response was blank")
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      lastError = e
      logWarning("Fallback AI stream timed out; falling back to unary generateContent", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      lastError = e
      logWarning("Fallback AI stream failed; falling back to unary generateContent", e)
    }

    // 3. Fallback model (gemini-3.5-flash-lite) non-streaming generateContent
    return try {
      val unaryText =
        withTimeout(fallbackUnaryTimeoutMs) {
          fallback.generate(prompt)
        }
      if (unaryText.isBlank()) {
        throw AiServiceException(DEFAULT_AI_ERROR_UZ, lastError)
      }
      onDelta?.invoke(unaryText)
      unaryText
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      logError("AI unary fallback timed out", e)
      throw AiServiceException(DEFAULT_AI_ERROR_UZ, e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: AiServiceException) {
      logError("All AI attempts returned empty response", e)
      throw e
    } catch (e: Exception) {
      logError("All AI attempts failed", e)
      throw AiServiceException(DEFAULT_AI_ERROR_UZ, e)
    }
  }

  private suspend fun collectStream(
    caller: AiModelCaller,
    prompt: String,
    onDelta: ((String) -> Unit)?,
  ): String {
    val buffer = StringBuilder()
    caller.stream(prompt).collect { delta ->
      if (delta.isNotEmpty()) {
        buffer.append(delta)
        onDelta?.invoke(buffer.toString())
      }
    }
    return buffer.toString()
  }
}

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

  private val fallbackExecutor = AiFallbackExecutor()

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

  private fun createTextModel(modelName: String, level: ThinkingLevel): AiModelCaller =
    FirebaseAiModelCaller(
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
    )

  private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): AiModelCaller =
    FirebaseAiModelCaller(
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
    )

  private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private val primaryWizardModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, wizardSuggestionSchema) }
  private val fallbackWizardModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, wizardSuggestionSchema) }

  private val primaryRankModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, requestRankSchema) }
  private val fallbackRankModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, requestRankSchema) }

  private val primaryRepliesModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quickRepliesSchema) }
  private val fallbackRepliesModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quickRepliesSchema) }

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

    val rawJson = fallbackExecutor.execute(primaryWizardModel, fallbackWizardModel, prompt)
    val json =
      runCatching { JSONObject(rawJson) }.getOrElse { err ->
        Log.e(TAG, "Failed to parse wizard AI JSON", err)
        throw AiServiceException(DEFAULT_AI_ERROR_UZ, err)
      }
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

    val rawJson = fallbackExecutor.execute(primaryRankModel, fallbackRankModel, prompt)
    val json =
      runCatching { JSONObject(rawJson) }.getOrElse { err ->
        Log.e(TAG, "Failed to parse ranking AI JSON", err)
        throw AiServiceException(DEFAULT_AI_ERROR_UZ, err)
      }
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
    return fallbackExecutor.execute(primaryTextModel, fallbackTextModel, prompt).trim()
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
    val rawJson = fallbackExecutor.execute(primaryRepliesModel, fallbackRepliesModel, prompt)
    val json =
      runCatching { JSONObject(rawJson) }.getOrElse { err ->
        Log.e(TAG, "Failed to parse replies AI JSON", err)
        throw AiServiceException(DEFAULT_AI_ERROR_UZ, err)
      }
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
    return fallbackExecutor.execute(primaryTextModel, fallbackTextModel, prompt, onDelta = onChunk).trim()
  }
}
