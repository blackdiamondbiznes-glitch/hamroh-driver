package uz.hamroh.app.model

import android.content.Context
import android.content.res.Configuration
import androidx.core.os.ConfigurationCompat
import java.util.Locale
import kotlinx.serialization.Serializable
import uz.hamroh.app.domain.Format
import uz.hamroh.app.domain.InputFormat

enum class AuthMode {
  REGISTER,
  LOGIN,
}

enum class ThemePreference(val code: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromCode(code: String?): ThemePreference =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: SYSTEM
  }
}

enum class AppLanguage(
  val code: String,
  val nativeName: String,
  val shortLabel: String,
) {
  UZ("uz", "O‘zbekcha", "O‘Z"),
  RU("ru", "Русский", "RU"),
  KK("kk", "Qaraqalpaqsha", "QQ");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: UZ

    fun fromLocaleTagOrNull(languageTag: String?): AppLanguage? {
      val lang = languageTag?.trim()?.lowercase(Locale.ROOT).orEmpty()
      return when {
        lang == "ru" || lang.startsWith("ru-") || lang.startsWith("ru_") -> RU
        lang == "kk" || lang == "kaa" || lang.startsWith("kk-") || lang.startsWith("kaa-") ||
          lang.startsWith("kk_") || lang.startsWith("kaa_") -> KK
        lang == "uz" || lang.startsWith("uz-") || lang.startsWith("uz_") -> UZ
        else -> null
      }
    }

    fun fromConfiguration(configuration: Configuration): AppLanguage {
      val locales = ConfigurationCompat.getLocales(configuration)
      for (i in 0 until locales.size()) {
        val locale = locales[i] ?: continue
        fromLocaleTagOrNull(locale.language)?.let { return it }
      }
      return fromLocaleTagOrNull(Locale.getDefault().language) ?: UZ
    }

    fun fromContext(context: Context): AppLanguage =
      fromConfiguration(context.resources.configuration)
  }
}

enum class AuthErrorCode {
  INCOMPLETE_PHONE,
  SHORT_PASSWORD,
  INVALID_CREDENTIALS,
  ALREADY_REGISTERED,
  TERMS_NOT_ACCEPTED,
  DRIVER_ROLE_REQUIRED,
  NETWORK_ERROR,
}

enum class UserTab(val label: String) {
  HOME("Asosiy"),
  TRIPS("Safarlar"),
  CREATE("E’lon"),
  MESSAGES("Xabarlar"),
  PROFILE("Profil"),
}

enum class AppMode(val label: String) {
  PASSENGER("Yo‘lovchi"),
  DRIVER("Haydovchi"),
}

enum class SortOption(val label: String) {
  EARLIEST("Eng ertangi"),
  CHEAPEST("Eng arzon"),
  RATING("Reyting"),
}

enum class TripsSubTab(val label: String) {
  BOOKINGS("Bandlovlar"),
  LISTINGS("E’lonlarim"),
}

enum class DriverVerifState(val label: String) {
  APPROVED("Tasdiqlangan"),
  UNVERIFIED("Tasdiqlanmagan"),
  PENDING("Tekshiruvda"),
  REJECTED("Rad etilgan"),
  DEBT("Komissiya qarzi"),
}

enum class AdminPage(val title: String) {
  PANEL("Boshqaruv paneli"),
  USERS("Foydalanuvchilar"),
  DRIVERS("Haydovchilar"),
  VEHICLES("Mashinalar"),
  VERIFICATION("Tasdiqlash"),
  LISTINGS("E’lonlar"),
  BOOKINGS("Bandlovlar"),
  FINANCE("Moliya"),
  REVIEWS("Baholar"),
  SAFETY("Xavfsizlik"),
  DISPUTES("Nizolar"),
  NOTIFICATIONS("Bildirishnomalar"),
  AUDIT("Audit"),
  SETTINGS("Sozlamalar"),
  LAB("Test Lab (yopiq)"),
}

enum class AdminPeriod(val label: String) {
  TODAY("Bugun"),
  SEVEN_DAYS("Oxirgi 7 kun"),
  THIRTY_DAYS("Oxirgi 30 kun"),
}

@Serializable
enum class WizardTimeMode {
  SCHEDULED,
  DATE_ONLY,
}

