package uz.hamroh.app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import uz.hamroh.app.data.HamrohLegalContent
import uz.hamroh.app.data.HamrohLegalRepository
import uz.hamroh.app.data.local.EncryptedSessionStore
import uz.hamroh.app.data.local.LocalPrefsStore
import uz.hamroh.app.data.local.StoredSession
import uz.hamroh.app.data.model.AdminDashboardDto
import uz.hamroh.app.data.model.AdminLogDto
import uz.hamroh.app.data.model.AdminRowDto
import uz.hamroh.app.data.model.AppSettingDto
import uz.hamroh.app.data.model.BookingConfirmationStateDto
import uz.hamroh.app.data.model.BookingDto
import uz.hamroh.app.data.model.ComplaintDto
import uz.hamroh.app.data.model.DriverVerificationDto
import uz.hamroh.app.data.model.GeoDistrictDto
import uz.hamroh.app.data.model.LegalAcceptanceDto
import uz.hamroh.app.data.model.LegalAuditDto
import uz.hamroh.app.data.model.LegalDocumentDto
import uz.hamroh.app.data.model.MessageDto
import uz.hamroh.app.data.model.ProfileDto
import uz.hamroh.app.data.model.PublicProfileDto
import uz.hamroh.app.data.model.RideRequestDto
import uz.hamroh.app.data.model.TripDto
import uz.hamroh.app.data.model.TripSeatsTakenDto
import uz.hamroh.app.data.model.WalletDto
import uz.hamroh.app.data.model.toUi
import uz.hamroh.app.data.remote.MissingRpcException
import uz.hamroh.app.data.remote.SupabaseApi
import uz.hamroh.app.data.remote.SupabaseConfig
import uz.hamroh.app.data.remote.SupabaseHttpException
import uz.hamroh.app.domain.AdminRole
import uz.hamroh.app.domain.AuthHelpers
import uz.hamroh.app.domain.ListingAnswers
import uz.hamroh.app.model.AcceptanceKind
import uz.hamroh.app.model.AcceptanceMethod
import uz.hamroh.app.model.AdminPeriod
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.AuthErrorCode
import uz.hamroh.app.model.DriverDashboardSnapshot
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalAuditEntry
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.data.model.NotificationItem as RemoteNotificationItem

sealed class RepoResult<out T> {
  data class Ok<T>(val data: T) : RepoResult<T>()

  data class Err(
    val message: String,
    val authErrorCode: AuthErrorCode? = null,
    val isMissingRpc: Boolean = false,
  ) : RepoResult<Nothing>()
}

data class AuthSessionResult(
  val userId: String,
  val accessToken: String,
  val profile: ProfileDto?,
  val wallet: WalletDto?,
)

interface HamrohDataSource {
  fun isServerConfigured(): Boolean

  fun observeOnline(): Flow<Boolean>

  fun getSystemDarkTheme(): Boolean = false

  fun getSystemLanguage(): AppLanguage = AppLanguage.UZ

  suspend fun getSavedThemePreference(): ThemePreference = ThemePreference.SYSTEM

  suspend fun saveThemePreference(preference: ThemePreference) {
    if (preference != ThemePreference.SYSTEM) {
      saveDarkTheme(preference == ThemePreference.DARK)
    }
  }

  suspend fun getSavedDarkTheme(): Boolean

  suspend fun saveDarkTheme(isDark: Boolean)

  suspend fun getSavedLanguageOverride(): AppLanguage? = null

  suspend fun saveLanguageOverride(language: AppLanguage?, userId: String?) {
    if (language != null) {
      saveLanguage(language, userId)
    }
  }

  suspend fun getSavedLanguage(): AppLanguage

  suspend fun saveLanguage(language: AppLanguage, userId: String?)

  suspend fun getCachedDriverSnapshot(userId: String): DriverDashboardSnapshot? = null

  suspend fun saveCachedDriverSnapshot(userId: String, snapshot: DriverDashboardSnapshot) = Unit

  suspend fun signUp(
    phoneDigits9: String,
    password: String,
    fullName: String,
  ): RepoResult<AuthSessionResult>

  suspend fun signIn(
    phoneDigits9: String,
    password: String,
  ): RepoResult<AuthSessionResult>

  suspend fun restoreSession(): RepoResult<AuthSessionResult?>

  suspend fun signOut()

  suspend fun fetchMyProfile(userId: String): ProfileDto?

  suspend fun fetchWallet(userId: String): WalletDto?

  suspend fun fetchGeoDistricts(): List<GeoDistrictDto>

  suspend fun fetchAppSettings(): Pair<Double, Int>

  suspend fun fetchPublicProfiles(userIds: List<String>): Map<String, PublicProfileDto>

  suspend fun fetchTrips(): List<TripDto>

  suspend fun fetchTripSeatsTaken(tripIds: List<String>): Map<String, Int>

  suspend fun fetchRideRequests(): List<RideRequestDto>

  suspend fun fetchMyTrips(userId: String): List<TripDto>

  suspend fun fetchMyRideRequests(userId: String): List<RideRequestDto>

  suspend fun createTrip(userId: String, answers: ListingAnswers): RepoResult<TripDto>

  suspend fun updateTrip(tripId: String, answers: ListingAnswers): RepoResult<TripDto>

  suspend fun cancelTrip(tripId: String): RepoResult<Unit>

  suspend fun createRideRequest(userId: String, answers: ListingAnswers): RepoResult<RideRequestDto>

  suspend fun updateRideRequest(requestId: String, answers: ListingAnswers): RepoResult<RideRequestDto>

  suspend fun cancelRideRequest(requestId: String): RepoResult<Unit>

  suspend fun fetchMyBookings(userId: String): List<BookingDto>

  suspend fun createBookingFromTrip(tripId: String, passengers: Int): RepoResult<String>

  suspend fun createBookingFromRequest(requestId: String, tripId: String?): RepoResult<String>

  suspend fun respondToBooking(bookingId: String, accept: Boolean): RepoResult<Unit>

  suspend fun cancelBooking(bookingId: String, reason: String): RepoResult<Unit>

  suspend fun revealPassengerCode(bookingId: String): RepoResult<String>

  suspend fun startBooking(bookingId: String, code: String): RepoResult<Unit>

  suspend fun completeBookingWithCodes(bookingId: String, code: String): RepoResult<Unit>

  suspend fun fetchBookingConfirmationState(bookingId: String): BookingConfirmationStateDto?

