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
import uz.hamroh.app.data.model.AppSettingDto
import uz.hamroh.app.data.model.BookingConfirmationStateDto
import uz.hamroh.app.data.model.BookingDto
import uz.hamroh.app.data.model.DriverVerificationDto
import uz.hamroh.app.data.model.GeoDistrictDto
import uz.hamroh.app.data.model.LegalAcceptanceDto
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
import uz.hamroh.app.domain.AuthHelpers
import uz.hamroh.app.domain.ListingAnswers
import uz.hamroh.app.model.AcceptanceKind
import uz.hamroh.app.model.AcceptanceMethod
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.AuthErrorCode
import uz.hamroh.app.model.DriverDashboardSnapshot
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.data.model.NotificationItem as RemoteNotificationItem

internal const val BOOKINGS_SELECT_COLUMNS =
  "id,trip_id,request_id,driver_id,passenger_id,created_by,from_district,to_district,trip_date,trip_time,passengers,final_price,status,payment_method,created_at"

/** Only columns the `authenticated` role may SELECT; reviewed_*, *_doc_url and car_photo_url are not readable. */
/** Columns `authenticated` may SELECT on trips; from_point/to_point are not readable, so `select=*` fails. */
internal const val TRIPS_SELECT_COLUMNS =
  "id,driver_id,from_region,from_district,to_region,to_district,trip_date,trip_time,departure_condition," +
    "seats,price_per_seat,full_car_price,search_radius_km,detour_ok,luggage_ok,pickup_notes,note,status,created_at"

/** Columns `authenticated` may SELECT on ride_requests; from_point/to_point are not readable, so `select=*` fails. */
internal const val RIDE_REQUESTS_SELECT_COLUMNS =
  "id,passenger_id,from_region,from_district,to_region,to_district,trip_date,trip_time,time_deadline," +
    "flexibility,passengers,offered_price,luggage,requirements,note,status,created_at"

/** Maps the wizard departure condition to the trips CHECK values ('now','scheduled','when_full'). */
internal fun tripDepartureCondition(raw: String): String =
  when (raw.trim().lowercase()) {
    "now", "scheduled", "when_full" -> raw.trim().lowercase()
    else -> "when_full"
  }

/** Maps the wizard flexibility to the ride_requests CHECK values ('exact','before','after','any'). */
internal fun rideRequestFlexibility(raw: String): String =
  when (raw.trim().lowercase()) {
    "exact", "before", "after", "any" -> raw.trim().lowercase()
    "exact_time", "scheduled" -> "exact"
    else -> "any"
  }

internal const val DRIVER_VERIFICATION_SELECT_COLUMNS =
  "id,user_id,doc_type,license_number,car_model,car_color,car_plate,status,rejection_reason,created_at,pinfl,driving_license,registration_certificate,vin"

internal const val DRIVER_VERIFICATION_LOAD_ERROR = "Ariza holatini yuklab bo‘lmadi. Qayta urinib ko‘ring."

