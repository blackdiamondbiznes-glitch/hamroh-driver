package uz.hamroh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.hamroh.app.domain.Format
import uz.hamroh.app.domain.UzbekistanGeoCoords
import uz.hamroh.app.model.BookingItem
import uz.hamroh.app.model.DriverVerifState
import uz.hamroh.app.model.ListingItem
import uz.hamroh.app.model.TripsSubTab
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.WizardTimeMode
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.ui.components.HamrohRouteText
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohSemantic
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.util.LocationAndIntents
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

/** booking.price is per seat; final_price in the DB is the total for all passengers. */
@Composable
private fun BookingPriceLabel(booking: BookingItem, color: Color = Color.Unspecified) {
  Column(horizontalAlignment = Alignment.End) {
    Text(
      text = "${formatSum(booking.price)} / kishi",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.ExtraBold,
      color = color,
    )
    if (booking.party > 1) {
      Text(
        text = "jami ${formatSum(booking.price * booking.party)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  isDesktop: Boolean,
) {
  PullToRefreshBox(
    isRefreshing = state.isRefreshing,
    onRefresh = { viewModel.refreshAllData(isUserPull = true) },
    modifier = Modifier.fillMaxSize().testTag("trips_pull_to_refresh"),
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 1160.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = if (isDesktop) 24.dp else 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Safarlar va e’lonlar",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
      )

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        TripsSubTab.entries.forEach { tab ->
          val sel = state.tripsSubTab == tab
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (sel) MaterialTheme.colorScheme.surface else Color.Transparent,
            shadowElevation = if (sel) 2.dp else 0.dp,
            modifier =
              Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { viewModel.setTripsSubTab(tab) }
                .testTag("trips_sub_${tab.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                color =
                  if (sel) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    val tokens = HamrohThemeTokens.colors
    val hasDebt = state.walletDebt > 0 || state.driverVerifState == DriverVerifState.DEBT
    val canOperateAsDriver = state.driverVerifState == DriverVerifState.APPROVED && !hasDebt

    if (!canOperateAsDriver) {
      val gateBg =
        when {
          hasDebt || state.driverVerifState == DriverVerifState.REJECTED -> MaterialTheme.colorScheme.errorContainer
          state.driverVerifState == DriverVerifState.PENDING -> tokens.warningContainer
          else -> tokens.cardSurface
        }
      val gateFg =
        when {
          hasDebt || state.driverVerifState == DriverVerifState.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
          state.driverVerifState == DriverVerifState.PENDING -> tokens.onWarningContainer
          else -> MaterialTheme.colorScheme.onSurface
        }
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = gateBg,
        border =
          BorderStroke(
            1.dp,
            when {
              hasDebt || state.driverVerifState == DriverVerifState.REJECTED ->
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
              state.driverVerifState == DriverVerifState.PENDING ->
                tokens.warning.copy(alpha = 0.5f)
              else -> MaterialTheme.colorScheme.primary
            },
          ),
        modifier = Modifier.fillMaxWidth().testTag("trips_driver_gate_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text =
              when {
                hasDebt -> "Komissiya qarzi: ${formatSum(state.walletDebt.coerceAtLeast(0))}"
                state.driverVerifState == DriverVerifState.PENDING -> "Hujjatlaringiz tekshirilmoqda"
                state.driverVerifState == DriverVerifState.REJECTED -> "Ariza rad etilgan · Qayta yuborish kerak"
                else -> "Haydovchi tasdiqlovi talab etiladi"
              },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = gateFg,
          )
          Text(
            text =
              when {
                hasDebt -> "Qarz yopilmaguncha bandlov qabul qilish va safar boshlash cheklangan."
                state.driverVerifState == DriverVerifState.PENDING ->
                  "Moderatorlar hujjatlaringizni ko‘rib chiqmoqda. Tasdiqlangach barcha haydovchi amallari ochiladi."
                state.driverVerifState == DriverVerifState.REJECTED ->
                  if (state.driverRejectionReason.isNotBlank()) {
                    "Sabab: ${state.driverRejectionReason}. Hujjatlarni qayta yuboring."
                  } else {
                    "Avvalgi hujjatlarda noaniqlik aniqlandi. Hujjatlarni qayta yuboring."
                  }
                else -> "Bandlovlarni qabul qilish va safar boshlash uchun avval haydovchi hujjatlarini yuboring."
              },
            style = MaterialTheme.typography.bodySmall,
            color =
              if (state.driverVerifState == DriverVerifState.UNVERIFIED && !hasDebt) {
                MaterialTheme.colorScheme.onSurfaceVariant
              } else {
                gateFg
              },
          )
          if (!hasDebt && state.driverVerifState != DriverVerifState.PENDING) {
            Button(
              onClick = viewModel::openDriverVerifModal,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("trips_open_verif_button"),
            ) {
              Text(
                text =
                  if (state.driverVerifState == DriverVerifState.REJECTED) "Hujjatlarni qayta yuborish"
                  else "Hujjatlarni yuborish",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    if (state.tripsSubTab == TripsSubTab.BOOKINGS) {
      val latestCompleted = state.bookings.firstOrNull { it.rawStatus == "completed" }
      if (latestCompleted != null) {
        CompletedTripReviewCard(
          booking = latestCompleted,
          state = state,
          onOpenReview = { viewModel.openReviewModal(latestCompleted) },
        )
      }

      if (state.bookings.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Hozircha bandlovlar yo‘q",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Yo‘lovchi so‘rovlariga taklif yuboring yoki e’loningizga kelgan bandlovlarni kuting.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        state.bookings.forEach { b ->
          BookingCard(
            booking = b,
            canOperateAsDriver = canOperateAsDriver,
            onAccept = { viewModel.respondToBooking(b.id, true) },
            onReject = { viewModel.respondToBooking(b.id, false) },
            onEnterCodeStart = { viewModel.openCodeEntryModal(b.id, isComplete = false) },
            onEnterCodeComplete = { viewModel.openCodeEntryModal(b.id, isComplete = true) },
            onOpenChat = { viewModel.openBookingChat(b.id) },
            onCancelPending = { viewModel.cancelPendingBooking(b.id) },
            onOpenReview = { viewModel.openReviewModal(b) },
          )
        }
      }
    } else {
      if (state.myListings.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Hozircha e’lonlaringiz yo‘q",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Yangi haydovchi safar e’lonini “E’lon” bo‘limidan joylang.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        state.myListings.forEach { listing ->
          MyListingCard(
            listing = listing,
            onEdit = { viewModel.startEditListing(listing.id) },
            onCancel = { viewModel.cancelListing(listing.id) },
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun CompletedTripReviewCard(
  booking: BookingItem,
  state: HamrohUiState,
  onOpenReview: () -> Unit,
) {
  val tokens = HamrohThemeTokens.colors
  val routeParts = booking.route.split(" → ")
  val fromPart = routeParts.getOrNull(0) ?: booking.route
  val toPart = routeParts.getOrNull(1) ?: ""

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(100.dp),
          color = tokens.successContainer,
        ) {
          Text(
            text = "Yakunlangan safar",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.onSuccessContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        BookingPriceLabel(booking)
      }
      HamrohRouteText(
        from = fromPart,
        to = toPart,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${booking.counterpartyName.ifBlank { booking.role }} · ${booking.date} ${booking.time}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      val sub = state.submittedReview
      if (sub != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Outlined.Star, contentDescription = null, tint = HamrohBrand.AmberWarm, modifier = Modifier.size(18.dp))
            Text(
              text = "Bahongiz saqlandi: ${sub.stars}/5 · ${sub.criteria.joinToString(", ").ifEmpty { "Umumiy baho" }}",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      } else {
        Button(
          onClick = onOpenReview,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("open_review_button"),
        ) {
          Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Safarni baholash", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookingCard(
  booking: BookingItem,
  canOperateAsDriver: Boolean = true,
  onAccept: () -> Unit,
  onReject: () -> Unit,
  onEnterCodeStart: () -> Unit,
  onEnterCodeComplete: () -> Unit,
  onOpenChat: () -> Unit,
  onCancelPending: () -> Unit,
  onOpenReview: () -> Unit,
) {
  val tokens = HamrohThemeTokens.colors
  val statusBg =
    when (booking.rawStatus) {
      "confirmed" -> tokens.successContainer
      "in_progress" -> tokens.warningContainer
      "cancelled" -> MaterialTheme.colorScheme.surfaceContainerHigh
      "completed" -> MaterialTheme.colorScheme.primaryContainer
      "disputed" -> MaterialTheme.colorScheme.errorContainer
      else -> MaterialTheme.colorScheme.primaryContainer
    }
  val statusFg =
    when (booking.rawStatus) {
      "confirmed" -> tokens.onSuccessContainer
      "in_progress" -> tokens.onWarningContainer
      "cancelled" -> MaterialTheme.colorScheme.onSurfaceVariant
      "disputed" -> MaterialTheme.colorScheme.onErrorContainer
      else -> MaterialTheme.colorScheme.primary
    }
  val routeParts = booking.route.split(" → ")
  val fromPart = routeParts.getOrNull(0) ?: booking.route
  val toPart = routeParts.getOrNull(1) ?: ""

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("booking_card_${booking.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(shape = RoundedCornerShape(100.dp), color = statusBg) {
          Text(
            text = "${booking.role} · ${booking.status}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusFg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        BookingPriceLabel(booking, MaterialTheme.colorScheme.primary)
      }

      HamrohRouteText(
        from = fromPart,
        to = toPart,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${booking.date} · ${booking.time} · ${booking.party} kishi",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (booking.phone.isNotBlank() || booking.car.isNotBlank()) {
        Text(
          text = listOf(booking.phone, booking.car).filter { it.isNotBlank() }.joinToString(" · "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (booking.pickupPoint.isNotBlank() || booking.dropoffPoint.isNotBlank()) {
        Text(
          text = "Manzillar: ${booking.pickupPoint.ifBlank { "-" }} → ${booking.dropoffPoint.ifBlank { "-" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (booking.code.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Tasdiqlash kodi",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = booking.code,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (booking.isIncomingDraft && booking.rawStatus == "draft") {
          Button(
            onClick = onAccept,
            enabled = canOperateAsDriver,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("accept_booking_${booking.id}"),
          ) {
            Text("Qabul qilish", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onReject,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("reject_booking_${booking.id}"),
          ) {
            Text("Rad etish", color = HamrohSemantic.Rose, fontWeight = FontWeight.Bold)
          }
        } else if (booking.rawStatus in listOf("draft", "confirmed")) {
          if (booking.rawStatus == "confirmed") {
            Button(
              onClick = onEnterCodeStart,
              enabled = canOperateAsDriver,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("enter_code_${booking.id}"),
            ) {
              Text("Yo‘lovchi kodini kiritish", fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = onCancelPending,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, HamrohSemantic.Rose.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("cancel_pending_booking_${booking.id}"),
          ) {
            Icon(
              Icons.Outlined.Close,
              contentDescription = "Bekor qilish",
              tint = HamrohSemantic.Rose,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Bekor qilish",
              fontWeight = FontWeight.Bold,
              color = HamrohSemantic.Rose,
            )
          }
        } else if (booking.rawStatus == "in_progress") {
          Button(
            onClick = onEnterCodeComplete,
            enabled = canOperateAsDriver,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("complete_booking_${booking.id}"),
          ) {
            Text("Safarni yakunlash (kod)", fontWeight = FontWeight.Bold)
          }
        } else if (booking.rawStatus == "completed") {
          OutlinedButton(
            onClick = onOpenReview,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("review_booking_${booking.id}"),
          ) {
            Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Baholash", fontWeight = FontWeight.SemiBold)
          }
        }

        if (booking.rawStatus != "cancelled") {
          val context = LocalContext.current
          OutlinedButton(
            onClick = onOpenChat,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("chat_booking_${booking.id}"),
          ) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Suhbat", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Xabar", fontWeight = FontWeight.SemiBold)
          }
          if (booking.phone.isNotBlank()) {
            OutlinedButton(
              onClick = { LocationAndIntents.dialPhone(context, booking.phone) },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("call_booking_${booking.id}"),
            ) {
              Icon(Icons.Outlined.Phone, contentDescription = "Qo‘ng‘iroq", modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Qo‘ng‘iroq", fontWeight = FontWeight.SemiBold)
            }
          }
          OutlinedButton(
            onClick = {
              val (_, dest) = UzbekistanGeoCoords.resolveRoute(booking.route)
              LocationAndIntents.openExternalNavigator(
                context = context,
                lat = dest.lat,
                lon = dest.lon,
                label = toPart.ifBlank { booking.route },
              )
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("nav_booking_${booking.id}"),
          ) {
            Icon(Icons.Outlined.Navigation, contentDescription = "Marshrut", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Marshrut", fontWeight = FontWeight.SemiBold)
          }
          OutlinedButton(
            onClick = {
              LocationAndIntents.shareRouteInfo(
                context,
                "Hamroh Driver safar: ${booking.route} · ${booking.date} ${booking.time} · ${booking.party} kishi",
              )
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("share_booking_${booking.id}"),
          ) {
            Icon(Icons.Outlined.Share, contentDescription = "Ulashish", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Ulashish", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun MyListingCard(
  listing: ListingItem,
  onEdit: () -> Unit,
  onCancel: () -> Unit,
) {
  val tokens = HamrohThemeTokens.colors
  val isActive = listing.rawStatus == "active"
  val routeParts = listing.route.split(" → ")
  val fromPart = routeParts.getOrNull(0) ?: listing.route
  val toPart = routeParts.getOrNull(1) ?: ""
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("listing_card_${listing.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(100.dp),
          color =
            if (isActive) tokens.successContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Text(
            text = "${listing.role} · ${listing.status}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color =
              if (isActive) tokens.onSuccessContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Text(
          text = formatSum(listing.price),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
        )
      }
      HamrohRouteText(
        from = fromPart,
        to = toPart,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${listing.date} ${listing.time} · ${listing.party} joy",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (isActive) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onEdit,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).testTag("edit_listing_${listing.id}"),
          ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tahrirlash", fontWeight = FontWeight.SemiBold)
          }
          OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, HamrohSemantic.Rose.copy(alpha = 0.45f)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).testTag("cancel_listing_${listing.id}"),
          ) {
            Icon(
              Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = HamrohSemantic.Rose,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Bekor qilish", color = HamrohSemantic.Rose, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  val tokens = HamrohThemeTokens.colors
  val d = state.wizardDraft
  val isEditing = state.editingListingId != null
  val commRate = state.commissionPercent / 100.0
  val todayIso = Format.todayIso()
  val tomorrowIso = Format.tomorrowIso()
  val hasDebt = state.walletDebt > 0 || state.driverVerifState == DriverVerifState.DEBT
  val canPublishDriverTrip = state.driverVerifState == DriverVerifState.APPROVED && !hasDebt

  Column(
    modifier =
      Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = if (isEditing) "E’lonni tahrirlash (Haydovchi)" else "Safar e’loni (Haydovchi)",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = "${state.wizardStep}-qadam / ${state.wizardTotalSteps}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (isEditing) {
        TextButton(
          onClick = viewModel::cancelEditListing,
          modifier = Modifier.testTag("wizard_cancel_edit_button"),
        ) {
          Text("Bekor qilish", fontWeight = FontWeight.SemiBold, color = HamrohSemantic.Rose)
        }
      } else {
        OutlinedButton(
          onClick = viewModel::usePreviousListing,
          enabled = canPublishDriverTrip,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("wizard_previous_button"),
        ) {
          Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Avvalgidan", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }

    if (!canPublishDriverTrip) {
      val gateBg =
        when {
          hasDebt || state.driverVerifState == DriverVerifState.REJECTED -> MaterialTheme.colorScheme.errorContainer
          state.driverVerifState == DriverVerifState.PENDING -> tokens.warningContainer
          else -> tokens.cardSurface
        }
      val gateFg =
        when {
          hasDebt || state.driverVerifState == DriverVerifState.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
          state.driverVerifState == DriverVerifState.PENDING -> tokens.onWarningContainer
          else -> MaterialTheme.colorScheme.onSurface
        }
      val gateBorder =
        when {
          hasDebt || state.driverVerifState == DriverVerifState.REJECTED ->
            BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
          state.driverVerifState == DriverVerifState.PENDING ->
            BorderStroke(1.dp, tokens.warning.copy(alpha = 0.5f))
          else -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        }
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = gateBg,
        border = gateBorder,
        modifier = Modifier.fillMaxWidth().testTag("wizard_driver_gate_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text =
              when {
                hasDebt -> "Komissiya qarzi: ${formatSum(state.walletDebt.coerceAtLeast(0))}"
                state.driverVerifState == DriverVerifState.PENDING -> "Hujjatlaringiz tekshirilmoqda"
                state.driverVerifState == DriverVerifState.REJECTED -> "Ariza rad etilgan · Qayta yuborish kerak"
                else -> "Haydovchi tasdiqlovi talab etiladi"
              },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = gateFg,
          )
          Text(
            text =
              when {
                hasDebt -> "Qarz yopilmaguncha haydovchi safar e’lonini joylab bo‘lmaydi."
                state.driverVerifState == DriverVerifState.PENDING ->
                  "Moderatorlar hujjatlaringizni ko‘rib chiqmoqda. Tasdiqlangach safar e’lon qilishingiz mumkin."
                state.driverVerifState == DriverVerifState.REJECTED ->
                  if (state.driverRejectionReason.isNotBlank()) {
                    "Sabab: ${state.driverRejectionReason}. Ma’lumotlarni qayta yuboring."
                  } else {
                    "Avvalgi hujjatlarda noaniqlik aniqlandi. Iltimos, ma’lumotlarni qayta yuboring."
                  }
                else -> "Haydovchi sifatida safar e’lon qilish uchun avval hujjatlarni tasdiqlang."
              },
            style = MaterialTheme.typography.bodySmall,
            color =
              if (state.driverVerifState == DriverVerifState.UNVERIFIED && !hasDebt) {
                MaterialTheme.colorScheme.onSurfaceVariant
              } else {
                gateFg
              },
          )
          if (hasDebt) {
            Button(
              onClick = { viewModel.setTab(UserTab.PROFILE) },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("wizard_go_wallet_button"),
            ) {
              Text("Hamyonga o‘tish", fontWeight = FontWeight.Bold)
            }
          } else if (state.driverVerifState != DriverVerifState.PENDING) {
            Button(
              onClick = viewModel::openDriverVerifModal,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("wizard_open_verif_button"),
            ) {
              Text(
                text =
                  if (state.driverVerifState == DriverVerifState.REJECTED) "Hujjatlarni qayta yuborish"
                  else "Hujjatlarni yuborish",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      val labels = listOf("Yo‘nalish", "Vaqt", "Narx", "Tekshirish")
      labels.forEachIndexed { index, lbl ->
        val stepNum = index + 1
        val active = stepNum == state.wizardStep
        val done = stepNum < state.wizardStep
        Column(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable(enabled = canPublishDriverTrip && stepNum <= state.wizardStep) {
                viewModel.jumpToWizardStep(stepNum)
              }
              .padding(vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(
                  when {
                    active -> MaterialTheme.colorScheme.primary
                    done -> HamrohBrand.TealMint
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                  }
                )
          )
          Text(
            text = "$stepNum. $lbl",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color =
              if (active) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(22.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        when (state.wizardStep) {
          1 -> {
            Text(
              "1. Qayerdan va qayerga safar qilasiz?",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            WizardRoutePickerCard(
              label = "Jo‘nash hududi",
              region = d.fromReg,
              district = d.fromDist,
              dotColor = HamrohBrand.Cobalt,
              onClick = { viewModel.openRoutePicker("wizard_from") },
              modifier = Modifier.testTag("wizard_from_picker"),
            )
            WizardRoutePickerCard(
              label = "Borish hududi",
              region = d.toReg,
              district = d.toDist,
              dotColor = HamrohBrand.TealMint,
              onClick = { viewModel.openRoutePicker("wizard_to") },
              modifier = Modifier.testTag("wizard_to_picker"),
            )
            OutlinedButton(
              onClick = viewModel::swapWizardRoute,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("wizard_swap_button"),
            ) {
              Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Yo‘nalishni almashtirish")
            }
            OutlinedTextField(
              value = d.pickup,
              onValueChange = { txt -> viewModel.updateWizardDraft { it.copy(pickup = txt) } },
              label = { Text("Uchrashuv nuqtasi") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = d.dropoff,
              onValueChange = { txt -> viewModel.updateWizardDraft { it.copy(dropoff = txt) } },
              label = { Text("Tushirish nuqtasi") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          2 -> {
            Text(
              "2. Sana va chiqish vaqti",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            val isCustomDate = d.dateISO != todayIso && d.dateISO != tomorrowIso
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(
                todayIso to "Bugun (${Format.formatDateUz(todayIso)})",
                tomorrowIso to "Ertaga (${Format.formatDateUz(tomorrowIso)})",
              ).forEach { (iso, lbl) ->
                val sel = d.dateISO == iso
                Surface(
                  onClick = { viewModel.updateWizardDraft { it.copy(dateISO = iso) } },
                  shape = RoundedCornerShape(12.dp),
                  color =
                    if (sel) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  border =
                    BorderStroke(
                      1.dp,
                      if (sel) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                  Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (sel) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  )
                }
              }
              Surface(
                onClick = { viewModel.openDatePicker("wizard") },
                shape = RoundedCornerShape(12.dp),
                color =
                  if (isCustomDate) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                border =
                  BorderStroke(
                    1.dp,
                    if (isCustomDate) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                  ),
                modifier = Modifier.testTag("wizard_calendar_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = if (isCustomDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (isCustomDate) Format.formatDateUz(d.dateISO) else "Boshqa sana",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (isCustomDate) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(
                WizardTimeMode.SCHEDULED to "Aniq soatda",
                WizardTimeMode.DATE_ONLY to "Faqat sana (vaqti kelishiladi)",
              ).forEach { (mode, lbl) ->
                val sel = d.timeMode == mode
                Surface(
                  onClick = { viewModel.updateWizardDraft { it.copy(timeMode = mode) } },
                  shape = RoundedCornerShape(12.dp),
                  color =
                    if (sel) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  border =
                    BorderStroke(
                      1.dp,
                      if (sel) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    ),
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }
            }

            if (d.timeMode == WizardTimeMode.SCHEDULED) {
              OutlinedTextField(
                value = d.time,
                onValueChange = { txt -> viewModel.updateWizardDraft { it.copy(time = txt) } },
                label = { Text("Soat (24 soatlik format, masalan 09:30)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().testTag("wizard_time_input"),
              )
            }
          }

          3 -> {
            Text(
              "3. Joylar soni, bagaj va narx",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Bo‘sh o‘rinlar",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = {
                    viewModel.updateWizardDraft { it.copy(seats = (it.seats - 1).coerceIn(1, 8)) }
                  }
                ) {
                  Icon(Icons.Outlined.Remove, contentDescription = "Kamaytirish")
                }
                Text(
                  text = "${d.seats} kishi",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                )
                IconButton(
                  onClick = {
                    viewModel.updateWizardDraft { it.copy(seats = (it.seats + 1).coerceIn(1, 8)) }
                  }
                ) {
                  Icon(Icons.Outlined.Add, contentDescription = "Oshirish")
                }
              }
            }

            Text("Bagaj turi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf("Bagaj yo‘q", "Kichik bagaj", "Katta bagaj").forEach { lug ->
                val sel = d.luggage == lug
                Surface(
                  onClick = { viewModel.updateWizardDraft { it.copy(luggage = lug) } },
                  shape = RoundedCornerShape(100.dp),
                  color =
                    if (sel) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  border =
                    BorderStroke(
                      1.dp,
                      if (sel) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                  Text(
                    text = lug,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }

            var priceText by remember(state.editingListingId, state.wizardStep) {
              mutableStateOf(if (d.price > 0) d.price.toString() else "")
            }
            LaunchedEffect(d.price) {
              val parsed = priceText.toIntOrNull() ?: 0
              if (d.price > 0 && d.price != parsed) {
                priceText = d.price.toString()
              }
            }
            OutlinedTextField(
              value = priceText,
              onValueChange = { txt ->
                val digits = txt.filter { it.isDigit() }.take(9)
                priceText = digits
                viewModel.updateWizardDraft { it.copy(price = digits.toIntOrNull() ?: 0) }
              },
              label = { Text("1 kishi uchun narx (so‘m)") },
              placeholder = { Text("Masalan: 50000") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("wizard_price_input"),
            )

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              val total = d.price * d.seats
              val comm = (total * commRate).toInt()
              val commPctLabel =
                if (state.commissionPercent % 1.0 == 0.0) state.commissionPercent.toInt().toString()
                else state.commissionPercent.toString()
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Jami tushum: ${formatSum(total)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Platforma komissiyasi ($commPctLabel%): ${formatSum(comm)} · Sof: ${formatSum(total - comm)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            WizardAiAssistantCard(state = state, viewModel = viewModel, showApplyNote = false)
          }

          4 -> {
            Text(
              "4. Ma’lumotlarni tekshirish va joylash",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                SummaryLine("Yo‘nalish", "${d.fromDist} – ${d.toDist}")
                SummaryLine(
                  "Sana va vaqt",
                  "${Format.formatDateUz(d.dateISO)} · ${if (d.timeMode == WizardTimeMode.DATE_ONLY) "Kelishiladi" else d.time}",
                )
                SummaryLine("Joy / Bagaj", "${d.seats} kishi · ${d.luggage}")
                SummaryLine("Narx", "${formatSum(d.price)} / kishi (jami ${formatSum(d.price * d.seats)})")
                SummaryLine("Nuqtalar", "${d.pickup.ifBlank { "-" }} – ${d.dropoff.ifBlank { "-" }}")
                if (d.car.isNotBlank()) SummaryLine("Avtomobil", d.car)
              }
            }
            OutlinedTextField(
              value = d.note,
              onValueChange = { txt -> viewModel.updateWizardDraft { it.copy(note = txt) } },
              label = { Text("Qo‘shimcha izoh (ixtiyoriy)") },
              modifier = Modifier.fillMaxWidth(),
            )
            WizardAiAssistantCard(state = state, viewModel = viewModel, showApplyNote = true)
          }
        }

        if (state.wizardError != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = state.wizardError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        if (!canPublishDriverTrip) {
          Text(
            text =
              when {
                hasDebt -> "E’lon joylash uchun avval hamyondagi komissiya qarzini yoping."
                state.driverVerifState == DriverVerifState.PENDING ->
                  "Hujjatlaringiz tekshiruvdan o‘tgach davom etish tugmasi ochiladi."
                else -> "Davom etishdan oldin yuqoridagi tugma orqali haydovchi hujjatlarini yuboring."
              },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("wizard_gate_hint"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (state.wizardStep > 1) {
            OutlinedButton(
              onClick = { viewModel.wizardStep(-1) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("wizard_back_button"),
            ) {
              Text("Orqaga", fontWeight = FontWeight.SemiBold)
            }
          }
          Button(
            onClick = { viewModel.wizardStep(1) },
            enabled = canPublishDriverTrip && !state.isPublishingWizard,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("wizard_next_button"),
          ) {
            if (state.isPublishingWizard) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
              Text(
                text =
                  when {
                    state.wizardStep < 4 -> "Davom etish"
                    isEditing -> "O‘zgarishlarni saqlash"
                    else -> "E’lonni joylash"
                  },
                fontWeight = FontWeight.Bold,
              )
              if (state.wizardStep == 4) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              } else {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun WizardRoutePickerCard(
  label: String,
  region: String,
  district: String,
  dotColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "$label · ${region.ifBlank { "Hudud" }}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = district.ifBlank { "Tanlang" },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun SummaryLine(k: String, v: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun WizardAiAssistantCard(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  showApplyNote: Boolean,
) {
  val suggestion = state.wizardAiSuggestion
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("wizard_ai_assistant_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = "AI Yordamchi",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "AI narx va izoh yordamchisi",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        OutlinedButton(
          onClick = viewModel::generateWizardAiSuggestion,
          enabled = !state.wizardAiLoading,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.testTag("wizard_ai_suggest_button"),
        ) {
          if (state.wizardAiLoading) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
          } else {
            Text(
              text = if (suggestion == null) "Tavsiya olish" else "Yangilash",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (state.wizardAiError != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth().testTag("wizard_ai_error"),
        ) {
          Text(
            text = state.wizardAiError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      if (suggestion != null) {
        Text(
          text = "Tavsiya: ${formatSum(suggestion.suggestedPricePerSeat)} / kishi (${formatSum(suggestion.minPrice)} – ${formatSum(suggestion.maxPrice)})",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        if (suggestion.rationale.isNotBlank()) {
          Text(
            text = suggestion.rationale,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (showApplyNote && suggestion.suggestedNote.isNotBlank()) {
          Text(
            text = "Izoh loyihasi: “${suggestion.suggestedNote}”",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = viewModel::applyWizardAiPrice,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("wizard_ai_apply_price"),
          ) {
            Text("Narxni qo‘llash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
          if (showApplyNote && suggestion.suggestedNote.isNotBlank()) {
            OutlinedButton(
              onClick = viewModel::applyWizardAiNote,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("wizard_ai_apply_note"),
            ) {
              Text("Izohni qo‘llash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}
