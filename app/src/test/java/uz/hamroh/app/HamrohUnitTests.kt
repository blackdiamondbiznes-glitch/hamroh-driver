package uz.hamroh.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.hamroh.app.ai.AiFallbackExecutor
import uz.hamroh.app.ai.AiModelCaller
import uz.hamroh.app.ai.AiServiceException
import uz.hamroh.app.ai.DEFAULT_AI_ERROR_UZ
import uz.hamroh.app.data.HamrohLegalContent
import uz.hamroh.app.data.HamrohLegalRepository
import uz.hamroh.app.data.model.BookingDto
import uz.hamroh.app.data.model.GeoDistrictDto
import uz.hamroh.app.data.model.MessageDto
import uz.hamroh.app.data.model.NotificationItem as RemoteNotificationItem
import uz.hamroh.app.data.model.ProfileDto
import uz.hamroh.app.data.model.PublicProfileDto
import uz.hamroh.app.data.model.TripDto
import uz.hamroh.app.data.model.toUi
import uz.hamroh.app.domain.AdminLogic
import uz.hamroh.app.domain.AdminRole
import uz.hamroh.app.domain.AuthHelpers
import uz.hamroh.app.domain.DriverAnalytics
import uz.hamroh.app.domain.Geo
import uz.hamroh.app.domain.HomeSearch
import uz.hamroh.app.domain.ListingFlow
import uz.hamroh.app.domain.UzbekistanGeoCoords
import uz.hamroh.app.model.AdminPage
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.AppMode
import uz.hamroh.app.model.AuthErrorCode
import uz.hamroh.app.model.BookingItem
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.SortOption
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.WizardDraft
import uz.hamroh.app.model.WizardTimeMode

class HamrohUnitTests {

  @Test
  fun phoneToEmail_formatsCanonicalPhoneEmail() {
    assertEquals("998901234567@phone.hamroh.uz", AuthHelpers.phoneToEmail("901234567"))
    assertEquals("998901234567@phone.hamroh.uz", AuthHelpers.phoneToEmail("+998 90 123-45-67"))
  }

  @Test
  fun mapAuthError_mapsGoTrueCodesToExistingErrorCodes() {
    assertEquals(
      AuthErrorCode.INVALID_CREDENTIALS,
      AuthHelpers.mapAuthError("invalid_credentials", "Invalid login credentials", 400),
    )
    assertEquals(
      AuthErrorCode.ALREADY_REGISTERED,
      AuthHelpers.mapAuthError("user_already_exists", "User already registered", 422),
    )
    assertEquals(
      AuthErrorCode.SHORT_PASSWORD,
      AuthHelpers.mapAuthError("weak_password", "Password should be at least 6 characters", 422),
    )
  }

  @Test
  fun wizardDraftToListingAnswers_mapsDateOnlyAndLuggage() {
    val draft =
      WizardDraft(
        fromReg = "Qashqadaryo",
        fromDist = "Kitob tumani",
        toReg = "Samarqand",
        toDist = "Samarqand shahri",
        dateISO = "2026-12-10",
        timeMode = WizardTimeMode.DATE_ONLY,
        time = "09:30",
        seats = 3,
        price = 70000,
        luggage = "Bagaj yo‘q",
        pickup = "Markaz",
        dropoff = "Registon",
      )
    val answers = ListingFlow.wizardDraftToListingAnswers(draft, AppMode.DRIVER)
    assertTrue(answers.isDriver)
    assertEquals("date_only", answers.departureCondition)
    assertNull(answers.tripTime)
    assertEquals("none", answers.luggage)
    assertFalse(answers.luggageOk)
    assertEquals(210000, answers.offeredTotalPrice)
  }

  @Test
  fun adminLogic_enforcesRbacAndDebugGating() {
    val financePages = AdminLogic.visibleAdminPages(AdminRole.FINANCE, isDebug = true)
    assertEquals(listOf(AdminPage.PANEL, AdminPage.FINANCE), financePages)

    val releaseSuperPages = AdminLogic.visibleAdminPages(AdminRole.SUPER_ADMIN, isDebug = false)
    assertFalse(AdminPage.LAB in releaseSuperPages)
    assertTrue(AdminPage.SETTINGS in releaseSuperPages)

    val debugSuperPages = AdminLogic.visibleAdminPages(AdminRole.SUPER_ADMIN, isDebug = true)
    assertTrue(AdminPage.LAB in debugSuperPages)

    assertEquals(emptyList<AdminPage>(), AdminLogic.visibleAdminPages(AdminRole.NONE, isDebug = true))
  }

