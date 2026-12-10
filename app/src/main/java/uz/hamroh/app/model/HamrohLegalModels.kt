package uz.hamroh.app.model

import java.security.MessageDigest

enum class LegalDocType(val titleUz: String, val backendKey: String) {
  TERMS_OF_SERVICE("Platformadan foydalanish qoidalari", "terms_of_service"),
  PRIVACY_POLICY("Maxfiylik siyosati", "privacy_policy");

  companion object {
    fun fromBackend(raw: String?): LegalDocType =
      when (raw?.lowercase()) {
        "privacy_policy", "privacy" -> PRIVACY_POLICY
        else -> TERMS_OF_SERVICE
      }
  }
}

enum class LegalDocStatus(val labelUz: String, val backendKey: String) {
  DRAFT("Loyiha (tasdiqlanmagan)", "draft"),
  PENDING_REVIEW("Yuridik ko‘rikda", "pending_review"),
  ACTIVE("Amalda", "active"),
  ARCHIVED("Arxivlangan", "archived");

  companion object {
    fun fromBackend(raw: String?): LegalDocStatus =
      when (raw?.lowercase()) {
        "active" -> ACTIVE
        "pending_review", "reviewed" -> PENDING_REVIEW
        "archived" -> ARCHIVED
        else -> DRAFT
      }
  }
}

enum class AcceptanceKind(val labelUz: String, val backendKey: String) {
  CONTRACTUAL_TERMS("Shartnoma qabul qilinishi", "contractual_terms"),
  PRIVACY_NOTICE_ACK("Maxfiylik xabarnomasi bilan tanishish", "privacy_notice_ack"),
  OPTIONAL_CONSENT("Ixtiyoriy qayta ishlash roziligi", "optional_consent");

  companion object {
    fun fromBackend(raw: String?): AcceptanceKind =
      when (raw?.lowercase()) {
        "privacy_notice_ack" -> PRIVACY_NOTICE_ACK
        "optional_consent" -> OPTIONAL_CONSENT
        else -> CONTRACTUAL_TERMS
      }
  }
}

enum class AcceptanceMethod(val labelUz: String, val backendKey: String) {
  REGISTRATION_CHECKBOX("Ro‘yxatdan o‘tish shakli", "registration_checkbox"),
  REACCEPTANCE_PROMPT("Qayta tasdiqlash oynasi", "reacceptance_prompt"),
  SETTINGS_CONSENT_SWITCH("Sozlamalar bo‘limi", "settings_consent_switch"),
  PUBLIC_NOTICE_ACK("Xabarnoma tasdig‘i", "public_notice_ack");

  companion object {
    fun fromBackend(raw: String?): AcceptanceMethod =
      when (raw?.lowercase()) {
        "reacceptance_prompt" -> REACCEPTANCE_PROMPT
        "settings_consent_switch" -> SETTINGS_CONSENT_SWITCH
        "public_notice_ack" -> PUBLIC_NOTICE_ACK
        else -> REGISTRATION_CHECKBOX
      }
  }
}

data class LegalSection(
  val number: String,
  val title: String,
  val bodyBlocks: List<String>,
)

data class LegalDocumentVersion(
  val id: String,
  val type: LegalDocType,
  val version: String,
  val language: AppLanguage,
  val title: String,
  val subtitle: String,
  val effectiveDateLabel: String,
  val publishedAtLabel: String,
  val operatorLabel: String,
  val status: LegalDocStatus,
  val isLegalReviewed: Boolean,
  val isOwnerProvided: Boolean,
  val requiresReacceptance: Boolean,
  val approvedByRole: String? = null,
  val sections: List<LegalSection>,
  val fullText: String,
  val contentHash: String = computeLegalSha256(fullText),
  val statusNotice: String,
)

data class LegalAcceptanceRecord(
  val id: String,
  val userId: String,
  val documentId: String,
  val documentType: LegalDocType,
  val documentVersion: String,
  val contentHash: String,
  val acceptanceKind: AcceptanceKind,
  val acceptedAtIso: String,
  val acceptedAtEpochMs: Long,
  val method: AcceptanceMethod,
  val granted: Boolean = true,
)

