package uz.hamroh.app.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.hamroh.app.data.HamrohLegalRepository
import uz.hamroh.app.data.model.BookingDto
import uz.hamroh.app.data.model.DriverVerificationDto
import uz.hamroh.app.data.model.ProfileDto
import uz.hamroh.app.data.model.PublicProfileDto
import uz.hamroh.app.data.model.RideRequestDto
import uz.hamroh.app.data.model.TripDto
import uz.hamroh.app.data.model.toUi
import uz.hamroh.app.data.repository.HamrohDataSource
import uz.hamroh.app.data.repository.HamrohRepository
import uz.hamroh.app.data.repository.RepoResult
import uz.hamroh.app.domain.AdminRole
import uz.hamroh.app.domain.AuthHelpers
import uz.hamroh.app.domain.Format
import uz.hamroh.app.domain.Geo
import uz.hamroh.app.domain.HomeSearch
import uz.hamroh.app.domain.InputFormat
import uz.hamroh.app.domain.ListingFlow
import uz.hamroh.app.model.AcceptanceKind
import uz.hamroh.app.model.AcceptanceMethod
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.AppMode
import uz.hamroh.app.model.AuthErrorCode
import uz.hamroh.app.model.AuthMode
import uz.hamroh.app.model.BookingItem
import uz.hamroh.app.model.ChatMessage
import uz.hamroh.app.model.ChatThread
import uz.hamroh.app.model.DriverVerifState
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.ListingItem
import uz.hamroh.app.model.NotificationItem
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.SubmittedReview
import uz.hamroh.app.model.TripsSubTab
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.WizardDraft
import uz.hamroh.app.model.WizardTimeMode
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import uz.hamroh.app.ai.AiServiceException
import uz.hamroh.app.ai.DEFAULT_AI_ERROR_UZ
import uz.hamroh.app.ai.DriverAiDataSource
import uz.hamroh.app.ai.FirebaseDriverAiService
import uz.hamroh.app.ai.RequestPriorityHighlight
import uz.hamroh.app.ai.WizardAiSuggestion
import uz.hamroh.app.domain.DriverAnalytics
import uz.hamroh.app.domain.DriverAnalyticsSummary
import uz.hamroh.app.domain.UzbekistanGeoCoords
import uz.hamroh.app.model.DriverDashboardSnapshot
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.model.authStrings

internal enum class ProfileModeAccess {
  DRIVER,
  PASSENGER,
  DENIED,
}

internal fun classifyProfileMode(profile: ProfileDto?): ProfileModeAccess {
  if (profile == null) return ProfileModeAccess.DENIED
  if (AdminRole.fromRaw(profile.adminRole).isAdmin) return ProfileModeAccess.DENIED
  return when (profile.mode?.trim()?.lowercase()) {
    "driver" -> ProfileModeAccess.DRIVER
    "passenger" -> ProfileModeAccess.PASSENGER
    else -> ProfileModeAccess.DENIED
  }
}

internal fun isAllowedDriverProfile(profile: ProfileDto?): Boolean =
  classifyProfileMode(profile) == ProfileModeAccess.DRIVER

internal fun isAllowedDriverSignUpProfile(profile: ProfileDto?): Boolean {
  if (profile == null) return true
  val hasAdminRole = AdminRole.fromRaw(profile.adminRole).isAdmin
  if (hasAdminRole) return false
  val mode = profile.mode?.trim()?.lowercase().orEmpty()
  return mode.isEmpty() || mode == "driver"
}

internal fun resolveDriverVerification(
  verification: DriverVerificationDto?,
  debt: Int,
): Pair<DriverVerifState, String> {
  if (verification == null) return DriverVerifState.UNVERIFIED to ""
  return when (verification.status.trim().lowercase()) {
    "approved" ->
      if (debt > 0) DriverVerifState.DEBT to "" else DriverVerifState.APPROVED to ""
    "pending" -> DriverVerifState.PENDING to ""
    "rejected" -> DriverVerifState.REJECTED to verification.rejectionReason?.trim().orEmpty()
    else -> DriverVerifState.UNVERIFIED to ""
  }
}

internal fun driverActionBlockMessage(
  verifState: DriverVerifState,
  walletDebt: Int,
  rejectionReason: String = "",
): String? {
  if (walletDebt > 0 || verifState == DriverVerifState.DEBT) {
    return "Komissiya qarzingiz (${Format.formatSum(walletDebt)}) yopilmaguncha haydovchi amallarini bajarib bo‘lmaydi."
  }
  return when (verifState) {
    DriverVerifState.APPROVED -> null
    DriverVerifState.PENDING -> "Hujjatlaringiz tekshirilmoqda"
    DriverVerifState.REJECTED ->
      if (rejectionReason.isNotBlank()) {
        "Ariza rad etilgan: $rejectionReason. Hujjatlarni qayta yuboring."
      } else {
        "Ariza rad etilgan. Hujjatlarni qayta yuboring."
      }
    DriverVerifState.UNVERIFIED ->
      "Haydovchi hujjatlari tasdiqlanmagan. Avval hujjatlarni yuboring."
  }
}

/**
 * Local ordering used when the AI ranking service is unavailable: requests on the driver's
 * preferred route first, then higher price per seat, then higher passenger rating.
 */
internal fun localRequestHighlights(
  requests: List<PassengerRequestItem>,
  preferredFromDist: String,
  preferredToDist: String,
): List<uz.hamroh.app.ai.RequestPriorityHighlight> {
  if (requests.isEmpty()) return emptyList()
  val from = preferredFromDist.trim().lowercase()
  val to = preferredToDist.trim().lowercase()
  fun routeScore(r: PassengerRequestItem): Int {
    val route = r.route.lowercase()
    var score = 0
    if (from.isNotEmpty() && route.contains(from)) score++
    if (to.isNotEmpty() && route.contains(to)) score++
    return score
  }
  val ordered =
    requests.sortedWith(
      compareByDescending<PassengerRequestItem> { routeScore(it) }
        .thenByDescending { it.totalPrice.toDouble() / it.party.coerceAtLeast(1) }
        .thenByDescending { it.rating },
    )
  return ordered.mapIndexed { index, r ->
    uz.hamroh.app.ai.RequestPriorityHighlight(
      requestId = r.id,
      badge = if (index == 0) "Eng mos" else "Mos",
      reason = if (routeScore(r) > 0) "Yo‘nalishingizga mos" else "Narx va reyting bo‘yicha",
    )
  }
}

private fun logAiFailure(stage: String, e: Throwable) {
  val cause = generateSequence(e) { it.cause?.takeIf { c -> c !== it } }.last()
  android.util.Log.e(
    "HamrohViewModel",
    "$stage failed: ${e.javaClass.simpleName}: ${e.message}; root cause: ${cause.javaClass.simpleName}: ${cause.message}",
    e,
  )
}

internal fun formatAiUserError(e: Exception, fallbackUz: String = DEFAULT_AI_ERROR_UZ): String {
  if (e is AiServiceException && e.message.isNotBlank()) return e.message
  val msg = e.localizedMessage?.trim().orEmpty()
  if (msg.isBlank() || msg.length > 90) return fallbackUz
  val lowered = msg.lowercase()
  val looksTechnical =
    listOf(
      "http",
      "exception",
      "status",
      "server",
      "blocked",
      "unexpected",
      "failed",
      "socket",
      "timeout",
      "json",
      "error code",
    ).any { it in lowered }
  return if (looksTechnical) fallbackUz else msg
}

object HamrohRepositoryProvider {
  @SuppressLint("StaticFieldLeak")
  @Volatile
  private var instance: HamrohRepository? = null

  fun get(context: Context): HamrohRepository =
    instance ?: synchronized(this) {
      instance ?: HamrohRepository(context.applicationContext).also { instance = it }
    }
}

class HamrohViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(HamrohViewModel::class.java)) {
      return HamrohViewModel(HamrohRepositoryProvider.get(context)) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}

