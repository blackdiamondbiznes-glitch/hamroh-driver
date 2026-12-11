package uz.hamroh.app

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uz.hamroh.app.ai.DriverAiDataSource
import uz.hamroh.app.ai.RequestPriorityHighlight
import uz.hamroh.app.ai.WizardAiSuggestion
import uz.hamroh.app.data.local.LocalPrefsStore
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
import uz.hamroh.app.model.AppMode
import uz.hamroh.app.model.AuthErrorCode
import uz.hamroh.app.model.AuthMode
import uz.hamroh.app.model.DriverDashboardSnapshot
import uz.hamroh.app.model.DriverVerifState
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.model.TripsSubTab
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.WizardDraft
import uz.hamroh.app.viewmodel.HamrohViewModel

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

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
  fun appIdentityAndSignIn_locksDriverModeForDriverProfiles() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Hamroh Driver", context.getString(R.string.app_name))
    assertEquals("uz.hamroh.driver", BuildConfig.APPLICATION_ID)

    val fakeRepo = FakeHamrohDataSource(mode = "driver", adminRole = null)
    val vm = HamrohViewModel(fakeRepo)
    advanceUntilIdle()

    assertFalse(vm.uiState.value.isAuthenticated)
    assertEquals(AppMode.DRIVER, vm.uiState.value.mode)
    assertEquals(AppMode.DRIVER, vm.uiState.value.wizardRole)
    assertEquals(7.5, vm.uiState.value.commissionPercent, 0.01)

    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    assertTrue(vm.uiState.value.isAuthenticated)
    assertEquals(AppMode.DRIVER, vm.uiState.value.mode)
    assertEquals(0, fakeRepo.signOutCount)
  }

  @Test
  fun roleCheckAtLoginAndRestore_showsPassengerBecomeDriverChoiceAndRejectsAdmin() = runTest {
    val passengerRepo = FakeHamrohDataSource(mode = "passenger", adminRole = null)
    val passengerVm = HamrohViewModel(passengerRepo)
    advanceUntilIdle()

    passengerVm.switchAuthMode(AuthMode.LOGIN)
    passengerVm.updateAuthPhone("901112233")
    passengerVm.updateAuthPassword("secret123")
    passengerVm.submitAuth()
    advanceUntilIdle()

    assertFalse(passengerVm.uiState.value.isAuthenticated)
    assertTrue(passengerVm.uiState.value.showPassengerUpgradeScreen)
    assertEquals(0, passengerRepo.signOutCount)

    // Choosing "Chiqish" signs the user out
    passengerVm.declinePassengerUpgradeAndSignOut()
    advanceUntilIdle()
    assertFalse(passengerVm.uiState.value.showPassengerUpgradeScreen)
    assertFalse(passengerVm.uiState.value.isAuthenticated)
    assertEquals(1, passengerRepo.signOutCount)

    // Non-driver, non-passenger (e.g. admin) modes are still rejected and signed out immediately
    val adminRepo = FakeHamrohDataSource(mode = "admin", adminRole = "super_admin")
    adminRepo.restoredSession =
      AuthSessionResult(
        userId = "u_admin",
        accessToken = "tok",
        profile = ProfileDto(id = "u_admin", fullName = "Admin", phone = "+998901112233", mode = "admin", adminRole = "super_admin"),
        wallet = WalletDto(userId = "u_admin"),
      )
    val adminVm = HamrohViewModel(adminRepo)
    advanceUntilIdle()

    assertFalse(adminVm.uiState.value.isAuthenticated)
    assertFalse(adminVm.uiState.value.showPassengerUpgradeScreen)
    assertEquals(1, adminRepo.signOutCount)
    assertEquals(AuthErrorCode.DRIVER_ROLE_REQUIRED, adminVm.uiState.value.authErrorCode)
  }

  @Test
  fun passengerUpgrade_choosingBecomeDriverSetsModeToDriverAndOpensVerificationFlow() = runTest {
    val repo = FakeHamrohDataSource(mode = "passenger", adminRole = null, driverStatus = null)
    repo.restoredSession =
      AuthSessionResult(
        userId = "u_pas",
        accessToken = "tok",
        profile = ProfileDto(id = "u_pas", fullName = "Yo'lovchi User", phone = "+998901112233", mode = "passenger"),
        wallet = WalletDto(userId = "u_pas"),
        driverVerification = null,
      )
    val vm = HamrohViewModel(repo)
    advanceUntilIdle()

    assertFalse(vm.uiState.value.isAuthenticated)
    assertTrue(vm.uiState.value.showPassengerUpgradeScreen)
    assertEquals(0, repo.signOutCount)

    vm.confirmBecomeDriver()
    advanceUntilIdle()

    assertEquals("driver", repo.mode)
    assertEquals("u_pas", repo.lastUpgradedUserId)
    assertTrue(vm.uiState.value.isAuthenticated)
    assertFalse(vm.uiState.value.showPassengerUpgradeScreen)
    assertTrue(vm.uiState.value.showDriverVerifModal)
    assertEquals(DriverVerifState.UNVERIFIED, vm.uiState.value.driverVerifState)
  }

  @Test
  fun driverVerificationGating_blocksUnverifiedPendingRejectedAndAllowsApprovedDrivers() = runTest {
    val repo =
      FakeHamrohDataSource(
        adminRole = null,
        mode = "driver",
        driverStatus = null,
        debtBalance = 0,
      )
    repo.rideRequests =
      listOf(
        RideRequestDto(
          id = "req_1",
          passengerId = "pas_1",
          fromRegion = "Qashqadaryo",
          fromDistrict = "Kitob tumani",
          toRegion = "Samarqand",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "09:00",
          passengers = 1,
          offeredPrice = 70000,
        )
      )
    repo.myBookings =
      mutableListOf(
        BookingDto(
          id = "b_draft_1",
          driverId = "u_1",
          passengerId = "pas_1",
          createdBy = "pas_1",
          fromDistrict = "Kitob tumani",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "09:30",
          passengers = 1,
          finalPrice = 60000,
          status = "draft",
        )
      )
    val vm = HamrohViewModel(repo)
    advanceUntilIdle()

    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    // 1. Missing driver_verifications row -> blocked from driver actions, profile/settings remain usable
    assertEquals(DriverVerifState.UNVERIFIED, vm.uiState.value.driverVerifState)
    vm.sendDriverOffer("req_1")
    vm.respondToBooking("b_draft_1", true)
    vm.openCodeEntryModal("b_draft_1", isComplete = false)
    vm.openBookingChat("b_draft_1")
    vm.confirmTripTerms()
    vm.updateChatInput("55000")
    vm.sendOfferMsg()
    advanceUntilIdle()

    assertNull(repo.lastOfferedRequestId)
    assertEquals(0, repo.acceptedBookingsCount)
    assertNull(vm.uiState.value.codeEntryBookingId)
    assertTrue(vm.uiState.value.showDriverVerifModal)

    // Profile & verification flow stay available
    vm.closeDriverVerifModal()
    vm.openProfileSettings()
    assertTrue(vm.uiState.value.showProfileSettings)
    vm.closeProfileSettings()

    // 2. Pending verification -> shows pending message and blocks actions
    repo.driverStatus = "pending"
    vm.refreshAllData()
    advanceUntilIdle()
    assertEquals(DriverVerifState.PENDING, vm.uiState.value.driverVerifState)
    vm.sendDriverOffer("req_1")
    assertEquals("Hujjatlaringiz tekshirilmoqda", vm.uiState.value.toastMessage)
    vm.respondToBooking("b_draft_1", true)
    advanceUntilIdle()
    assertNull(repo.lastOfferedRequestId)
    assertEquals(0, repo.acceptedBookingsCount)

    // 3. Rejected verification -> exposes rejection reason and blocks actions
    repo.driverStatus = "rejected"
    repo.driverRejectionReason = "Pasport raqami mos kelmadi"
    vm.refreshAllData()
    advanceUntilIdle()
    assertEquals(DriverVerifState.REJECTED, vm.uiState.value.driverVerifState)
    assertEquals("Pasport raqami mos kelmadi", vm.uiState.value.driverRejectionReason)
    vm.respondToBooking("b_draft_1", true)
    assertTrue(vm.uiState.value.toastMessage?.contains("Pasport raqami mos kelmadi") == true)
    advanceUntilIdle()
    assertEquals(0, repo.acceptedBookingsCount)

    // 4. Approved verification -> driver actions succeed
    repo.driverStatus = "approved"
    repo.driverRejectionReason = null
    vm.refreshAllData()
    advanceUntilIdle()
    assertEquals(DriverVerifState.APPROVED, vm.uiState.value.driverVerifState)
    vm.respondToBooking("b_draft_1", true)
    vm.sendDriverOffer("req_1")
    advanceUntilIdle()
    assertEquals(1, repo.acceptedBookingsCount)
    assertEquals("req_1", repo.lastOfferedRequestId)
  }

  @Test
  fun signUp_registersNewUserAsDriver() = runTest {
    val fakeRepo = FakeHamrohDataSource(mode = "passenger", adminRole = null)
    val vm = HamrohViewModel(fakeRepo)
    advanceUntilIdle()

    vm.switchAuthMode(AuthMode.REGISTER)
    vm.updateAuthName("Yangi Haydovchi")
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.toggleAuthTermsAccepted()
    vm.submitAuth()
    advanceUntilIdle()

    assertTrue(vm.uiState.value.isAuthenticated)
    assertEquals("driver", fakeRepo.signUpModeRecorded)
    assertEquals("driver", fakeRepo.mode)
    assertEquals(0, fakeRepo.signOutCount)
  }

  @Test
  fun registerWithoutTerms_blocksSignUp() = runTest {
    val fakeRepo = FakeHamrohDataSource(adminRole = null)
    val vm = HamrohViewModel(fakeRepo)
    advanceUntilIdle()

    vm.switchAuthMode(AuthMode.REGISTER)
    vm.updateAuthName("Test Driver")
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    assertFalse(vm.uiState.value.isAuthenticated)
    assertTrue(vm.uiState.value.authError != null)
  }

  @Test
  fun driverWizard_enforcesVerificationAndDebtAndPublishesDriverTrip() = runTest {
    val fakeRepo = FakeHamrohDataSource(adminRole = null, driverStatus = null, debtBalance = 0)
    val vm = HamrohViewModel(fakeRepo)
    advanceUntilIdle()

    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    // Route picker updates wizardDraft and re-entering CREATE resets draft
    vm.setTab(UserTab.CREATE)
    assertEquals(AppMode.DRIVER, vm.uiState.value.wizardRole)
    vm.openRoutePicker("wizard_to")
    vm.pickRouteDistrict("Samarqand", "Samarqand shahri")
    assertEquals("Samarqand shahri", vm.uiState.value.wizardDraft.toDist)
    vm.updateWizardDraft { it.copy(seats = 4, price = 90000) }
    vm.setTab(UserTab.HOME)
    vm.setTab(UserTab.CREATE)
    assertEquals(1, vm.uiState.value.wizardStep)
    assertEquals(1, vm.uiState.value.wizardDraft.seats)
    assertEquals(50000, vm.uiState.value.wizardDraft.price)

    // Unverified driver is blocked from publishing
    vm.wizardStep(1) // 1 -> 2
    vm.wizardStep(1) // 2 -> 3
    vm.wizardStep(1) // 3 -> 4
    vm.wizardStep(1) // blocked
    advanceUntilIdle()
    assertEquals(DriverVerifState.UNVERIFIED, vm.uiState.value.driverVerifState)
    assertTrue(vm.uiState.value.wizardError != null)
    assertEquals(0, fakeRepo.createdTripsCount)

    // Approved driver with commission debt is also blocked
    fakeRepo.driverStatus = "approved"
    fakeRepo.debtBalance = 18000
    vm.refreshAllData()
    advanceUntilIdle()
    assertEquals(DriverVerifState.DEBT, vm.uiState.value.driverVerifState)
    vm.wizardStep(1) // blocked by debt
    advanceUntilIdle()
    assertTrue(vm.uiState.value.wizardError?.contains("Komissiya qarzi") == true)
    assertEquals(0, fakeRepo.createdTripsCount)

    // Approved driver with zero debt succeeds and creates a driver trip
    fakeRepo.debtBalance = 0
    vm.refreshAllData()
    advanceUntilIdle()
    assertEquals(DriverVerifState.APPROVED, vm.uiState.value.driverVerifState)
    vm.wizardStep(1)
    advanceUntilIdle()

    assertNull(vm.uiState.value.wizardError)
    assertEquals(1, fakeRepo.createdTripsCount)
    assertTrue(fakeRepo.lastCreatedAnswers?.isDriver == true)
    assertEquals(UserTab.TRIPS, vm.uiState.value.activeTab)
    assertEquals(TripsSubTab.LISTINGS, vm.uiState.value.tripsSubTab)
    assertEquals(1, vm.uiState.value.myListings.size)

    // Editing an active trip updates it cleanly
    val listingId = vm.uiState.value.myListings.first().id
    vm.startEditListing(listingId)
    assertEquals(UserTab.CREATE, vm.uiState.value.activeTab)
    vm.updateWizardDraft { it.copy(price = 75000) }
    vm.jumpToWizardStep(4)
    vm.wizardStep(1)
    advanceUntilIdle()
    assertEquals(1, fakeRepo.updatedTripsCount)
    assertEquals(75000, fakeRepo.myTrips.first().pricePerSeat)
  }

  @Test
  fun driverHomeAndTrips_filtersRideRequestsSendsOfferOpensChatAndHandlesBookingCodes() = runTest {
    val fakeRepo = FakeHamrohDataSource(adminRole = null, driverStatus = "approved", debtBalance = 0)
    fakeRepo.rideRequests =
      listOf(
        RideRequestDto(
          id = "req_match",
          passengerId = "pas_1",
          fromRegion = "Qashqadaryo",
          fromDistrict = "Kitob tumani",
          toRegion = "Samarqand",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "09:00",
          passengers = 2,
          offeredPrice = 120000,
        ),
        RideRequestDto(
          id = "req_other_route",
          passengerId = "pas_2",
          fromRegion = "Toshkent",
          fromDistrict = "Chilonzor tumani",
          toRegion = "Samarqand",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "11:00",
          passengers = 1,
          offeredPrice = 90000,
        ),
        RideRequestDto(
          id = "req_own",
          passengerId = "u_1",
          fromRegion = "Qashqadaryo",
          fromDistrict = "Kitob tumani",
          toRegion = "Samarqand",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "12:00",
          passengers = 1,
          offeredPrice = 50000,
        ),
      )
    fakeRepo.myBookings =
      mutableListOf(
        BookingDto(
          id = "b_driver_1",
          driverId = "u_1",
          passengerId = "pas_1",
          createdBy = "pas_1",
          fromDistrict = "Kitob tumani",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "09:30",
          passengers = 1,
          finalPrice = 60000,
          status = "confirmed",
        ),
        BookingDto(
          id = "b_passenger_leak",
          driverId = "other_driver",
          passengerId = "u_1",
          createdBy = "u_1",
          fromDistrict = "Kitob tumani",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "10:00",
          passengers = 1,
          pricePerSeat = 60000,
          status = "confirmed",
        ),
      )

    val vm = HamrohViewModel(fakeRepo)
    advanceUntilIdle()
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    // Non-driver bookings are excluded; own ride requests are excluded
    assertEquals(listOf("b_driver_1"), vm.uiState.value.bookings.map { it.id })
    assertEquals(listOf("req_match", "req_other_route"), vm.uiState.value.filteredPassengerRequests.map { it.id })

    // Route filter narrows active passenger requests
    vm.setDriverRequestsRouteOnly(true)
    assertEquals(listOf("req_match"), vm.uiState.value.filteredPassengerRequests.map { it.id })
    vm.setDriverRequestsRouteOnly(false)
    assertEquals(2, vm.uiState.value.filteredPassengerRequests.size)

    // Sending an offer creates booking and opens chat
    vm.sendDriverOffer("req_match")
    advanceUntilIdle()
    assertEquals("req_match", fakeRepo.lastOfferedRequestId)
    assertEquals(UserTab.MESSAGES, vm.uiState.value.activeTab)

    // Opening booking chat from Safarlar loads the booking thread
    vm.setTab(UserTab.TRIPS)
    vm.openBookingChat("b_driver_1")
    advanceUntilIdle()
    assertEquals(UserTab.MESSAGES, vm.uiState.value.activeTab)
    assertEquals("b_driver_1", vm.uiState.value.activeThreadId)
    assertTrue(vm.uiState.value.mobileChatShowingDetail)

    // Driver code entry starts then completes booking
    vm.openCodeEntryModal("b_driver_1", isComplete = false)
    vm.updateCodeInput("1234")
    vm.submitDriverCode()
    advanceUntilIdle()
    assertEquals("b_driver_1", fakeRepo.lastStartedBookingId)

    vm.openCodeEntryModal("b_driver_1", isComplete = true)
    vm.updateCodeInput("5678")
    vm.submitDriverCode()
    advanceUntilIdle()
    assertEquals("b_driver_1", fakeRepo.lastCompletedBookingId)
  }

  @Test
  fun aiCopilotMapAndCache_workEndToEndAndSurfaceErrorsTransparently() = runTest {
    val fakeRepo = FakeHamrohDataSource(adminRole = null, driverStatus = "approved", debtBalance = 0)
    fakeRepo.rideRequests =
      listOf(
        RideRequestDto(
          id = "req_1",
          passengerId = "pas_1",
          fromRegion = "Qashqadaryo",
          fromDistrict = "Kitob tumani",
          toRegion = "Samarqand",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "10:00",
          passengers = 1,
          offeredPrice = 50000,
        ),
        RideRequestDto(
          id = "req_2",
          passengerId = "pas_2",
          fromRegion = "Qashqadaryo",
          fromDistrict = "Kitob tumani",
          toRegion = "Samarqand",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "09:00",
          passengers = 2,
          offeredPrice = 160000,
        ),
      )
    fakeRepo.myBookings =
      mutableListOf(
        BookingDto(
          id = "b_done",
          driverId = "u_1",
          passengerId = "pas_1",
          fromDistrict = "Kitob tumani",
          toDistrict = "Samarqand shahri",
          tripDate = Format.todayIso(),
          tripTime = "08:00",
          passengers = 2,
          pricePerSeat = 65000,
          finalPrice = 130000,
          status = "completed",
        )
      )
    val fakeAi = FakeDriverAiDataSource()
    val vm = HamrohViewModel(fakeRepo, aiService = fakeAi)
    advanceUntilIdle()

    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    // Snapshot cache persisted after refresh
    assertEquals(2, fakeRepo.savedSnapshot?.passengerRequests?.size)

    // GPS & Map state transitions
    vm.updateDriverLocation(39.1180, 66.8856)
    assertEquals(39.1180 to 66.8856, vm.uiState.value.driverLatLon)
    vm.openFullMapModal()
    assertTrue(vm.uiState.value.showFullMapModal)
    vm.focusMapRequest("req_2")
    vm.closeFullMapModal()
    assertFalse(vm.uiState.value.showFullMapModal)
    assertEquals("req_2", vm.uiState.value.focusedMapRequestId)

    // Pull-to-refresh clears isRefreshing cleanly
    vm.refreshAllData(isUserPull = true)
    advanceUntilIdle()
    assertFalse(vm.uiState.value.isRefreshing)

    // Home AI ranker prioritizes req_2 first
    vm.analyzeHomeRequestsWithAi()
    advanceUntilIdle()
    assertTrue(vm.uiState.value.aiSortRequestsActive)
    assertEquals(listOf("req_2", "req_1"), vm.uiState.value.filteredPassengerRequests.map { it.id })

    // Wizard AI price & note suggestion + apply
    vm.setTab(UserTab.CREATE)
    vm.generateWizardAiSuggestion()
    advanceUntilIdle()
    assertEquals(65000, vm.uiState.value.wizardAiSuggestion?.suggestedPricePerSeat)
    vm.applyWizardAiPrice()
    vm.applyWizardAiNote()
    assertEquals(65000, vm.uiState.value.wizardDraft.price)
    assertEquals("Konditsioner bor, bagaj joyi mavjud.", vm.uiState.value.wizardDraft.note)

    // Chat AI translator & quick replies
    vm.openBookingChat("b_done")
    advanceUntilIdle()
    vm.translateChatMessage("m1", "Во сколько выезжаем?")
    vm.generateChatAiReplies()
    advanceUntilIdle()
    assertEquals("Soat nechada yo‘lga chiqamiz?", vm.uiState.value.chatTranslations["m1"])
    assertEquals(3, vm.uiState.value.chatAiReplies.size)

    // Profile AI insights streaming
    vm.generateProfileAiInsights()
    advanceUntilIdle()
    assertTrue(vm.uiState.value.profileAiInsight.contains("130"))

    // Transparent AI error state (no mock substitution)
    fakeAi.shouldThrow = true
    vm.generateWizardAiSuggestion()
    advanceUntilIdle()
    assertEquals("App Check xatosi", vm.uiState.value.wizardAiError)
  }

  @Test
  fun emptyRequestsAndZeroTrips_aiButtonsProduceHelpfulNoticesWithoutErrors() = runTest {
    val fakeRepo = FakeHamrohDataSource(adminRole = null, driverStatus = "approved", debtBalance = 0)
    fakeRepo.rideRequests = emptyList()
    fakeRepo.myBookings = mutableListOf()
    val fakeAi = FakeDriverAiDataSource().apply { shouldThrow = true }
    val vm = HamrohViewModel(fakeRepo, aiService = fakeAi)
    advanceUntilIdle()

    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    vm.analyzeHomeRequestsWithAi()
    advanceUntilIdle()
    assertNull(vm.uiState.value.aiRankingError)
    assertFalse(vm.uiState.value.aiSortRequestsActive)
    assertTrue(!vm.uiState.value.aiRankingNotice.isNullOrBlank())

    vm.generateProfileAiInsights()
    advanceUntilIdle()
    assertNull(vm.uiState.value.profileAiError)
    assertFalse(vm.uiState.value.profileAiLoading)
    assertEquals("", vm.uiState.value.profileAiInsight)
    assertTrue(!vm.uiState.value.profileAiNotice.isNullOrBlank())
  }

  @Test
  fun appLanguageFromConfiguration_inspectsDeviceLocaleListAndFallsBackToUzbek() {
    val ruConfig =
      Configuration().apply {
        setLocales(LocaleList.forLanguageTags("en-US,ru-RU"))
      }
    assertEquals(AppLanguage.RU, AppLanguage.fromConfiguration(ruConfig))

    val kkConfig =
      Configuration().apply {
        setLocales(LocaleList.forLanguageTags("kaa-UZ"))
      }
    assertEquals(AppLanguage.KK, AppLanguage.fromConfiguration(kkConfig))

    val previousDefault = Locale.getDefault()
    try {
      Locale.setDefault(Locale.US)
      val fallbackConfig =
        Configuration().apply {
          setLocales(LocaleList.forLanguageTags("fr-FR,de-DE"))
        }
      assertEquals(AppLanguage.UZ, AppLanguage.fromConfiguration(fallbackConfig))
    } finally {
      Locale.setDefault(previousDefault)
    }
  }

  @Test
  fun localPrefsStore_defaultsToSystemThemeAndLanguageAndSupportsResetToSystem() = runTest {
    val base = ApplicationProvider.getApplicationContext<Context>()
    val nightRuConfig =
      Configuration(base.resources.configuration).apply {
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        setLocales(LocaleList.forLanguageTags("ru-RU"))
      }
    val themedContext = base.createConfigurationContext(nightRuConfig)
    val prefs = LocalPrefsStore(themedContext)
    prefs.setThemePreference(ThemePreference.SYSTEM)
    prefs.setLanguageOverride(null)

    assertEquals(ThemePreference.SYSTEM, prefs.getThemePreference())
    assertTrue(prefs.getIsDark())
    assertNull(prefs.getLanguageOverride())
    assertEquals(AppLanguage.RU, prefs.getLanguage())

    prefs.setThemePreference(ThemePreference.LIGHT)
    assertEquals(ThemePreference.LIGHT, prefs.getThemePreference())
    assertFalse(prefs.getIsDark())

    prefs.setLanguageOverride(AppLanguage.KK)
    assertEquals(AppLanguage.KK, prefs.getLanguageOverride())
    assertEquals(AppLanguage.KK, prefs.getLanguage())

    prefs.setThemePreference(ThemePreference.SYSTEM)
    prefs.setLanguageOverride(null)
    assertEquals(ThemePreference.SYSTEM, prefs.getThemePreference())
    assertTrue(prefs.getIsDark())
    assertNull(prefs.getLanguageOverride())
    assertEquals(AppLanguage.RU, prefs.getLanguage())
  }

  @Test
  fun viewModel_defaultsToSystemSettingsAndPreservesSystemLanguageAcrossSignIn() = runTest {
    val fakeRepo =
      FakeHamrohDataSource(
        adminRole = null,
        driverStatus = "approved",
        systemDark = true,
        systemLang = AppLanguage.RU,
      )
    val vm = HamrohViewModel(fakeRepo, aiService = FakeDriverAiDataSource())
    advanceUntilIdle()

    assertEquals(ThemePreference.SYSTEM, vm.uiState.value.themePreference)
    assertTrue(vm.uiState.value.isDark)
    assertNull(vm.uiState.value.languagePreference)
    assertEquals(AppLanguage.RU, vm.uiState.value.language)

    // Signing in when server profile defaults to "uz" must not override system language
    vm.switchAuthMode(AuthMode.LOGIN)
    vm.updateAuthPhone("901112233")
    vm.updateAuthPassword("secret123")
    vm.submitAuth()
    advanceUntilIdle()

    assertEquals(AppLanguage.RU, vm.uiState.value.language)
    assertNull(vm.uiState.value.languagePreference)

    // System changes propagate dynamically while in system mode
    vm.syncSystemTheme(false)
    vm.syncSystemLanguage(AppLanguage.KK)
    assertFalse(vm.uiState.value.isDark)
    assertEquals(AppLanguage.KK, vm.uiState.value.language)

    // Explicit overrides lock out system updates until reset to System
    vm.setThemePreference(ThemePreference.DARK)
    vm.setLanguagePreference(AppLanguage.UZ)
    vm.syncSystemTheme(false)
    vm.syncSystemLanguage(AppLanguage.RU)
    assertTrue(vm.uiState.value.isDark)
    assertEquals(AppLanguage.UZ, vm.uiState.value.language)

    // Returning to System resumes following system state
    vm.setThemePreference(ThemePreference.SYSTEM)
    vm.setLanguagePreference(null)
    assertFalse(vm.uiState.value.isDark)
    assertEquals(AppLanguage.RU, vm.uiState.value.language)
  }
}