  suspend fun fetchBookingContactPhone(bookingId: String): String

  suspend fun fetchBookingVehicle(bookingId: String): String

  suspend fun fetchBookingPlaces(bookingId: String): Pair<String, String>

  suspend fun fetchMessages(bookingId: String): List<MessageDto>

  suspend fun sendTextMessage(bookingId: String, senderId: String, body: String): RepoResult<MessageDto>

  suspend fun sendPriceProposal(
    bookingId: String,
    senderId: String,
    proposedPrice: Int,
    body: String,
  ): RepoResult<MessageDto>

  suspend fun respondToProposal(messageId: String, accept: Boolean): RepoResult<Unit>

  fun observeBookingMessages(bookingId: String): Flow<MessageDto>

  suspend fun fetchMyDriverVerification(userId: String): DriverVerificationDto?

  suspend fun submitDriverVerification(
    userId: String,
    fullName: String,
    phone: String,
    carModel: String,
    carColor: String,
    carPlate: String,
    licenseNumber: String,
    docType: String,
    pinfl: String,
    drivingLicense: String,
    registrationCert: String,
    vin: String,
  ): RepoResult<DriverVerificationDto>

  suspend fun fetchNotifications(userId: String): List<RemoteNotificationItem>

  suspend fun markNotificationRead(notifId: String)

  suspend fun markAllNotificationsRead(userId: String)

  suspend fun submitReview(
    bookingId: String,
    targetUserId: String,
    stars: Int,
    criteria: List<String>,
    comment: String,
  ): RepoResult<Unit>

  suspend fun submitComplaint(
    bookingId: String,
    category: String,
    description: String,
  ): RepoResult<Unit>

  // Legal with graceful Missing-RPC fallback
  suspend fun fetchLegalDocumentsOrNull(): List<LegalDocumentVersion>?

  suspend fun fetchMyLegalAcceptancesOrNull(userId: String): List<LegalAcceptanceRecord>?

  suspend fun fetchPendingLegalDocumentsOrNull(): List<LegalDocumentVersion>?

  suspend fun recordLegalAcceptanceOrFallback(
    userId: String,
    document: LegalDocumentVersion,
    kind: AcceptanceKind,
    method: AcceptanceMethod,
    granted: Boolean,
  ): Boolean

  suspend fun getLocalOptionalConsent(userId: String): Boolean?

  suspend fun setLocalOptionalConsent(userId: String, granted: Boolean)

  suspend fun getLocalAcceptedLegalVersion(userId: String): String?

  suspend fun setLocalAcceptedLegalVersion(userId: String, version: String)

  suspend fun fetchLegalAuditLogsOrNull(): List<LegalAuditEntry>?

  suspend fun adminCreateLegalDraftOrNull(
    type: LegalDocType,
    version: String,
    operatorName: String,
    effectiveDateLabel: String,
    requiresReacceptance: Boolean,
    taxId: String,
    legalAddress: String,
    email: String,
    supportChannel: String,
    domain: String,
  ): RepoResult<LegalDocumentVersion>?

  suspend fun adminMarkLegalReviewedOrNull(documentId: String): RepoResult<Unit>?

  suspend fun adminActivateLegalOrNull(documentId: String): RepoResult<Unit>?

  // Admin
  suspend fun fetchAdminDashboard(period: AdminPeriod): AdminDashboardDto?

  suspend fun fetchAdminVerifications(): List<DriverVerificationDto>

  suspend fun adminReviewVerification(
    verificationId: String,
    approve: Boolean,
    reason: String,
  ): RepoResult<Unit>

  suspend fun fetchAdminUsers(): List<AdminRowDto>

  suspend fun adminSetUserStatus(userId: String, status: String): RepoResult<Unit>

  suspend fun fetchAdminDrivers(): List<AdminRowDto>

  suspend fun fetchAdminListings(): List<AdminRowDto>

  suspend fun fetchAdminBookings(): List<BookingDto>

  suspend fun fetchAdminFinanceRows(): List<AdminRowDto>

  suspend fun fetchAdminReviews(): List<AdminRowDto>

  suspend fun fetchAdminComplaints(): List<ComplaintDto>

  suspend fun adminResolveComplaint(complaintId: String, resolution: String): RepoResult<Unit>

  suspend fun fetchAdminLogs(): List<AdminLogDto>

  suspend fun adminUpdateSetting(key: String, value: String): RepoResult<Unit>

  suspend fun adminSendNotification(title: String, body: String, targetUserId: String?): RepoResult<Unit>
}