data class TripItem(
  val id: String,
  val driverId: String = "",
  val fromReg: String,
  val from: String,
  val toReg: String,
  val to: String,
  val dateISO: String,
  val dateLabel: String,
  val cond: String,
  val time: String,
  val sort: Int,
  val price: Int,
  val seats: Int,
  val taken: Int,
  val driver: String,
  val init: String,
  val rating: Double,
  val count: Int,
  val luggage: String,
  val car: String,
  val fromPoint: String = "",
  val toPoint: String = "",
  val note: String = "",
)

@Serializable
data class PassengerRequestItem(
  val id: String,
  val passengerId: String = "",
  val passengerName: String,
  val rating: Double,
  val reviewCount: Int,
  val route: String,
  val dateLabel: String,
  val time: String,
  val party: Int,
  val totalPrice: Int,
  val luggage: String,
  val offered: Boolean = false,
  val forOther: Boolean = false,
)

@Serializable
data class BookingItem(
  val id: String,
  val role: String,
  val counterpartyId: String = "",
  val counterpartyName: String = "",
  val route: String,
  val date: String,
  val time: String,
  val party: Int,
  val price: Int,
  val status: String,
  val rawStatus: String = "draft",
  val isIncomingDraft: Boolean = false,
  val code: String = "",
  val phone: String = "",
  val car: String = "",
  val pickupPoint: String = "",
  val dropoffPoint: String = "",
)

@Serializable
data class ListingItem(
  val id: String,
  val role: String,
  val route: String,
  val date: String,
  val time: String,
  val party: Int,
  val price: Int,
  val status: String,
  val rawStatus: String = "active",
  val draft: WizardDraft? = null,
  val linkedTripId: String? = null,
  val linkedRequestId: String? = null,
)

@Serializable
data class WizardDraft(
  val fromReg: String = "",
  val fromDist: String = "",
  val toReg: String = "",
  val toDist: String = "",
  val dateISO: String = Format.todayIso(),
  val timeMode: WizardTimeMode = WizardTimeMode.SCHEDULED,
  val time: String = "09:30",
  val seats: Int = 1,
  val price: Int = 50000,
  val luggage: String = "Kichik bagaj",
  val pickup: String = "",
  val dropoff: String = "",
  val note: String = "",
  val car: String = "",
)

@Serializable
data class DriverDashboardSnapshot(
  val passengerRequests: List<PassengerRequestItem> = emptyList(),
  val bookings: List<BookingItem> = emptyList(),
  val myListings: List<ListingItem> = emptyList(),
  val savedAtEpochMs: Long = 0L,
)

data class ChatMessage(
  val id: String = "",
  val fromMe: Boolean,
  val text: String,
  val meta: String,
  val kind: String = "text",
  val proposedPrice: Int? = null,
  val proposalStatus: String? = null,
  val createdAt: String = "",
)

data class ChatThread(
  val id: String,
  val name: String,
  val subtitle: String,
  val timeLabel: String,
  val phone: String,
  val pricePerSeat: Int,
  val seats: Int,
  val rawStatus: String = "draft",
  val myConfirmed: Boolean,
  val otherConfirmed: Boolean,
  val counterpartyId: String = "",
  val messages: List<ChatMessage>,
)

data class NotificationItem(
  val id: String,
  val iconName: String,
  val title: String,
  val body: String,
  val time: String,
  val targetTab: UserTab,
  val read: Boolean,
)

data class VerificationItem(
  val id: String,
  val driverId: String = "",
  val driverName: String,
  val phone: String,
  val submittedAt: String,
  val docType: String,
  val licenseNumber: String,
  val pinfl: String,
  val drivingLicense: String,
  val registrationCertificate: String,
  val vin: String,
  val carModel: String,
  val carColor: String,
  val carPlate: String,
  val status: String,
  val debt: Int,
  val rejectionReason: String = "",
)

data class AdminLogItem(
  val action: String,
  val verificationId: String,
  val status: String,
  val at: String,
)

data class DisputeItem(
  val id: String,
  val route: String,
  val tripDate: String,
  val passengers: Int,
  val finalPrice: Int,
  val paymentMethod: String,
  val status: String,
  val createdAt: String,
)

data class SafetyItem(
  val id: String,
  val bookingId: String,
  val category: String,
  val description: String = "",
  val status: String,
  val createdAt: String,
)

data class AdminModuleItem(
  val id: String,
  val title: String,
  val sub: String,
  val status: String,
  val blockDisabled: Boolean = false,
  val userId: String? = null,
  val rawStatus: String = "",
)