private class FakeDriverAiDataSource : DriverAiDataSource {
  var shouldThrow: Boolean = false

  override suspend fun suggestWizardPriceAndNote(
    draft: WizardDraft,
    distanceKm: Int?,
    carInfo: String,
    language: AppLanguage,
  ): WizardAiSuggestion {
    if (shouldThrow) throw IllegalStateException("App Check xatosi")
    return WizardAiSuggestion(
      suggestedPricePerSeat = 65000,
      minPrice = 55000,
      maxPrice = 75000,
      suggestedNote = "Konditsioner bor, bagaj joyi mavjud.",
      rationale = "Masofa (~${distanceKm ?: 60} km) uchun maqbul narx.",
    )
  }

  override suspend fun rankPassengerRequests(
    requests: List<PassengerRequestItem>,
    preferredFromDist: String,
    preferredToDist: String,
    carInfo: String,
    language: AppLanguage,
  ): List<RequestPriorityHighlight> {
    if (shouldThrow) throw IllegalStateException("App Check xatosi")
    return listOf(
      RequestPriorityHighlight("req_2", "Top taklif", "Yuqori tushum va 2 o‘rin"),
    )
  }

  override suspend fun translateMessage(messageText: String, targetLanguage: AppLanguage): String {
    if (shouldThrow) throw IllegalStateException("App Check xatosi")
    return "Soat nechada yo‘lga chiqamiz?"
  }

