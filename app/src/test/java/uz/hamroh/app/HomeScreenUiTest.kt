package uz.hamroh.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uz.hamroh.app.ai.DriverAiDataSource
import uz.hamroh.app.ai.RequestPriorityHighlight
import uz.hamroh.app.ai.WizardAiSuggestion
import uz.hamroh.app.data.model.BookingConfirmationStateDto
import uz.hamroh.app.data.model.BookingDto
import uz.hamroh.app.data.model.DriverVerificationDto
import uz.hamroh.app.data.model.GeoDistrictDto
import uz.hamroh.app.data.model.MessageDto
import uz.hamroh.app.data.model.NotificationItem as RemoteNotificationItem
import uz.hamroh.app.data.model.ProfileDto
import uz.hamroh.app.data.model.PublicProfileDto
import uz.hamroh.app.data.model.RideRequestDto
import uz.hamroh.app.data.model.TripDto
import uz.hamroh.app.data.model.WalletDto
import uz.hamroh.app.data.repository.AuthSessionResult
import uz.hamroh.app.data.repository.HamrohDataSource
import uz.hamroh.app.data.repository.RepoResult
import uz.hamroh.app.domain.Format
import uz.hamroh.app.domain.ListingAnswers
import uz.hamroh.app.model.AcceptanceKind
import uz.hamroh.app.model.AcceptanceMethod
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.AuthMode
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.WizardDraft
import uz.hamroh.app.ui.components.HamrohBottomNav
import uz.hamroh.app.ui.screens.HomeScreen
import uz.hamroh.app.ui.screens.PassengerToDriverScreen
import uz.hamroh.app.ui.screens.ProfileScreen
import uz.hamroh.app.ui.screens.ProfileSettingsScreen
import uz.hamroh.app.ui.screens.SplashLoadingScreen
import uz.hamroh.app.ui.screens.WizardScreen
import uz.hamroh.app.ui.theme.HamrohTheme
import uz.hamroh.app.viewmodel.HamrohViewModel

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeScreenUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun homeRequestsHeaderAndFilterStrip_alignCleanlyAtPhoneWidthWithoutOverlap() = runTest {
    val vm = HamrohViewModel(UiTestDataSource(), aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = false) {
        Box(modifier = Modifier.width(360.dp)) {
          HomeScreen(
            state = uiState,
            viewModel = vm,
            isDesktop = false,
            isDriverDebt = false,
          )
        }
      }
    }

    composeRule.onNodeWithTag("home_requests_title").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("home_ai_rank_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("driver_requests_all_chip").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("driver_requests_filter_toggle")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("Toshkent – Samarqand")

    val titleBounds = composeRule.onNodeWithTag("home_requests_title").getUnclippedBoundsInRoot()
    val aiBtnBounds = composeRule.onNodeWithTag("home_ai_rank_button").getUnclippedBoundsInRoot()
    val allChipBounds = composeRule.onNodeWithTag("driver_requests_all_chip").getUnclippedBoundsInRoot()
    val routeChipBounds = composeRule.onNodeWithTag("driver_requests_filter_toggle").getUnclippedBoundsInRoot()

    // AI Saralash button sits horizontally alongside the section title (not orphaned below chips)
    assertTrue(
      "AI button should sit right of title (titleRight=${titleBounds.right}, aiLeft=${aiBtnBounds.left})",
      aiBtnBounds.left >= titleBounds.right - 1.dp,
    )
    // Filter chips sit cleanly in a separate strip below the title + AI button row
    assertTrue(
      "Filter chips should start below the AI Saralash header row (aiBottom=${aiBtnBounds.bottom}, chipTop=${allChipBounds.top})",
      allChipBounds.top >= aiBtnBounds.bottom - 1.dp,
    )
    // Both chips sit on the same row side-by-side without overlapping
    assertTrue(
      "Route chip should sit cleanly beside Barchasi chip",
      routeChipBounds.left >= allChipBounds.right - 1.dp,
    )

    // Clicking route filter chip reveals the route selection fields
    composeRule.onNodeWithTag("driver_requests_filter_toggle").performClick()
    advanceUntilIdle()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("driver_filter_from_field").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("driver_filter_to_field").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun homeAndBottomNav_fitInsideCompact320dpPhoneWithoutClipping() = runTest {
    val vm = HamrohViewModel(UiTestDataSource(), aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = false) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.width(320.dp)) {
          Box(modifier = Modifier.weight(1f)) {
            HomeScreen(
              state = uiState,
              viewModel = vm,
              isDesktop = false,
              isDriverDebt = false,
            )
          }
          HamrohBottomNav(activeTab = UserTab.HOME, onSelectTab = {})
        }
      }
    }

    listOf("home_ai_rank_button", "driver_requests_all_chip", "driver_requests_filter_toggle", "send_offer_req_1")
      .forEach { tag ->
        val node = composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue("$tag right edge (${bounds.right}) exceeds 320.dp", bounds.right <= 320.dp + 1.dp)
        assertTrue("$tag left edge (${bounds.left}) clipped below 0.dp", bounds.left >= (-1).dp)
      }

    UserTab.entries.forEach { tab ->
      val navBounds = composeRule.onNodeWithTag("bottom_nav_${tab.name.lowercase()}").assertIsDisplayed().getUnclippedBoundsInRoot()
      assertTrue("${tab.name} right edge (${navBounds.right}) exceeds 320.dp", navBounds.right <= 320.dp + 1.dp)
    }
  }

  @Test
  fun homeDarkTheme_kpiCardsUniformHeight_andEmptyAiNoticeDisplaysCleanly() = runTest {
    val ds = UiTestDataSource(requests = emptyList(), driverStatus = "approved", bonusBalance = 125000)
    val vm = HamrohViewModel(ds, aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = true) {
        Box(modifier = Modifier.width(320.dp)) {
          HomeScreen(
            state = uiState,
            viewModel = vm,
            isDesktop = false,
            isDriverDebt = false,
          )
        }
      }
    }

    val kpi1 = composeRule.onNodeWithTag("driver_kpi_Faol e’lon").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
    val kpi2 = composeRule.onNodeWithTag("driver_kpi_Band joylar").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
    val kpi3 = composeRule.onNodeWithTag("driver_kpi_Bonus").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
    val h1 = kpi1.bottom - kpi1.top
    val h2 = kpi2.bottom - kpi2.top
    val h3 = kpi3.bottom - kpi3.top
    assertTrue("KPI heights should match ($h1 vs $h2 vs $h3)", abs((h1 - h3).value) < 1.5f && abs((h2 - h3).value) < 1.5f)
    assertTrue("Bonus card exceeds 320.dp (${kpi3.right})", kpi3.right <= 320.dp + 1.dp)

    composeRule.onNodeWithTag("home_ai_rank_button").performScrollTo().performClick()
    advanceUntilIdle()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_ai_empty_notice").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun wizardScreen_enforcesAllFourDriverKycStatesConsistently() = runTest {
    val ds = UiTestDataSource(driverStatus = null, bonusBalance = 0)
    val vm = HamrohViewModel(ds, aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()
    vm.setTab(UserTab.CREATE)

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = true) {
        Box(modifier = Modifier.width(360.dp)) {
          WizardScreen(state = uiState, viewModel = vm)
        }
      }
    }

    // 1. UNVERIFIED
    composeRule.onNodeWithTag("wizard_driver_gate_card").assertIsDisplayed()
    composeRule.onNodeWithText("Haydovchi tasdiqlovi talab etiladi").assertIsDisplayed()
    composeRule.onNodeWithTag("wizard_open_verif_button").assertIsDisplayed().assertTextContains("Hujjatlarni yuborish")
    composeRule.onNodeWithTag("wizard_next_button").performScrollTo().assertIsNotEnabled()
    composeRule.onNodeWithTag("wizard_gate_hint").assertIsDisplayed()

    // 2. PENDING
    ds.driverStatus = "pending"
    vm.refreshAllData()
    advanceUntilIdle()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("wizard_driver_gate_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Hujjatlaringiz tekshirilmoqda").assertIsDisplayed()
    composeRule.onNodeWithTag("wizard_open_verif_button").assertDoesNotExist()
    composeRule.onNodeWithTag("wizard_next_button").performScrollTo().assertIsNotEnabled()

    // 3. REJECTED
    ds.driverStatus = "rejected"
    vm.refreshAllData()
    advanceUntilIdle()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("wizard_driver_gate_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Ariza rad etilgan · Qayta yuborish kerak").assertIsDisplayed()
    composeRule.onNodeWithTag("wizard_open_verif_button").assertIsDisplayed().assertTextContains("Hujjatlarni qayta yuborish")
    composeRule.onNodeWithTag("wizard_next_button").performScrollTo().assertIsNotEnabled()

    // 4. APPROVED
    ds.driverStatus = "approved"
    vm.refreshAllData()
    advanceUntilIdle()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("wizard_driver_gate_card").assertDoesNotExist()
    composeRule.onNodeWithTag("wizard_next_button").performScrollTo().assertIsEnabled()
  }

  @Test
  fun profileScreen_zeroWalletAndZeroTripsAiNotice_renderSafelyInDarkTheme() = runTest {
    val ds = UiTestDataSource(driverStatus = "approved", bonusBalance = 0)
    val vm = HamrohViewModel(ds, aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = true) {
        Box(modifier = Modifier.width(320.dp)) {
          ProfileScreen(state = uiState, viewModel = vm)
        }
      }
    }

    composeRule.onNodeWithTag("wallet_bonus_balance").performScrollTo().assertIsDisplayed().assertTextContains("0 so‘m")
    composeRule.onNodeWithTag("wallet_personal_balance").performScrollTo().assertIsDisplayed().assertTextContains("0 so‘m")
    composeRule.onNodeWithTag("profile_ai_analyze_button").performScrollTo().performClick()
    advanceUntilIdle()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_ai_empty_notice").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_ai_empty_cta").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun profileSettingsScreen_systemThemeAndLanguageControlsWorkAt320dpWidth() = runTest {
    val ds = UiTestDataSource(driverStatus = "approved")
    val vm = HamrohViewModel(ds, aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = uiState.isDark) {
        Box(modifier = Modifier.width(320.dp)) {
          ProfileSettingsScreen(state = uiState, viewModel = vm)
        }
      }
    }

    composeRule.onNodeWithTag("settings_lang_system").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_lang_uz").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_lang_ru").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_lang_kk").assertIsDisplayed()

    composeRule.onNodeWithTag("settings_theme_system").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_theme_light").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_theme_dark").assertIsDisplayed()

    val themeDarkBounds = composeRule.onNodeWithTag("settings_theme_dark").getUnclippedBoundsInRoot()
    assertTrue("Theme button should fit within 320dp", themeDarkBounds.right <= 320.dp)

    composeRule.onNodeWithTag("settings_lang_ru").performClick()
    composeRule.onNodeWithTag("settings_theme_dark").performClick()
    advanceUntilIdle()
    composeRule.waitForIdle()
    assertEquals(AppLanguage.RU, vm.uiState.value.languagePreference)
    assertEquals(AppLanguage.RU, vm.uiState.value.language)
    assertEquals(ThemePreference.DARK, vm.uiState.value.themePreference)
    assertTrue(vm.uiState.value.isDark)

    composeRule.onNodeWithTag("settings_lang_system").performClick()
    composeRule.onNodeWithTag("settings_theme_system").performClick()
    advanceUntilIdle()
    composeRule.waitForIdle()
    assertNull(vm.uiState.value.languagePreference)
    assertEquals(ThemePreference.SYSTEM, vm.uiState.value.themePreference)
  }

  @Test
  fun splashLoadingScreen_rendersWithoutClippingInDarkAndLightMode() {
    composeRule.setContent {
      HamrohTheme(darkTheme = true) {
        Box(modifier = Modifier.width(320.dp)) {
          SplashLoadingScreen(language = AppLanguage.UZ, isDark = true)
        }
      }
    }

    composeRule.onNodeWithTag("splash_loading_screen").assertIsDisplayed()
    val logoBounds = composeRule.onNodeWithTag("splash_brand_logo").assertIsDisplayed().getUnclippedBoundsInRoot()
    val titleBounds = composeRule.onNodeWithTag("splash_brand_title").assertIsDisplayed().getUnclippedBoundsInRoot()
    val trackBounds = composeRule.onNodeWithTag("splash_progress_track").assertIsDisplayed().getUnclippedBoundsInRoot()

    assertTrue(logoBounds.right <= 320.dp)
    assertTrue(titleBounds.right <= 320.dp)
    assertTrue(trackBounds.right <= 320.dp)
  }

  @Test
  fun passengerToDriverScreen_rendersUzbekPromptAndActionsCleanlyAt320dp() = runTest {
    val ds = UiTestDataSource(mode = "passenger", driverStatus = null)
    val vm = HamrohViewModel(ds, aiService = UiTestAiService())
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    composeRule.setContent {
      val uiState by vm.uiState.collectAsState()
      HamrohTheme(darkTheme = false) {
        Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
          PassengerToDriverScreen(state = uiState, viewModel = vm)
        }
      }
    }

    composeRule.onNodeWithTag("passenger_upgrade_card").assertIsDisplayed()
    composeRule.onNodeWithText("Siz hozir yo'lovchi sifatida ro'yxatdan o'tgansiz. Haydovchi bo'lishni xohlaysizmi?")
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithTag("passenger_upgrade_note").performScrollTo().assertIsDisplayed()
    val becomeBtn =
      composeRule.onNodeWithTag("become_driver_button").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
    val signOutBtn =
      composeRule
        .onNodeWithTag("passenger_upgrade_sign_out_button")
        .performScrollTo()
        .assertIsDisplayed()
        .getUnclippedBoundsInRoot()
    assertTrue(becomeBtn.right <= 320.dp + 1.dp)
    assertTrue(signOutBtn.right <= 320.dp + 1.dp)

    composeRule.onNodeWithTag("become_driver_button").performClick()
    advanceUntilIdle()
    composeRule.waitForIdle()
    assertEquals("driver", ds.mode)
    assertTrue(vm.uiState.value.isAuthenticated)
    assertTrue(vm.uiState.value.showDriverVerifModal)
  }
}