data class HamrohUiState(
  val isServerConfigured: Boolean = true,
  val isOnline: Boolean = true,
  val isInitialLoading: Boolean = false,
  val isAuthenticated: Boolean = false,
  val currentUserId: String = "",
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
  val isDark: Boolean = false,
  val languagePreference: AppLanguage? = null,
  val language: AppLanguage = AppLanguage.UZ,
  val authMode: AuthMode = AuthMode.REGISTER,
  val authName: String = "",
  val authPhone: String = "",
  val authPassword: String = "",
  val authShowPassword: Boolean = false,
  val authTermsAccepted: Boolean = false,
  val authOptionalConsent: Boolean = false,
  val authLoading: Boolean = false,
  val authError: String? = null,
  val authErrorCode: AuthErrorCode? = null,
  val profileName: String = "",
  val profileInitials: String = "HM",
  val profilePhone: String = "",
  val carInfo: String = "",
  val averageRating: Double = 5.0,
  val ratingCount: Int = 0,
  val walletBonusBalance: Int = 0,
  val walletPersonalBalance: Int = 0,
  val walletDebt: Int = 0,
  val commissionPercent: Double = 0.0,
  val welcomeBonusAmount: Int = 0,
  val regionsMap: Map<String, List<String>> = emptyMap(),
  val activeTab: UserTab = UserTab.HOME,
  val showProfileSettings: Boolean = false,
  val mode: AppMode = AppMode.DRIVER,
  val fromReg: String = "",
  val fromDist: String = "",
  val toReg: String = "",
  val toDist: String = "",
  val searchDateISO: String = Format.todayIso(),
  val driverRequestsRouteOnly: Boolean = false,
  val passengerRequests: List<PassengerRequestItem> = emptyList(),
  val bookings: List<BookingItem> = emptyList(),
  val myListings: List<ListingItem> = emptyList(),
  val tripsSubTab: TripsSubTab = TripsSubTab.BOOKINGS,
  val driverVerifState: DriverVerifState = DriverVerifState.UNVERIFIED,
  val driverVerifLoadError: String = "",
  val driverRejectionReason: String = "",
  val showPassengerUpgradeScreen: Boolean = false,
  val isUpgradingPassengerToDriver: Boolean = false,
  val passengerUpgradeError: String? = null,
  val wizardStep: Int = 1,
  val wizardRole: AppMode = AppMode.DRIVER,
  val wizardDraft: WizardDraft = WizardDraft(),
  val wizardError: String? = null,
  val isPublishingWizard: Boolean = false,
  val editingListingId: String? = null,
  val threads: List<ChatThread> = emptyList(),
  val activeThreadId: String = "",
  val mobileChatShowingDetail: Boolean = false,
  val chatInput: String = "",
  val chatErrorVisible: Boolean = false,
  val notifications: List<NotificationItem> = emptyList(),
  val submittedReview: SubmittedReview? = null,
  // Modals
  val infoModal: Pair<String, String>? = null,
  val showStatsModal: Boolean = false,
  val routePickerSide: String? = null,
  val datePickerTarget: String? = null,
  val codeEntryBookingId: String? = null,
  val codeEntryIsComplete: Boolean = false,
  val codeInput: String = "",
  val codeError: String? = null,
  val showDriverVerifModal: Boolean = false,
  val showNotificationsModal: Boolean = false,
  val showReviewModal: Boolean = false,
  val reviewBookingId: String = "",
  val reviewTargetUserId: String = "",
  val reviewRouteLabel: String = "",
  val reviewCounterpartyName: String = "",
  val reviewStars: Int = 5,
  val reviewCriteria: Set<String> = emptySet(),
  val reviewComment: String = "",
  // Legal & Consent System
  val legalDocuments: List<LegalDocumentVersion> = emptyList(),
  val legalAcceptanceRecords: List<LegalAcceptanceRecord> = emptyList(),
  val activeLegalDocRequest: Pair<LegalDocType, String?>? = null,
  val showReacceptanceModal: Boolean = false,
  val reacceptanceDismissedForSession: Boolean = false,
  // Toast
  val toastMessage: String? = null,
  // Refresh, GPS & Map
  val isRefreshing: Boolean = false,
  val driverLatLon: Pair<Double, Double>? = null,
  val focusedMapRequestId: String? = null,
  val showFullMapModal: Boolean = false,
  // AI Copilot
  val wizardAiLoading: Boolean = false,
  val wizardAiError: String? = null,
  val wizardAiSuggestion: WizardAiSuggestion? = null,
  val aiRequestHighlights: Map<String, RequestPriorityHighlight> = emptyMap(),
  val aiRankingLoading: Boolean = false,
  val aiRankingError: String? = null,
  val aiRankingNotice: String? = null,
  val aiSortRequestsActive: Boolean = false,
  val chatTranslations: Map<String, String> = emptyMap(),
  val translatingMessageId: String? = null,
  val chatTranslateError: String? = null,
  val chatAiReplies: List<String> = emptyList(),
  val chatAiRepliesLoading: Boolean = false,
  val chatAiRepliesError: String? = null,
  val profileAiInsight: String = "",
  val profileAiNotice: String? = null,
  val profileAiLoading: Boolean = false,
  val profileAiError: String? = null,
) {
  val unreadNotifCount: Int
    get() = notifications.count { !it.read }

  val analyticsSummary: DriverAnalyticsSummary by lazy(LazyThreadSafetyMode.PUBLICATION) {
    DriverAnalytics.compute(bookings, commissionPercent)
  }

  val filteredPassengerRequests: List<PassengerRequestItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    val base =
      HomeSearch.filterPassengerRequests(
        requests = passengerRequests,
        fromDist = if (driverRequestsRouteOnly) fromDist else "",
        toDist = if (driverRequestsRouteOnly) toDist else "",
        currentUserId = currentUserId,
      )
    if (!aiSortRequestsActive || aiRequestHighlights.isEmpty()) base
    else {
      val highlightOrder = aiRequestHighlights.keys.withIndex().associate { it.value to it.index }
      base.sortedWith(
        compareBy<PassengerRequestItem> { highlightOrder[it.id] ?: Int.MAX_VALUE }
      )
    }
  }

  val wizardTotalSteps: Int
    get() = 4
}