  @Test
  fun geoGroupDistricts_groupsAndDeduplicatesOrderedRegions() {
    val rows =
      listOf(
        GeoDistrictDto(id = "2", name = "Kitob tumani", regionId = 2, regionName = "Qashqadaryo"),
        GeoDistrictDto(id = "1", name = "Samarqand shahri", regionId = 1, regionName = "Samarqand"),
        GeoDistrictDto(id = "3", name = "Qarshi shahri", regionId = 2, regionName = "Qashqadaryo"),
      )
    val grouped = Geo.groupDistricts(rows)
    assertEquals(listOf("Samarqand", "Qashqadaryo"), grouped.keys.toList())
    assertEquals(listOf("Kitob tumani", "Qarshi shahri"), grouped["Qashqadaryo"])
  }

  @Test
  fun dtoMappers_mapTripBookingProposalMessageAndNotification() {
    val trip =
      TripDto(
        id = "trip_1",
        driverId = "drv_1",
        fromRegion = "Qashqadaryo",
        fromDistrict = "Kitob tumani",
        toRegion = "Samarqand",
        toDistrict = "Samarqand shahri",
        tripDate = "2026-12-10",
        tripTime = "09:30:00",
        seats = 4,
        pricePerSeat = 65000,
        luggageOk = true,
      ).toUi(
        profile = PublicProfileDto(id = "drv_1", fullName = "Sardor Aliyev", ratingAvg = 4.9, ratingCount = 12, carInfo = "Cobalt"),
        takenSeats = 1,
      )
    assertEquals("09:30", trip.time)
    assertEquals(930, trip.sort)
    assertEquals("SA", trip.init)
    assertEquals(1, trip.taken)

    val booking =
      BookingDto(
        id = "b_1",
        driverId = "drv_1",
        passengerId = "pas_1",
        createdBy = "pas_1",
        fromDistrict = "Kitob tumani",
        toDistrict = "Samarqand shahri",
        tripDate = "2026-12-10",
        tripTime = "09:30",
        passengers = 2,
        pricePerSeat = 65000,
        status = "draft",
      ).toUi(
        currentUserId = "drv_1",
        counterpartyProfile = PublicProfileDto(id = "pas_1", fullName = "Kamola"),
        tripInfo = null,
        requestInfo = null,
      )
    assertTrue(booking.isIncomingDraft)
    assertEquals("Haydovchi", booking.role)
    assertEquals("Kutilmoqda", booking.status)

    val proposalMsg =
      MessageDto(
        id = "m_1",
        bookingId = "b_1",
        senderId = "pas_1",
        body = "60 000 so‘mga boramizmi?",
        kind = "proposal",
        proposedPrice = 60000,
        proposalStatus = "pending",
        createdAt = "2026-12-08T10:15:00Z",
      ).toUi(currentUserId = "drv_1")
    assertFalse(proposalMsg.fromMe)
    assertEquals("proposal", proposalMsg.kind)
    assertEquals(60000, proposalMsg.proposedPrice)
    assertEquals("pending", proposalMsg.proposalStatus)

    val notif =
      RemoteNotificationItem(
        id = "n_1",
        userId = "drv_1",
        iconName = "chat",
        title = "Yangi xabar",
        body = "Narx taklifi keldi",
        targetTab = "MESSAGES",
        read = false,
        createdAt = "2026-12-08T10:15:00Z",
      ).toUi()
    assertEquals(UserTab.MESSAGES, notif.targetTab)
  }

  @Test
  fun homeSearch_filtersAvailableSeatsAndSorts() {
    val t1 =
      TripDto("1", "d1", "R1", "Kitob", "R2", "Samarqand", "2026-12-10", "10:00", "scheduled", 4, 80000)
        .toUi(PublicProfileDto("d1", "A", 4.5, 5), 1)
    val t2 =
      TripDto("2", "d2", "R1", "Kitob", "R2", "Samarqand", "2026-12-10", "08:00", "scheduled", 2, 55000)
        .toUi(PublicProfileDto("d2", "B", 4.9, 9), 1)

    val res1 = HomeSearch.filterAndSortTrips(listOf(t1, t2), "Kitob", "Samarqand", "2026-12-10", 2, SortOption.CHEAPEST)
    assertEquals(listOf("1"), res1.map { it.id })

    val res2 = HomeSearch.filterAndSortTrips(listOf(t1, t2), "Kitob", "Samarqand", "2026-12-10", 1, SortOption.EARLIEST)
    assertEquals(listOf("2", "1"), res2.map { it.id })
  }