class HamrohRepository(
  private val context: Context,
  private val api: SupabaseApi = SupabaseApi(),
  private val sessionStore: EncryptedSessionStore = EncryptedSessionStore(context),
  private val prefsStore: LocalPrefsStore = LocalPrefsStore(context),
) : HamrohDataSource {

  private var currentSession: StoredSession? = sessionStore.loadSession()
  private val tokenRefreshMutex = Mutex()

  private val json = api.json

  override fun isServerConfigured(): Boolean = SupabaseConfig.isConfigured()

  override fun observeOnline(): Flow<Boolean> = callbackFlow {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    if (cm == null) {
      trySend(true)
      close()
      return@callbackFlow
    }
    fun checkNow(): Boolean {
      val active = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(active) ?: return false
      return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
    trySend(checkNow())
    val callback =
      object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          trySend(true)
        }

        override fun onLost(network: Network) {
          trySend(checkNow())
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
          trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        }
      }
    val registered =
      runCatching {
        val req = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        cm.registerNetworkCallback(req, callback)
        true
      }.getOrDefault(false)
    awaitClose {
      if (registered) {
        runCatching { cm.unregisterNetworkCallback(callback) }
      }
    }
  }

  override fun getSystemDarkTheme(): Boolean = prefsStore.isSystemDark()

  override fun getSystemLanguage(): AppLanguage = prefsStore.systemLanguage()

  override suspend fun getSavedThemePreference(): ThemePreference = prefsStore.getThemePreference()

  override suspend fun saveThemePreference(preference: ThemePreference) {
    prefsStore.setThemePreference(preference)
  }

  override suspend fun getSavedDarkTheme(): Boolean = prefsStore.getIsDark()

  override suspend fun saveDarkTheme(isDark: Boolean) {
    prefsStore.setIsDark(isDark)
  }

  override suspend fun getSavedLanguageOverride(): AppLanguage? = prefsStore.getLanguageOverride()

  override suspend fun saveLanguageOverride(language: AppLanguage?, userId: String?) {
    prefsStore.setLanguageOverride(language)
    val effective = language ?: prefsStore.systemLanguage()
    val token = ensureValidAccessToken()
    if (!userId.isNullOrBlank() && !token.isNullOrBlank()) {
      runCatching {
        api.restPatch(
          table = "profiles",
          query = listOf("id" to "eq.$userId"),
          body = buildJsonObject { put("language", effective.code) },
          accessToken = token,
          preferReturn = false,
        )
      }
    }
  }

  override suspend fun getSavedLanguage(): AppLanguage = prefsStore.getLanguage()

  override suspend fun saveLanguage(language: AppLanguage, userId: String?) {
    saveLanguageOverride(language, userId)
  }

  override suspend fun getCachedDriverSnapshot(userId: String): DriverDashboardSnapshot? =
    prefsStore.getCachedDriverSnapshot(userId)

  override suspend fun saveCachedDriverSnapshot(userId: String, snapshot: DriverDashboardSnapshot) {
    prefsStore.saveCachedDriverSnapshot(userId, snapshot)
  }

  private suspend fun ensureValidAccessToken(): String? =
    tokenRefreshMutex.withLock {
      val stored = currentSession ?: sessionStore.loadSession()?.also { currentSession = it } ?: return@withLock null
      val nowSec = System.currentTimeMillis() / 1000L
      if (stored.expiresAtEpochSec > nowSec + 45) {
        return@withLock stored.accessToken
      }
      val refreshed =
        runCatching { api.refreshToken(stored.refreshToken) }.getOrNull()
          ?: return@withLock if (stored.expiresAtEpochSec > nowSec) stored.accessToken else null
      val newAccess = refreshed.accessToken ?: return@withLock null
      val newRefresh = refreshed.refreshToken ?: stored.refreshToken
      val newUserId = refreshed.user?.id?.takeIf { it.isNotBlank() } ?: stored.userId
      val expiresAt = refreshed.expiresAt ?: (nowSec + (refreshed.expiresIn ?: 3600L))
      val next = StoredSession(newAccess, newRefresh, newUserId, expiresAt)
      currentSession = next
      sessionStore.saveSession(next)
      newAccess
    }

  override suspend fun signUp(
    phoneDigits9: String,
    password: String,
    fullName: String,
  ): RepoResult<AuthSessionResult> {
    if (!isServerConfigured()) {
      return RepoResult.Err("Server sozlanmagan", AuthErrorCode.NETWORK_ERROR)
    }
    val email = AuthHelpers.phoneToEmail(phoneDigits9)
    val phoneE164 = AuthHelpers.formatPhoneE164(phoneDigits9)
    return try {
      val resp = api.signUp(email, password, fullName, phoneE164)
      val token =
        resp.accessToken ?: run {
          // Some configs require sign-in right after signup if no session returned
          api.signInWithPassword(email, password).let { loginResp ->
            val lt = loginResp.accessToken ?: return RepoResult.Err("Tasdiqlash kutilmoqda", AuthErrorCode.NETWORK_ERROR)
            val lUid = loginResp.user?.id.orEmpty()
            val exp = loginResp.expiresAt ?: ((System.currentTimeMillis() / 1000L) + (loginResp.expiresIn ?: 3600L))
            val sess = StoredSession(lt, loginResp.refreshToken.orEmpty(), lUid, exp)
            currentSession = sess
            sessionStore.saveSession(sess)
            return RepoResult.Ok(
              AuthSessionResult(
                userId = lUid,
                accessToken = lt,
                profile = fetchMyProfile(lUid),
                wallet = fetchWallet(lUid),
              )
            )
          }
        }
      val uid = resp.user?.id.orEmpty()
      val exp = resp.expiresAt ?: ((System.currentTimeMillis() / 1000L) + (resp.expiresIn ?: 3600L))
      val sess = StoredSession(token, resp.refreshToken.orEmpty(), uid, exp)
      currentSession = sess
      sessionStore.saveSession(sess)
      RepoResult.Ok(
        AuthSessionResult(
          userId = uid,
          accessToken = token,
          profile = fetchMyProfile(uid),
          wallet = fetchWallet(uid),
        )
      )
    } catch (e: SupabaseHttpException) {
      val mapped = AuthHelpers.mapAuthError(e.errorCode, e.message, e.statusCode)
      RepoResult.Err(e.message, mapped)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Tarmoq xatoligi", AuthErrorCode.NETWORK_ERROR)
    }
  }

  override suspend fun signIn(
    phoneDigits9: String,
    password: String,
  ): RepoResult<AuthSessionResult> {
    if (!isServerConfigured()) {
      return RepoResult.Err("Server sozlanmagan", AuthErrorCode.NETWORK_ERROR)
    }
    val email = AuthHelpers.phoneToEmail(phoneDigits9)
    return try {
      val resp = api.signInWithPassword(email, password)
      val token = resp.accessToken ?: return RepoResult.Err("Kirish amalga oshmadi", AuthErrorCode.INVALID_CREDENTIALS)
      val uid = resp.user?.id.orEmpty()
      val exp = resp.expiresAt ?: ((System.currentTimeMillis() / 1000L) + (resp.expiresIn ?: 3600L))
      val sess = StoredSession(token, resp.refreshToken.orEmpty(), uid, exp)
      currentSession = sess
      sessionStore.saveSession(sess)
      RepoResult.Ok(
        AuthSessionResult(
          userId = uid,
          accessToken = token,
          profile = fetchMyProfile(uid),
          wallet = fetchWallet(uid),
        )
      )
    } catch (e: SupabaseHttpException) {
      val mapped = AuthHelpers.mapAuthError(e.errorCode, e.message, e.statusCode)
      RepoResult.Err(e.message, mapped)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Tarmoq xatoligi", AuthErrorCode.NETWORK_ERROR)
    }
  }

  override suspend fun restoreSession(): RepoResult<AuthSessionResult?> {
    if (!isServerConfigured()) return RepoResult.Ok(null)
    val stored = currentSession ?: sessionStore.loadSession()?.also { currentSession = it } ?: return RepoResult.Ok(null)
    val token = ensureValidAccessToken()
    if (token.isNullOrBlank()) {
      sessionStore.clearSession()
      currentSession = null
      return RepoResult.Ok(null)
    }
    return try {
      val profile = fetchMyProfile(stored.userId)
      val wallet = fetchWallet(stored.userId)
      RepoResult.Ok(AuthSessionResult(stored.userId, token, profile, wallet))
    } catch (e: SupabaseHttpException) {
      if (e.statusCode == 401 || e.statusCode == 403) {
        sessionStore.clearSession()
        currentSession = null
        RepoResult.Ok(null)
      } else {
        RepoResult.Err(e.message)
      }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Tarmoq xatoligi", AuthErrorCode.NETWORK_ERROR)
    }
  }

  override suspend fun signOut() {
    val token = currentSession?.accessToken
    if (!token.isNullOrBlank()) {
      api.signOut(token)
    }
    currentSession = null
    sessionStore.clearSession()
  }

  override suspend fun fetchMyProfile(userId: String): ProfileDto? {
    val token = ensureValidAccessToken() ?: return null
    val raw =
      runCatching {
        api.restGet(
          table = "profiles",
          query = listOf("id" to "eq.$userId", "select" to "*"),
          accessToken = token,
        )
      }.getOrNull() ?: return null
    return runCatching { json.decodeFromString<List<ProfileDto>>(raw).firstOrNull() }.getOrNull()
  }

  override suspend fun fetchWallet(userId: String): WalletDto? {
    val token = ensureValidAccessToken() ?: return null
    val raw =
      runCatching {
        api.restGet(
          table = "wallets",
          query = listOf("user_id" to "eq.$userId", "select" to "*"),
          accessToken = token,
        )
      }.getOrNull() ?: return null
    return runCatching { json.decodeFromString<List<WalletDto>>(raw).firstOrNull() }.getOrNull()
  }

  override suspend fun fetchGeoDistricts(): List<GeoDistrictDto> {
    val cached = prefsStore.getCachedGeoDistricts()
    val fetched =
      runCatching {
        val raw =
          api.restGet(
            table = "geo_districts",
            query = listOf("select" to "id,name,region_id,region_name", "limit" to "500"),
            accessToken = ensureValidAccessToken(),
          )
        json.decodeFromString<List<GeoDistrictDto>>(raw)
      }.onFailure { err ->
        android.util.Log.w("HamrohRepository", "fetchGeoDistricts failed: ${err.message}")
      }.getOrNull()
    if (!fetched.isNullOrEmpty()) {
      prefsStore.saveCachedGeoDistricts(fetched)
      return fetched
    }
    return cached
  }

  override suspend fun fetchAppSettings(): Pair<Double, Int> {
    val rows =
      runCatching {
        val raw =
          api.restGet(
            table = "app_settings",
            query = listOf("select" to "key,value"),
            accessToken = ensureValidAccessToken(),
          )
        json.decodeFromString<List<AppSettingDto>>(raw)
      }.getOrDefault(emptyList())
    val comm = rows.firstOrNull { it.key == "commission_percent" }?.asDouble(0.0) ?: 0.0
    val bonus = rows.firstOrNull { it.key == "welcome_bonus" }?.asInt(0) ?: 0
    return comm to bonus
  }

  override suspend fun fetchPublicProfiles(userIds: List<String>): Map<String, PublicProfileDto> {
    val distinct = userIds.filter { it.isNotBlank() }.distinct()
    if (distinct.isEmpty()) return emptyMap()
    val inFilter = "in.(${distinct.joinToString(",")})"
    val raw =
      runCatching {
        api.restGet(
          table = "public_profiles",
          query = listOf("id" to inFilter, "select" to "id,full_name,rating_avg,rating_count,car_info"),
          accessToken = ensureValidAccessToken(),
        )
      }.getOrNull() ?: return emptyMap()
    return runCatching {
      json.decodeFromString<List<PublicProfileDto>>(raw).associateBy { it.id }
    }.getOrDefault(emptyMap())
  }

  override suspend fun fetchTrips(): List<TripDto> {
    val todayIso = uz.hamroh.app.domain.Format.todayIso()
    val raw =
      runCatching {
        api.restGet(
          table = "trips",
          query =
            listOf(
              "status" to "eq.active",
              "trip_date" to "gte.$todayIso",
              "order" to "trip_date.asc,created_at.desc",
              "limit" to "300",
            ),
          accessToken = ensureValidAccessToken(),
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<TripDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun fetchTripSeatsTaken(tripIds: List<String>): Map<String, Int> {
    val distinct = tripIds.filter { it.isNotBlank() }.distinct()
    if (distinct.isEmpty()) return emptyMap()
    val raw =
      runCatching {
        api.rpc(
          fnName = "trip_seats_taken",
          params =
            buildJsonObject {
              put("p_trip_ids", JsonArray(distinct.map { JsonPrimitive(it) }))
            },
          accessToken = ensureValidAccessToken(),
        )
      }.getOrNull() ?: return emptyMap()
    return runCatching {
      val list = json.decodeFromString<List<TripSeatsTakenDto>>(raw)
      list.associate { it.tripId to it.seatsTaken }
    }.getOrDefault(emptyMap())
  }

  override suspend fun fetchRideRequests(): List<RideRequestDto> {
    val todayIso = uz.hamroh.app.domain.Format.todayIso()
    val raw =
      runCatching {
        api.restGet(
          table = "ride_requests",
          query =
            listOf(
              "status" to "eq.active",
              "trip_date" to "gte.$todayIso",
              "order" to "trip_date.asc,created_at.desc",
              "limit" to "300",
            ),
          accessToken = ensureValidAccessToken(),
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<RideRequestDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun fetchMyTrips(userId: String): List<TripDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet(
          table = "trips",
          query = listOf("driver_id" to "eq.$userId", "order" to "created_at.desc"),
          accessToken = token,
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<TripDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun fetchMyRideRequests(userId: String): List<RideRequestDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet(
          table = "ride_requests",
          query = listOf("passenger_id" to "eq.$userId", "order" to "created_at.desc"),
          accessToken = token,
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<RideRequestDto>>(raw) }.getOrDefault(emptyList())
  }

  private fun tripPayload(userId: String?, answers: ListingAnswers): JsonObject =
    buildJsonObject {
      if (userId != null) put("driver_id", userId)
      put("from_region", answers.fromRegion)
      put("from_district", answers.fromDistrict)
      put("to_region", answers.toRegion)
      put("to_district", answers.toDistrict)
      put("trip_date", answers.tripDate)
      if (answers.tripTime != null) put("trip_time", answers.tripTime) else put("trip_time", JsonNull)
      put("departure_condition", answers.departureCondition)
      put("seats", answers.seats)
      put("price_per_seat", answers.pricePerSeat)
      put("luggage_ok", answers.luggageOk)
      put("from_point", answers.fromPoint)
      put("to_point", answers.toPoint)
      put("pickup_notes", answers.pickupNotes)
      put("note", answers.note)
    }

  private fun requestPayload(userId: String?, answers: ListingAnswers): JsonObject =
    buildJsonObject {
      if (userId != null) put("passenger_id", userId)
      put("from_region", answers.fromRegion)
      put("from_district", answers.fromDistrict)
      put("to_region", answers.toRegion)
      put("to_district", answers.toDistrict)
      put("trip_date", answers.tripDate)
      if (answers.tripTime != null) put("trip_time", answers.tripTime) else put("trip_time", JsonNull)
      put("passengers", answers.seats)
      put("offered_price", answers.offeredTotalPrice)
      put("luggage", answers.luggage)
      put("flexibility", answers.flexibility)
      put("from_point", answers.fromPoint)
      put("to_point", answers.toPoint)
      put("note", answers.note)
    }

  override suspend fun createTrip(userId: String, answers: ListingAnswers): RepoResult<TripDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw = api.restPost("trips", tripPayload(userId, answers), token)
      val dto = json.decodeFromString<List<TripDto>>(raw).first()
      RepoResult.Ok(dto)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "E’lon saqlanmadi")
    }
  }

  override suspend fun updateTrip(tripId: String, answers: ListingAnswers): RepoResult<TripDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw = api.restPatch("trips", listOf("id" to "eq.$tripId"), tripPayload(null, answers), token)
      val dto = json.decodeFromString<List<TripDto>>(raw).first()
      RepoResult.Ok(dto)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "E’lon yangilanmadi")
    }
  }

  override suspend fun cancelTrip(tripId: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc("cancel_trip", buildJsonObject { put("p_trip", tripId) }, token)
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch("trips", listOf("id" to "eq.$tripId"), buildJsonObject { put("status", "cancelled") }, token)
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Bekor qilinmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Bekor qilinmadi")
    }
  }

  override suspend fun createRideRequest(userId: String, answers: ListingAnswers): RepoResult<RideRequestDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw = api.restPost("ride_requests", requestPayload(userId, answers), token)
      val dto = json.decodeFromString<List<RideRequestDto>>(raw).first()
      RepoResult.Ok(dto)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "So‘rov saqlanmadi")
    }
  }

  override suspend fun updateRideRequest(requestId: String, answers: ListingAnswers): RepoResult<RideRequestDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw = api.restPatch("ride_requests", listOf("id" to "eq.$requestId"), requestPayload(null, answers), token)
      val dto = json.decodeFromString<List<RideRequestDto>>(raw).first()
      RepoResult.Ok(dto)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "So‘rov yangilanmadi")
    }
  }

  override suspend fun cancelRideRequest(requestId: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc("cancel_ride_request", buildJsonObject { put("p_request", requestId) }, token)
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch("ride_requests", listOf("id" to "eq.$requestId"), buildJsonObject { put("status", "cancelled") }, token)
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Bekor qilinmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Bekor qilinmadi")
    }
  }

  override suspend fun fetchMyBookings(userId: String): List<BookingDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet(
          table = "bookings",
          query =
            listOf(
              "or" to "(driver_id.eq.$userId,passenger_id.eq.$userId)",
              "order" to "created_at.desc",
            ),
          accessToken = token,
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<BookingDto>>(raw) }.getOrDefault(emptyList())
  }

  private fun extractScalarId(raw: String): String {
    val trimmed = raw.trim()
    val el = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
    return when {
      el is JsonPrimitive -> el.content
      el is JsonObject -> el["id"]?.jsonPrimitive?.contentOrNull ?: el["booking_id"]?.jsonPrimitive?.contentOrNull ?: trimmed.trim('"')
      else -> trimmed.trim('"')
    }
  }

  override suspend fun createBookingFromTrip(tripId: String, passengers: Int): RepoResult<String> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw =
        api.rpc(
          fnName = "create_booking_from_trip",
          params =
            buildJsonObject {
              put("p_trip", tripId)
              put("p_passengers", passengers)
            },
          accessToken = token,
        )
      RepoResult.Ok(extractScalarId(raw))
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Bandlov yaratilmadi")
    }
  }

  override suspend fun createBookingFromRequest(requestId: String, tripId: String?): RepoResult<String> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw =
        api.rpc(
          fnName = "create_booking_from_request",
          params =
            buildJsonObject {
              put("p_request", requestId)
              if (tripId != null) put("p_trip", tripId) else put("p_trip", JsonNull)
            },
          accessToken = token,
        )
      RepoResult.Ok(extractScalarId(raw))
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Taklif yuborilmadi")
    }
  }

  override suspend fun respondToBooking(bookingId: String, accept: Boolean): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "respond_to_booking",
        params =
          buildJsonObject {
            put("p_booking", bookingId)
            put("p_accept", accept)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Amal bajarilmadi")
    }
  }

  override suspend fun cancelBooking(bookingId: String, reason: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "cancel_booking",
        params =
          buildJsonObject {
            put("p_booking", bookingId)
            put("p_reason", reason)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Bekor qilinmadi")
    }
  }

  override suspend fun revealPassengerCode(bookingId: String): RepoResult<String> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw = api.rpc("reveal_passenger_code", buildJsonObject { put("p_booking", bookingId) }, token)
      val el = runCatching { json.parseToJsonElement(raw) }.getOrNull()
      val code =
        when (el) {
          is JsonPrimitive -> el.content
          is JsonObject -> el["code"]?.jsonPrimitive?.contentOrNull ?: raw.trim('"')
          else -> raw.trim('"')
        }
      RepoResult.Ok(code)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Kod olinmadi")
    }
  }

  override suspend fun startBooking(bookingId: String, code: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "start_booking",
        params =
          buildJsonObject {
            put("p_booking", bookingId)
            put("p_code", code)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Kod noto‘g‘ri")
    }
  }

  override suspend fun completeBookingWithCodes(bookingId: String, code: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "complete_booking_with_codes",
        params =
          buildJsonObject {
            put("p_booking", bookingId)
            put("p_code", code)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Safar yakunlanmadi")
    }
  }

  override suspend fun fetchBookingConfirmationState(bookingId: String): BookingConfirmationStateDto? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      val raw =
        api.rpc(
          fnName = "booking_confirmation_state",
          params = buildJsonObject { put("p_booking", bookingId) },
          accessToken = token,
        )
      val el = json.parseToJsonElement(raw)
      if (el is JsonArray) el.firstOrNull()?.let { json.decodeFromJsonElement<BookingConfirmationStateDto>(it) }
      else json.decodeFromJsonElement<BookingConfirmationStateDto>(el)
    } catch (_: Throwable) {
      null
    }
  }

  override suspend fun fetchBookingContactPhone(bookingId: String): String {
    val token = ensureValidAccessToken() ?: return ""
    return runCatching {
      val raw = api.rpc("booking_contact_phone", buildJsonObject { put("p_booking", bookingId) }, token)
      val el = json.parseToJsonElement(raw)
      when (el) {
        is JsonPrimitive -> el.content
        is JsonObject -> el["phone"]?.jsonPrimitive?.contentOrNull.orEmpty()
        else -> ""
      }
    }.getOrDefault("")
  }

  override suspend fun fetchBookingVehicle(bookingId: String): String {
    val token = ensureValidAccessToken() ?: return ""
    return runCatching {
      val raw = api.rpc("booking_vehicle", buildJsonObject { put("p_booking", bookingId) }, token)
      val el = json.parseToJsonElement(raw)
      when (el) {
        is JsonPrimitive -> el.content
        is JsonObject -> {
          val model = el["model"]?.jsonPrimitive?.contentOrNull.orEmpty()
          val plate = el["plate"]?.jsonPrimitive?.contentOrNull.orEmpty()
          listOf(model, plate).filter { it.isNotBlank() }.joinToString(" · ")
        }
        else -> ""
      }
    }.getOrDefault("")
  }

  override suspend fun fetchBookingPlaces(bookingId: String): Pair<String, String> {
    val token = ensureValidAccessToken() ?: return "" to ""
    return runCatching {
      val raw = api.rpc("booking_places", buildJsonObject { put("p_booking", bookingId) }, token)
      val el = json.parseToJsonElement(raw)
      if (el is JsonObject) {
        val from = el["from_point"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val to = el["to_point"]?.jsonPrimitive?.contentOrNull.orEmpty()
        from to to
      } else {
        "" to ""
      }
    }.getOrDefault("" to "")
  }

  override suspend fun fetchMessages(bookingId: String): List<MessageDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet(
          table = "messages",
          query = listOf("booking_id" to "eq.$bookingId", "order" to "created_at.asc"),
          accessToken = token,
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<MessageDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun sendTextMessage(bookingId: String, senderId: String, body: String): RepoResult<MessageDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw =
        api.restPost(
          table = "messages",
          body =
            buildJsonObject {
              put("booking_id", bookingId)
              put("sender_id", senderId)
              put("body", body)
              put("kind", "text")
            },
          accessToken = token,
        )
      val dto = json.decodeFromString<List<MessageDto>>(raw).first()
      RepoResult.Ok(dto)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Xabar yuborilmadi")
    }
  }

  override suspend fun sendPriceProposal(
    bookingId: String,
    senderId: String,
    proposedPrice: Int,
    body: String,
  ): RepoResult<MessageDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw =
        api.restPost(
          table = "messages",
          body =
            buildJsonObject {
              put("booking_id", bookingId)
              put("sender_id", senderId)
              put("body", body)
              put("kind", "proposal")
              put("proposed_price", proposedPrice)
              put("proposal_status", "pending")
            },
          accessToken = token,
        )
      val dto = json.decodeFromString<List<MessageDto>>(raw).first()
      RepoResult.Ok(dto)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Taklif yuborilmadi")
    }
  }

  override suspend fun respondToProposal(messageId: String, accept: Boolean): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "respond_to_proposal",
        params =
          buildJsonObject {
            put("p_message", messageId)
            put("p_accept", accept)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch(
          table = "messages",
          query = listOf("id" to "eq.$messageId"),
          body = buildJsonObject { put("proposal_status", if (accept) "accepted" else "rejected") },
          accessToken = token,
        )
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Taklifga javob yuborilmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Taklifga javob yuborilmadi")
    }
  }

  override fun observeBookingMessages(bookingId: String): Flow<MessageDto> {
    val token = currentSession?.accessToken.orEmpty()
    if (token.isBlank()) return flowOf()
    return api.observeBookingMessages(bookingId, token)
  }

  override suspend fun fetchMyDriverVerification(userId: String): DriverVerificationDto? {
    val token = ensureValidAccessToken() ?: return null
    val raw =
      runCatching {
        api.restGet(
          table = "driver_verifications",
          query = listOf("driver_id" to "eq.$userId", "order" to "created_at.desc", "limit" to "1"),
          accessToken = token,
        )
      }.getOrNull() ?: return null
    return runCatching { json.decodeFromString<List<DriverVerificationDto>>(raw).firstOrNull() }.getOrNull()
  }

  override suspend fun submitDriverVerification(
    userId: String,
    fullName: String,
    phone: String,
    carModel: String,
    carColor: String,
    carPlate: String,
    licenseNumber: String,
    docType: String,
    pinfl: String,
    drivingLicense: String,
    registrationCert: String,
    vin: String,
  ): RepoResult<DriverVerificationDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw =
        api.restPost(
          table = "driver_verifications",
          body =
            buildJsonObject {
              put("driver_id", userId)
              put("driver_name", fullName)
              put("phone", phone)
              put("car_model", carModel)
              put("car_color", carColor)
              put("car_plate", carPlate)
              put("license_number", licenseNumber)
              put("doc_type", docType)
              put("pinfl", pinfl)
              put("driving_license", drivingLicense)
              put("registration_certificate", registrationCert)
              put("vin", vin)
              put("status", "pending")
            },
          accessToken = token,
        )
      RepoResult.Ok(json.decodeFromString<List<DriverVerificationDto>>(raw).first())
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Hujjatlar yuborilmadi")
    }
  }

  override suspend fun fetchNotifications(userId: String): List<RemoteNotificationItem> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet(
          table = "notifications",
          query = listOf("user_id" to "eq.$userId", "order" to "created_at.desc", "limit" to "50"),
          accessToken = token,
        )
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<RemoteNotificationItem>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun markNotificationRead(notifId: String) {
    val token = ensureValidAccessToken() ?: return
    runCatching {
      api.restPatch(
        table = "notifications",
        query = listOf("id" to "eq.$notifId"),
        body = buildJsonObject { put("read", true) },
        accessToken = token,
        preferReturn = false,
      )
    }
  }

  override suspend fun markAllNotificationsRead(userId: String) {
    val token = ensureValidAccessToken() ?: return
    runCatching {
      api.restPatch(
        table = "notifications",
        query = listOf("user_id" to "eq.$userId", "read" to "eq.false"),
        body = buildJsonObject { put("read", true) },
        accessToken = token,
        preferReturn = false,
      )
    }
  }

  override suspend fun submitReview(
    bookingId: String,
    targetUserId: String,
    stars: Int,
    criteria: List<String>,
    comment: String,
  ): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.restPost(
        table = "reviews",
        body =
          buildJsonObject {
            put("booking_id", bookingId)
            if (targetUserId.isNotBlank()) put("target_user_id", targetUserId)
            put("rating", stars)
            put("criteria", JsonArray(criteria.map { JsonPrimitive(it) }))
            put("comment", comment)
          },
        accessToken = token,
        preferReturn = false,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Baho yuborilmadi")
    }
  }

  override suspend fun submitComplaint(
    bookingId: String,
    category: String,
    description: String,
  ): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.restPost(
        table = "complaints",
        body =
          buildJsonObject {
            put("booking_id", bookingId)
            put("category", category)
            put("description", description)
          },
        accessToken = token,
        preferReturn = false,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Xabar yuborilmadi")
    }
  }

  // ---- Legal with Missing-RPC fallback ----

  override suspend fun fetchLegalDocumentsOrNull(): List<LegalDocumentVersion>? {
    return try {
      val raw =
        api.restGet(
          table = "legal_documents",
          query = listOf("order" to "published_at_label.desc"),
          accessToken = ensureValidAccessToken(),
        )
      val dtos = json.decodeFromString<List<LegalDocumentDto>>(raw)
      if (dtos.isEmpty()) null else dtos.map { it.toUi() }
    } catch (_: Throwable) {
      null
    }
  }

  override suspend fun fetchMyLegalAcceptancesOrNull(userId: String): List<LegalAcceptanceRecord>? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      val raw =
        api.restGet(
          table = "legal_acceptances",
          query = listOf("user_id" to "eq.$userId", "order" to "accepted_at.desc"),
          accessToken = token,
        )
      json.decodeFromString<List<LegalAcceptanceDto>>(raw).map { it.toUi() }
    } catch (_: Throwable) {
      null
    }
  }

  override suspend fun fetchPendingLegalDocumentsOrNull(): List<LegalDocumentVersion>? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      val raw = api.rpc("my_pending_legal_documents", accessToken = token)
      json.decodeFromString<List<LegalDocumentDto>>(raw).map { it.toUi() }
    } catch (_: Throwable) {
      null
    }
  }

  override suspend fun recordLegalAcceptanceOrFallback(
    userId: String,
    document: LegalDocumentVersion,
    kind: AcceptanceKind,
    method: AcceptanceMethod,
    granted: Boolean,
  ): Boolean {
    val token = ensureValidAccessToken()
    if (token.isNullOrBlank()) return false
    return try {
      api.rpc(
        fnName = "record_legal_acceptance",
        params =
          buildJsonObject {
            put("p_document_id", document.id)
            put("p_document_type", document.type.backendKey)
            put("p_document_version", document.version)
            put("p_content_hash", document.contentHash)
            put("p_acceptance_kind", kind.backendKey)
            put("p_method", method.backendKey)
            put("p_granted", granted)
          },
        accessToken = token,
      )
      true
    } catch (_: MissingRpcException) {
      if (kind == AcceptanceKind.OPTIONAL_CONSENT) {
        prefsStore.setLocalOptionalConsent(userId, granted)
      } else if (granted) {
        prefsStore.setLocalAcceptedLegalVersion(userId, document.version)
      }
      false
    } catch (_: Throwable) {
      false
    }
  }

  override suspend fun getLocalOptionalConsent(userId: String): Boolean? =
    prefsStore.getLocalOptionalConsent(userId)

  override suspend fun setLocalOptionalConsent(userId: String, granted: Boolean) {
    prefsStore.setLocalOptionalConsent(userId, granted)
  }

  override suspend fun getLocalAcceptedLegalVersion(userId: String): String? =
    prefsStore.getLocalAcceptedLegalVersion(userId)

  override suspend fun setLocalAcceptedLegalVersion(userId: String, version: String) {
    prefsStore.setLocalAcceptedLegalVersion(userId, version)
  }

  override suspend fun fetchLegalAuditLogsOrNull(): List<LegalAuditEntry>? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      val raw = api.rpc("admin_legal_audit_logs", accessToken = token)
      json.decodeFromString<List<LegalAuditDto>>(raw).map { it.toUi() }
    } catch (_: Throwable) {
      null
    }
  }

  override suspend fun adminCreateLegalDraftOrNull(
    type: LegalDocType,
    version: String,
    operatorName: String,
    effectiveDateLabel: String,
    requiresReacceptance: Boolean,
    taxId: String,
    legalAddress: String,
    email: String,
    supportChannel: String,
    domain: String,
  ): RepoResult<LegalDocumentVersion>? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      val raw =
        api.rpc(
          fnName = "admin_legal_create_draft",
          params =
            buildJsonObject {
              put("p_type", type.backendKey)
              put("p_version", version)
              put("p_operator", operatorName)
              put("p_effective_date", effectiveDateLabel)
              put("p_requires_reacceptance", requiresReacceptance)
              put("p_tax_id", taxId)
              put("p_legal_address", legalAddress)
              put("p_email", email)
              put("p_support_channel", supportChannel)
              put("p_domain", domain)
            },
          accessToken = token,
        )
      RepoResult.Ok(json.decodeFromString<LegalDocumentDto>(raw).toUi())
    } catch (_: MissingRpcException) {
      null
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Huquqiy loyiha saqlanmadi")
    }
  }

  override suspend fun adminMarkLegalReviewedOrNull(documentId: String): RepoResult<Unit>? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      api.rpc("admin_legal_mark_reviewed", buildJsonObject { put("p_document_id", documentId) }, token)
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      null
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Yuridik ko‘rik saqlanmadi")
    }
  }

  override suspend fun adminActivateLegalOrNull(documentId: String): RepoResult<Unit>? {
    val token = ensureValidAccessToken() ?: return null
    return try {
      api.rpc("admin_legal_activate", buildJsonObject { put("p_document_id", documentId) }, token)
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      null
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Faollashtirish amalga oshmadi")
    }
  }

  // ---- Admin RPCs ----

  override suspend fun fetchAdminDashboard(period: AdminPeriod): AdminDashboardDto? {
    val token = ensureValidAccessToken() ?: return null
    val periodKey =
      when (period) {
        AdminPeriod.TODAY -> "today"
        AdminPeriod.SEVEN_DAYS -> "7d"
        AdminPeriod.THIRTY_DAYS -> "30d"
      }
    return runCatching {
      val raw = api.rpc("admin_dashboard", buildJsonObject { put("p_period", periodKey) }, token)
      val el = json.parseToJsonElement(raw)
      if (el is JsonArray) json.decodeFromJsonElement<AdminDashboardDto>(el.first())
      else json.decodeFromJsonElement<AdminDashboardDto>(el)
    }.getOrNull()
  }

  override suspend fun fetchAdminVerifications(): List<DriverVerificationDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet("driver_verifications", listOf("order" to "created_at.desc"), token)
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<DriverVerificationDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun adminReviewVerification(
    verificationId: String,
    approve: Boolean,
    reason: String,
  ): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "admin_review_verification",
        params =
          buildJsonObject {
            put("p_verification_id", verificationId)
            put("p_approve", approve)
            put("p_reason", reason)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch(
          table = "driver_verifications",
          query = listOf("id" to "eq.$verificationId"),
          body =
            buildJsonObject {
              put("status", if (approve) "approved" else "rejected")
              if (!approve) put("rejection_reason", reason)
            },
          accessToken = token,
        )
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Saqlanmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Saqlanmadi")
    }
  }

  override suspend fun fetchAdminUsers(): List<AdminRowDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    return runCatching {
      val raw = api.rpc("admin_user_rows", accessToken = token)
      json.decodeFromString<List<AdminRowDto>>(raw)
    }.getOrElse {
      val rawProfiles =
        runCatching {
          api.restGet("profiles", listOf("order" to "created_at.desc", "limit" to "100"), token)
        }.getOrNull() ?: return emptyList()
      runCatching {
        json.decodeFromString<List<ProfileDto>>(rawProfiles).map { p ->
          AdminRowDto(
            id = p.id,
            title = p.fullName ?: "Foydalanuvchi",
            subtitle = listOfNotNull(p.phone, p.adminRole?.let { "Rol: $it" }).joinToString(" · "),
            status = p.status ?: "active",
            userId = p.id,
            rawStatus = p.status ?: "active",
          )
        }
      }.getOrDefault(emptyList())
    }
  }

  override suspend fun adminSetUserStatus(userId: String, status: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "admin_set_user_status",
        params =
          buildJsonObject {
            put("p_user_id", userId)
            put("p_status", status)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch(
          table = "profiles",
          query = listOf("id" to "eq.$userId"),
          body = buildJsonObject { put("status", status) },
          accessToken = token,
        )
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Status yangilanmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Status yangilanmadi")
    }
  }

  override suspend fun fetchAdminDrivers(): List<AdminRowDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    return runCatching {
      val raw = api.rpc("admin_driver_rows", accessToken = token)
      json.decodeFromString<List<AdminRowDto>>(raw)
    }.getOrDefault(emptyList())
  }

  override suspend fun fetchAdminListings(): List<AdminRowDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    return runCatching {
      val raw = api.rpc("admin_listing_rows", accessToken = token)
      json.decodeFromString<List<AdminRowDto>>(raw)
    }.getOrDefault(emptyList())
  }

  override suspend fun fetchAdminBookings(): List<BookingDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet("bookings", listOf("order" to "created_at.desc", "limit" to "100"), token)
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<BookingDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun fetchAdminFinanceRows(): List<AdminRowDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    return runCatching {
      val raw = api.rpc("admin_finance_rows", accessToken = token)
      json.decodeFromString<List<AdminRowDto>>(raw)
    }.getOrDefault(emptyList())
  }

  override suspend fun fetchAdminReviews(): List<AdminRowDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    return runCatching {
      val raw = api.rpc("admin_review_rows", accessToken = token)
      json.decodeFromString<List<AdminRowDto>>(raw)
    }.getOrDefault(emptyList())
  }

  override suspend fun fetchAdminComplaints(): List<ComplaintDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    val raw =
      runCatching {
        api.restGet("complaints", listOf("order" to "created_at.desc", "limit" to "100"), token)
      }.getOrNull() ?: return emptyList()
    return runCatching { json.decodeFromString<List<ComplaintDto>>(raw) }.getOrDefault(emptyList())
  }

  override suspend fun adminResolveComplaint(complaintId: String, resolution: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "admin_resolve_complaint",
        params =
          buildJsonObject {
            put("p_complaint_id", complaintId)
            put("p_resolution", resolution)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch(
          table = "complaints",
          query = listOf("id" to "eq.$complaintId"),
          body = buildJsonObject { put("status", "resolved") },
          accessToken = token,
        )
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Hal qilinmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Hal qilinmadi")
    }
  }

  override suspend fun fetchAdminLogs(): List<AdminLogDto> {
    val token = ensureValidAccessToken() ?: return emptyList()
    return runCatching {
      val raw = api.rpc("admin_logs", accessToken = token)
      json.decodeFromString<List<AdminLogDto>>(raw)
    }.getOrDefault(emptyList())
  }

  override suspend fun adminUpdateSetting(key: String, value: String): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "admin_update_setting",
        params =
          buildJsonObject {
            put("p_key", key)
            put("p_value", value)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (_: MissingRpcException) {
      runCatching {
        api.restPatch(
          table = "app_settings",
          query = listOf("key" to "eq.$key"),
          body = buildJsonObject { put("value", value) },
          accessToken = token,
        )
        RepoResult.Ok(Unit)
      }.getOrElse { RepoResult.Err(it.message ?: "Sozlama saqlanmadi") }
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Sozlama saqlanmadi")
    }
  }

  override suspend fun adminSendNotification(
    title: String,
    body: String,
    targetUserId: String?,
  ): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      api.rpc(
        fnName = "admin_send_notification",
        params =
          buildJsonObject {
            put("p_title", title)
            put("p_body", body)
            if (targetUserId != null) put("p_user_id", targetUserId) else put("p_user_id", JsonNull)
          },
        accessToken = token,
      )
      RepoResult.Ok(Unit)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Bildirishnoma yuborilmadi")
    }
  }
}
