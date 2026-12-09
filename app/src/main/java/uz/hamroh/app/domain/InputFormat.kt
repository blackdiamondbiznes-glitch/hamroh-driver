package uz.hamroh.app.domain

object InputFormat {
  fun sanitizeUzPhoneDigits(raw: String): String = AuthHelpers.sanitizeUzPhoneDigits(raw)

  fun formatUzPhoneDisplay(digits9: String): String = AuthHelpers.formatUzPhoneDisplay(digits9)

  fun formatPhoneE164(digits9: String): String = AuthHelpers.formatPhoneE164(digits9)

  fun normalizeTime24(raw: String): String {
    val trimmed = raw.trim()
    val colonRegex = Regex("^(\\d{1,2}):(\\d{2})$")
    val colonMatch = colonRegex.matchEntire(trimmed)
    if (colonMatch != null) {
      val hh = colonMatch.groupValues[1].toIntOrNull() ?: return ""
      val mm = colonMatch.groupValues[2].toIntOrNull() ?: return ""
      return if (hh in 0..23 && mm in 0..59) {
        hh.toString().padStart(2, '0') + ":" + mm.toString().padStart(2, '0')
      } else {
        ""
      }
    }
    if (trimmed.all { it.isDigit() }) {
      val (hh, mm) =
        when (trimmed.length) {
          3 -> (trimmed.substring(0, 1).toIntOrNull() ?: return "") to (trimmed.substring(1, 3).toIntOrNull() ?: return "")
          4 -> (trimmed.substring(0, 2).toIntOrNull() ?: return "") to (trimmed.substring(2, 4).toIntOrNull() ?: return "")
          else -> return ""
        }
      return if (hh in 0..23 && mm in 0..59) {
        hh.toString().padStart(2, '0') + ":" + mm.toString().padStart(2, '0')
      } else {
        ""
      }
    }
    return ""
  }

  fun shortDistrict(dist: String): String =
    dist.replace(Regex(" (tumani|shahri)$"), "")
}