  @Test
  fun legalRepo_blocksDraftActivationWhenPlaceholdersExist() {
    val repo = HamrohLegalRepository { 1_765_152_000_000L }
    val docs = repo.initialDocuments()
    val termsDraft = docs.first { it.type == LegalDocType.TERMS_OF_SERVICE }
    assertTrue(HamrohLegalContent.containsUnresolvedPlaceholders(termsDraft.fullText))
    val (reviewRes, _, _) = repo.markDocumentReviewed(AdminRole.SUPER_ADMIN, termsDraft.id, docs, repo.initialAuditLogs())
    assertFalse(reviewRes.ok)
  }

  @Test
  fun normalizeTime24_acceptsSingleDigitHourAndRejectsOutOfRange() {
    assertEquals("09:30", uz.hamroh.app.domain.InputFormat.normalizeTime24("9:30"))
    assertEquals("09:30", uz.hamroh.app.domain.InputFormat.normalizeTime24("930"))
    assertEquals("23:59", uz.hamroh.app.domain.InputFormat.normalizeTime24("23:59"))
    assertEquals("", uz.hamroh.app.domain.InputFormat.normalizeTime24("99:99"))
    assertEquals("", uz.hamroh.app.domain.InputFormat.normalizeTime24("25:00"))
    assertEquals("", uz.hamroh.app.domain.InputFormat.normalizeTime24("12:60"))
  }

  @Test
  fun listingFlow_validatesRegionPastDateAndFullDraft() {
    val valid =
      WizardDraft(
        fromReg = "Qashqadaryo",
        fromDist = "Kitob tumani",
        toReg = "Samarqand",
        toDist = "Samarqand shahri",
        dateISO = "2026-12-10",
        time = "9:30",
        seats = 2,
        price = 50000,
      )
    assertNull(ListingFlow.validateAll(valid, todayIso = "2026-12-09"))
    assertTrue(ListingFlow.validateStep(1, valid.copy(fromReg = ""), todayIso = "2026-12-09") != null)
    assertTrue(ListingFlow.validateStep(2, valid.copy(dateISO = "2026-12-08"), todayIso = "2026-12-09") != null)
    assertTrue(ListingFlow.validateStep(2, valid.copy(time = "99:99"), todayIso = "2026-12-09") != null)
    assertTrue(ListingFlow.validateStep(3, valid.copy(price = 500), todayIso = "2026-12-09") != null)
  }

  @Test
  fun homeSearch_excludesOwnTripsAndRequests() {
    val ownTrip =
      TripDto("1", "me", "R1", "Kitob", "R2", "Samarqand", "2026-12-10", "08:00", "scheduled", 4, 60000)
        .toUi(PublicProfileDto("me", "Me", 5.0, 1), 0)
    val otherTrip =
      TripDto("2", "other", "R1", "Kitob", "R2", "Samarqand", "2026-12-10", "09:00", "scheduled", 4, 60000)
        .toUi(PublicProfileDto("other", "Other", 4.8, 3), 0)

    val filtered =
      HomeSearch.filterAndSortTrips(
        trips = listOf(ownTrip, otherTrip),
        fromDist = "Kitob",
        toDist = "Samarqand",
        dateISO = "2026-12-10",
        party = 1,
        sortBy = SortOption.EARLIEST,
        currentUserId = "me",
      )
    assertEquals(listOf("2"), filtered.map { it.id })

    val ownReq =
      uz.hamroh.app.model.PassengerRequestItem(
        id = "r1",
        passengerId = "me",
        passengerName = "Me",
        rating = 5.0,
        reviewCount = 0,
        route = "Kitob → Samarqand",
        dateLabel = "10-dekabr",
        time = "09:00",
        party = 1,
        totalPrice = 50000,
        luggage = "Kichik bagaj",
      )
    val otherReq = ownReq.copy(id = "r2", passengerId = "other", passengerName = "Other")
    val filteredReqs = HomeSearch.filterPassengerRequests(listOf(ownReq, otherReq), "Kitob", "Samarqand", currentUserId = "me")
    assertEquals(listOf("r2"), filteredReqs.map { it.id })
  }

  @Test
  fun geoDistrictDto_decodesNumericIdAndCoercesNullDefaults() {
    val apiJson = uz.hamroh.app.data.remote.SupabaseApi().json
    val geoRaw = """[{"id":101,"name":"Kitob tumani","region_id":"2","region_name":"Qashqadaryo"}]"""
    val districts = apiJson.decodeFromString<List<GeoDistrictDto>>(geoRaw)
    assertEquals(1, districts.size)
    assertEquals("101", districts.first().id)
    assertEquals(2, districts.first().regionId)
    assertEquals("Qashqadaryo", districts.first().regionName)

    val tripRaw = """[{"id":"t1","driver_id":"d1","from_region":"R1","from_district":"Kitob","to_region":"R2","to_district":"Samarqand","trip_date":"2026-12-10","luggage_ok":null,"seats":2,"price_per_seat":50000}]"""
    val trips = apiJson.decodeFromString<List<TripDto>>(tripRaw)
    assertEquals(1, trips.size)
    assertTrue(trips.first().luggageOk)
  }