data class LegalAuditEntry(
  val id: String,
  val actorRole: String,
  val action: String,
  val documentId: String,
  val version: String,
  val atIso: String,
  val detail: String,
)

data class LegalValidationResult(
  val ok: Boolean,
  val errorMessage: String? = null,
)

data class SettingsStrings(
  val screenTitle: String,
  val backDesc: String,
  val languageSectionTitle: String,
  val languageSectionDesc: String,
  val languageSystemLabel: String,
  val appearanceSectionTitle: String,
  val darkModeTitle: String,
  val darkModeDescOn: String,
  val darkModeDescOff: String,
  val themeSystemLabel: String,
  val themeLightLabel: String,
  val themeDarkLabel: String,
  val themeSystemDesc: String,
  val legalSectionTitle: String,
  val legalSectionDesc: String,
  val readFullDoc: String,
  val privacyNoticeTitle: String,
  val consentsSectionTitle: String,
  val consentsSectionDesc: String,
  val optionalConsentTitle: String,
  val optionalConsentDesc: String,
  val acceptanceHistoryTitle: String,
  val acceptanceHistoryEmpty: String,
  val safetyAndSupportTitle: String,
  val sosSafetyBtn: String,
  val supportBtn: String,
  val runtimeStorageNote: String,
)

fun settingsStrings(language: AppLanguage): SettingsStrings =
  when (language) {
    AppLanguage.UZ ->
      SettingsStrings(
        screenTitle = "Sozlamalar",
        backDesc = "Profilga qaytish",
        languageSectionTitle = "Ilova tili",
        languageSectionDesc = "Standart holatda tizim tiliga moslashadi",
        languageSystemLabel = "Tizim",
        appearanceSectionTitle = "Ko‘rinish",
        darkModeTitle = "Ilova mavzusi",
        darkModeDescOn = "Kechki qorong‘i mavzu yoqilgan",
        darkModeDescOff = "Kunduzgi yorug‘ mavzu yoqilgan",
        themeSystemLabel = "Tizim",
        themeLightLabel = "Yorug‘",
        themeDarkLabel = "Tungi",
        themeSystemDesc = "Qurilma tizim sozlamasiga moslashadi",
        legalSectionTitle = "Huquqiy hujjatlar va qoidalar",
        legalSectionDesc =
          "Hamroh platformasi qoidalari va maxfiylik xabarnomasi ro‘yxatdan o‘tmasdan ham ochiq",
        readFullDoc = "To‘liq o‘qish",
        privacyNoticeTitle = "Maxfiylik siyosati",
        consentsSectionTitle = "Roziliklar va qabul holati",
        consentsSectionDesc =
          "Shartnoma qabul qilinishi, maxfiylik xabarnomasi va ixtiyoriy rozilik alohida yuritiladi",
        optionalConsentTitle = "Xizmat yangiliklari va qo‘shimcha bildirishnomalar (ixtiyoriy)",
        optionalConsentDesc =
          "Oldindan belgilanmaydi. Ro‘yxatdan o‘tish uchun majburiy emas va istalgan vaqtda bekor qilinadi.",
        acceptanceHistoryTitle = "Qabul qilish va roziliklar tarixi",
        acceptanceHistoryEmpty = "Hozircha bu hisob bo‘yicha qabul qaydlari mavjud emas.",
        safetyAndSupportTitle = "Xavfsizlik, yordam va hisob huquqlari",
        sosSafetyBtn = "Xavfsizlik va SOS ma’lumoti",
        supportBtn = "Yordam xizmati",
        runtimeStorageNote =
          "Til, ko‘rinish va rozilik qaydlari xavfsiz mahalliy xotira hamda backend hisobingiz bilan sinxronlanadi.",
      )
    AppLanguage.RU ->
      SettingsStrings(
        screenTitle = "Настройки",
        backDesc = "Вернуться в профиль",
        languageSectionTitle = "Язык приложения",
        languageSectionDesc = "По умолчанию следует системному языку устройства",
        languageSystemLabel = "Система",
        appearanceSectionTitle = "Оформление",
        darkModeTitle = "Тема приложения",
        darkModeDescOn = "Включена ночная тёмная тема",
        darkModeDescOff = "Включена дневная светлая тема",
        themeSystemLabel = "Система",
        themeLightLabel = "Светлая",
        themeDarkLabel = "Тёмная",
        themeSystemDesc = "Повторяет системную тему устройства",
        legalSectionTitle = "Правовые документы и правила",
        legalSectionDesc =
          "Правила платформы Hamroh и уведомление о конфиденциальности доступны без регистрации",
        readFullDoc = "Читать полностью",
        privacyNoticeTitle = "Политика конфиденциальности",
        consentsSectionTitle = "Согласия и статус принятия",
        consentsSectionDesc =
          "Принятие договора, уведомление о конфиденциальности и добровольное согласие разделены",
        optionalConsentTitle = "Новости сервиса и дополнительные уведомления (необязательно)",
        optionalConsentDesc =
          "По умолчанию отключено. Не требуется для регистрации и может быть отозвано в любой момент.",
        acceptanceHistoryTitle = "История принятий и согласий",
        acceptanceHistoryEmpty = "Записи о принятии документов для этого аккаунта пока отсутствуют.",
        safetyAndSupportTitle = "Безопасность, поддержка и права аккаунта",
        sosSafetyBtn = "Безопасность и SOS",
        supportBtn = "Служба поддержки",
        runtimeStorageNote =
          "Настройки языка, темы и записи о согласии синхронизируются с защищённым хранилищем и сервером.",
      )
    AppLanguage.KK ->
      SettingsStrings(
        screenTitle = "Sazlamalar",
        backDesc = "Profilge qaytıw",
        languageSectionTitle = "Qosımsha tili",
        languageSectionDesc = "Standart jaǵdayda sistema tiline sáykes keledi",
        languageSystemLabel = "Sistema",
        appearanceSectionTitle = "Kórinis",
        darkModeTitle = "Qosımsha teması",
        darkModeDescOn = "Túngi qarańǵı tema qosılǵan",
        darkModeDescOff = "Kúndizgi jaqtı tema qosılǵan",
        themeSystemLabel = "Sistema",
        themeLightLabel = "Jaqtı",
        themeDarkLabel = "Qarańǵı",
        themeSystemDesc = "Qurılma sistema sazlamasına sáykes keledi",
        legalSectionTitle = "Huqıqıy hújjetler hám qaǵıydalar",
        legalSectionDesc =
          "Hamroh platforması qaǵıydaları hám qupıyalıq xabarnaması dizimnen ótpesten de ashıq",
        readFullDoc = "Tolıq oqıw",
        privacyNoticeTitle = "Qupıyalıq siyasatı",
        consentsSectionTitle = "Kelisimler hám qabıl etiw jaǵdayı",
        consentsSectionDesc =
          "Shártnama qabıl etiliwi, qupıyalıq xabarnaması hám ıqtıyarlı kelisim bólek júrgiziledi",
        optionalConsentTitle = "Xızmet jańalıqları hám qosımsha xabarnamalar (ıqtıyarlı)",
        optionalConsentDesc =
          "Aldınnan belgilengen emes. Dizimnen ótiw ushın májbúriy emes hám qálegen waqıtta biykar etiledi.",
        acceptanceHistoryTitle = "Qabıl etiw hám kelisimler tariyxı",
        acceptanceHistoryEmpty = "Házirshe bul esap boyınsha qabıl etiw jazbaları joq.",
        safetyAndSupportTitle = "Qáwipsizlik, járdem hám esap huqıqları",
        sosSafetyBtn = "Qáwipsizlik hám SOS",
        supportBtn = "Járdem xızmeti",
        runtimeStorageNote =
          "Til, kórinis hám kelisim jazbaları qáwipsiz yadta hám server esabıńızda saqlanadı.",
      )
  }

fun computeLegalSha256(text: String): String {
  val bytes = MessageDigest.getInstance("SHA-256").digest(text.trim().toByteArray(Charsets.UTF_8))
  return bytes.joinToString("") { "%02x".format(it) }
}
