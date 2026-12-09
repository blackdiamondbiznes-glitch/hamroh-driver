package uz.hamroh.app.domain

import uz.hamroh.app.model.AuthErrorCode

object AuthHelpers {
  fun sanitizeUzPhoneDigits(raw: String): String {
    var digits = raw.filter { it.isDigit() }
    if (digits.length > 9 && digits.startsWith("998")) {
      digits = digits.drop(3)
    }
    return digits.take(9)
  }

  fun phoneToEmail(rawPhone: String): String {
    val digits9 = sanitizeUzPhoneDigits(rawPhone)
    return "998$digits9@phone.hamroh.uz"
  }

  fun formatPhoneE164(rawPhone: String): String {
    val digits9 = sanitizeUzPhoneDigits(rawPhone)
    return if (digits9.length == 9) "+998$digits9" else ""
  }

  fun formatUzPhoneDisplay(rawPhone: String): String {
    val d = sanitizeUzPhoneDigits(rawPhone)
    if (d.isEmpty()) return ""
    val sb = StringBuilder("+998 ")
    for (i in d.indices) {
      if (i == 2 || i == 5 || i == 7) sb.append(' ')
      sb.append(d[i])
    }
    return sb.toString()
  }

  fun mapAuthError(
    errorCode: String?,
    message: String?,
    httpStatus: Int? = null,
  ): AuthErrorCode? {
    val code = errorCode.orEmpty().lowercase()
    val msg = message.orEmpty().lowercase()
    return when {
      code == "weak_password" || msg.contains("at least 6 characters") -> AuthErrorCode.SHORT_PASSWORD
      code == "invalid_credentials" ||
        code == "invalid_grant" ||
        msg.contains("invalid login credentials") ||
        msg.contains("invalid_credentials") -> AuthErrorCode.INVALID_CREDENTIALS
      code == "user_already_exists" ||
        code == "email_exists" ||
        msg.contains("user already registered") ||
        msg.contains("already exists") -> AuthErrorCode.ALREADY_REGISTERED
      httpStatus == 422 -> AuthErrorCode.ALREADY_REGISTERED
      httpStatus == 400 -> AuthErrorCode.INVALID_CREDENTIALS
      else -> null
    }
  }
}