  @Test
  fun uzbekistanGeoCoords_resolvesDistrictsAndDistanceKm() {
    val kitob = UzbekistanGeoCoords.resolve("Qashqadaryo", "Kitob tumani")
    val sam = UzbekistanGeoCoords.resolve("Samarqand", "Samarqand shahri")
    val dist = UzbekistanGeoCoords.distanceKm(kitob, sam)
    assertTrue("Expected Kitob-Samarqand ~55-70 km, got $dist", dist in 45..80)

    val (routeFrom, routeTo) = UzbekistanGeoCoords.resolveRoute("Toshkent shahri → Buxoro shahri")
    val longDist = UzbekistanGeoCoords.distanceKm(routeFrom, routeTo)
    assertTrue("Expected Tashkent-Bukhara > 400 km, got $longDist", longDist > 400)
  }

  @Test
  fun driverAnalytics_computesGrossCommissionNetAndBuckets() {
    val bookings =
      listOf(
        BookingItem("1", "Haydovchi", route = "Kitob → Samarqand", date = "9-dek", time = "09:00", party = 2, price = 100000, status = "Yakunlandi", rawStatus = "completed"),
        BookingItem("2", "Haydovchi", route = "Kitob → Samarqand", date = "10-dek", time = "10:00", party = 1, price = 60000, status = "Yakunlandi", rawStatus = "completed"),
        BookingItem("3", "Haydovchi", route = "Toshkent → Samarqand", date = "10-dek", time = "12:00", party = 1, price = 80000, status = "Safarda", rawStatus = "in_progress"),
        BookingItem("4", "Haydovchi", route = "Toshkent → Samarqand", date = "10-dek", time = "14:00", party = 1, price = 50000, status = "Bekor", rawStatus = "cancelled"),
      )
    val summary = DriverAnalytics.compute(bookings, commissionPercent = 10.0)
    assertEquals(2, summary.completedCount)
    assertEquals(1, summary.activeCount)
    assertEquals(160000, summary.grossEarningsSum)
    assertEquals(16000, summary.estimatedCommissionSum)
    assertEquals(144000, summary.netEarningsSum)
    assertEquals(80000, summary.averageTripFare)
    assertEquals(67, summary.completionRatePercent)
    assertEquals(2, summary.buckets.size)
  }

  @Test
  fun geoPickDefaultRoute_prefersDistinctIntercityRegions() {
    val map =
      linkedMapOf(
        "Andijon" to listOf("Andijon shahri", "Andijon tumani", "Asaka tumani"),
        "Buxoro" to listOf("Buxoro shahri", "G‘ijduvon tumani"),
      )
    val route = Geo.pickDefaultRoute(map)!!
    assertEquals("Andijon", route.first.first)
    assertEquals("Buxoro", route.second.first)
    assertFalse(
      uz.hamroh.app.domain.InputFormat.shortDistrict(route.first.second) ==
        uz.hamroh.app.domain.InputFormat.shortDistrict(route.second.second)
    )
  }

  @Test
  fun formatHelpers_handleZeroNullAndExtremeValuesSafely() {
    assertEquals("0", uz.hamroh.app.domain.Format.formatNumberSpaced(0))
    assertEquals("0", uz.hamroh.app.domain.Format.formatNumberSpaced(0L))
    assertTrue(uz.hamroh.app.domain.Format.formatNumberSpaced(Int.MIN_VALUE.toLong()).startsWith("-"))
    assertEquals("0 so‘m", uz.hamroh.app.domain.Format.formatSumOrZero(null))
    assertEquals("0 so‘m", uz.hamroh.app.domain.Format.formatSumOrZero(0))
    assertEquals("0 so‘m", uz.hamroh.app.domain.Format.formatSumOrZero(-500))
    assertEquals("25 000 so‘m", uz.hamroh.app.domain.Format.formatSumOrZero(25000))
  }

