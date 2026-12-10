package uz.hamroh.app.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Format {
  val REVIEW_CRITERIA: List<Pair<String, String>> =
    listOf(
      "punctual" to "Vaqtida keldi",
      "clean" to "Mashina toza",
      "polite" to "Muomala yaxshi",
      "safe" to "Xavfsiz haydash",
      "agreed" to "Narx va shartlarga amal qildi",
    )

  fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

  fun tomorrowIso(): String = LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)

  fun formatNumberSpaced(n: Int): String = formatNumberSpaced(n.toLong())

  fun formatNumberSpaced(n: Long): String {
    val negative = n < 0L
    val absVal = if (n == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(n)
    val s = absVal.toString()
    val sb = StringBuilder()
    var count = 0
    for (i in s.length - 1 downTo 0) {
      sb.append(s[i])
      count++
      if (count % 3 == 0 && i != 0) sb.append(' ')
    }
    if (negative) sb.append('-')
    return sb.reverse().toString()
  }

  fun formatSum(n: Int): String = "${formatNumberSpaced(n)} so‘m"

  fun formatSumOrZero(n: Int?): String = formatSum((n ?: 0).coerceAtLeast(0))

  fun formatDateUz(iso: String): String {
    val clean = iso.trim().take(10)
    if (clean.isBlank()) return ""
    val parts = clean.split("-")
    if (parts.size < 3) return clean
    val mNames =
      listOf(
        "yanvar",
        "fevral",
        "mart",
        "aprel",
        "may",
        "iyun",
        "iyul",
        "avgust",
        "sentabr",
        "oktabr",
        "noyabr",
        "dekabr",
      )
    val m = (parts[1].toIntOrNull() ?: return clean) - 1
    val d = parts[2].toIntOrNull() ?: return clean
    return "$d-${mNames.getOrElse(m) { "" }}".trimEnd('-')
  }

  fun initialsOf(name: String): String =
    name
      .trim()
      .split(Regex("\\s+"))
      .mapNotNull { it.firstOrNull()?.uppercaseChar() }
      .take(2)
      .joinToString("")
      .ifEmpty { "HM" }

  fun localizedStatusLabel(rawStatus: String): String =
    when (rawStatus.lowercase()) {
      "pending" -> "Kutilmoqda"
      "approved", "active" -> "Tasdiqlangan"
      "rejected" -> "Rad etilgan"
      "disputed" -> "Bahsli"
      "open" -> "Ochiq"
      "reviewing" -> "Ko‘rib chiqilmoqda"
      "resolved" -> "Hal qilindi"
      "blocked", "suspended" -> "Bloklangan"
      else -> rawStatus
    }

  fun localizeBookingStatus(rawStatus: String): String =
    when (rawStatus.lowercase()) {
      "draft" -> "Kutilmoqda"
      "confirmed" -> "Tasdiqlangan"
      "in_progress" -> "Safarda"
      "completed" -> "Yakunlandi"
      "cancelled" -> "Bekor qilingan"
      "disputed" -> "Bahsli"
      else -> rawStatus
    }

  fun localizeListingStatus(rawStatus: String): String =
    when (rawStatus.lowercase()) {
      "active", "open" -> "Faol"
      "cancelled" -> "Bekor qilingan"
      "completed", "closed" -> "Yakunlandi"
      "paused" -> "To‘xtatilgan"
      else -> rawStatus
    }

  fun localizeLuggage(rawLuggage: String?, luggageOk: Boolean = true): String =
    when (rawLuggage?.lowercase()) {
      "none" -> "Bagaj yo‘q"
      "small" -> "Kichik bagaj"
      "large" -> "Katta bagaj"
      else -> if (luggageOk) "Kichik bagaj" else "Bagaj yo‘q"
    }

  fun luggageToBackendKey(label: String): String =
    when {
      label.contains("yo‘q", ignoreCase = true) || label.equals("none", ignoreCase = true) -> "none"
      label.contains("katta", ignoreCase = true) || label.equals("large", ignoreCase = true) -> "large"
      else -> "small"
    }
}