/** Insert payload for `driver_verifications`; status, id and timestamps are set by the database. */
internal fun buildDriverVerificationInsert(
  userId: String,
  carModel: String,
  carColor: String,
  carPlate: String,
  licenseNumber: String,
  docType: String,
  pinfl: String,
  drivingLicense: String,
  registrationCert: String,
  vin: String,
): JsonObject =
  buildJsonObject {
    put("user_id", userId)
    put("doc_type", docType)
    put("license_number", licenseNumber)
    put("pinfl", pinfl)
    put("driving_license", drivingLicense)
    put("registration_certificate", registrationCert)
    put("vin", vin)
    put("car_model", carModel)
    put("car_color", carColor)
    put("car_plate", carPlate)
  }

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
  val driverVerification: DriverVerificationDto? = null,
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

  suspend fun upgradePassengerToDriver(userId: String): RepoResult<AuthSessionResult>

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

  /** Like [fetchMyDriverVerification], but reports a load failure instead of hiding it as "no application". */
  suspend fun loadMyDriverVerification(userId: String): RepoResult<DriverVerificationDto?> =
    RepoResult.Ok(fetchMyDriverVerification(userId))

  suspend fun submitDriverVerification(
    userId: String,
    carModel: String,
    carColor: String,
    carPlate: String,
    licenseNumber: String,
    docType: String,
    pinfl: String,
    drivingLicense: String,
    registrationCert: String,
    vin: String,
  ): RepoResult<Unit>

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
            val ensuredProfile = ensureDriverModeAfterSignUp(lUid, lt)
            return RepoResult.Ok(
              AuthSessionResult(
                userId = lUid,
                accessToken = lt,
                profile = ensuredProfile,
                wallet = fetchWallet(lUid),
                driverVerification = fetchMyDriverVerification(lUid),
              )
            )
          }
        }
      val uid = resp.user?.id.orEmpty()
      val exp = resp.expiresAt ?: ((System.currentTimeMillis() / 1000L) + (resp.expiresIn ?: 3600L))
      val sess = StoredSession(token, resp.refreshToken.orEmpty(), uid, exp)
      currentSession = sess
      sessionStore.saveSession(sess)
      val ensuredProfile = ensureDriverModeAfterSignUp(uid, token)
      RepoResult.Ok(
        AuthSessionResult(
          userId = uid,
          accessToken = token,
          profile = ensuredProfile,
          wallet = fetchWallet(uid),
          driverVerification = fetchMyDriverVerification(uid),
        )
      )
    } catch (e: SupabaseHttpException) {
      val mapped = AuthHelpers.mapAuthError(e.errorCode, e.message, e.statusCode)
      RepoResult.Err(e.message, mapped)
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Tarmoq xatoligi", AuthErrorCode.NETWORK_ERROR)
    }
  }

  internal suspend fun ensureDriverModeAfterSignUp(userId: String, token: String): ProfileDto? {
    val existing = fetchMyProfile(userId)
    val existingMode = existing?.mode?.trim()?.lowercase().orEmpty()
    // The DB default for a fresh profile is 'passenger'; a driver-app sign-up must flip it to 'driver'.
    if (existingMode.isNotEmpty() && existingMode != "passenger") return existing
    var patchSucceeded = false
    val patched =
      runCatching {
        val raw =
          api.restPatch(
            table = "profiles",
            query = listOf("id" to "eq.$userId"),
            body = buildJsonObject { put("mode", "driver") },
            accessToken = token,
            preferReturn = true,
          )
        patchSucceeded = true
        json.decodeFromString<List<ProfileDto>>(raw).firstOrNull()
      }.getOrNull()
    if (patched != null) return patched
    val refreshed = fetchMyProfile(userId)
    if (refreshed != null) {
      return if (refreshed.mode.isNullOrBlank() && patchSucceeded) refreshed.copy(mode = "driver") else refreshed
    }
    return if (patchSucceeded) (existing?.copy(mode = "driver") ?: ProfileDto(id = userId, mode = "driver")) else existing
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
          driverVerification = fetchMyDriverVerification(uid),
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
      val verification = fetchMyDriverVerification(stored.userId)
      RepoResult.Ok(AuthSessionResult(stored.userId, token, profile, wallet, verification))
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

  override suspend fun upgradePassengerToDriver(userId: String): RepoResult<AuthSessionResult> {
    if (!isServerConfigured()) {
      return RepoResult.Err("Server sozlanmagan", AuthErrorCode.NETWORK_ERROR)
    }
    val token = ensureValidAccessToken()
      ?: return RepoResult.Err("Sessiya muddati tugagan. Qaytadan kiring.")
    val effectiveUserId = userId.ifBlank { currentSession?.userId.orEmpty() }
    if (effectiveUserId.isBlank()) {
      return RepoResult.Err("Foydalanuvchi aniqlanmadi")
    }
    return try {
      val raw =
        api.restPatch(
          table = "profiles",
          query = listOf("id" to "eq.$effectiveUserId"),
          body = buildJsonObject { put("mode", "driver") },
          accessToken = token,
          preferReturn = true,
        )
      val patchedProfile =
        runCatching { json.decodeFromString<List<ProfileDto>>(raw).firstOrNull() }.getOrNull()
          ?: fetchMyProfile(effectiveUserId)
      if (patchedProfile == null || patchedProfile.mode?.trim()?.lowercase() != "driver") {
        return RepoResult.Err("Profil rejimini haydovchiga o‘zgartirib bo‘lmadi")
      }
      RepoResult.Ok(
        AuthSessionResult(
          userId = effectiveUserId,
          accessToken = token,
          profile = patchedProfile,
          wallet = fetchWallet(effectiveUserId),
          driverVerification = fetchMyDriverVerification(effectiveUserId),
        )
      )
    } catch (e: Throwable) {
      RepoResult.Err(e.message ?: "Profil yangilanmadi")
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
              "select" to TRIPS_SELECT_COLUMNS,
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
              "select" to RIDE_REQUESTS_SELECT_COLUMNS,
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
          query = listOf("select" to TRIPS_SELECT_COLUMNS, "driver_id" to "eq.$userId", "order" to "created_at.desc"),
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
          query = listOf("select" to RIDE_REQUESTS_SELECT_COLUMNS, "passenger_id" to "eq.$userId", "order" to "created_at.desc"),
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
      // trips.trip_time is NOT NULL without a default; '' means "Kelishiladi" (same as the DB trigger for when_full).
      put("trip_time", answers.tripTime.orEmpty())
      put("departure_condition", tripDepartureCondition(answers.departureCondition))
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
      // Explicit null would bypass the '' default and violate NOT NULL.
      put("trip_time", answers.tripTime.orEmpty())
      put("passengers", answers.seats)
      put("offered_price", answers.offeredTotalPrice)
      put("luggage", answers.luggage)
      put("flexibility", rideRequestFlexibility(answers.flexibility))
      put("from_point", answers.fromPoint)
      put("to_point", answers.toPoint)
      put("note", answers.note)
    }

  override suspend fun createTrip(userId: String, answers: ListingAnswers): RepoResult<TripDto> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      // return=representation selects the whole row by default, including unreadable from_point/to_point.
      val raw =
        api.restPost("trips", tripPayload(userId, answers), token, query = listOf("select" to TRIPS_SELECT_COLUMNS))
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
      val raw =
        api.restPost(
          "ride_requests",
          requestPayload(userId, answers),
          token,
          query = listOf("select" to RIDE_REQUESTS_SELECT_COLUMNS),
        )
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
              "select" to BOOKINGS_SELECT_COLUMNS,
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

  override suspend fun fetchMyDriverVerification(userId: String): DriverVerificationDto? =
    (loadMyDriverVerification(userId) as? RepoResult.Ok)?.data

  override suspend fun loadMyDriverVerification(userId: String): RepoResult<DriverVerificationDto?> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      val raw =
        api.restGet(
          table = "driver_verifications",
          query =
            listOf(
              "select" to DRIVER_VERIFICATION_SELECT_COLUMNS,
              "user_id" to "eq.$userId",
              "order" to "created_at.desc",
              "limit" to "1",
            ),
          accessToken = token,
        )
      RepoResult.Ok(json.decodeFromString<List<DriverVerificationDto>>(raw).firstOrNull())
    } catch (e: Throwable) {
      android.util.Log.w("HamrohRepository", "fetchMyDriverVerification failed: ${e.message}")
      RepoResult.Err(DRIVER_VERIFICATION_LOAD_ERROR)
    }
  }

  override suspend fun submitDriverVerification(
    userId: String,
    carModel: String,
    carColor: String,
    carPlate: String,
    licenseNumber: String,
    docType: String,
    pinfl: String,
    drivingLicense: String,
    registrationCert: String,
    vin: String,
  ): RepoResult<Unit> {
    val token = ensureValidAccessToken() ?: return RepoResult.Err("Avtorizatsiya talab qilinadi")
    return try {
      // return=minimal: the new row has unreadable columns, so asking for it back would fail the request.
      api.restPost(
        table = "driver_verifications",
        body = buildDriverVerificationInsert(
          userId, carModel, carColor, carPlate, licenseNumber, docType, pinfl, drivingLicense, registrationCert, vin,
        ),
        accessToken = token,
        preferReturn = false,
      )
      RepoResult.Ok(Unit)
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
}