  @Test
  fun appLanguageAndThemePreference_mapLocaleTagsAndCodesSafely() {
    assertEquals(AppLanguage.RU, AppLanguage.fromLocaleTagOrNull("ru"))
    assertEquals(AppLanguage.RU, AppLanguage.fromLocaleTagOrNull("ru-RU"))
    assertEquals(AppLanguage.KK, AppLanguage.fromLocaleTagOrNull("kk"))
    assertEquals(AppLanguage.KK, AppLanguage.fromLocaleTagOrNull("kaa-UZ"))
    assertEquals(AppLanguage.UZ, AppLanguage.fromLocaleTagOrNull("uz_Latn"))
    assertNull(AppLanguage.fromLocaleTagOrNull("en-US"))

    assertEquals(ThemePreference.SYSTEM, ThemePreference.fromCode(null))
    assertEquals(ThemePreference.SYSTEM, ThemePreference.fromCode("unknown"))
    assertEquals(ThemePreference.LIGHT, ThemePreference.fromCode("light"))
    assertEquals(ThemePreference.DARK, ThemePreference.fromCode("DARK"))
  }

  @Test
  fun roleCheck_allowsOnlyDriverProfilesAndRejectsPassengerAdminNull() {
    assertTrue(
      uz.hamroh.app.viewmodel.isAllowedDriverProfile(
        ProfileDto(id = "d1", fullName = "Ali", phone = "+998901112233", mode = "driver", adminRole = null)
      )
    )
    assertTrue(
      uz.hamroh.app.viewmodel.isAllowedDriverProfile(
        ProfileDto(id = "d2", fullName = "Vali", phone = "+998901112234", mode = " DRIVER ", adminRole = "none")
      )
    )
    assertFalse(
      uz.hamroh.app.viewmodel.isAllowedDriverProfile(
        ProfileDto(id = "p1", fullName = "Pas", phone = "+998901112235", mode = "passenger", adminRole = null)
      )
    )
    assertFalse(
      uz.hamroh.app.viewmodel.isAllowedDriverProfile(
        ProfileDto(id = "a1", fullName = "Adm", phone = "+998901112236", mode = "admin", adminRole = "super_admin")
      )
    )
    assertFalse(
      uz.hamroh.app.viewmodel.isAllowedDriverProfile(
        ProfileDto(id = "a2", fullName = "Mod", phone = "+998901112237", mode = "driver", adminRole = "moderator")
      )
    )
    assertFalse(
      uz.hamroh.app.viewmodel.isAllowedDriverProfile(
        ProfileDto(id = "n1", fullName = "NoMode", phone = "+998901112238", mode = null)
      )
    )
    assertFalse(uz.hamroh.app.viewmodel.isAllowedDriverProfile(null))

    // First sign-up treats empty/null mode as driver, while still blocking passenger/admin modes
    assertTrue(
      uz.hamroh.app.viewmodel.isAllowedDriverSignUpProfile(
        ProfileDto(id = "s1", fullName = "New", phone = "+998901112239", mode = null)
      )
    )
    assertTrue(
      uz.hamroh.app.viewmodel.isAllowedDriverSignUpProfile(
        ProfileDto(id = "s2", fullName = "New", phone = "+998901112239", mode = "")
      )
    )
    assertFalse(
      uz.hamroh.app.viewmodel.isAllowedDriverSignUpProfile(
        ProfileDto(id = "s3", fullName = "Pas", phone = "+998901112239", mode = "passenger")
      )
    )
    assertFalse(
      uz.hamroh.app.viewmodel.isAllowedDriverSignUpProfile(
        ProfileDto(id = "s4", fullName = "Adm", phone = "+998901112239", mode = null, adminRole = "super_admin")
      )
    )

    // Passenger mode is classified separately from denied admin/unknown modes
    assertEquals(
      uz.hamroh.app.viewmodel.ProfileModeAccess.PASSENGER,
      uz.hamroh.app.viewmodel.classifyProfileMode(
        ProfileDto(id = "p2", fullName = "Pas", phone = "+998901112235", mode = "passenger", adminRole = null)
      ),
    )
    assertEquals(
      uz.hamroh.app.viewmodel.ProfileModeAccess.DENIED,
      uz.hamroh.app.viewmodel.classifyProfileMode(
        ProfileDto(id = "a3", fullName = "Adm", phone = "+998901112236", mode = "passenger", adminRole = "moderator")
      ),
    )
  }

