package uz.hamroh.app.viewmodel

/** Document types accepted by `driver_verifications.doc_type` (DB CHECK) with their Uzbek labels. */
internal enum class DriverDocType(val dbValue: String, val label: String) {
  ID_CARD("id_card", "ID karta"),
  PASSPORT("passport", "Pasport"),
}

internal data class DriverVerificationForm(
  val docType: DriverDocType = DriverDocType.ID_CARD,
  val carModel: String = "",
  val carColor: String = "",
  val carPlate: String = "",
  val licenseNumber: String = "",
  val pinfl: String = "",
  val drivingLicense: String = "",
  val registrationCert: String = "",
  val vin: String = "",
)

private val SERIES_2_7 = Regex("^[A-Z]{2}[0-9]{7}$")
private val SERIES_2_6 = Regex("^[A-Z]{2}[0-9]{6}$")
private val VIN_PATTERN = Regex("^[A-HJ-NPR-Z0-9]{17}$")

internal fun normalizeSeries(raw: String): String = raw.filterNot { it.isWhitespace() || it == '-' }.uppercase()

internal fun normalizeVin(raw: String): String = raw.filterNot { it.isWhitespace() || it == '-' }.uppercase()

/** ISO 3779 / North-American check digit (position 9), same rule as the DB function `hamroh_vin_ok`. */
internal fun isValidVin(raw: String): Boolean {
  val vin = normalizeVin(raw)
  if (!VIN_PATTERN.matches(vin)) return false
  val weights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)
  val letterValues = "ABCDEFGH".toList() + "JKLMN".toList() + 'P' + 'R' + "STUVWXYZ".toList()
  val letterScores = listOf(1, 2, 3, 4, 5, 6, 7, 8, 1, 2, 3, 4, 5, 7, 9, 2, 3, 4, 5, 6, 7, 8, 9)
  var total = 0
  vin.forEachIndexed { i, ch ->
    val value = if (ch.isDigit()) ch - '0' else letterScores[letterValues.indexOf(ch)]
    total += value * weights[i]
  }
  val remainder = total % 11
  val expected = if (remainder == 10) 'X' else '0' + remainder
  return vin[8] == expected
}

/** Returns a short Uzbek error for the first invalid field, or null when the form can be sent. */
internal fun validateDriverVerificationForm(form: DriverVerificationForm): String? =
  when {
    form.carModel.isBlank() -> "Avtomobil rusumini kiriting."
    form.carColor.isBlank() -> "Avtomobil rangini kiriting."
    form.carPlate.isBlank() -> "Davlat raqamini kiriting."
    !SERIES_2_7.matches(normalizeSeries(form.licenseNumber)) ->
      "${form.docType.label} seriyasi va raqami noto‘g‘ri (masalan: AA1234567)."
    !Regex("^[0-9]{14}$").matches(form.pinfl.filterNot { it.isWhitespace() }) ->
      "JShShIR 14 ta raqamdan iborat bo‘lishi kerak."
    !SERIES_2_6.matches(normalizeSeries(form.drivingLicense)) ->
      "Haydovchilik guvohnomasi noto‘g‘ri (masalan: AB123456)."
    !SERIES_2_6.matches(normalizeSeries(form.registrationCert)) ->
      "Ro‘yxatdan o‘tish guvohnomasi noto‘g‘ri (masalan: AB123456)."
    normalizeVin(form.vin).isEmpty() -> "VIN raqamini kiriting."
    !isValidVin(form.vin) -> "VIN 17 ta belgi bo‘lishi va to‘g‘ri nazorat raqamiga ega bo‘lishi kerak."
    else -> null
  }
