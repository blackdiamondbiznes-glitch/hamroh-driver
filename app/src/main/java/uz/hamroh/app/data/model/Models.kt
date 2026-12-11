package uz.hamroh.app.data.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import uz.hamroh.app.data.HamrohLegalContent
import uz.hamroh.app.domain.Format
import uz.hamroh.app.model.AcceptanceKind
import uz.hamroh.app.model.AcceptanceMethod
import uz.hamroh.app.model.AdminLogItem
import uz.hamroh.app.model.AdminModuleItem
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.BookingItem
import uz.hamroh.app.model.ChatMessage
import uz.hamroh.app.model.DisputeItem
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalAuditEntry
import uz.hamroh.app.model.LegalDocStatus
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.SafetyItem
import uz.hamroh.app.model.TripItem
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.VerificationItem
import uz.hamroh.app.model.NotificationItem as UiNotificationItem

object FlexibleStringSerializer : KSerializer<String> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

  override fun serialize(encoder: Encoder, value: String) {
    encoder.encodeString(value)
  }

  override fun deserialize(decoder: Decoder): String {
    val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
    val el = jsonDecoder.decodeJsonElement()
    return (el as? JsonPrimitive)?.contentOrNull ?: ""
  }
}

object FlexibleNullableIntSerializer : KSerializer<Int?> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("FlexibleNullableInt", PrimitiveKind.INT)

  override fun serialize(encoder: Encoder, value: Int?) {
    val jsonEncoder = encoder as? JsonEncoder
    if (jsonEncoder != null) {
      if (value == null) jsonEncoder.encodeJsonElement(JsonNull) else jsonEncoder.encodeInt(value)
    } else {
      encoder.encodeInt(value ?: 0)
    }
  }

  override fun deserialize(decoder: Decoder): Int? {
    val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeInt()
    val el = jsonDecoder.decodeJsonElement()
    val prim = el as? JsonPrimitive ?: return null
    return prim.intOrNull ?: prim.contentOrNull?.toIntOrNull()
  }
}

@Serializable
data class GeoDistrictDto(
  @Serializable(with = FlexibleStringSerializer::class) val id: String = "",
  @Serializable(with = FlexibleStringSerializer::class) val name: String = "",
  @SerialName("region_id")
  @Serializable(with = FlexibleNullableIntSerializer::class)
  val regionId: Int? = null,
  @SerialName("region_name")
  @Serializable(with = FlexibleStringSerializer::class)
  val regionName: String = "",
)

@Serializable
data class AppSettingDto(
  val key: String = "",
  val value: JsonElement? = null,
) {
  fun asInt(default: Int = 0): Int {
    val prim = value as? JsonPrimitive ?: return default
    return prim.intOrNull ?: prim.contentOrNull?.toDoubleOrNull()?.toInt() ?: default
  }

  fun asDouble(default: Double = 0.0): Double {
    val prim = value as? JsonPrimitive ?: return default
    return prim.doubleOrNull ?: prim.contentOrNull?.toDoubleOrNull() ?: default
  }
}

@Serializable
data class AuthUserDto(
  val id: String = "",
  val email: String? = null,
)

@Serializable
data class AuthResponseDto(
  @SerialName("access_token") val accessToken: String? = null,
  @SerialName("refresh_token") val refreshToken: String? = null,
  @SerialName("expires_in") val expiresIn: Long? = null,
  @SerialName("expires_at") val expiresAt: Long? = null,
  val user: AuthUserDto? = null,
  val error: String? = null,
  @SerialName("error_code") val errorCode: String? = null,
  @SerialName("error_description") val errorDescription: String? = null,
  val msg: String? = null,
  val message: String? = null,
)

@Serializable
data class ProfileDto(
  val id: String = "",
  @SerialName("full_name") val fullName: String? = null,
  val phone: String? = null,
  val mode: String? = null,
  val language: String? = null,
  @SerialName("driver_status") val driverStatus: String? = null,
  @SerialName("admin_role") val adminRole: String? = null,
  val status: String? = null,
  @SerialName("rating_avg") val ratingAvg: Double? = null,
  @SerialName("rating_count") val ratingCount: Int? = null,
  @SerialName("car_info") val carInfo: String? = null,
)

@Serializable
data class PublicProfileDto(
  val id: String = "",
  @SerialName("full_name") val fullName: String? = null,
  @SerialName("rating_avg") val ratingAvg: Double? = null,
  @SerialName("rating_count") val ratingCount: Int? = null,
  @SerialName("car_info") val carInfo: String? = null,
)