data class AdminModuleConfig(
  val page: AdminPage,
  val title: String,
  val sub: String,
  val filters: List<String>,
  val items: List<AdminModuleItem>,
)

data class PeriodMetricSet(
  val trips: String,
  val sum: String,
  val comm: String,
  val bonus: String,
)

data class SubmittedReview(
  val stars: Int,
  val criteria: List<String>,
  val comment: String,
)

fun localizedStatusLabel(rawStatus: String): String = Format.localizedStatusLabel(rawStatus)

fun formatNumberSpaced(n: Int): String = Format.formatNumberSpaced(n)

fun formatSum(n: Int): String = Format.formatSum(n)

fun formatSumOrZero(n: Int?): String = Format.formatSumOrZero(n)

fun formatDateUz(iso: String): String = Format.formatDateUz(iso)

fun normalizeTime24(raw: String): String = InputFormat.normalizeTime24(raw)

fun sanitizeUzPhoneDigits(raw: String): String = InputFormat.sanitizeUzPhoneDigits(raw)

fun formatUzPhoneDisplay(digits9: String): String = InputFormat.formatUzPhoneDisplay(digits9)

fun shortDistrict(dist: String): String = InputFormat.shortDistrict(dist)

data class AuthStrings(
  val brandTagline: String,
  val themeToDark: String,
  val themeToLight: String,
  val themeToggleDesc: String,
  val languageSelectDesc: String,
  val tabRegister: String,
  val tabLogin: String,
  val fullNameLabel: String,
  val fullNamePlaceholder: String,
  val phoneLabel: String,
  val phonePlaceholder: String,
  val passwordLabel: String,
  val passwordPlaceholder: String,
  val passwordHint: String,
  val showPasswordDesc: String,
  val forgotPassword: String,
  val forgotPasswordTitle: String,
  val forgotPasswordBody: String,
  val submitRegister: String,
  val submitLogin: String,
  val termsPrefix: String,
  val termsLink: String,
  val termsAnd: String,
  val privacyLink: String,
  val termsSuffix: String,
  val termsCheckboxTitle: String,
  val optionalConsentTitle: String,
  val optionalConsentSubtitle: String,
  val legalDraftNotice: String,
  val legalNotPublishedBody: String,
  val errIncompletePhone: String,
  val errShortPassword: String,
  val errInvalidCredentials: String,
  val errAlreadyRegistered: String,
  val errTermsRequired: String,
  val errDriverOnly: String,
  val errNetwork: String,
  val defaultNewUserName: String,
  val accountCreatedToast: String,
  val modalAcknowledge: String,
  val modalCloseDesc: String,
  val welcomeToastTemplate: (String) -> String,
) {
  fun errorText(code: AuthErrorCode): String =
    when (code) {
      AuthErrorCode.INCOMPLETE_PHONE -> errIncompletePhone
      AuthErrorCode.SHORT_PASSWORD -> errShortPassword
      AuthErrorCode.INVALID_CREDENTIALS -> errInvalidCredentials
      AuthErrorCode.ALREADY_REGISTERED -> errAlreadyRegistered
      AuthErrorCode.TERMS_NOT_ACCEPTED -> errTermsRequired
      AuthErrorCode.DRIVER_ROLE_REQUIRED -> errDriverOnly
      AuthErrorCode.NETWORK_ERROR -> errNetwork
    }
}