  @Test
  fun driverVerificationResolution_gatesOnVerificationTableAndSurfacesMessages() {
    val missing = uz.hamroh.app.viewmodel.resolveDriverVerification(null, debt = 0)
    assertEquals(uz.hamroh.app.model.DriverVerifState.UNVERIFIED, missing.first)
    assertTrue(
      uz.hamroh.app.viewmodel.driverActionBlockMessage(missing.first, 0, missing.second)
        ?.contains("tasdiqlanmagan") == true
    )

    val pending =
      uz.hamroh.app.viewmodel.resolveDriverVerification(
        uz.hamroh.app.data.model.DriverVerificationDto(id = "dv1", userId = "u1", status = "pending"),
        debt = 0,
      )
    assertEquals(uz.hamroh.app.model.DriverVerifState.PENDING, pending.first)
    assertEquals(
      "Hujjatlaringiz tekshirilmoqda",
      uz.hamroh.app.viewmodel.driverActionBlockMessage(pending.first, 0, pending.second),
    )

    val rejected =
      uz.hamroh.app.viewmodel.resolveDriverVerification(
        uz.hamroh.app.data.model.DriverVerificationDto(
          id = "dv2",
          userId = "u1",
          status = "rejected",
          rejectionReason = "Guvohnoma surati xira",
        ),
        debt = 0,
      )
    assertEquals(uz.hamroh.app.model.DriverVerifState.REJECTED, rejected.first)
    assertEquals("Guvohnoma surati xira", rejected.second)
    assertTrue(
      uz.hamroh.app.viewmodel.driverActionBlockMessage(rejected.first, 0, rejected.second)
        ?.contains("Guvohnoma surati xira") == true
    )

    val approved =
      uz.hamroh.app.viewmodel.resolveDriverVerification(
        uz.hamroh.app.data.model.DriverVerificationDto(id = "dv3", userId = "u1", status = "approved"),
        debt = 0,
      )
    assertEquals(uz.hamroh.app.model.DriverVerifState.APPROVED, approved.first)
    assertNull(uz.hamroh.app.viewmodel.driverActionBlockMessage(approved.first, 0, approved.second))

    val approvedWithDebt =
      uz.hamroh.app.viewmodel.resolveDriverVerification(
        uz.hamroh.app.data.model.DriverVerificationDto(id = "dv4", userId = "u1", status = "approved"),
        debt = 15000,
      )
    assertEquals(uz.hamroh.app.model.DriverVerifState.DEBT, approvedWithDebt.first)
    assertTrue(
      uz.hamroh.app.viewmodel.driverActionBlockMessage(approvedWithDebt.first, 15000, approvedWithDebt.second)
        ?.contains("Komissiya qarzi") == true
    )
  }

  @Test
  fun bookingsSelectColumns_andSchemaMapping_useRealReadableColumns() {
    val cols = uz.hamroh.app.data.repository.BOOKINGS_SELECT_COLUMNS.split(",").map { it.trim() }
    val expected =
      listOf(
        "id",
        "trip_id",
        "request_id",
        "driver_id",
        "passenger_id",
        "created_by",
        "from_district",
        "to_district",
        "trip_date",
        "trip_time",
        "passengers",
        "final_price",
        "status",
        "payment_method",
        "created_at",
      )
    assertEquals(expected, cols)
    assertFalse("*" in cols)
    val forbidden =
      setOf(
        "ride_request_id",
        "initiated_by",
        "price_per_seat",
        "driver_confirmed",
        "passenger_confirmed",
        "from_point",
        "to_point",
        "start_code",
        "complete_code",
      )
    assertTrue(cols.none { it in forbidden })

    val apiJson = uz.hamroh.app.data.remote.SupabaseApi().json
    val profile =
      apiJson.decodeFromString<ProfileDto>("""{"id":"u1","full_name":"Ali","mode":"driver"}""")
    assertEquals("driver", profile.mode)

    val bookingJson =
      """[{"id":"b1","trip_id":"t1","request_id":"r1","driver_id":"d1","passenger_id":"p1","created_by":"p1","from_district":"Kitob","to_district":"Samarqand","trip_date":"2026-12-10","trip_time":"09:30","passengers":2,"final_price":120000,"status":"draft","payment_method":"cash","created_at":"2026-12-08T10:00:00Z"}]"""
    val bookings = apiJson.decodeFromString<List<BookingDto>>(bookingJson)
    assertEquals(1, bookings.size)
    val b = bookings.first()
    assertEquals("r1", b.requestId)
    assertEquals("p1", b.createdBy)
    assertEquals(120000, b.finalPrice)
    assertNull(b.pricePerSeat)
    assertNull(b.driverConfirmed)
    assertNull(b.passengerConfirmed)
    val ui = b.toUi("d1", PublicProfileDto("p1", "Pas"), null, null)
    assertTrue(ui.isIncomingDraft)
    // final_price is the total; the UI shows the per-seat price.
    assertEquals(60000, ui.price)
  }