  override suspend fun suggestChatReplies(
    route: String,
    bookingStatus: String,
    recentMessages: List<String>,
    targetLanguage: AppLanguage,
  ): List<String> {
    if (shouldThrow) throw IllegalStateException("App Check xatosi")
    return listOf("09:00 da chiqamiz", "Markazda ko‘rishamiz", "Tayyormisiz?")
  }

  override suspend fun streamDriverEarningsInsight(
    completedTrips: Int,
    grossEarningsSum: Int,
    commissionPaidOrDue: Int,
    netEarningsSum: Int,
    walletDebt: Int,
    topRoutesSummary: String,
    language: AppLanguage,
    onChunk: (String) -> Unit,
  ): String {
    if (shouldThrow) throw IllegalStateException("App Check xatosi")
    val txt = "Jami tushum 130 000 so‘m, komissiya qarzingiz yo‘q."
    onChunk(txt)
    return txt
  }
}

private class FakeHamrohDataSource(
  private val adminRole: String?,
  var mode: String? = "driver",
  var driverStatus: String? = null,
  var debtBalance: Int = 0,
  var systemDark: Boolean = false,
  var systemLang: AppLanguage = AppLanguage.UZ,
  var storedThemePref: ThemePreference = ThemePreference.SYSTEM,
  var storedLangOverride: AppLanguage? = null,
) : HamrohDataSource {
  var rideRequests: List<RideRequestDto> = emptyList()
  val myTrips: MutableList<TripDto> = mutableListOf()
  var myBookings: MutableList<BookingDto> = mutableListOf()
  var createdTripsCount: Int = 0
  var updatedTripsCount: Int = 0
  var lastCreatedAnswers: ListingAnswers? = null
  var lastOfferedRequestId: String? = null
  var lastStartedBookingId: String? = null
  var lastCompletedBookingId: String? = null
  var savedSnapshot: DriverDashboardSnapshot? = null
  var restoredSession: AuthSessionResult? = null
  var signOutCount: Int = 0
  var signUpModeRecorded: String? = null
  var driverRejectionReason: String? = null
  var lastUpgradedUserId: String? = null
  var acceptedBookingsCount: Int = 0

  override fun isServerConfigured(): Boolean = true
  override fun observeOnline(): Flow<Boolean> = flowOf(true)
  override fun getSystemDarkTheme(): Boolean = systemDark
  override fun getSystemLanguage(): AppLanguage = systemLang
  override suspend fun getSavedThemePreference(): ThemePreference = storedThemePref
  override suspend fun saveThemePreference(preference: ThemePreference) {
    storedThemePref = preference
  }
  override suspend fun getSavedDarkTheme(): Boolean =
    when (storedThemePref) {
      ThemePreference.SYSTEM -> systemDark
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }
  override suspend fun saveDarkTheme(isDark: Boolean) {
    storedThemePref = if (isDark) ThemePreference.DARK else ThemePreference.LIGHT
  }
  override suspend fun getSavedLanguageOverride(): AppLanguage? = storedLangOverride
  override suspend fun saveLanguageOverride(language: AppLanguage?, userId: String?) {
    storedLangOverride = language
  }
  override suspend fun getSavedLanguage(): AppLanguage = storedLangOverride ?: systemLang
  override suspend fun saveLanguage(language: AppLanguage, userId: String?) {
    storedLangOverride = language
  }
  override suspend fun getCachedDriverSnapshot(userId: String): DriverDashboardSnapshot? = savedSnapshot
  override suspend fun saveCachedDriverSnapshot(userId: String, snapshot: DriverDashboardSnapshot) {
    savedSnapshot = snapshot
  }

  override suspend fun signUp(phoneDigits9: String, password: String, fullName: String): RepoResult<AuthSessionResult> {
    // Mirrors HamrohRepository.ensureDriverModeAfterSignUp: a fresh DB profile defaults to 'passenger'.
    if (mode.isNullOrBlank() || mode == "passenger") {
      mode = "driver"
    }
    signUpModeRecorded = "driver"
    return RepoResult.Ok(
      AuthSessionResult(
        userId = "u_1",
        accessToken = "tok",
        profile = ProfileDto(id = "u_1", fullName = fullName, phone = "+998$phoneDigits9", mode = mode, adminRole = adminRole, driverStatus = driverStatus),
        wallet = WalletDto(userId = "u_1", bonusBalance = 25000, debtBalance = debtBalance),
        driverVerification = fetchMyDriverVerification("u_1"),
      )
    )
  }

  override suspend fun signIn(phoneDigits9: String, password: String): RepoResult<AuthSessionResult> =
    RepoResult.Ok(
      AuthSessionResult(
        userId = "u_1",
        accessToken = "tok",
        profile = ProfileDto(id = "u_1", fullName = "Haydovchi User", phone = "+998$phoneDigits9", mode = mode, adminRole = adminRole, driverStatus = driverStatus, carInfo = "Chevrolet Cobalt"),
        wallet = WalletDto(userId = "u_1", bonusBalance = 25000, debtBalance = debtBalance),
        driverVerification = fetchMyDriverVerification("u_1"),
      )
    )

  override suspend fun upgradePassengerToDriver(userId: String): RepoResult<AuthSessionResult> {
    lastUpgradedUserId = userId
    mode = "driver"
    return RepoResult.Ok(
      AuthSessionResult(
        userId = userId,
        accessToken = "tok",
        profile = ProfileDto(id = userId, fullName = "Haydovchi User", phone = "+998901112233", mode = "driver", adminRole = adminRole, driverStatus = driverStatus, carInfo = "Chevrolet Cobalt"),
        wallet = WalletDto(userId = userId, bonusBalance = 25000, debtBalance = debtBalance),
        driverVerification = fetchMyDriverVerification(userId),
      )
    )
  }

  override suspend fun restoreSession(): RepoResult<AuthSessionResult?> = RepoResult.Ok(restoredSession)
  override suspend fun signOut() {
    signOutCount++
  }
  override suspend fun fetchMyProfile(userId: String): ProfileDto? =
    ProfileDto(id = userId, fullName = "Haydovchi User", phone = "+998901112233", mode = mode, adminRole = adminRole, driverStatus = driverStatus, carInfo = "Chevrolet Cobalt")
  override suspend fun fetchWallet(userId: String): WalletDto? =
    WalletDto(userId = userId, bonusBalance = 25000, debtBalance = debtBalance)
  override suspend fun fetchGeoDistricts(): List<GeoDistrictDto> =
    listOf(
      GeoDistrictDto("1", "Kitob tumani", 1, "Qashqadaryo"),
      GeoDistrictDto("2", "Samarqand shahri", 2, "Samarqand"),
    )
  override suspend fun fetchAppSettings(): Pair<Double, Int> = 7.5 to 45000
  override suspend fun fetchPublicProfiles(userIds: List<String>): Map<String, PublicProfileDto> = emptyMap()
  override suspend fun fetchTrips(): List<TripDto> = emptyList()
  override suspend fun fetchTripSeatsTaken(tripIds: List<String>): Map<String, Int> = emptyMap()
  override suspend fun fetchRideRequests(): List<RideRequestDto> = rideRequests
  override suspend fun fetchMyTrips(userId: String): List<TripDto> = myTrips.toList()
  override suspend fun fetchMyRideRequests(userId: String): List<RideRequestDto> = emptyList()

  override suspend fun createTrip(userId: String, answers: ListingAnswers): RepoResult<TripDto> {
    createdTripsCount++
    lastCreatedAnswers = answers
    val dto =
      TripDto(
        id = "trip_$createdTripsCount",
        driverId = userId,
        fromRegion = answers.fromRegion,
        fromDistrict = answers.fromDistrict,
        toRegion = answers.toRegion,
        toDistrict = answers.toDistrict,
        tripDate = answers.tripDate,
        tripTime = answers.tripTime,
        departureCondition = answers.departureCondition,
        seats = answers.seats,
        pricePerSeat = answers.pricePerSeat,
        luggageOk = answers.luggageOk,
        fromPoint = answers.fromPoint,
        toPoint = answers.toPoint,
        note = answers.note,
        status = "active",
      )
    myTrips.add(0, dto)
    return RepoResult.Ok(dto)
  }

  override suspend fun updateTrip(tripId: String, answers: ListingAnswers): RepoResult<TripDto> {
    updatedTripsCount++
    val idx = myTrips.indexOfFirst { it.id == tripId }
    val updated =
      TripDto(
        id = tripId,
        driverId = "u_1",
        fromRegion = answers.fromRegion,
        fromDistrict = answers.fromDistrict,
        toRegion = answers.toRegion,
        toDistrict = answers.toDistrict,
        tripDate = answers.tripDate,
        tripTime = answers.tripTime,
        departureCondition = answers.departureCondition,
        seats = answers.seats,
        pricePerSeat = answers.pricePerSeat,
        luggageOk = answers.luggageOk,
        fromPoint = answers.fromPoint,
        toPoint = answers.toPoint,
        note = answers.note,
        status = "active",
      )
    if (idx >= 0) myTrips[idx] = updated
    return RepoResult.Ok(updated)
  }

  override suspend fun cancelTrip(tripId: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun createRideRequest(userId: String, answers: ListingAnswers): RepoResult<RideRequestDto> = RepoResult.Err("unused")
  override suspend fun updateRideRequest(requestId: String, answers: ListingAnswers): RepoResult<RideRequestDto> = RepoResult.Err("unused")
  override suspend fun cancelRideRequest(requestId: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun fetchMyBookings(userId: String): List<BookingDto> = myBookings.toList()
  override suspend fun createBookingFromTrip(tripId: String, passengers: Int): RepoResult<String> = RepoResult.Err("unused")

  override suspend fun createBookingFromRequest(requestId: String, tripId: String?): RepoResult<String> {
    lastOfferedRequestId = requestId
    val newId = "b_offer_$requestId"
    myBookings.add(
      BookingDto(
        id = newId,
        driverId = "u_1",
        passengerId = "pas_1",
        createdBy = "u_1",
        requestId = requestId,
        fromDistrict = "Kitob tumani",
        toDistrict = "Samarqand shahri",
        tripDate = Format.todayIso(),
        tripTime = "09:00",
        passengers = 2,
        finalPrice = 60000,
        status = "draft",
      )
    )
    return RepoResult.Ok(newId)
  }

  override suspend fun respondToBooking(bookingId: String, accept: Boolean): RepoResult<Unit> {
    if (accept) acceptedBookingsCount++
    return RepoResult.Ok(Unit)
  }
  override suspend fun cancelBooking(bookingId: String, reason: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun revealPassengerCode(bookingId: String): RepoResult<String> = RepoResult.Err("unused")

  override suspend fun startBooking(bookingId: String, code: String): RepoResult<Unit> {
    lastStartedBookingId = bookingId
    return RepoResult.Ok(Unit)
  }

  override suspend fun completeBookingWithCodes(bookingId: String, code: String): RepoResult<Unit> {
    lastCompletedBookingId = bookingId
    return RepoResult.Ok(Unit)
  }

  override suspend fun fetchBookingConfirmationState(bookingId: String): BookingConfirmationStateDto? = null
  override suspend fun fetchBookingContactPhone(bookingId: String): String = "+998901234567"
  override suspend fun fetchBookingVehicle(bookingId: String): String = "Chevrolet Cobalt"
  override suspend fun fetchBookingPlaces(bookingId: String): Pair<String, String> = "Markaz" to "Registon"
  override suspend fun fetchMessages(bookingId: String): List<MessageDto> = emptyList()
  override suspend fun sendTextMessage(bookingId: String, senderId: String, body: String): RepoResult<MessageDto> = RepoResult.Err("unused")
  override suspend fun sendPriceProposal(bookingId: String, senderId: String, proposedPrice: Int, body: String): RepoResult<MessageDto> = RepoResult.Err("unused")
  override suspend fun respondToProposal(messageId: String, accept: Boolean): RepoResult<Unit> = RepoResult.Ok(Unit)
  override fun observeBookingMessages(bookingId: String): Flow<MessageDto> = flowOf()
  override suspend fun fetchMyDriverVerification(userId: String): DriverVerificationDto? =
    driverStatus?.let {
      DriverVerificationDto(
        id = "dv_1",
        userId = userId,
        status = it,
        rejectionReason = driverRejectionReason,
      )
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
  ): RepoResult<Unit> = RepoResult.Err("unused")
  override suspend fun fetchNotifications(userId: String): List<RemoteNotificationItem> = emptyList()
  override suspend fun markNotificationRead(notifId: String) = Unit
  override suspend fun markAllNotificationsRead(userId: String) = Unit
  override suspend fun submitReview(bookingId: String, targetUserId: String, stars: Int, criteria: List<String>, comment: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun submitComplaint(bookingId: String, category: String, description: String): RepoResult<Unit> = RepoResult.Ok(Unit)
  override suspend fun fetchLegalDocumentsOrNull(): List<LegalDocumentVersion>? = null
  override suspend fun fetchMyLegalAcceptancesOrNull(userId: String): List<LegalAcceptanceRecord>? = null
  override suspend fun fetchPendingLegalDocumentsOrNull(): List<LegalDocumentVersion>? = null
  override suspend fun recordLegalAcceptanceOrFallback(
    userId: String,
    document: LegalDocumentVersion,
    kind: AcceptanceKind,
    method: AcceptanceMethod,
    granted: Boolean,
  ): Boolean = false
  override suspend fun getLocalOptionalConsent(userId: String): Boolean? = null
  override suspend fun setLocalOptionalConsent(userId: String, granted: Boolean) = Unit
  override suspend fun getLocalAcceptedLegalVersion(userId: String): String? = null
  override suspend fun setLocalAcceptedLegalVersion(userId: String, version: String) = Unit
}