fun authStrings(language: AppLanguage): AuthStrings =
  when (language) {
    AppLanguage.UZ ->
      AuthStrings(
        brandTagline = "Shaharlararo ishonchli safarlar",
        themeToDark = "Tungi",
        themeToLight = "Kunduzgi",
        themeToggleDesc = "Mavzuni almashtirish",
        languageSelectDesc = "Tilni tanlash",
        tabRegister = "Ro‘yxatdan o‘tish",
        tabLogin = "Kirish",
        fullNameLabel = "To‘liq ism",
        fullNamePlaceholder = "Masalan: Dilshod Karimov",
        phoneLabel = "Telefon raqam",
        phonePlaceholder = "90 123 45 67",
        passwordLabel = "Parol",
        passwordPlaceholder = "Kamida 6 belgi",
        passwordHint = "Kamida 6 belgi",
        showPasswordDesc = "Parolni ko‘rsatish",
        forgotPassword = "Parolni unutdingizmi?",
        forgotPasswordTitle = "Parolni tiklash",
        forgotPasswordBody =
          "SMS kanali ulanmaganligi sababli parolni mustaqil tiklash hozircha mavjud emas. Yordam uchun qo‘llab-quvvatlash xizmatiga murojaat qiling.",
        submitRegister = "Ro‘yxatdan o‘tish",
        submitLogin = "Kirish",
        termsPrefix = "Hujjatlarni o‘qish: ",
        termsLink = "Foydalanish qoidalari",
        termsAnd = " · ",
        privacyLink = "Maxfiylik siyosati",
        termsSuffix = "",
        termsCheckboxTitle = "Men Hamroh platformasidan foydalanish qoidalari bilan tanishdim va roziman (majburiy)",
        optionalConsentTitle = "Xizmat yangiliklari va qo‘shimcha bildirishnomalar (ixtiyoriy)",
        optionalConsentSubtitle = "Hisob ochish uchun shart emas; istalgan vaqtda Sozlamalarda bekor qilish mumkin.",
        legalDraftNotice = "Eslatma: Foydalanish qoidalari (1.0 — loyiha) va Maxfiylik xabarnomasi ro‘yxatdan o‘tmasdan ham ochiq.",
        legalNotPublishedBody = "Tasdiqlangan matn hali e’lon qilinmagan.",
        errIncompletePhone = "Telefon raqamni to‘liq kiriting: +998 90 123 45 67",
        errShortPassword = "Parol kamida 6 belgidan iborat bo‘lishi kerak.",
        errInvalidCredentials = "Raqam yoki parol noto‘g‘ri.",
        errAlreadyRegistered = "Bu raqam allaqachon ro‘yxatdan o‘tgan. Kirish rejimiga o‘ting.",
        errTermsRequired = "Ro‘yxatdan o‘tish uchun Foydalanish qoidalari bilan tanishib, rozilik belgisini qo‘yishingiz shart.",
        errDriverOnly = "Bu ilova faqat haydovchilar uchun. Yo'lovchilar Hamroh Go ilovasidan foydalansin.",
        errNetwork = "Server bilan ulanishda xatolik yuz berdi. Internetni tekshirib qayta urining.",
        defaultNewUserName = "Yangi Foydalanuvchi",
        accountCreatedToast = "Hisob yaratildi!",
        modalAcknowledge = "Tushunarli",
        modalCloseDesc = "Yopish",
        welcomeToastTemplate = { name -> "Xush kelibsiz, $name" },
      )
    AppLanguage.RU ->
      AuthStrings(
        brandTagline = "Надёжные междугородние поездки",
        themeToDark = "Тёмная",
        themeToLight = "Светлая",
        themeToggleDesc = "Сменить тему",
        languageSelectDesc = "Выбрать язык",
        tabRegister = "Регистрация",
        tabLogin = "Вход",
        fullNameLabel = "Полное имя",
        fullNamePlaceholder = "Например: Дилшод Каримов",
        phoneLabel = "Номер телефона",
        phonePlaceholder = "90 123 45 67",
        passwordLabel = "Пароль",
        passwordPlaceholder = "Минимум 6 символов",
        passwordHint = "Минимум 6 символов",
        showPasswordDesc = "Показать пароль",
        forgotPassword = "Забыли пароль?",
        forgotPasswordTitle = "Восстановление пароля",
        forgotPasswordBody =
          "Самостоятельное восстановление пароля пока недоступно, так как SMS-канал не подключён. Обратитесь в службу поддержки.",
        submitRegister = "Зарегистрироваться",
        submitLogin = "Войти",
        termsPrefix = "Открыть документы: ",
        termsLink = "Правила использования",
        termsAnd = " · ",
        privacyLink = "Политика конфиденциальности",
        termsSuffix = "",
        termsCheckboxTitle = "Я ознакомился(ась) с Правилами платформы Hamroh и принимаю их (обязательно)",
        optionalConsentTitle = "Новости сервиса и дополнительные уведомления (необязательно)",
        optionalConsentSubtitle = "Не требуется для регистрации; можно отозвать в Настройках в любой момент.",
        legalDraftNotice = "Примечание: Правила (1.0 — проект) и уведомление о конфиденциальности открыты без входа.",
        legalNotPublishedBody = "Утверждённый текст документа пока не опубликован.",
        errIncompletePhone = "Введите полный номер телефона: +998 90 123 45 67",
        errShortPassword = "Пароль должен содержать не менее 6 символов.",
        errInvalidCredentials = "Неверный номер телефона или пароль.",
        errAlreadyRegistered = "Этот номер уже зарегистрирован. Перейдите во вкладку «Вход».",
        errTermsRequired = "Для регистрации необходимо ознакомиться и отметить согласие с Правилами использования.",
        errDriverOnly = "Это приложение только для водителей. Пассажирам следует использовать приложение Hamroh Go.",
        errNetwork = "Ошибка соединения с сервером. Проверьте интернет и повторите попытку.",
        defaultNewUserName = "Новый пользователь",
        accountCreatedToast = "Аккаунт создан!",
        modalAcknowledge = "Понятно",
        modalCloseDesc = "Закрыть",
        welcomeToastTemplate = { name -> "Добро пожаловать, $name" },
      )
    AppLanguage.KK ->
      AuthStrings(
        brandTagline = "Qalalararalıq isenimli saparlar",
        themeToDark = "Túngi",
        themeToLight = "Kúndizgi",
        themeToggleDesc = "Temanı ózgertiw",
        languageSelectDesc = "Tildi tańlaw",
        tabRegister = "Dizimnen ótiw",
        tabLogin = "Kiriw",
        fullNameLabel = "Tolıq atıńız",
        fullNamePlaceholder = "Mısalı: Dilshod Karimov",
        phoneLabel = "Telefon nomer",
        phonePlaceholder = "90 123 45 67",
        passwordLabel = "Parol",
        passwordPlaceholder = "Keminde 6 belgi",
        passwordHint = "Keminde 6 belgi",
        showPasswordDesc = "Paroldi kórsetiw",
        forgotPassword = "Paroldi umıttıńız ba?",
        forgotPasswordTitle = "Paroldi tiklew",
        forgotPasswordBody =
          "SMS kanalı jalǵanbaǵanlıǵı sebepli paroldi ózińiz tiklew házirshe múmkin emes. Járdem ushın qollap-quwatlaw xızmetine múráját etiń.",
        submitRegister = "Dizimnen ótiw",
        submitLogin = "Kiriw",
        termsPrefix = "Hújjetlerdi oqıw: ",
        termsLink = "Paydalanıw qaǵıydaları",
        termsAnd = " · ",
        privacyLink = "Qupıyalıq siyasatı",
        termsSuffix = "",
        termsCheckboxTitle = "Men Hamroh platformasınan paydalanıw qaǵıydaları menen tanıstım hám razıman (májbúriy)",
        optionalConsentTitle = "Xızmet jańalıqları hám qosımsha xabarnamalar (ıqtıyarlı)",
        optionalConsentSubtitle = "Dizimnen ótiw ushın shárt emes; qálegen waqıtta Sazlamalardan biykar etiwge boladı.",
        legalDraftNotice = "Eskertiw: Paydalanıw qaǵıydaları (1.0 — joybar) hám Qupıyalıq xabarnaması kiriwsiz de ashıq.",
        legalNotPublishedBody = "Tastıyıqlanǵan tekst ele járiyalanbaǵan.",
        errIncompletePhone = "Telefon nomerdi tolıq kiritiń: +998 90 123 45 67",
        errShortPassword = "Parol keminde 6 belgiden ibarat bolıwı kerek.",
        errInvalidCredentials = "Nomer yamasa parol qáte.",
        errAlreadyRegistered = "Bul nomer álleqashan dizimnen ótken. Kiriw bólimine ótiń.",
        errTermsRequired = "Dizimnen ótiw ushın Paydalanıw qaǵıydaları menen tanısıp, kelisim belgisin qoyıwıńız kerek.",
        errDriverOnly = "Bul qosımsha tek aydawshılar ushın. Jolawshılar Hamroh Go qosımshasınan paydalansın.",
        errNetwork = "Server menen baylanısta qátelik júz berdi. Internetti tekserip qayta urınıń.",
        defaultNewUserName = "Jańa paydalanıwshı",
        accountCreatedToast = "Esap jaratıldı!",
        modalAcknowledge = "Túsinikli",
        modalCloseDesc = "Jabıw",
        welcomeToastTemplate = { name -> "Xosh keldińiz, $name" },
      )
  }