  @Test
  fun aiFallbackExecutor_retriesFlashLiteStreamThenUnaryAndSurfacesShortUzbekError() = runBlocking {
    val executor =
      AiFallbackExecutor(
        primaryTimeoutMs = 1_000L,
        fallbackStreamTimeoutMs = 1_000L,
        fallbackUnaryTimeoutMs = 1_000L,
        logWarning = { _, _ -> },
        logError = { _, _ -> },
      )

    // 1. Primary stream succeeds -> fallback is never called
    var fallbackTouched = false
    val primarySuccess =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flowOf("Salom ", "haydovchi")
        override suspend fun generate(prompt: String): String = error("Should not call unary")
      }
    val untouchedFallback =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flow {
          fallbackTouched = true
          emit("unexpected")
        }
        override suspend fun generate(prompt: String): String {
          fallbackTouched = true
          return "unexpected"
        }
      }
    val deltas1 = mutableListOf<String>()
    val res1 = executor.execute(primarySuccess, untouchedFallback, "test") { deltas1 += it }
    assertEquals("Salom haydovchi", res1)
    assertEquals(listOf("Salom ", "Salom haydovchi"), deltas1)
    assertFalse(fallbackTouched)

    // 2. Primary HTTP 400 / streaming failure -> fallback stream (gemini-3.5-flash-lite) succeeds
    val failingPrimary =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flow {
          throw IllegalStateException("HTTP 400: generateContentStream unsupported for model")
        }
        override suspend fun generate(prompt: String): String = error("unused")
      }
    var unaryCalled2 = false
    val streamingFallback =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flowOf("Zaxira ", "oqim")
        override suspend fun generate(prompt: String): String {
          unaryCalled2 = true
          return "unary"
        }
      }
    val res2 = executor.execute(failingPrimary, streamingFallback, "test")
    assertEquals("Zaxira oqim", res2)
    assertFalse(unaryCalled2)

    // 3. Both streams fail -> unary generateContent succeeds and emits delta
    val unaryOnlyFallback =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flow {
          throw RuntimeException("Streaming failed 404 model not found")
        }
        override suspend fun generate(prompt: String): String = "Oddiy javob"
      }
    val deltas3 = mutableListOf<String>()
    val res3 = executor.execute(failingPrimary, unaryOnlyFallback, "test") { deltas3 += it }
    assertEquals("Oddiy javob", res3)
    assertEquals(listOf("Oddiy javob"), deltas3)

    // 4. All attempts fail -> throws AiServiceException with short Uzbek message
    val completelyFailingFallback =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flow { throw RuntimeException("stream fail") }
        override suspend fun generate(prompt: String): String = throw RuntimeException("unary fail")
      }
    var caught: AiServiceException? = null
    try {
      executor.execute(failingPrimary, completelyFailingFallback, "test")
    } catch (e: AiServiceException) {
      caught = e
    }
    assertEquals(DEFAULT_AI_ERROR_UZ, caught?.message)

    // 5. Coroutine cancellation propagates immediately without falling back
    var cancelFallbackCalled = false
    val cancellingPrimary =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flow { throw CancellationException("cancelled") }
        override suspend fun generate(prompt: String): String = ""
      }
    val spyFallback =
      object : AiModelCaller {
        override fun stream(prompt: String): Flow<String> = flow {
          cancelFallbackCalled = true
          emit("no")
        }
        override suspend fun generate(prompt: String): String {
          cancelFallbackCalled = true
          return "no"
        }
      }
    var cancelled = false
    try {
      executor.execute(cancellingPrimary, spyFallback, "test")
    } catch (_: CancellationException) {
      cancelled = true
    }
    assertTrue(cancelled)
    assertFalse(cancelFallbackCalled)

    // Technical error strings are mapped to short Uzbek fallback for users
    assertEquals(
      DEFAULT_AI_ERROR_UZ,
      uz.hamroh.app.viewmodel.formatAiUserError(RuntimeException("HTTP 400 Bad Request from Gemini backend")),
    )
    assertEquals(
      "App Check xatosi",
      uz.hamroh.app.viewmodel.formatAiUserError(IllegalStateException("App Check xatosi")),
    )
  }

  private fun validForm() =
    uz.hamroh.app.viewmodel.DriverVerificationForm(
      docType = uz.hamroh.app.viewmodel.DriverDocType.PASSPORT,
      carModel = "Chevrolet Cobalt",
      carColor = "Oq",
      carPlate = "70 A 452 BA",
      licenseNumber = "aa 1234567",
      pinfl = "31501900123456",
      drivingLicense = "ab123456",
      registrationCert = "TA 123456",
      vin = "1m8gdm9axkp042788",
    )

  @Test
  fun driverDocTypes_matchDatabaseCheckConstraintAndUzbekLabels() {
    val types = uz.hamroh.app.viewmodel.DriverDocType.entries
    assertEquals(listOf("id_card", "passport"), types.map { it.dbValue })
    assertEquals(listOf("ID karta", "Pasport"), types.map { it.label })
  }

  @Test
  fun vinValidation_matchesDatabaseRules() {
    assertTrue(uz.hamroh.app.viewmodel.isValidVin("1M8GDM9AXKP042788"))
    assertTrue(uz.hamroh.app.viewmodel.isValidVin("1m8g-dm9a xkp042788"))
    assertFalse(uz.hamroh.app.viewmodel.isValidVin("1M8GDM9A1KP042788")) // wrong check digit
    assertFalse(uz.hamroh.app.viewmodel.isValidVin("1M8GDM9AXKP04278")) // 16 chars
    assertFalse(uz.hamroh.app.viewmodel.isValidVin("1M8GDM9AXKP04278O")) // letter O is forbidden
    assertFalse(uz.hamroh.app.viewmodel.isValidVin(""))
  }

  @Test
  fun driverVerificationForm_acceptsValidInputAndRequiresVin() {
    assertNull(uz.hamroh.app.viewmodel.validateDriverVerificationForm(validForm()))
    val noVin = uz.hamroh.app.viewmodel.validateDriverVerificationForm(validForm().copy(vin = ""))
    assertEquals("VIN raqamini kiriting.", noVin)
    assertTrue(
      uz.hamroh.app.viewmodel.validateDriverVerificationForm(validForm().copy(vin = "1M8GDM9A1KP042788"))
        ?.startsWith("VIN") == true
    )
  }

  @Test
  fun driverVerificationForm_rejectsMalformedDocuments() {
    val v = ::validForm
    assertTrue(uz.hamroh.app.viewmodel.validateDriverVerificationForm(v().copy(licenseNumber = "A1234567")) != null)
    assertTrue(uz.hamroh.app.viewmodel.validateDriverVerificationForm(v().copy(pinfl = "123")) != null)
    assertTrue(uz.hamroh.app.viewmodel.validateDriverVerificationForm(v().copy(drivingLicense = "AB12345")) != null)
    assertTrue(uz.hamroh.app.viewmodel.validateDriverVerificationForm(v().copy(registrationCert = "")) != null)
    assertTrue(uz.hamroh.app.viewmodel.validateDriverVerificationForm(v().copy(carModel = " ")) != null)
    assertTrue(uz.hamroh.app.viewmodel.validateDriverVerificationForm(v().copy(carPlate = "")) != null)
  }

  @Test
  fun driverVerificationInsert_usesRealColumnNamesOnly() {
    val body =
      uz.hamroh.app.data.repository.buildDriverVerificationInsert(
        userId = "u1",
        carModel = "Cobalt",
        carColor = "Oq",
        carPlate = "70 A 452 BA",
        licenseNumber = "AA1234567",
        docType = "passport",
        pinfl = "31501900123456",
        drivingLicense = "AB123456",
        registrationCert = "TA123456",
        vin = "1M8GDM9AXKP042788",
      )
    assertEquals(
      setOf(
        "user_id", "doc_type", "license_number", "pinfl", "driving_license",
        "registration_certificate", "vin", "car_model", "car_color", "car_plate",
      ),
      body.keys,
    )
  }

  @Test
  fun driverVerificationDto_decodesLiveRowShapeWithUserId() {
    val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    val dto =
      json.decodeFromString<uz.hamroh.app.data.model.DriverVerificationDto>(
        """{"id":"dv1","user_id":"u1","doc_type":"passport","status":"rejected","rejection_reason":"Xira","vin":"1M8GDM9AXKP042788"}""",
      )
    assertEquals("u1", dto.userId)
    assertEquals("rejected", dto.status)
    assertEquals("u1", dto.toUi().driverId)
  }

  @Test
  fun localRequestHighlights_ordersByRouteThenPricePerSeatThenRating() {
    fun req(id: String, route: String, price: Int, party: Int, rating: Double) =
      uz.hamroh.app.model.PassengerRequestItem(
        id = id, passengerName = "P", rating = rating, reviewCount = 0, route = route,
        dateLabel = "", time = "", party = party, totalPrice = price, luggage = "",
      )
    val list =
      listOf(
        req("cheap", "Chilonzor – Samarqand", 30000, 1, 5.0),
        req("route", "Kitob tumani – Samarqand shahri", 20000, 1, 4.0),
        req("pricey", "Chilonzor – Samarqand", 100000, 2, 4.5),
      )
    val result =
      uz.hamroh.app.viewmodel.localRequestHighlights(list, "Kitob tumani", "Samarqand shahri")
    assertEquals(listOf("route", "pricey", "cheap"), result.map { it.requestId })
    assertEquals("Eng mos", result.first().badge)
    assertTrue(uz.hamroh.app.viewmodel.localRequestHighlights(emptyList(), "", "").isEmpty())
  }
}