@Serializable
data class WalletDto(
  @SerialName("user_id") val userId: String = "",
  @SerialName("bonus_balance") val bonusBalance: Int = 0,
  @SerialName("personal_balance") val personalBalance: Int = 0,
  @SerialName("debt_balance") val debtBalance: Int = 0,
  @SerialName("commission_debt") val commissionDebt: Int? = null,
)

@Serializable
data class TripDto(
  val id: String = "",
  @SerialName("driver_id") val driverId: String = "",
  @SerialName("from_region") val fromRegion: String = "",
  @SerialName("from_district") val fromDistrict: String = "",
  @SerialName("to_region") val toRegion: String = "",
  @SerialName("to_district") val toDistrict: String = "",
  @SerialName("trip_date") val tripDate: String = "",
  @SerialName("trip_time") val tripTime: String? = null,
  @SerialName("departure_condition") val departureCondition: String = "scheduled",
  val seats: Int = 1,
  @SerialName("price_per_seat") val pricePerSeat: Int = 0,
  @SerialName("luggage_ok") val luggageOk: Boolean = true,
  @SerialName("from_point") val fromPoint: String? = null,
  @SerialName("to_point") val toPoint: String? = null,
  @SerialName("pickup_notes") val pickupNotes: String? = null,
  val note: String? = null,
  val status: String = "active",
  @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class TripSeatsTakenDto(
  @SerialName("trip_id") val tripId: String = "",
  @SerialName("seats_taken") val seatsTaken: Int = 0,
)

@Serializable
data class RideRequestDto(
  val id: String = "",
  @SerialName("passenger_id") val passengerId: String = "",
  @SerialName("from_region") val fromRegion: String = "",
  @SerialName("from_district") val fromDistrict: String = "",
  @SerialName("to_region") val toRegion: String = "",
  @SerialName("to_district") val toDistrict: String = "",
  @SerialName("trip_date") val tripDate: String = "",
  @SerialName("trip_time") val tripTime: String? = null,
  val passengers: Int = 1,
  @SerialName("offered_price") val offeredPrice: Int = 0,
  val luggage: String? = "small",
  val flexibility: String? = "scheduled",
  @SerialName("from_point") val fromPoint: String? = null,
  @SerialName("to_point") val toPoint: String? = null,
  val note: String? = null,
  val status: String = "active",
  @SerialName("created_at") val createdAt: String? = null,
  @SerialName("for_other") val forOther: Boolean = false,
)

@Serializable
data class BookingDto(
  val id: String = "",
  @SerialName("trip_id") val tripId: String? = null,
  @SerialName("request_id") val requestId: String? = null,
  @SerialName("driver_id") val driverId: String? = null,
  @SerialName("passenger_id") val passengerId: String? = null,
  @SerialName("created_by") val createdBy: String? = null,
  @SerialName("from_district") val fromDistrict: String? = null,
  @SerialName("to_district") val toDistrict: String? = null,
  @SerialName("trip_date") val tripDate: String? = null,
  @SerialName("trip_time") val tripTime: String? = null,
  val passengers: Int = 1,
  @SerialName("final_price") val finalPrice: Int? = null,
  @SerialName("price_per_seat") val pricePerSeat: Int? = null,
  val status: String = "draft",
  @SerialName("payment_method") val paymentMethod: String? = null,
  @SerialName("driver_confirmed") val driverConfirmed: Boolean? = null,
  @SerialName("passenger_confirmed") val passengerConfirmed: Boolean? = null,
  @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class BookingConfirmationStateDto(
  @SerialName("booking_id") val bookingId: String = "",
  @SerialName("driver_confirmed") val driverConfirmed: Boolean = false,
  @SerialName("passenger_confirmed") val passengerConfirmed: Boolean = false,
  val status: String = "draft",
)

@Serializable
data class MessageDto(
  val id: String = "",
  @SerialName("booking_id") val bookingId: String = "",
  @SerialName("sender_id") val senderId: String = "",
  val body: String = "",
  val kind: String? = "text",
  @SerialName("proposed_price") val proposedPrice: Int? = null,
  @SerialName("proposal_status") val proposalStatus: String? = null,
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class NotificationItem(
  val id: String = "",
  @SerialName("user_id") val userId: String = "",
  @SerialName("icon_name") val iconName: String? = "notifications",
  val title: String = "",
  val body: String = "",
  @SerialName("target_tab") val targetTab: String? = "HOME",
  val read: Boolean = false,
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class DriverVerificationDto(
  val id: String = "",
  @SerialName("user_id") val userId: String = "",
  @SerialName("doc_type") val docType: String? = null,
  @SerialName("license_number") val licenseNumber: String? = null,
  val pinfl: String? = null,
  @SerialName("driving_license") val drivingLicense: String? = null,
  @SerialName("registration_certificate") val registrationCertificate: String? = null,
  val vin: String? = null,
  @SerialName("car_model") val carModel: String? = null,
  @SerialName("car_color") val carColor: String? = null,
  @SerialName("car_plate") val carPlate: String? = null,
  val status: String = "pending",
  @SerialName("rejection_reason") val rejectionReason: String? = null,
  @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ComplaintDto(
  val id: String = "",
  @SerialName("booking_id") val bookingId: String = "",
  val category: String = "",
  val description: String? = null,
  val status: String = "open",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class LegalDocumentDto(
  val id: String = "",
  val type: String = "terms_of_service",
  val version: String = "1.0",
  val language: String? = "uz",
  val title: String = "",
  val subtitle: String? = "",
  @SerialName("effective_date_label") val effectiveDateLabel: String? = "",
  @SerialName("published_at_label") val publishedAtLabel: String? = "",
  @SerialName("operator_label") val operatorLabel: String? = "",
  val status: String = "draft",
  @SerialName("is_legal_reviewed") val isLegalReviewed: Boolean = false,
  @SerialName("is_owner_provided") val isOwnerProvided: Boolean = true,
  @SerialName("requires_reacceptance") val requiresReacceptance: Boolean = false,
  @SerialName("approved_by_role") val approvedByRole: String? = null,
  @SerialName("full_text") val fullText: String = "",
  @SerialName("content_hash") val contentHash: String? = null,
  @SerialName("status_notice") val statusNotice: String? = "",
)

@Serializable
data class LegalAcceptanceDto(
  val id: String = "",
  @SerialName("user_id") val userId: String = "",
  @SerialName("document_id") val documentId: String = "",
  @SerialName("document_type") val documentType: String = "terms_of_service",
  @SerialName("document_version") val documentVersion: String = "1.0",
  @SerialName("content_hash") val contentHash: String = "",
  @SerialName("acceptance_kind") val acceptanceKind: String = "contractual_terms",
  @SerialName("accepted_at") val acceptedAt: String = "",
  val method: String = "registration_checkbox",
  val granted: Boolean = true,
)

@Serializable
data class LegalAuditDto(
  val id: String = "",
  @SerialName("actor_role") val actorRole: String = "",
  val action: String = "",
  @SerialName("document_id") val documentId: String = "",
  val version: String = "",
  @SerialName("created_at") val createdAt: String = "",
  val detail: String = "",
)

@Serializable
data class AdminDashboardDto(
  val trips: Int = 0,
  @SerialName("gross_sum") val grossSum: Int = 0,
  @SerialName("commission_sum") val commissionSum: Int = 0,
  @SerialName("bonus_sum") val bonusSum: Int = 0,
  @SerialName("pending_verifications") val pendingVerifications: Int = 0,
  @SerialName("active_disputes") val activeDisputes: Int = 0,
  @SerialName("open_safety") val openSafety: Int = 0,
  @SerialName("total_users") val totalUsers: Int = 0,
)

@Serializable
data class AdminRowDto(
  val id: String = "",
  val title: String = "",
  val subtitle: String? = null,
  val status: String = "",
  @SerialName("user_id") val userId: String? = null,
  @SerialName("raw_status") val rawStatus: String? = null,
)

@Serializable
data class AdminLogDto(
  val action: String = "",
  @SerialName("target_id") val targetId: String = "",
  val status: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

fun TripDto.toUi(
  profile: PublicProfileDto?,
  takenSeats: Int,
): TripItem {
  val driverName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Haydovchi"
  val cleanTime = tripTime?.take(5).orEmpty()
  val sortVal =
    if (departureCondition == "date_only" || cleanTime.isBlank()) 2359
    else (cleanTime.replace(":", "").toIntOrNull() ?: 2359)
  return TripItem(
    id = id,
    driverId = driverId,
    fromReg = fromRegion,
    from = fromDistrict,
    toReg = toRegion,
    to = toDistrict,
    dateISO = tripDate,
    dateLabel = Format.formatDateUz(tripDate),
    cond = departureCondition,
    time = cleanTime,
    sort = sortVal,
    price = pricePerSeat,
    seats = seats,
    taken = takenSeats.coerceIn(0, seats),
    driver = driverName,
    init = Format.initialsOf(driverName),
    rating = profile?.ratingAvg ?: 5.0,
    count = profile?.ratingCount ?: 0,
    luggage = Format.localizeLuggage(if (luggageOk) "small" else "none", luggageOk),
    car = profile?.carInfo?.takeIf { it.isNotBlank() } ?: "Avtomobil",
    fromPoint = fromPoint.orEmpty(),
    toPoint = toPoint.orEmpty(),
    note = note.orEmpty(),
  )
}

fun RideRequestDto.toUi(
  profile: PublicProfileDto?,
  offered: Boolean = false,
): PassengerRequestItem {
  val name = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Yo‘lovchi"
  val cleanTime = tripTime?.take(5)?.ifBlank { "Kelishiladi" } ?: "Kelishiladi"
  return PassengerRequestItem(
    id = id,
    passengerId = passengerId,
    passengerName = name,
    rating = profile?.ratingAvg ?: 5.0,
    reviewCount = profile?.ratingCount ?: 0,
    route = "$fromDistrict → $toDistrict",
    dateLabel = Format.formatDateUz(tripDate),
    time = cleanTime,
    party = passengers,
    // offered_price is per seat; the card labels this amount as the total for all passengers.
    totalPrice = offeredPrice * passengers.coerceAtLeast(1),
    luggage = Format.localizeLuggage(luggage, luggage != "none"),
    offered = offered,
    forOther = forOther,
  )
}

fun BookingDto.toUi(
  currentUserId: String,
  counterpartyProfile: PublicProfileDto?,
  tripInfo: TripDto?,
  requestInfo: RideRequestDto?,
  contactPhone: String = "",
  vehicle: String = "",
  pickup: String = "",
  dropoff: String = "",
  passengerCode: String = "",
): BookingItem {
  val isDriver = driverId == currentUserId
  val counterpartyId = if (isDriver) passengerId.orEmpty() else driverId.orEmpty()
  val fromD = fromDistrict ?: tripInfo?.fromDistrict ?: requestInfo?.fromDistrict.orEmpty()
  val toD = toDistrict ?: tripInfo?.toDistrict ?: requestInfo?.toDistrict.orEmpty()
  val dIso = tripDate ?: tripInfo?.tripDate ?: requestInfo?.tripDate.orEmpty()
  val dTime = (tripTime ?: tripInfo?.tripTime ?: requestInfo?.tripTime)?.take(5).orEmpty()
  // bookings.final_price is the TOTAL for all passengers.
  val perSeat =
    pricePerSeat
      ?: finalPrice?.let { it / passengers.coerceAtLeast(1) }
      ?: tripInfo?.pricePerSeat
      ?: (requestInfo?.offeredPrice ?: 0)
  val isIncomingDraft = status == "draft" && !createdBy.isNullOrBlank() && createdBy != currentUserId
  return BookingItem(
    id = id,
    role = if (isDriver) "Haydovchi" else "Yo‘lovchi",
    counterpartyId = counterpartyId,
    counterpartyName = counterpartyProfile?.fullName?.takeIf { it.isNotBlank() }
      ?: if (isDriver) "Yo‘lovchi" else "Haydovchi",
    route = if (fromD.isNotBlank() && toD.isNotBlank()) "$fromD → $toD" else "Safar #$id",
    date = Format.formatDateUz(dIso).ifBlank { dIso },
    time = dTime.ifBlank { "Kelishiladi" },
    party = passengers,
    price = perSeat,
    status = Format.localizeBookingStatus(status),
    rawStatus = status,
    isIncomingDraft = isIncomingDraft,
    code = passengerCode,
    phone = contactPhone,
    car = vehicle.ifBlank { counterpartyProfile?.carInfo.orEmpty() },
    pickupPoint = pickup.ifBlank { tripInfo?.fromPoint ?: requestInfo?.fromPoint.orEmpty() },
    dropoffPoint = dropoff.ifBlank { tripInfo?.toPoint ?: requestInfo?.toPoint.orEmpty() },
  )
}

fun MessageDto.toUi(currentUserId: String): ChatMessage {
  val fromMe = senderId == currentUserId
  val timeShort = createdAt.substringAfter('T', "").take(5).ifEmpty { "Hozir" }
  val statusSuffix =
    when (kind) {
      "proposal" ->
        when (proposalStatus?.lowercase()) {
          "accepted" -> " · Taklif qabul qilindi"
          "rejected" -> " · Taklif rad etildi"
          else -> " · Narx taklifi"
        }
      else -> if (fromMe) " · Yuborildi" else ""
    }
  return ChatMessage(
    id = id,
    fromMe = fromMe,
    text = body,
    meta = "$timeShort$statusSuffix",
    kind = kind ?: "text",
    proposedPrice = proposedPrice,
    proposalStatus = proposalStatus,
    createdAt = createdAt,
  )
}

fun NotificationItem.toUi(): UiNotificationItem {
  val tab =
    when (targetTab?.uppercase()) {
      "TRIPS" -> UserTab.TRIPS
      "CREATE" -> UserTab.CREATE
      "MESSAGES" -> UserTab.MESSAGES
      "PROFILE" -> UserTab.PROFILE
      else -> UserTab.HOME
    }
  return UiNotificationItem(
    id = id,
    iconName = iconName ?: "notifications",
    title = title,
    body = body,
    time = createdAt.substringAfter('T', "").take(5).ifEmpty { createdAt.take(10) },
    targetTab = tab,
    read = read,
  )
}

fun DriverVerificationDto.toUi(fallbackName: String = "Haydovchi"): VerificationItem =
  VerificationItem(
    id = id,
    driverId = userId,
    driverName = fallbackName,
    phone = "",
    submittedAt = createdAt.orEmpty().take(10),
    docType = docType.orEmpty(),
    licenseNumber = licenseNumber.orEmpty(),
    pinfl = pinfl.orEmpty(),
    drivingLicense = drivingLicense.orEmpty(),
    registrationCertificate = registrationCertificate.orEmpty(),
    vin = vin.orEmpty(),
    carModel = carModel.orEmpty(),
    carColor = carColor.orEmpty(),
    carPlate = carPlate.orEmpty(),
    status = status,
    debt = 0,
    rejectionReason = rejectionReason.orEmpty(),
  )

fun ComplaintDto.toUi(): SafetyItem =
  SafetyItem(
    id = id,
    bookingId = bookingId,
    category = category,
    description = description.orEmpty(),
    status = status,
    createdAt = createdAt.take(16).replace('T', ' '),
  )

fun BookingDto.toDisputeUi(routeLabel: String): DisputeItem =
  DisputeItem(
    id = id,
    route = routeLabel,
    tripDate = Format.formatDateUz(tripDate.orEmpty()).ifBlank { tripDate.orEmpty() },
    passengers = passengers,
    finalPrice = finalPrice ?: pricePerSeat ?: 0,
    paymentMethod = paymentMethod ?: "Naqd",
    status = status,
    createdAt = createdAt.orEmpty().take(10),
  )

fun AdminRowDto.toUi(): AdminModuleItem =
  AdminModuleItem(
    id = id,
    title = title,
    sub = subtitle.orEmpty(),
    status = Format.localizedStatusLabel(status),
    userId = userId,
    rawStatus = rawStatus ?: status,
  )

fun AdminLogDto.toUi(): AdminLogItem =
  AdminLogItem(
    action = action,
    verificationId = targetId,
    status = status,
    at = createdAt.take(16).replace('T', ' '),
  )

fun LegalDocumentDto.toUi(): LegalDocumentVersion {
  val docType = LegalDocType.fromBackend(type)
  val sections = HamrohLegalContent.parseSectionsFromRawText(fullText)
  return LegalDocumentVersion(
    id = id,
    type = docType,
    version = version,
    language = AppLanguage.fromCode(language),
    title = title.ifBlank { docType.titleUz },
    subtitle = subtitle.orEmpty(),
    effectiveDateLabel = effectiveDateLabel.orEmpty(),
    publishedAtLabel = publishedAtLabel.orEmpty(),
    operatorLabel = operatorLabel.orEmpty(),
    status = LegalDocStatus.fromBackend(status),
    isLegalReviewed = isLegalReviewed,
    isOwnerProvided = isOwnerProvided,
    requiresReacceptance = requiresReacceptance,
    approvedByRole = approvedByRole,
    sections = sections,
    fullText = fullText,
    contentHash = contentHash?.takeIf { it.isNotBlank() } ?: uz.hamroh.app.model.computeLegalSha256(fullText),
    statusNotice = statusNotice.orEmpty(),
  )
}

fun LegalAcceptanceDto.toUi(): LegalAcceptanceRecord =
  LegalAcceptanceRecord(
    id = id,
    userId = userId,
    documentId = documentId,
    documentType = LegalDocType.fromBackend(documentType),
    documentVersion = documentVersion,
    contentHash = contentHash,
    acceptanceKind = AcceptanceKind.fromBackend(acceptanceKind),
    acceptedAtIso = acceptedAt,
    acceptedAtEpochMs = runCatching { java.time.Instant.parse(acceptedAt).toEpochMilli() }.getOrElse { 0L },
    method = AcceptanceMethod.fromBackend(method),
    granted = granted,
  )

fun LegalAuditDto.toUi(): LegalAuditEntry =
  LegalAuditEntry(
    id = id,
    actorRole = actorRole,
    action = action,
    documentId = documentId,
    version = version,
    atIso = createdAt,
    detail = detail,
  )