class HamrohViewModel(
  private val repository: HamrohDataSource,
  private val legalRepository: HamrohLegalRepository = HamrohLegalRepository(),
  private val aiService: DriverAiDataSource = FirebaseDriverAiService(),
) : ViewModel() {

  private var lastSystemDark: Boolean = repository.getSystemDarkTheme()
  private var lastSystemLanguage: AppLanguage = repository.getSystemLanguage()

  private val _uiState =
    MutableStateFlow(
      HamrohUiState(
        isServerConfigured = repository.isServerConfigured(),
        themePreference = ThemePreference.SYSTEM,
        isDark = lastSystemDark,
        languagePreference = null,
        language = lastSystemLanguage,
        legalDocuments = legalRepository.initialDocuments(),
      )
    )
  val uiState: StateFlow<HamrohUiState> = _uiState.asStateFlow()

  private var toastJob: Job? = null
  private var realtimeMessagesJob: Job? = null
  private var refreshJob: Job? = null

  init {
    viewModelScope.launch {
      repository.observeOnline().collect { online ->
        _uiState.update { it.copy(isOnline = online) }
      }
    }
    bootstrap()
  }

  private fun bootstrap() {
    viewModelScope.launch {
      val savedThemePref = repository.getSavedThemePreference()
      val resolvedDark =
        when (savedThemePref) {
          ThemePreference.SYSTEM -> lastSystemDark
          ThemePreference.LIGHT -> false
          ThemePreference.DARK -> true
        }
      val savedLangOverride = repository.getSavedLanguageOverride()
      val resolvedLang = savedLangOverride ?: lastSystemLanguage
      _uiState.update {
        it.copy(
          themePreference = savedThemePref,
          isDark = resolvedDark,
          languagePreference = savedLangOverride,
          language = resolvedLang,
        )
      }

      if (!repository.isServerConfigured()) {
        _uiState.update { it.copy(isServerConfigured = false, isInitialLoading = false) }
        return@launch
      }

      _uiState.update { it.copy(isInitialLoading = true) }
      loadGeoAndSettings()
      loadLegalDocumentsAndState(userId = null)

      when (val restored = repository.restoreSession()) {
        is RepoResult.Ok -> {
          val session = restored.data
          if (session != null) {
            when (classifyProfileMode(session.profile)) {
              ProfileModeAccess.DRIVER -> {
                applySignedInSession(
                  userId = session.userId,
                  profile = session.profile,
                  wallet = session.wallet,
                  driverVerification = session.driverVerification,
                  fallbackName = "",
                  fallbackPhone = "",
                )
                repository.getCachedDriverSnapshot(session.userId)?.let { snap ->
                  _uiState.update { s ->
                    s.copy(
                      passengerRequests = snap.passengerRequests.ifEmpty { s.passengerRequests },
                      bookings = snap.bookings.ifEmpty { s.bookings },
                      myListings = snap.myListings.ifEmpty { s.myListings },
                    )
                  }
                }
                loadLegalDocumentsAndState(userId = session.userId)
                refreshAllData()
              }
              ProfileModeAccess.PASSENGER -> {
                enterPassengerUpgradePrompt(
                  userId = session.userId,
                  profile = session.profile,
                  fallbackName = "",
                  fallbackPhone = "",
                )
              }
              ProfileModeAccess.DENIED -> {
                rejectNonDriverAndSignOut(_uiState.value.language)
              }
            }
          }
        }
        is RepoResult.Err -> Unit
      }
      _uiState.update { it.copy(isInitialLoading = false) }
    }
  }

  private suspend fun loadGeoAndSettings() {
    val geoRows = repository.fetchGeoDistricts()
    val grouped = Geo.groupDistricts(geoRows)
    val (commPercent, bonus) = repository.fetchAppSettings()
    _uiState.update { s ->
      val defaultRoute = if (s.fromDist.isBlank() || s.toDist.isBlank()) Geo.pickDefaultRoute(grouped) else null
      val nextFromReg = defaultRoute?.first?.first ?: s.fromReg
      val nextFromDist = defaultRoute?.first?.second ?: s.fromDist
      val nextToReg = defaultRoute?.second?.first ?: s.toReg
      val nextToDist = defaultRoute?.second?.second ?: s.toDist
      s.copy(
        regionsMap = grouped,
        commissionPercent = commPercent,
        welcomeBonusAmount = bonus,
        fromReg = nextFromReg,
        fromDist = nextFromDist,
        toReg = nextToReg,
        toDist = nextToDist,
        wizardDraft =
          if (s.wizardDraft.fromDist.isBlank() || s.wizardDraft.toDist.isBlank()) {
            s.wizardDraft.copy(
              fromReg = nextFromReg,
              fromDist = nextFromDist,
              toReg = nextToReg,
              toDist = nextToDist,
              car = s.carInfo,
            )
          } else {
            s.wizardDraft
          },
      )
    }
  }

  private fun applySignedInSession(
    userId: String,
    profile: ProfileDto?,
    wallet: uz.hamroh.app.data.model.WalletDto?,
    driverVerification: DriverVerificationDto? = null,
    fallbackName: String,
    fallbackPhone: String,
  ) {
    val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Foydalanuvchi" }
    val phoneDisplay =
      profile?.phone?.takeIf { it.isNotBlank() }?.let { InputFormat.formatUzPhoneDisplay(it) }
        ?: fallbackPhone
    val debt = (wallet?.debtBalance ?: wallet?.commissionDebt ?: 0).coerceAtLeast(0)
    val (verifState, rejectionReason) = resolveDriverVerification(driverVerification, debt)
    val carFromVerif =
      driverVerification?.let {
        listOfNotNull(it.carModel, it.carColor, it.carPlate).filter { part -> part.isNotBlank() }.joinToString(" · ")
      }.orEmpty()
    val currentState = _uiState.value
    val lang = currentState.languagePreference ?: lastSystemLanguage
    _uiState.update {
      it.copy(
        isAuthenticated = true,
        showPassengerUpgradeScreen = false,
        isUpgradingPassengerToDriver = false,
        passengerUpgradeError = null,
        currentUserId = userId,
        profileName = displayName,
        profileInitials = Format.initialsOf(displayName),
        profilePhone = phoneDisplay,
        carInfo = profile?.carInfo?.takeIf { c -> c.isNotBlank() } ?: carFromVerif,
        averageRating = (profile?.ratingAvg ?: 5.0).coerceIn(0.0, 5.0),
        ratingCount = (profile?.ratingCount ?: 0).coerceAtLeast(0),
        walletBonusBalance = (wallet?.bonusBalance ?: 0).coerceAtLeast(0),
        walletPersonalBalance = (wallet?.personalBalance ?: 0).coerceAtLeast(0),
        walletDebt = debt,
        driverVerifState = verifState,
        driverRejectionReason = rejectionReason,
        language = lang,
        authError = null,
        authErrorCode = null,
        activeTab = UserTab.HOME,
        showProfileSettings = false,
      )
    }
  }

  private fun enterPassengerUpgradePrompt(
    userId: String,
    profile: ProfileDto?,
    fallbackName: String,
    fallbackPhone: String,
  ) {
    val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Foydalanuvchi" }
    val phoneDisplay =
      profile?.phone?.takeIf { it.isNotBlank() }?.let { InputFormat.formatUzPhoneDisplay(it) }
        ?: fallbackPhone
    _uiState.update {
      it.copy(
        isAuthenticated = false,
        showPassengerUpgradeScreen = true,
        isUpgradingPassengerToDriver = false,
        passengerUpgradeError = null,
        currentUserId = userId,
        profileName = displayName,
        profileInitials = Format.initialsOf(displayName),
        profilePhone = phoneDisplay,
        authLoading = false,
        authPassword = "",
        authError = null,
        authErrorCode = null,
      )
    }
  }

  fun confirmBecomeDriver() {
    val s = _uiState.value
    if (s.isUpgradingPassengerToDriver) return
    viewModelScope.launch {
      _uiState.update { it.copy(isUpgradingPassengerToDriver = true, passengerUpgradeError = null) }
      when (val res = repository.upgradePassengerToDriver(s.currentUserId)) {
        is RepoResult.Ok -> {
          val session = res.data
          if (!isAllowedDriverProfile(session.profile)) {
            rejectNonDriverAndSignOut(_uiState.value.language)
            return@launch
          }
          val debt = (session.wallet?.debtBalance ?: session.wallet?.commissionDebt ?: 0).coerceAtLeast(0)
          val (verifState, _) = resolveDriverVerification(session.driverVerification, debt)
          applySignedInSession(
            userId = session.userId,
            profile = session.profile,
            wallet = session.wallet,
            driverVerification = session.driverVerification,
            fallbackName = s.profileName,
            fallbackPhone = s.profilePhone,
          )
          _uiState.update {
            it.copy(
              showDriverVerifModal = verifState != DriverVerifState.APPROVED,
            )
          }
          loadLegalDocumentsAndState(session.userId)
          refreshAllData()
          showToast(
            if (verifState != DriverVerifState.APPROVED) {
              "Haydovchi rejimi yoqildi. Endi hujjatlaringizni yuboring."
            } else {
              "Haydovchi rejimiga o‘tildi!"
            }
          )
        }
        is RepoResult.Err -> {
          _uiState.update {
            it.copy(
              isUpgradingPassengerToDriver = false,
              passengerUpgradeError = res.message,
            )
          }
        }
      }
    }
  }

  fun declinePassengerUpgradeAndSignOut() {
    signOutToAuth()
  }

  private suspend fun loadLegalDocumentsAndState(userId: String?) {
    val remoteDocs = repository.fetchLegalDocumentsOrNull()
    val docs = remoteDocs ?: legalRepository.initialDocuments()

    val acceptances: List<LegalAcceptanceRecord> =
      if (userId != null) {
        val remoteAcc = repository.fetchMyLegalAcceptancesOrNull(userId)
        if (remoteAcc != null) {
          remoteAcc
        } else {
          // Local fallback when legal RPCs/tables are not yet deployed
          val localList = mutableListOf<LegalAcceptanceRecord>()
          val localOpt = repository.getLocalOptionalConsent(userId)
          if (localOpt != null) {
            localList.addAll(
              legalRepository.recordOptionalConsentToggle(userId, localOpt, docs, emptyList())
            )
          }
          val localVer = repository.getLocalAcceptedLegalVersion(userId)
          val activeTerms = legalRepository.activeDocument(docs, LegalDocType.TERMS_OF_SERVICE)
          if (localVer != null && activeTerms != null && localVer == activeTerms.version) {
            localList.addAll(legalRepository.recordReacceptance(userId, activeTerms, localList))
          }
          localList
        }
      } else {
        emptyList()
      }

    val remotePending = if (userId != null) repository.fetchPendingLegalDocumentsOrNull() else null
    val needsReaccept =
      if (userId != null) {
        remotePending?.isNotEmpty() == true ||
          legalRepository.requiresReacceptanceForUser(userId, docs, acceptances) != null
      } else {
        false
      }

    _uiState.update {
      it.copy(
        legalDocuments = docs,
        legalAcceptanceRecords = acceptances,
        showReacceptanceModal = needsReaccept && !it.reacceptanceDismissedForSession,
      )
    }
  }

  fun applicableLegalDocument(type: LegalDocType, explicitId: String? = null): LegalDocumentVersion? {
    val docs = _uiState.value.legalDocuments
    if (explicitId != null) {
      docs.firstOrNull { it.id == explicitId }?.let { return it }
    }
    return legalRepository.applicableDocument(docs, type)
  }

  fun pendingReacceptanceDocument(state: HamrohUiState = _uiState.value): LegalDocumentVersion? =
    if (!state.isAuthenticated || state.currentUserId.isBlank()) null
    else legalRepository.requiresReacceptanceForUser(
      userId = state.currentUserId,
      documents = state.legalDocuments,
      acceptances = state.legalAcceptanceRecords,
    )

  fun currentUserOptionalConsent(state: HamrohUiState = _uiState.value): Boolean =
    legalRepository.currentOptionalConsentGranted(state.currentUserId, state.legalAcceptanceRecords)

  fun currentUserAcceptanceHistory(state: HamrohUiState = _uiState.value): List<LegalAcceptanceRecord> =
    legalRepository.acceptancesForUser(state.currentUserId, state.legalAcceptanceRecords)

  fun showToast(message: String) {
    toastJob?.cancel()
    _uiState.update { it.copy(toastMessage = message) }
    toastJob =
      viewModelScope.launch {
        delay(3000)
        _uiState.update { it.copy(toastMessage = null) }
      }
  }

  fun setThemePreference(preference: ThemePreference) {
    val resolvedDark =
      when (preference) {
        ThemePreference.SYSTEM -> lastSystemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
      }
    _uiState.update { it.copy(themePreference = preference, isDark = resolvedDark) }
    viewModelScope.launch { repository.saveThemePreference(preference) }
  }

  fun toggleTheme() {
    val nextPref = if (_uiState.value.isDark) ThemePreference.LIGHT else ThemePreference.DARK
    setThemePreference(nextPref)
  }

  fun syncSystemTheme(systemIsDark: Boolean) {
    lastSystemDark = systemIsDark
    _uiState.update { s ->
      if (s.themePreference == ThemePreference.SYSTEM && s.isDark != systemIsDark) {
        s.copy(isDark = systemIsDark)
      } else {
        s
      }
    }
  }

  fun setLanguagePreference(language: AppLanguage?) {
    val resolvedLanguage = language ?: lastSystemLanguage
    _uiState.update { s ->
      val localizedError = s.authErrorCode?.let { code -> authStrings(resolvedLanguage).errorText(code) }
      s.copy(
        languagePreference = language,
        language = resolvedLanguage,
        authError = localizedError ?: s.authError,
      )
    }
    val uid = _uiState.value.currentUserId.takeIf { it.isNotBlank() }
    viewModelScope.launch { repository.saveLanguageOverride(language, uid) }
  }

  fun setLanguage(language: AppLanguage) {
    setLanguagePreference(language)
  }

  fun syncSystemLanguage(systemLanguage: AppLanguage) {
    lastSystemLanguage = systemLanguage
    _uiState.update { s ->
      if (s.languagePreference == null && s.language != systemLanguage) {
        val localizedError = s.authErrorCode?.let { code -> authStrings(systemLanguage).errorText(code) }
        s.copy(
          language = systemLanguage,
          authError = localizedError ?: s.authError,
        )
      } else {
        s
      }
    }
  }

  // ---- Auth ----

  fun switchAuthMode(mode: AuthMode) {
    _uiState.update { it.copy(authMode = mode, authError = null, authErrorCode = null) }
  }

  fun updateAuthName(v: String) {
    _uiState.update { it.copy(authName = v, authError = null, authErrorCode = null) }
  }

  fun updateAuthPhone(v: String) {
    _uiState.update { it.copy(authPhone = AuthHelpers.sanitizeUzPhoneDigits(v), authError = null, authErrorCode = null) }
  }

  fun updateAuthPassword(v: String) {
    _uiState.update { it.copy(authPassword = v, authError = null, authErrorCode = null) }
  }

  fun toggleAuthPasswordVisibility() {
    _uiState.update { it.copy(authShowPassword = !it.authShowPassword) }
  }

  fun toggleAuthTermsAccepted() {
    _uiState.update {
      it.copy(
        authTermsAccepted = !it.authTermsAccepted,
        authError = if (it.authErrorCode == AuthErrorCode.TERMS_NOT_ACCEPTED) null else it.authError,
        authErrorCode =
          if (it.authErrorCode == AuthErrorCode.TERMS_NOT_ACCEPTED) null else it.authErrorCode,
      )
    }
  }

  fun toggleAuthOptionalConsent() {
    _uiState.update { it.copy(authOptionalConsent = !it.authOptionalConsent) }
  }

  private suspend fun rejectNonDriverAndSignOut(language: AppLanguage) {
    realtimeMessagesJob?.cancel()
    repository.signOut()
    _uiState.update {
      it.copy(
        isAuthenticated = false,
        showPassengerUpgradeScreen = false,
        isUpgradingPassengerToDriver = false,
        passengerUpgradeError = null,
        currentUserId = "",
        authLoading = false,
        authPassword = "",
        authErrorCode = AuthErrorCode.DRIVER_ROLE_REQUIRED,
        authError = authStrings(language).errDriverOnly,
        driverVerifState = DriverVerifState.UNVERIFIED,
        driverRejectionReason = "",
        showProfileSettings = false,
        showReacceptanceModal = false,
        reacceptanceDismissedForSession = false,
        bookings = emptyList(),
        myListings = emptyList(),
        threads = emptyList(),
        activeThreadId = "",
        notifications = emptyList(),
        walletBonusBalance = 0,
        walletPersonalBalance = 0,
        walletDebt = 0,
        wizardAiSuggestion = null,
        wizardAiError = null,
        aiRequestHighlights = emptyMap(),
        aiRankingNotice = null,
        aiRankingError = null,
        aiSortRequestsActive = false,
        chatTranslations = emptyMap(),
        chatAiReplies = emptyList(),
        profileAiInsight = "",
        profileAiNotice = null,
        profileAiError = null,
        focusedMapRequestId = null,
        showFullMapModal = false,
      )
    }
  }

  fun submitAuth() {
    val s = _uiState.value
    if (s.authLoading) return
    val strings = authStrings(s.language)
    val digits = AuthHelpers.sanitizeUzPhoneDigits(s.authPhone)
    if (digits.length != 9) {
      _uiState.update {
        it.copy(
          authErrorCode = AuthErrorCode.INCOMPLETE_PHONE,
          authError = strings.errIncompletePhone,
        )
      }
      return
    }
    if (s.authPassword.length < 6) {
      _uiState.update {
        it.copy(
          authErrorCode = AuthErrorCode.SHORT_PASSWORD,
          authError = strings.errShortPassword,
        )
      }
      return
    }
    if (s.authMode == AuthMode.REGISTER && !s.authTermsAccepted) {
      _uiState.update {
        it.copy(
          authErrorCode = AuthErrorCode.TERMS_NOT_ACCEPTED,
          authError = strings.errTermsRequired,
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(authLoading = true, authError = null, authErrorCode = null) }
      if (s.authMode == AuthMode.LOGIN) {
        when (val res = repository.signIn(digits, s.authPassword)) {
          is RepoResult.Ok -> {
            val session = res.data
            when (classifyProfileMode(session.profile)) {
              ProfileModeAccess.DRIVER -> {
                applySignedInSession(
                  userId = session.userId,
                  profile = session.profile,
                  wallet = session.wallet,
                  driverVerification = session.driverVerification,
                  fallbackName = "",
                  fallbackPhone = AuthHelpers.formatUzPhoneDisplay(digits),
                )
                _uiState.update { it.copy(authLoading = false, authPassword = "") }
                loadLegalDocumentsAndState(session.userId)
                refreshAllData()
                showToast(strings.welcomeToastTemplate(_uiState.value.profileName))
              }
              ProfileModeAccess.PASSENGER -> {
                enterPassengerUpgradePrompt(
                  userId = session.userId,
                  profile = session.profile,
                  fallbackName = "",
                  fallbackPhone = AuthHelpers.formatUzPhoneDisplay(digits),
                )
              }
              ProfileModeAccess.DENIED -> {
                rejectNonDriverAndSignOut(s.language)
              }
            }
          }
          is RepoResult.Err -> {
            val code = res.authErrorCode ?: AuthErrorCode.INVALID_CREDENTIALS
            _uiState.update {
              it.copy(
                authLoading = false,
                authErrorCode = code,
                authError = strings.errorText(code),
              )
            }
          }
        }
      } else {
        val displayName = s.authName.trim().ifEmpty { strings.defaultNewUserName }
        when (val res = repository.signUp(digits, s.authPassword, displayName)) {
          is RepoResult.Ok -> {
            val session = res.data
            if (!isAllowedDriverSignUpProfile(session.profile)) {
              rejectNonDriverAndSignOut(s.language)
              return@launch
            }
            val termsDoc =
              applicableLegalDocument(LegalDocType.TERMS_OF_SERVICE)
                ?: legalRepository.initialDocuments().first()
            val privacyDoc = applicableLegalDocument(LegalDocType.PRIVACY_POLICY) ?: termsDoc
            repository.recordLegalAcceptanceOrFallback(
              userId = session.userId,
              document = termsDoc,
              kind = AcceptanceKind.CONTRACTUAL_TERMS,
              method = AcceptanceMethod.REGISTRATION_CHECKBOX,
              granted = true,
            )
            if (s.authOptionalConsent) {
              repository.recordLegalAcceptanceOrFallback(
                userId = session.userId,
                document = privacyDoc,
                kind = AcceptanceKind.OPTIONAL_CONSENT,
                method = AcceptanceMethod.REGISTRATION_CHECKBOX,
                granted = true,
              )
            }
            val (_, localAcc) =
              legalRepository.validateAndRecordRegistration(
                userId = session.userId,
                termsAccepted = true,
                optionalConsentGranted = s.authOptionalConsent,
                documents = _uiState.value.legalDocuments,
                existingAcceptances = emptyList(),
              )
            applySignedInSession(
              userId = session.userId,
              profile = session.profile,
              wallet = session.wallet,
              driverVerification = session.driverVerification,
              fallbackName = displayName,
              fallbackPhone = AuthHelpers.formatUzPhoneDisplay(digits),
            )
            _uiState.update {
              it.copy(
                authLoading = false,
                authPassword = "",
                authTermsAccepted = false,
                authOptionalConsent = false,
                legalAcceptanceRecords = localAcc,
              )
            }
            loadLegalDocumentsAndState(session.userId)
            refreshAllData()
            showToast(strings.accountCreatedToast)
          }
          is RepoResult.Err -> {
            val code = res.authErrorCode ?: AuthErrorCode.NETWORK_ERROR
            _uiState.update {
              it.copy(
                authLoading = false,
                authErrorCode = code,
                authError = strings.errorText(code),
              )
            }
          }
        }
      }
    }
  }

  fun signOutToAuth() {
    realtimeMessagesJob?.cancel()
    viewModelScope.launch {
      repository.signOut()
      _uiState.update {
        it.copy(
          isAuthenticated = false,
          showPassengerUpgradeScreen = false,
          isUpgradingPassengerToDriver = false,
          passengerUpgradeError = null,
          currentUserId = "",
          driverVerifState = DriverVerifState.UNVERIFIED,
          driverRejectionReason = "",
          showDriverVerifModal = false,
          showProfileSettings = false,
          showReacceptanceModal = false,
          reacceptanceDismissedForSession = false,
          authTermsAccepted = false,
          authOptionalConsent = false,
          bookings = emptyList(),
          myListings = emptyList(),
          threads = emptyList(),
          activeThreadId = "",
          notifications = emptyList(),
          walletBonusBalance = 0,
          walletPersonalBalance = 0,
          walletDebt = 0,
          wizardAiSuggestion = null,
          wizardAiError = null,
          aiRequestHighlights = emptyMap(),
          aiRankingNotice = null,
          aiRankingError = null,
          aiSortRequestsActive = false,
          chatTranslations = emptyMap(),
          chatAiReplies = emptyList(),
          profileAiInsight = "",
          profileAiNotice = null,
          profileAiError = null,
          focusedMapRequestId = null,
          showFullMapModal = false,
        )
      }
      showToast("Hisobdan chiqildi")
    }
  }

  // ---- Data Sync ----

  fun refreshAllData(isUserPull: Boolean = false) {
    refreshJob?.cancel()
    refreshJob =
      viewModelScope.launch {
        if (isUserPull) {
          _uiState.update { it.copy(isRefreshing = true) }
        }
        try {
          performRefreshAllData()
        } finally {
          if (isUserPull) {
            _uiState.update { it.copy(isRefreshing = false) }
          }
        }
      }
  }

  private suspend fun performRefreshAllData() = coroutineScope {
    val uid = _uiState.value.currentUserId

    val geoJob = async { loadGeoAndSettings() }
    val requestsDef = async { repository.fetchRideRequests() }
    val bookingsDef =
      async {
        if (uid.isNotBlank()) repository.fetchMyBookings(uid).filter { it.driverId == uid }
        else emptyList()
      }
    val tripsDef = async { if (uid.isNotBlank()) repository.fetchMyTrips(uid) else emptyList() }
    val notifsDef =
      async {
        if (uid.isNotBlank()) repository.fetchNotifications(uid).map { it.toUi() }
        else emptyList()
      }
    val profileDef = async { if (uid.isNotBlank()) repository.fetchMyProfile(uid) else null }
    val walletDef = async { if (uid.isNotBlank()) repository.fetchWallet(uid) else null }
    val verifDef =
      async { if (uid.isNotBlank()) repository.loadMyDriverVerification(uid) else RepoResult.Ok(null) }

    geoJob.await()
    val requestDtos = requestsDef.await()
    val myBookingDtos = bookingsDef.await()
    val myTripDtos = tripsDef.await()

    val profileIds =
      buildList {
        addAll(requestDtos.map { it.passengerId })
        addAll(myBookingDtos.mapNotNull { it.passengerId })
      }.distinct()
    val profilesDef = async { repository.fetchPublicProfiles(profileIds) }

    // Fetch per-booking contact phone, vehicle & pickup/dropoff once per active booking in parallel
    val activeBookings = myBookingDtos.filter { it.status == "confirmed" || it.status == "in_progress" }
    val extrasByBookingId =
      activeBookings
        .map { b ->
          async {
            val phoneDef = async { repository.fetchBookingContactPhone(b.id) }
            val vehicleDef = async { repository.fetchBookingVehicle(b.id) }
            val placesDef = async { repository.fetchBookingPlaces(b.id) }
            b.id to Triple(phoneDef.await(), vehicleDef.await(), placesDef.await())
          }
        }
        .awaitAll()
        .toMap()

    val profilesMap = profilesDef.await()
    val tripsById = myTripDtos.associateBy { it.id }
    val requestsById = requestDtos.associateBy { it.id }

    val activeReqBookingIds =
      myBookingDtos
        .filter { it.status != "cancelled" && !it.requestId.isNullOrBlank() }
        .mapNotNull { it.requestId }
        .toSet()

    val uiRequests =
      requestDtos.map { dto ->
        dto.toUi(
          profile = profilesMap[dto.passengerId],
          offered = dto.id in activeReqBookingIds,
        )
      }

    val uiBookings = buildUiBookings(uid, myBookingDtos, profilesMap, tripsById, requestsById, extrasByBookingId)
    val uiListings = buildUiListings(myTripDtos)

    val uiThreads =
      myBookingDtos
        .filter { it.status != "cancelled" }
        .map { b ->
          val counterpartyId = b.passengerId.orEmpty()
          val counterparty = profilesMap[counterpartyId]
          val trip = b.tripId?.let { tripsById[it] }
          val req = b.requestId?.let { requestsById[it] }
          val fromD = b.fromDistrict ?: trip?.fromDistrict ?: req?.fromDistrict.orEmpty()
          val toD = b.toDistrict ?: trip?.toDistrict ?: req?.toDistrict.orEmpty()
          val dateLbl = Format.formatDateUz(b.tripDate ?: trip?.tripDate ?: req?.tripDate.orEmpty())
          val myConf = b.driverConfirmed == true
          val otherConf = b.passengerConfirmed == true
          val confirmed = b.status == "confirmed" || b.status == "in_progress"
          val phone = extrasByBookingId[b.id]?.first.orEmpty()
          ChatThread(
            id = b.id,
            name = counterparty?.fullName?.takeIf { it.isNotBlank() } ?: "Yo‘lovchi",
            subtitle = "$fromD → $toD · $dateLbl",
            timeLabel = (b.tripTime ?: trip?.tripTime ?: req?.tripTime)?.take(5).orEmpty().ifBlank { dateLbl },
            phone = phone,
            // bookings.final_price is the TOTAL for all passengers.
            pricePerSeat =
              b.pricePerSeat
                ?: b.finalPrice?.let { it / b.passengers.coerceAtLeast(1) }
                ?: trip?.pricePerSeat
                ?: 0,
            seats = b.passengers,
            rawStatus = b.status,
            myConfirmed = myConf || confirmed,
            otherConfirmed = otherConf || confirmed,
            counterpartyId = counterpartyId,
            messages = _uiState.value.threads.firstOrNull { it.id == b.id }?.messages.orEmpty(),
          )
        }

    val notifs = notifsDef.await()

    if (uid.isNotBlank()) {
      val profile = profileDef.await()
      if (profile != null) {
        when (classifyProfileMode(profile)) {
          ProfileModeAccess.PASSENGER -> {
            enterPassengerUpgradePrompt(
              userId = uid,
              profile = profile,
              fallbackName = _uiState.value.profileName,
              fallbackPhone = _uiState.value.profilePhone,
            )
            return@coroutineScope
          }
          ProfileModeAccess.DENIED -> {
            rejectNonDriverAndSignOut(_uiState.value.language)
            return@coroutineScope
          }
          ProfileModeAccess.DRIVER -> Unit
        }
      }
      val wallet = walletDef.await()
      val verifRes = verifDef.await()
      val verifLoadError = (verifRes as? RepoResult.Err)?.message.orEmpty()
      val verifDto = (verifRes as? RepoResult.Ok)?.data
      val debt = (wallet?.debtBalance ?: wallet?.commissionDebt ?: 0).coerceAtLeast(0)
      val (resolvedState, resolvedReason) = resolveDriverVerification(verifDto, debt)
      // On a failed load keep the last known state instead of downgrading the driver to "unverified".
      val verifState = if (verifLoadError.isNotEmpty()) _uiState.value.driverVerifState else resolvedState
      val rejectionReason = if (verifLoadError.isNotEmpty()) _uiState.value.driverRejectionReason else resolvedReason
      val carFromVerif =
        verifDto?.let {
          listOfNotNull(it.carModel, it.carColor, it.carPlate).filter { part -> part.isNotBlank() }.joinToString(" · ")
        }.orEmpty()
      _uiState.update { s ->
        s.copy(
          walletBonusBalance = (wallet?.bonusBalance ?: s.walletBonusBalance).coerceAtLeast(0),
          walletPersonalBalance = (wallet?.personalBalance ?: s.walletPersonalBalance).coerceAtLeast(0),
          walletDebt = debt,
          carInfo = profile?.carInfo?.takeIf { c -> c.isNotBlank() } ?: carFromVerif.ifBlank { s.carInfo },
          averageRating = (profile?.ratingAvg ?: s.averageRating).coerceIn(0.0, 5.0),
          ratingCount = (profile?.ratingCount ?: s.ratingCount).coerceAtLeast(0),
          driverVerifState = verifState,
          driverRejectionReason = rejectionReason,
          driverVerifLoadError = verifLoadError,
        )
      }
    }

    val nextActiveThread =
      uiThreads.firstOrNull { it.id == _uiState.value.activeThreadId }?.id
        ?: uiThreads.firstOrNull()?.id.orEmpty()

    _uiState.update {
      it.copy(
        passengerRequests = uiRequests,
        bookings = uiBookings,
        myListings = uiListings,
        threads = uiThreads,
        activeThreadId = nextActiveThread,
        notifications = notifs,
        aiRankingNotice = if (uiRequests.isNotEmpty()) null else it.aiRankingNotice,
        profileAiNotice =
          if (uiBookings.any { b -> b.rawStatus == "completed" }) null else it.profileAiNotice,
      )
    }

    if (uid.isNotBlank()) {
      repository.saveCachedDriverSnapshot(
        userId = uid,
        snapshot =
          DriverDashboardSnapshot(
            passengerRequests = uiRequests,
            bookings = uiBookings,
            myListings = uiListings,
            savedAtEpochMs = System.currentTimeMillis(),
          ),
      )
    }

    if (nextActiveThread.isNotBlank()) {
      loadMessagesForThread(nextActiveThread)
    }
  }

  private fun buildUiBookings(
    uid: String,
    bookingDtos: List<BookingDto>,
    profilesMap: Map<String, PublicProfileDto>,
    tripsById: Map<String, TripDto>,
    requestsById: Map<String, RideRequestDto>,
    extrasByBookingId: Map<String, Triple<String, String, Pair<String, String>>>,
  ): List<BookingItem> {
    return bookingDtos.map { dto ->
      val counterpartyId = dto.passengerId.orEmpty()
      val extras = extrasByBookingId[dto.id]
      val phone = extras?.first.orEmpty()
      val vehicle = extras?.second.orEmpty()
      val places = extras?.third ?: ("" to "")
      dto.toUi(
        currentUserId = uid,
        counterpartyProfile = profilesMap[counterpartyId],
        tripInfo = dto.tripId?.let { tripsById[it] },
        requestInfo = dto.requestId?.let { requestsById[it] },
        contactPhone = phone,
        vehicle = vehicle,
        pickup = places.first,
        dropoff = places.second,
        passengerCode = "",
      )
    }
  }

  private fun buildUiListings(
    myTrips: List<TripDto>,
  ): List<ListingItem> =
    myTrips.map { t ->
      val draft =
        WizardDraft(
          fromReg = t.fromRegion,
          fromDist = t.fromDistrict,
          toReg = t.toRegion,
          toDist = t.toDistrict,
          dateISO = t.tripDate,
          timeMode =
            if (t.departureCondition == "date_only" || t.departureCondition == "when_full" || t.tripTime.isNullOrBlank()) {
              WizardTimeMode.DATE_ONLY
            } else {
              WizardTimeMode.SCHEDULED
            },
          time = t.tripTime?.take(5) ?: "09:30",
          seats = t.seats,
          price = t.pricePerSeat,
          luggage = Format.localizeLuggage(null, t.luggageOk),
          pickup = t.fromPoint.orEmpty(),
          dropoff = t.toPoint.orEmpty(),
          note = t.note.orEmpty(),
          car = _uiState.value.carInfo,
        )
      ListingItem(
        id = "trip_${t.id}",
        role = "Haydovchi",
        route = "${t.fromDistrict} → ${t.toDistrict}",
        date = Format.formatDateUz(t.tripDate),
        time = t.tripTime?.take(5)?.ifBlank { "Kelishiladi" } ?: "Kelishiladi",
        party = t.seats,
        price = t.pricePerSeat,
        status = Format.localizeListingStatus(t.status),
        rawStatus = t.status,
        draft = draft,
        linkedTripId = t.id,
      )
    }

  private fun loadMessagesForThread(bookingId: String) {
    realtimeMessagesJob?.cancel()
    val uid = _uiState.value.currentUserId
    if (uid.isBlank() || bookingId.isBlank()) return
    viewModelScope.launch {
      val msgs = repository.fetchMessages(bookingId).map { it.toUi(uid) }
      val conf = repository.fetchBookingConfirmationState(bookingId)
      _uiState.update { s ->
        s.copy(
          chatErrorVisible = false,
          threads =
            s.threads.map { th ->
              if (th.id == bookingId) {
                th.copy(
                  messages = msgs,
                  myConfirmed = conf?.driverConfirmed ?: th.myConfirmed,
                  otherConfirmed = conf?.passengerConfirmed ?: th.otherConfirmed,
                )
              } else {
                th
              }
            },
        )
      }
    }
    realtimeMessagesJob =
      viewModelScope.launch {
        repository.observeBookingMessages(bookingId).collect { incoming ->
          val uiMsg = incoming.toUi(uid)
          _uiState.update { s ->
            s.copy(
              threads =
                s.threads.map { th ->
                  if (th.id != bookingId) th
                  else {
                    val idx = th.messages.indexOfFirst { it.id == uiMsg.id && uiMsg.id.isNotBlank() }
                    val updated =
                      if (idx >= 0) th.messages.toMutableList().apply { set(idx, uiMsg) }
                      else th.messages + uiMsg
                    th.copy(messages = updated)
                  }
                }
            )
          }
        }
      }
  }

  // ---- Info & Stats Modals ----

  fun openInfoModal(title: String, body: String) {
    _uiState.update { it.copy(infoModal = title to body) }
  }

  fun closeInfoModal() {
    _uiState.update { it.copy(infoModal = null) }
  }

  fun openStatsModal() {
    _uiState.update { it.copy(showStatsModal = true) }
  }

  fun closeStatsModal() {
    _uiState.update { it.copy(showStatsModal = false) }
  }

  // ---- Legal & Settings ----

  fun openLegalDocument(type: LegalDocType, documentId: String? = null) {
    _uiState.update { it.copy(activeLegalDocRequest = type to documentId) }
  }

  fun closeLegalDocument() {
    _uiState.update { it.copy(activeLegalDocRequest = null) }
  }

  fun openProfileSettings() {
    _uiState.update { it.copy(activeTab = UserTab.PROFILE, showProfileSettings = true) }
  }

  fun closeProfileSettings() {
    _uiState.update { it.copy(showProfileSettings = false) }
  }

  fun toggleUserOptionalConsent(granted: Boolean) {
    val s = _uiState.value
    val uid = s.currentUserId
    val doc =
      applicableLegalDocument(LegalDocType.PRIVACY_POLICY)
        ?: applicableLegalDocument(LegalDocType.TERMS_OF_SERVICE)
        ?: return
    viewModelScope.launch {
      repository.recordLegalAcceptanceOrFallback(
        userId = uid,
        document = doc,
        kind = AcceptanceKind.OPTIONAL_CONSENT,
        method = AcceptanceMethod.SETTINGS_CONSENT_SWITCH,
        granted = granted,
      )
      repository.setLocalOptionalConsent(uid, granted)
    }
    _uiState.update { state ->
      val nextRecords =
        legalRepository.recordOptionalConsentToggle(
          userId = uid,
          granted = granted,
          documents = state.legalDocuments,
          existingAcceptances = state.legalAcceptanceRecords,
        )
      state.copy(legalAcceptanceRecords = nextRecords)
    }
    showToast(
      if (granted) "Ixtiyoriy bildirishnoma roziligi yoqildi"
      else "Ixtiyoriy rozilik bekor qilindi",
    )
  }

  fun openReacceptanceModal() {
    _uiState.update { it.copy(showReacceptanceModal = true) }
  }

  fun dismissReacceptanceModal() {
    _uiState.update { it.copy(showReacceptanceModal = false, reacceptanceDismissedForSession = true) }
  }

  fun acceptPendingReacceptance() {
    val s = _uiState.value
    val pendingDoc = pendingReacceptanceDocument(s) ?: return
    viewModelScope.launch {
      repository.recordLegalAcceptanceOrFallback(
        userId = s.currentUserId,
        document = pendingDoc,
        kind = AcceptanceKind.CONTRACTUAL_TERMS,
        method = AcceptanceMethod.REACCEPTANCE_PROMPT,
        granted = true,
      )
      repository.setLocalAcceptedLegalVersion(s.currentUserId, pendingDoc.version)
    }
    val updatedRecords =
      legalRepository.recordReacceptance(
        userId = s.currentUserId,
        document = pendingDoc,
        existingAcceptances = s.legalAcceptanceRecords,
      )
    _uiState.update {
      it.copy(
        legalAcceptanceRecords = updatedRecords,
        showReacceptanceModal = false,
        reacceptanceDismissedForSession = false,
      )
    }
    showToast("Yangilangan shartlar (${pendingDoc.version}) tasdiqlandi")
  }

  // ---- Navigation & Mode ----

  private fun freshWizardDraft(state: HamrohUiState): WizardDraft =
    WizardDraft(
      fromReg = state.fromReg,
      fromDist = state.fromDist,
      toReg = state.toReg,
      toDist = state.toDist,
      dateISO = state.searchDateISO.ifBlank { Format.todayIso() },
      car = state.carInfo,
    )

  fun setTab(tab: UserTab) {
    _uiState.update { s ->
      if (tab == UserTab.CREATE) {
        s.copy(
          activeTab = tab,
          showProfileSettings = false,
          wizardRole = AppMode.DRIVER,
          wizardStep = 1,
          wizardError = null,
          wizardAiSuggestion = null,
          wizardAiError = null,
          editingListingId = null,
          wizardDraft = freshWizardDraft(s),
        )
      } else {
        s.copy(
          activeTab = tab,
          showProfileSettings = if (tab != UserTab.PROFILE) false else s.showProfileSettings,
        )
      }
    }
  }

  fun retryGeoLoad() {
    viewModelScope.launch {
      loadGeoAndSettings()
    }
  }

  fun toggleDriverRequestsRouteOnly() {
    _uiState.update {
      it.copy(
        driverRequestsRouteOnly = !it.driverRequestsRouteOnly,
        aiRankingNotice = null,
        aiRankingError = null,
      )
    }
  }

  fun setDriverRequestsRouteOnly(routeOnly: Boolean) {
    _uiState.update {
      it.copy(
        driverRequestsRouteOnly = routeOnly,
        aiRankingNotice = null,
        aiRankingError = null,
      )
    }
  }

  // ---- Route & Date Pickers ----

  fun openRoutePicker(side: String) {
    _uiState.update { it.copy(routePickerSide = side) }
  }

  fun closeRoutePicker() {
    _uiState.update { it.copy(routePickerSide = null) }
  }

  fun pickRouteDistrict(reg: String, dist: String) {
    _uiState.update { s ->
      when (s.routePickerSide) {
        "from" -> s.copy(fromReg = reg, fromDist = dist, routePickerSide = null, aiRankingNotice = null)
        "to" -> s.copy(toReg = reg, toDist = dist, routePickerSide = null, aiRankingNotice = null)
        "wizard_from" ->
          s.copy(
            wizardDraft = s.wizardDraft.copy(fromReg = reg, fromDist = dist),
            wizardError = null,
            routePickerSide = null,
          )
        "wizard_to" ->
          s.copy(
            wizardDraft = s.wizardDraft.copy(toReg = reg, toDist = dist),
            wizardError = null,
            routePickerSide = null,
          )
        else -> s.copy(routePickerSide = null)
      }
    }
  }

  fun openDatePicker(target: String) {
    _uiState.update { it.copy(datePickerTarget = target) }
  }

  fun closeDatePicker() {
    _uiState.update { it.copy(datePickerTarget = null) }
  }

  fun applyPickedDateIso(dateISO: String) {
    _uiState.update { s ->
      when (s.datePickerTarget) {
        "wizard" ->
          s.copy(
            wizardDraft = s.wizardDraft.copy(dateISO = dateISO),
            wizardError = null,
            datePickerTarget = null,
          )
        else -> s.copy(datePickerTarget = null)
      }
    }
  }

  fun swapRoute() {
    _uiState.update {
      it.copy(
        fromReg = it.toReg,
        toReg = it.fromReg,
        fromDist = it.toDist,
        toDist = it.fromDist,
      )
    }
    showToast("Yo‘nalish almashtirildi")
  }

  // ---- Driver Actions ----

  fun openDriverVerifModal() {
    _uiState.update { it.copy(showDriverVerifModal = true) }
  }

  fun closeDriverVerifModal() {
    _uiState.update { it.copy(showDriverVerifModal = false) }
  }

  internal fun submitDriverVerification(form: DriverVerificationForm) {
    val s = _uiState.value
    val validationError = validateDriverVerificationForm(form)
    if (validationError != null) {
      showToast(validationError)
      return
    }
    viewModelScope.launch {
      when (
        val res =
          repository.submitDriverVerification(
            userId = s.currentUserId,
            carModel = form.carModel.trim(),
            carColor = form.carColor.trim(),
            carPlate = form.carPlate.trim(),
            licenseNumber = normalizeSeries(form.licenseNumber),
            docType = form.docType.dbValue,
            pinfl = form.pinfl.filterNot { it.isWhitespace() },
            drivingLicense = normalizeSeries(form.drivingLicense),
            registrationCert = normalizeSeries(form.registrationCert),
            vin = normalizeVin(form.vin),
          )
      ) {
        is RepoResult.Ok -> {
          _uiState.update {
            it.copy(
              showDriverVerifModal = false,
              driverVerifState = DriverVerifState.PENDING,
              driverRejectionReason = "",
              driverVerifLoadError = "",
            )
          }
          showToast("Hujjatlar tekshiruvga yuborildi!")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  private fun requireApprovedDriverAction(openVerifIfMissingOrRejected: Boolean = true): Boolean {
    val s = _uiState.value
    val blockMsg = driverActionBlockMessage(s.driverVerifState, s.walletDebt, s.driverRejectionReason) ?: return true
    showToast(blockMsg)
    if (openVerifIfMissingOrRejected &&
      (s.driverVerifState == DriverVerifState.UNVERIFIED || s.driverVerifState == DriverVerifState.REJECTED)
    ) {
      _uiState.update { it.copy(showDriverVerifModal = true) }
    }
    return false
  }

  fun sendDriverOffer(reqId: String) {
    if (!requireApprovedDriverAction()) return
    val activeDriverTripId =
      _uiState.value.myListings.firstOrNull { it.role == "Haydovchi" && it.rawStatus == "active" }?.linkedTripId
    viewModelScope.launch {
      when (val res = repository.createBookingFromRequest(reqId, activeDriverTripId)) {
        is RepoResult.Ok -> {
          performRefreshAllData()
          _uiState.update {
            it.copy(
              activeThreadId = res.data.ifBlank { it.activeThreadId },
              activeTab = UserTab.MESSAGES,
              mobileChatShowingDetail = true,
            )
          }
          showToast("Taklif yuborildi · Javob kutilmoqda")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  fun handleActiveBannerClick() {
    val active =
      _uiState.value.bookings.firstOrNull { it.rawStatus == "confirmed" || it.rawStatus == "in_progress" }
    if (active != null) {
      openCodeEntryModal(active.id, isComplete = active.rawStatus == "in_progress")
    } else {
      _uiState.update { it.copy(tripsSubTab = TripsSubTab.BOOKINGS, activeTab = UserTab.TRIPS) }
    }
  }

  fun openBookingChat(bookingId: String) {
    val exists = _uiState.value.threads.any { it.id == bookingId }
    _uiState.update {
      it.copy(
        activeThreadId = if (exists) bookingId else it.activeThreadId,
        activeTab = UserTab.MESSAGES,
        mobileChatShowingDetail = exists,
      )
    }
    if (exists) {
      loadMessagesForThread(bookingId)
    } else {
      showToast("Bu bandlov uchun suhbat topilmadi")
    }
  }

  // ---- Bookings, Listings, Codes, Reviews ----

  fun setTripsSubTab(sub: TripsSubTab) {
    _uiState.update { it.copy(tripsSubTab = sub) }
  }

  fun respondToBooking(bookingId: String, accept: Boolean) {
    if (accept && !requireApprovedDriverAction()) return
    viewModelScope.launch {
      when (val res = repository.respondToBooking(bookingId, accept)) {
        is RepoResult.Ok -> {
          performRefreshAllData()
          showToast(if (accept) "Bandlov tasdiqlandi!" else "So‘rov rad etildi")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  fun startEditListing(listingId: String) {
    val listing = _uiState.value.myListings.find { it.id == listingId } ?: return
    if (listing.rawStatus != "active") return
    val fallbackDraft =
      listing.draft
        ?: run {
          val parts = listing.route.split(" → ")
          WizardDraft(
            fromReg = _uiState.value.fromReg,
            fromDist = parts.getOrNull(0) ?: _uiState.value.fromDist,
            toReg = _uiState.value.toReg,
            toDist = parts.getOrNull(1) ?: _uiState.value.toDist,
            timeMode =
              if (listing.time.isBlank()) WizardTimeMode.DATE_ONLY else WizardTimeMode.SCHEDULED,
            time = listing.time.ifBlank { "09:30" },
            seats = listing.party,
            price = listing.price,
            car = _uiState.value.carInfo,
          )
        }
    _uiState.update {
      it.copy(
        editingListingId = listing.id,
        wizardRole = AppMode.DRIVER,
        wizardDraft = fallbackDraft,
        wizardStep = 1,
        wizardError = null,
        activeTab = UserTab.CREATE,
      )
    }
  }

  fun cancelEditListing() {
    _uiState.update {
      it.copy(
        editingListingId = null,
        wizardStep = 1,
        wizardError = null,
        tripsSubTab = TripsSubTab.LISTINGS,
        activeTab = UserTab.TRIPS,
      )
    }
  }

  fun cancelListing(listingId: String) {
    val listing = _uiState.value.myListings.find { it.id == listingId } ?: return
    if (listing.rawStatus != "active") return
    viewModelScope.launch {
      val res =
        listing.linkedTripId?.let { repository.cancelTrip(it) }
          ?: RepoResult.Err("E’lon topilmadi")
      when (res) {
        is RepoResult.Ok -> {
          performRefreshAllData()
          _uiState.update { s ->
            s.copy(editingListingId = if (s.editingListingId == listingId) null else s.editingListingId)
          }
          showToast("E’lon bekor qilindi")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  fun cancelPendingBooking(bookingId: String, reason: String = "Haydovchi bekor qildi") {
    val booking = _uiState.value.bookings.find { it.id == bookingId } ?: return
    if (booking.rawStatus !in listOf("draft", "confirmed")) return
    viewModelScope.launch {
      when (val res = repository.cancelBooking(bookingId, reason)) {
        is RepoResult.Ok -> {
          performRefreshAllData()
          showToast("Bandlov bekor qilindi")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  fun cancelDriverOffer(reqId: String) {
    viewModelScope.launch {
      val bookings = repository.fetchMyBookings(_uiState.value.currentUserId)
      val match =
        bookings.firstOrNull {
          it.driverId == _uiState.value.currentUserId &&
            it.requestId == reqId &&
            it.status in listOf("draft", "confirmed")
        }
      if (match != null) {
        when (val res = repository.cancelBooking(match.id, "Haydovchi taklifni bekor qildi")) {
          is RepoResult.Ok -> {
            performRefreshAllData()
            showToast("Taklif bekor qilindi")
          }
          is RepoResult.Err -> showToast(res.message)
        }
      }
    }
  }

  fun openCodeEntryModal(bookingId: String, isComplete: Boolean = false) {
    if (!requireApprovedDriverAction()) return
    _uiState.update {
      it.copy(
        codeEntryBookingId = bookingId,
        codeEntryIsComplete = isComplete,
        codeInput = "",
        codeError = null,
      )
    }
  }

  fun closeCodeEntryModal() {
    _uiState.update { it.copy(codeEntryBookingId = null, codeError = null) }
  }

  fun updateCodeInput(v: String) {
    val filtered = v.filter { it.isDigit() }.take(6)
    _uiState.update { it.copy(codeInput = filtered, codeError = null) }
  }

  fun submitDriverCode() {
    if (!requireApprovedDriverAction(openVerifIfMissingOrRejected = false)) return
    val s = _uiState.value
    val targetId = s.codeEntryBookingId ?: return
    val code = s.codeInput.trim()
    if (code.length < 4) {
      _uiState.update { it.copy(codeError = "Kodni to‘liq kiriting") }
      return
    }
    viewModelScope.launch {
      val res =
        if (s.codeEntryIsComplete) repository.completeBookingWithCodes(targetId, code)
        else repository.startBooking(targetId, code)
      when (res) {
        is RepoResult.Ok -> {
          _uiState.update {
            it.copy(
              codeEntryBookingId = null,
              codeError = null,
              activeTab = UserTab.TRIPS,
              tripsSubTab = TripsSubTab.BOOKINGS,
            )
          }
          performRefreshAllData()
          showToast(
            if (s.codeEntryIsComplete) "Safar yakunlandi! Baho qoldirishingiz mumkin."
            else "Kod tasdiqlandi! Safar holati: Safarda",
          )
        }
        is RepoResult.Err -> _uiState.update { it.copy(codeError = res.message) }
      }
    }
  }

  fun openReviewModal(booking: BookingItem) {
    _uiState.update {
      it.copy(
        showReviewModal = true,
        reviewBookingId = booking.id,
        reviewTargetUserId = booking.counterpartyId,
        reviewRouteLabel = booking.route,
        reviewCounterpartyName = booking.counterpartyName,
        reviewStars = 5,
        reviewCriteria = emptySet(),
        reviewComment = "",
      )
    }
  }

  fun closeReviewModal() {
    _uiState.update { it.copy(showReviewModal = false) }
  }

  fun setReviewStars(stars: Int) {
    _uiState.update { it.copy(reviewStars = stars) }
  }

  fun toggleReviewCriterion(key: String) {
    _uiState.update { s ->
      val next = if (key in s.reviewCriteria) s.reviewCriteria - key else s.reviewCriteria + key
      s.copy(reviewCriteria = next)
    }
  }

  fun updateReviewComment(v: String) {
    _uiState.update { it.copy(reviewComment = v) }
  }

  fun submitReview() {
    val s = _uiState.value
    val labels = Format.REVIEW_CRITERIA.filter { it.first in s.reviewCriteria }.map { it.second }
    viewModelScope.launch {
      when (
        val res =
          repository.submitReview(
            bookingId = s.reviewBookingId,
            targetUserId = s.reviewTargetUserId,
            stars = s.reviewStars,
            criteria = labels,
            comment = s.reviewComment.trim(),
          )
      ) {
        is RepoResult.Ok -> {
          _uiState.update {
            it.copy(
              submittedReview = SubmittedReview(s.reviewStars, labels, s.reviewComment.trim()),
              showReviewModal = false,
            )
          }
          showToast("Bahoyingiz uchun rahmat!")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  // ---- Enterprise 4-step Wizard ----

  fun updateWizardDraft(transform: (WizardDraft) -> WizardDraft) {
    _uiState.update { it.copy(wizardDraft = transform(it.wizardDraft), wizardError = null) }
  }

  fun swapWizardRoute() {
    _uiState.update { s ->
      val d = s.wizardDraft
      s.copy(
        wizardDraft =
          d.copy(
            fromReg = d.toReg,
            fromDist = d.toDist,
            toReg = d.fromReg,
            toDist = d.fromDist,
          ),
        wizardError = null,
      )
    }
  }

  fun usePreviousListing() {
    val prev = _uiState.value.myListings.firstOrNull { it.draft != null }?.draft
    if (prev == null) {
      showToast("Avvalgi e’lon topilmadi")
      return
    }
    _uiState.update { it.copy(wizardDraft = prev, wizardError = null) }
    showToast("Avvalgi e’lon ma’lumotlari to‘ldirildi")
  }

  fun jumpToWizardStep(step: Int) {
    _uiState.update { it.copy(wizardStep = step.coerceIn(1, 4), wizardError = null) }
  }

  fun wizardStep(delta: Int) {
    val s = _uiState.value
    val total = s.wizardTotalSteps
    if (delta > 0) {
      val err = ListingFlow.validateStep(s.wizardStep, s.wizardDraft)
      if (err != null) {
        _uiState.update { it.copy(wizardError = err) }
        return
      }
      if (s.wizardStep == 2 && s.wizardDraft.timeMode == WizardTimeMode.SCHEDULED) {
        val norm = InputFormat.normalizeTime24(s.wizardDraft.time)
        _uiState.update { it.copy(wizardDraft = it.wizardDraft.copy(time = norm)) }
      }
      if (s.wizardStep == total) {
        publishWizardListing()
        return
      }
    }
    _uiState.update {
      it.copy(
        wizardStep = (it.wizardStep + delta).coerceIn(1, total),
        wizardError = null,
      )
    }
  }

  private fun publishWizardListing() {
    val s = _uiState.value
    if (s.isPublishingWizard) return
    val validationErr = ListingFlow.validateAll(s.wizardDraft)
    if (validationErr != null) {
      _uiState.update { it.copy(wizardError = validationErr) }
      return
    }
    val blockMsg = driverActionBlockMessage(s.driverVerifState, s.walletDebt, s.driverRejectionReason)
    if (blockMsg != null) {
      _uiState.update { it.copy(wizardError = blockMsg) }
      return
    }
    val answers = ListingFlow.wizardDraftToListingAnswers(s.wizardDraft, AppMode.DRIVER)
    val editingId = s.editingListingId
    val existing = editingId?.let { id -> s.myListings.find { it.id == id } }

    viewModelScope.launch {
      _uiState.update { it.copy(isPublishingWizard = true, wizardError = null) }
      val result: RepoResult<*> =
        if (existing?.linkedTripId != null) {
          repository.updateTrip(existing.linkedTripId, answers)
        } else {
          repository.createTrip(s.currentUserId, answers)
        }
      when (result) {
        is RepoResult.Ok -> {
          performRefreshAllData()
          _uiState.update {
            it.copy(
              isPublishingWizard = false,
              editingListingId = null,
              wizardDraft = freshWizardDraft(it),
              wizardStep = 1,
              wizardError = null,
              tripsSubTab = TripsSubTab.LISTINGS,
              activeTab = UserTab.TRIPS,
            )
          }
          showToast(
            if (editingId != null) "E’lon o‘zgarishlari saqlandi!"
            else "E’lon joylandi va qidiruvga chiqdi!",
          )
        }
        is RepoResult.Err -> {
          _uiState.update { it.copy(isPublishingWizard = false, wizardError = result.message) }
        }
      }
    }
  }

  // ---- Chat & Proposals ----

  fun selectChatThread(id: String, openDetailOnMobile: Boolean = true) {
    _uiState.update {
      it.copy(
        activeThreadId = id,
        mobileChatShowingDetail = openDetailOnMobile,
        chatAiReplies = if (it.activeThreadId != id) emptyList() else it.chatAiReplies,
        chatAiRepliesError = null,
        chatTranslateError = null,
      )
    }
    loadMessagesForThread(id)
  }

  fun closeMobileChatDetail() {
    _uiState.update { it.copy(mobileChatShowingDetail = false) }
  }

  fun updateChatInput(v: String) {
    _uiState.update { it.copy(chatInput = v) }
  }

  fun insertQuickReply(text: String) {
    _uiState.update { it.copy(chatInput = text) }
  }

  fun sendChatMsg() {
    val s = _uiState.value
    val txt = s.chatInput.trim()
    val threadId = s.activeThreadId
    if (txt.isEmpty() || threadId.isBlank()) return
    _uiState.update { it.copy(chatInput = "") }
    viewModelScope.launch {
      when (val res = repository.sendTextMessage(threadId, s.currentUserId, txt)) {
        is RepoResult.Ok -> {
          val msg = res.data.toUi(s.currentUserId)
          appendOrReplaceMessage(threadId, msg)
        }
        is RepoResult.Err -> {
          _uiState.update { it.copy(chatErrorVisible = true) }
          showToast(res.message)
        }
      }
    }
  }

  fun sendOfferMsg(customPrice: Int? = null) {
    if (!requireApprovedDriverAction()) return
    val s = _uiState.value
    val thread = s.threads.firstOrNull { it.id == s.activeThreadId } ?: return
    val inputDigits = s.chatInput.filter { it.isDigit() }.toIntOrNull()
    val price = customPrice ?: inputDigits ?: thread.pricePerSeat.coerceAtLeast(10000)
    val body =
      s.chatInput.trim().ifEmpty { "Taklif: ${Format.formatSum(price)} / kishi" }
    _uiState.update { it.copy(chatInput = "") }
    viewModelScope.launch {
      when (val res = repository.sendPriceProposal(thread.id, s.currentUserId, price, body)) {
        is RepoResult.Ok -> {
          appendOrReplaceMessage(thread.id, res.data.toUi(s.currentUserId))
          showToast("Taklif xabari yuborildi")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  fun respondToProposal(messageId: String, accept: Boolean) {
    if (accept && !requireApprovedDriverAction()) return
    val threadId = _uiState.value.activeThreadId
    viewModelScope.launch {
      when (val res = repository.respondToProposal(messageId, accept)) {
        is RepoResult.Ok -> {
          loadMessagesForThread(threadId)
          performRefreshAllData()
          showToast(if (accept) "Narx taklifi qabul qilindi" else "Narx taklifi rad etildi")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  private fun appendOrReplaceMessage(threadId: String, msg: ChatMessage) {
    _uiState.update { s ->
      s.copy(
        threads =
          s.threads.map { th ->
            if (th.id != threadId) th
            else {
              val idx = th.messages.indexOfFirst { it.id == msg.id && msg.id.isNotBlank() }
              val next =
                if (idx >= 0) th.messages.toMutableList().apply { set(idx, msg) }
                else th.messages + msg
              th.copy(messages = next)
            }
          }
      )
    }
  }

  fun confirmTripTerms() {
    if (!requireApprovedDriverAction()) return
    val threadId = _uiState.value.activeThreadId
    if (threadId.isBlank()) return
    viewModelScope.launch {
      when (val res = repository.respondToBooking(threadId, true)) {
        is RepoResult.Ok -> {
          performRefreshAllData()
          showToast("Sizning tomoningiz tasdiqlandi")
        }
        is RepoResult.Err -> showToast(res.message)
      }
    }
  }

  fun retryChatLoad() {
    val tid = _uiState.value.activeThreadId
    if (tid.isNotBlank()) loadMessagesForThread(tid)
  }

  // ---- Notifications & Connectivity ----

  fun openNotifications() {
    _uiState.update { it.copy(showNotificationsModal = true) }
  }

  fun closeNotifications() {
    _uiState.update { it.copy(showNotificationsModal = false) }
  }

  fun openNotifItem(id: String) {
    val target = _uiState.value.notifications.find { it.id == id }
    _uiState.update { s ->
      s.copy(
        notifications = s.notifications.map { if (it.id == id) it.copy(read = true) else it },
        showNotificationsModal = false,
        activeTab = target?.targetTab ?: s.activeTab,
      )
    }
    viewModelScope.launch { repository.markNotificationRead(id) }
  }

  fun markAllNotifsRead() {
    val uid = _uiState.value.currentUserId
    _uiState.update { s ->
      s.copy(notifications = s.notifications.map { it.copy(read = true) })
    }
    viewModelScope.launch { repository.markAllNotificationsRead(uid) }
    showToast("Barcha bildirishnomalar o‘qilgan deb belgilandi")
  }

  fun retryNetwork() {
    refreshAllData()
    showToast("Ma’lumotlar yangilanmoqda")
  }

  // ---- GPS, Map & AI Copilot ----

  fun updateDriverLocation(lat: Double, lon: Double) {
    _uiState.update { it.copy(driverLatLon = lat to lon) }
    showToast("GPS joylashuv aniqlandi")
  }

  fun reportLocationError(message: String) {
    showToast(message)
  }

  fun focusMapRequest(requestId: String?) {
    _uiState.update { it.copy(focusedMapRequestId = requestId) }
  }

  fun openFullMapModal() {
    _uiState.update { it.copy(showFullMapModal = true) }
  }

  fun closeFullMapModal() {
    _uiState.update { it.copy(showFullMapModal = false) }
  }

  fun generateWizardAiSuggestion() {
    val s = _uiState.value
    if (s.wizardAiLoading) return
    val fromCoord = UzbekistanGeoCoords.resolve(s.wizardDraft.fromReg, s.wizardDraft.fromDist)
    val toCoord = UzbekistanGeoCoords.resolve(s.wizardDraft.toReg, s.wizardDraft.toDist)
    val distKm = UzbekistanGeoCoords.distanceKm(fromCoord, toCoord)
    viewModelScope.launch {
      _uiState.update { it.copy(wizardAiLoading = true, wizardAiError = null) }
      try {
        val res =
          aiService.suggestWizardPriceAndNote(
            draft = s.wizardDraft,
            distanceKm = distKm,
            carInfo = s.carInfo,
            language = s.language,
          )
        _uiState.update {
          it.copy(wizardAiLoading = false, wizardAiSuggestion = res, wizardAiError = null)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("HamrohViewModel", "Wizard AI timed out", e)
        _uiState.update {
          it.copy(wizardAiLoading = false, wizardAiError = "AI javobi kechikdi. Qayta urining.")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("HamrohViewModel", "Wizard AI failed", e)
        _uiState.update {
          it.copy(wizardAiLoading = false, wizardAiError = formatAiUserError(e))
        }
      }
    }
  }

  fun applyWizardAiPrice() {
    val sug = _uiState.value.wizardAiSuggestion ?: return
    _uiState.update {
      it.copy(wizardDraft = it.wizardDraft.copy(price = sug.suggestedPricePerSeat))
    }
    showToast("AI tavsiya narxi qo‘llandi")
  }

  fun applyWizardAiNote() {
    val sug = _uiState.value.wizardAiSuggestion ?: return
    if (sug.suggestedNote.isBlank()) return
    _uiState.update {
      it.copy(wizardDraft = it.wizardDraft.copy(note = sug.suggestedNote))
    }
    showToast("AI izohi qo‘shildi")
  }

  fun analyzeHomeRequestsWithAi() {
    val s = _uiState.value
    if (s.aiRankingLoading) return
    val visible = s.filteredPassengerRequests
    if (visible.isEmpty()) {
      val notice =
        if (s.driverRequestsRouteOnly && s.passengerRequests.isNotEmpty()) {
          "Tanlangan yo‘nalishda hozircha faol so‘rovlar (0 ta) topilmadi. «Barchasi» filtriga o‘ting yoki yo‘nalishni almashtiring."
        } else {
          "Hozircha faol yo‘lovchi so‘rovlari (0 ta) mavjud emas. Birozdan so‘ng yangilang yoki safar e’lonini joylang."
        }
      _uiState.update {
        it.copy(
          aiRankingLoading = false,
          aiRankingError = null,
          aiRankingNotice = notice,
          aiSortRequestsActive = false,
        )
      }
      showToast("Saralash uchun faol so‘rovlar yo‘q")
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(aiRankingLoading = true, aiRankingError = null, aiRankingNotice = null) }
      try {
        val highlights =
          aiService.rankPassengerRequests(
            requests = visible,
            preferredFromDist = s.fromDist,
            preferredToDist = s.toDist,
            carInfo = s.carInfo,
            language = s.language,
          )
        _uiState.update {
          it.copy(
            aiRankingLoading = false,
            aiRequestHighlights = highlights.associateBy { h -> h.requestId },
            aiSortRequestsActive = highlights.isNotEmpty(),
            aiRankingError = null,
            aiRankingNotice =
              if (highlights.isEmpty()) "AI bu so‘rovlar bo‘yicha alohida ustuvorlik topmadi." else null,
          )
        }
      } catch (e: TimeoutCancellationException) {
        logAiFailure("AI request ranking (timeout)", e)
        applyLocalRequestRanking(visible, s.fromDist, s.toDist)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        logAiFailure("AI request ranking", e)
        applyLocalRequestRanking(visible, s.fromDist, s.toDist)
      }
    }
  }

  private fun applyLocalRequestRanking(
    visible: List<PassengerRequestItem>,
    fromDist: String,
    toDist: String,
  ) {
    val highlights = localRequestHighlights(visible, fromDist, toDist)
    _uiState.update {
      it.copy(
        aiRankingLoading = false,
        aiRequestHighlights = highlights.associateBy { h -> h.requestId },
        aiSortRequestsActive = highlights.isNotEmpty(),
        aiRankingError = null,
        aiRankingNotice = "AI hozir javob bermadi, so‘rovlar oddiy tartibda saralandi.",
      )
    }
  }

  fun toggleAiSortRequests(active: Boolean) {
    _uiState.update { it.copy(aiSortRequestsActive = active, aiRankingNotice = null) }
  }

  fun translateChatMessage(messageIdKey: String, messageText: String) {
    val s = _uiState.value
    if (messageText.isBlank() || s.translatingMessageId != null) return
    viewModelScope.launch {
      _uiState.update { it.copy(translatingMessageId = messageIdKey, chatTranslateError = null) }
      try {
        val translated = aiService.translateMessage(messageText, s.language)
        _uiState.update { state ->
          state.copy(
            translatingMessageId = null,
            chatTranslations = state.chatTranslations + (messageIdKey to translated),
            chatTranslateError = null,
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("HamrohViewModel", "AI translation timed out", e)
        _uiState.update {
          it.copy(translatingMessageId = null, chatTranslateError = "Tarjima vaqti tugadi.")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("HamrohViewModel", "AI translation failed", e)
        _uiState.update {
          it.copy(translatingMessageId = null, chatTranslateError = formatAiUserError(e))
        }
      }
    }
  }

  fun generateChatAiReplies() {
    val s = _uiState.value
    if (s.chatAiRepliesLoading) return
    val thread = s.threads.firstOrNull { it.id == s.activeThreadId } ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(chatAiRepliesLoading = true, chatAiRepliesError = null) }
      try {
        val replies =
          aiService.suggestChatReplies(
            route = thread.subtitle,
            bookingStatus = Format.localizedStatusLabel(thread.rawStatus),
            recentMessages = thread.messages.map { "${if (it.fromMe) "Driver" else "Passenger"}: ${it.text}" },
            targetLanguage = s.language,
          )
        _uiState.update {
          it.copy(
            chatAiRepliesLoading = false,
            chatAiReplies = replies,
            chatAiRepliesError = null,
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("HamrohViewModel", "AI chat replies timed out", e)
        _uiState.update {
          it.copy(chatAiRepliesLoading = false, chatAiRepliesError = "AI javoblar vaqti tugadi.")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("HamrohViewModel", "AI chat replies failed", e)
        _uiState.update {
          it.copy(chatAiRepliesLoading = false, chatAiRepliesError = formatAiUserError(e))
        }
      }
    }
  }

  fun generateProfileAiInsights() {
    val s = _uiState.value
    if (s.profileAiLoading) return
    val summary = s.analyticsSummary
    if (summary.completedCount <= 0) {
      _uiState.update {
        it.copy(
          profileAiLoading = false,
          profileAiError = null,
          profileAiInsight = "",
          profileAiNotice =
            "Hozircha yakunlangan safarlar (0 ta) mavjud emas. Ilk safaringizni yakunlaganingizdan so‘ng AI tizimi sof daromad, komissiya va eng foydali yo‘nalishlar bo‘yicha batafsil tahlil beradi.",
        )
      }
      showToast("Tahlil uchun yakunlangan safarlar yo‘q")
      return
    }
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          profileAiLoading = true,
          profileAiError = null,
          profileAiNotice = null,
          profileAiInsight = "",
        )
      }
      try {
        val full =
          aiService.streamDriverEarningsInsight(
            completedTrips = summary.completedCount,
            grossEarningsSum = summary.grossEarningsSum,
            commissionPaidOrDue = summary.estimatedCommissionSum,
            netEarningsSum = summary.netEarningsSum,
            walletDebt = s.walletDebt,
            topRoutesSummary = summary.topRoutesSummary,
            language = s.language,
            onChunk = { partial ->
              _uiState.update { it.copy(profileAiInsight = partial) }
            },
          )
        _uiState.update {
          it.copy(
            profileAiLoading = false,
            profileAiInsight = full,
            profileAiNotice = null,
            profileAiError = null,
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("HamrohViewModel", "AI profile insights timed out", e)
        _uiState.update {
          it.copy(profileAiLoading = false, profileAiError = "AI tahlil vaqti tugadi. Qayta urining.")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("HamrohViewModel", "AI profile insights failed", e)
        _uiState.update {
          it.copy(profileAiLoading = false, profileAiError = formatAiUserError(e))
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    refreshJob?.cancel()
    realtimeMessagesJob?.cancel()
    toastJob?.cancel()
  }
}
