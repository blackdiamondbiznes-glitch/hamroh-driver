package uz.hamroh.app.domain

import uz.hamroh.app.model.AppMode
import uz.hamroh.app.model.WizardDraft
import uz.hamroh.app.model.WizardTimeMode

data class ListingAnswers(
  val isDriver: Boolean,
  val fromRegion: String,
  val fromDistrict: String,
  val toRegion: String,
  val toDistrict: String,
  val tripDate: String,
  val tripTime: String?,
  val departureCondition: String,
  val flexibility: String,
  val seats: Int,
  val pricePerSeat: Int,
  val offeredTotalPrice: Int,
  val luggage: String,
  val luggageOk: Boolean,
  val fromPoint: String,
  val toPoint: String,
  val pickupNotes: String,
  val note: String,
)

object ListingFlow {
  fun wizardDraftToListingAnswers(
    draft: WizardDraft,
    role: AppMode,
  ): ListingAnswers {
    val isDateOnly = draft.timeMode == WizardTimeMode.DATE_ONLY
    val normalizedTime = if (isDateOnly) null else InputFormat.normalizeTime24(draft.time).ifEmpty { draft.time }
    val luggageKey = Format.luggageToBackendKey(draft.luggage)
    return ListingAnswers(
      isDriver = role == AppMode.DRIVER,
      fromRegion = draft.fromReg.trim(),
      fromDistrict = draft.fromDist.trim(),
      toRegion = draft.toReg.trim(),
      toDistrict = draft.toDist.trim(),
      tripDate = draft.dateISO.trim(),
      tripTime = normalizedTime,
      departureCondition = if (isDateOnly) "date_only" else "scheduled",
      flexibility = if (isDateOnly) "date_only" else "exact_time",
      seats = draft.seats.coerceIn(1, 8),
      pricePerSeat = draft.price,
      offeredTotalPrice = draft.price * draft.seats.coerceIn(1, 8),
      luggage = luggageKey,
      luggageOk = luggageKey != "none",
      fromPoint = draft.pickup.trim(),
      toPoint = draft.dropoff.trim(),
      pickupNotes = draft.pickup.trim(),
      note = draft.note.trim(),
    )
  }

  fun validateStep(
    step: Int,
    draft: WizardDraft,
    todayIso: String = Format.todayIso(),
  ): String? =
    when (step) {
      1 ->
        when {
          draft.fromReg.isBlank() || draft.fromDist.isBlank() || draft.toReg.isBlank() || draft.toDist.isBlank() ->
            "Jo‘nash va borish tumanini tanlang."
          draft.fromReg == draft.toReg && draft.fromDist == draft.toDist ->
            "Jo‘nash va borish manzili bir xil bo‘lmasligi kerak."
          else -> null
        }
      2 -> {
        val parsedDate = runCatching { java.time.LocalDate.parse(draft.dateISO.trim()) }.getOrNull()
        val today = runCatching { java.time.LocalDate.parse(todayIso.trim()) }.getOrNull()
        when {
          parsedDate == null -> "Sanani to‘g‘ri tanlang."
          today != null && parsedDate.isBefore(today) -> "O‘tib ketgan sanani tanlab bo‘lmaydi."
          draft.timeMode == WizardTimeMode.SCHEDULED && InputFormat.normalizeTime24(draft.time).isEmpty() ->
            "Soatni 24 soatlik formatda kiriting (masalan, 09:30)."
          else -> null
        }
      }
      3 ->
        when {
          draft.seats !in 1..8 -> "Joylar soni 1 dan 8 gacha bo‘lishi kerak."
          draft.price < 1000 -> "Narx kamida 1 000 so‘m bo‘lishi kerak."
          else -> null
        }
      4 -> validateAll(draft, todayIso)
      else -> null
    }

  fun validateAll(
    draft: WizardDraft,
    todayIso: String = Format.todayIso(),
  ): String? =
    validateStep(1, draft, todayIso)
      ?: validateStep(2, draft, todayIso)
      ?: validateStep(3, draft, todayIso)
}