private class UiTestAiService : DriverAiDataSource {
  override suspend fun suggestWizardPriceAndNote(draft: WizardDraft, distanceKm: Int?, carInfo: String, language: AppLanguage) =
    WizardAiSuggestion(60000, 50000, 70000, "Izoh", "Sabab")

  override suspend fun rankPassengerRequests(requests: List<PassengerRequestItem>, preferredFromDist: String, preferredToDist: String, carInfo: String, language: AppLanguage) =
    emptyList<RequestPriorityHighlight>()

  override suspend fun translateMessage(messageText: String, targetLanguage: AppLanguage) = messageText
  override suspend fun suggestChatReplies(route: String, bookingStatus: String, recentMessages: List<String>, targetLanguage: AppLanguage) = emptyList<String>()
  override suspend fun streamDriverEarningsInsight(completedTrips: Int, grossEarningsSum: Int, commissionPaidOrDue: Int, netEarningsSum: Int, walletDebt: Int, topRoutesSummary: String, language: AppLanguage, onChunk: (String) -> Unit) = ""
}

private class UiTestDataSource(
  var requests: List<RideRequestDto> =
    listOf(
      RideRequestDto(
        id = "req_1",
        passengerId = "pas_1",
        fromRegion = "Toshkent",
        fromDistrict = "Toshkent shahri",
        toRegion = "Samarqand",
        toDistrict = "Samarqand shahri",
        tripDate = Format.todayIso(),
        tripTime = "09:00",
        passengers = 2,
        offeredPrice = 140000,
      )
    ),
  var driverStatus: String? = "approved",
  var bonusBalance: Int = 25000,
  var mode: String? = "driver",
) : HamrohDataSource {
  override fun isServerConfigured(): Boolean = true
  override fun observeOnline(): Flow<Boolean> = flowOf(true)
  override suspend fun getSavedDarkTheme(): Boolean = false
  override suspend fun saveDarkTheme(isDark: Boolean) = Unit
  override suspend fun getSavedLanguage(): AppLanguage = AppLanguage.UZ
  override suspend fun saveLanguage(language: AppLanguage, userId: String?) = Unit
  override suspend fun signUp(phoneDigits9: String, password: String, fullName: String) = RepoResult.Err("unused")
  override suspend fun signIn(phoneDigits9: String, password: String): RepoResult<AuthSessionResult> =
    RepoResult.Ok(
      AuthSessionResult(
        userId = "u_1",
        accessToken = "tok",
        profile = ProfileDto(id = "u_1", fullName = "Haydovchi", phone = "+998$phoneDigits9", mode = mode, driverStatus = driverStatus, carInfo = "Cobalt"),
        wallet = WalletDto(userId = "u_1", bonusBalance = bonusBalance, debtBalance = 0),
        driverVerification = fetchMyDriverVerification("u_1"),
      )
    )
  override suspend fun upgradePassengerToDriver(userId: String): RepoResult<AuthSessionResult> {
    mode = "driver"
    return RepoResult.Ok(
      AuthSessionResult(
        userId = userId,
        accessToken = "tok",
        profile = ProfileDto(id = userId, fullName = "Haydovchi", phone = "+998901112233", mode = "driver", driverStatus = driverStatus, carInfo = "Cobalt"),
        wallet = WalletDto(userId = userId, bonusBalance = bonusBalance, debtBalance = 0),
        driverVerification = fetchMyDriverVerification(userId),
      )
    )
  }
  override suspend fun restoreSession(): RepoResult<AuthSessionResult?> = RepoResult.Ok(null)
  override suspend fun signOut() = Unit
  override suspend fun fetchMyProfile(userId: String): ProfileDto =
    ProfileDto(id = userId, fullName = "Haydovchi", phone = "+998901112233", mode = mode, driverStatus = driverStatus, carInfo = "Cobalt")
  override suspend fun fetchWallet(userId: String): WalletDto = WalletDto(userId = userId, bonusBalance = bonusBalance, debtBalance = 0)
  override suspend fun fetchGeoDistricts(): List<GeoDistrictDto> =
    listOf(
      GeoDistrictDto("1", "Andijon shahri", 1, "Andijon"),
      GeoDistrictDto("2", "Andijon tumani", 1, "Andijon"),
      GeoDistrictDto("3", "Toshkent shahri", 2, "Toshkent"),
      GeoDistrictDto("4", "Samarqand shahri", 3, "Samarqand"),
    )
  override suspend fun fetchAppSettings(): Pair<Double, Int> = 7.5 to 45000
  override suspend fun fetchPublicProfiles(userIds: List<String>): Map<String, PublicProfileDto> = emptyMap()
  override suspend fun fetchTrips(): List<TripDto> = emptyList()
  override suspend fun fetchTripSeatsTaken(tripIds: List<String>): Map<String, Int> = emptyMap()
  override suspend fun fetchRideRequests(): List<RideRequestDto> = requests
  override suspend fun fetchMyTrips(userId: String): List<TripDto> = emptyList()
  override suspend fun fetchMyRideRequests(userId: String): List<RideRequestDto> = emptyList()
  override suspend fun createTrip(userId: String, answers: ListingAnswers): RepoResult<TripDto> = RepoResult.Err("unused")
  override suspend fun updateTrip(tripId: String, answers: ListingAnswers): RepoResult<TripDto> = RepoResult.Err("unused")
  override suspend fun cancelTrip(tripId: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun createRideRequest(userId: String, answers: ListingAnswers): RepoResult<RideRequestDto> = RepoResult.Err("unused")
  override suspend fun updateRideRequest(requestId: String, answers: ListingAnswers): RepoResult<RideRequestDto> = RepoResult.Err("unused")
  override suspend fun cancelRideRequest(requestId: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun fetchMyBookings(userId: String): List<BookingDto> = emptyList()
  override suspend fun createBookingFromTrip(tripId: String, passengers: Int): RepoResult<String> = RepoResult.Err("unused")
  override suspend fun createBookingFromRequest(requestId: String, tripId: String?): RepoResult<String> = RepoResult.Err("unused")
  override suspend fun respondToBooking(bookingId: String, accept: Boolean): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun cancelBooking(bookingId: String, reason: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun revealPassengerCode(bookingId: String): RepoResult<String> = RepoResult.Err("unused")
  override suspend fun startBooking(bookingId: String, code: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun completeBookingWithCodes(bookingId: String, code: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun fetchBookingConfirmationState(bookingId: String): BookingConfirmationStateDto? = null
  override suspend fun fetchBookingContactPhone(bookingId: String): String = ""
  override suspend fun fetchBookingVehicle(bookingId: String): String = ""
  override suspend fun fetchBookingPlaces(bookingId: String): Pair<String, String> = "" to ""
  override suspend fun fetchMessages(bookingId: String): List<MessageDto> = emptyList()
  override suspend fun sendTextMessage(bookingId: String, senderId: String, body: String): RepoResult<MessageDto> = RepoResult.Err("unused")
  override suspend fun sendPriceProposal(bookingId: String, senderId: String, proposedPrice: Int, body: String): RepoResult<MessageDto> = RepoResult.Err("unused")
  override suspend fun respondToProposal(messageId: String, accept: Boolean): RepoResult<Unit> = RepoResult.Ok(Unit)
  override fun observeBookingMessages(bookingId: String): Flow<MessageDto> = flowOf()
  override suspend fun fetchMyDriverVerification(userId: String): DriverVerificationDto? =
    driverStatus?.let { DriverVerificationDto(id = "dv_1", driverId = userId, status = it) }
  override suspend fun submitDriverVerification(userId: String, fullName: String, phone: String, carModel: String, carColor: String, carPlate: String, licenseNumber: String, docType: String, pinfl: String, drivingLicense: String, registrationCert: String, vin: String): RepoResult<DriverVerificationDto> = RepoResult.Err("unused")
  override suspend fun fetchNotifications(userId: String): List<RemoteNotificationItem> = emptyList()
  override suspend fun markNotificationRead(notifId: String) = Unit
  override suspend fun markAllNotificationsRead(userId: String) = Unit
  override suspend fun submitReview(bookingId: String, targetUserId: String, stars: Int, criteria: List<String>, comment: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun submitComplaint(bookingId: String, category: String, description: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun fetchLegalDocumentsOrNull(): List<LegalDocumentVersion>? = null
  override suspend fun fetchMyLegalAcceptancesOrNull(userId: String): List<LegalAcceptanceRecord>? = null
  override suspend fun fetchPendingLegalDocumentsOrNull(): List<LegalDocumentVersion>? = null
  override suspend fun recordLegalAcceptanceOrFallback(userId: String, document: LegalDocumentVersion, kind: AcceptanceKind, method: AcceptanceMethod, granted: Boolean): Boolean = false
  override suspend fun getLocalOptionalConsent(userId: String): Boolean? = null
  override suspend fun setLocalOptionalConsent(userId: String, granted: Boolean) = Unit
  override suspend fun getLocalAcceptedLegalVersion(userId: String): String? = null
  override suspend fun setLocalAcceptedLegalVersion(userId: String, version: String) = Unit
}
