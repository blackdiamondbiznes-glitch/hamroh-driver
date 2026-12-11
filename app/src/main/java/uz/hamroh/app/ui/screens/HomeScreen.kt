package uz.hamroh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.hamroh.app.R
import uz.hamroh.app.ai.RequestPriorityHighlight
import uz.hamroh.app.model.BookingItem
import uz.hamroh.app.model.DriverVerifState
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.formatNumberSpaced
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.model.shortDistrict
import uz.hamroh.app.ui.components.DriverOsmMapCard
import uz.hamroh.app.ui.components.HamrohAssetImage
import uz.hamroh.app.ui.components.HamrohRatingBadge
import uz.hamroh.app.ui.components.HamrohRouteText
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohSemantic
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  isDesktop: Boolean,
  isDriverDebt: Boolean,
) {
  PullToRefreshBox(
    isRefreshing = state.isRefreshing,
    onRefresh = { viewModel.refreshAllData(isUserPull = true) },
    modifier = Modifier.fillMaxSize().testTag("home_pull_to_refresh"),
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
      val activeObligation =
        state.bookings.firstOrNull {
          it.rawStatus == "confirmed" || it.rawStatus == "in_progress"
        }
      if (activeObligation != null) {
        ActiveObligationBanner(
          booking = activeObligation,
          onClick = viewModel::handleActiveBannerClick,
        )
      }

      DriverHomeContent(
        state = state,
        viewModel = viewModel,
        isDriverDebt = isDriverDebt,
      )

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun ActiveObligationBanner(
  booking: BookingItem,
  onClick: () -> Unit,
) {
  val tokens = HamrohThemeTokens.colors
  val routeParts = booking.route.split(" → ")
  val fromPart = routeParts.getOrNull(0).orEmpty()
  val toPart = routeParts.getOrNull(1).orEmpty()
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = tokens.cardSurface,
    border = BorderStroke(width = 1.5.dp, color = HamrohBrand.AmberWarm),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("active_obligation_banner"),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.warningContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.DirectionsCar,
          contentDescription = null,
          tint = tokens.warning,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Faol majburiyat · Safar vaqti",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "${booking.date} · ${if (toPart.isNotEmpty()) "$fromPart – $toPart" else booking.route} · Yo‘lovchi kodini kiriting",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = HamrohBrand.Cobalt,
      ) {
        Text(
          text = if (booking.rawStatus == "in_progress") "Yakunlash" else "Kod kiritish",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DriverHomeContent(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  isDriverDebt: Boolean,
) {
  val tokens = HamrohThemeTokens.colors
  val verif = state.driverVerifState
  val hasDebt = isDriverDebt || state.walletDebt > 0 || verif == DriverVerifState.DEBT
  val isVerifBlocked =
    verif == DriverVerifState.UNVERIFIED ||
      verif == DriverVerifState.PENDING ||
      verif == DriverVerifState.REJECTED
  val canOperateAsDriver = verif == DriverVerifState.APPROVED && !hasDebt
  val activeDriverListingsCount = state.myListings.count { it.rawStatus == "active" }
  val activeDriverBookingSeats =
    state.bookings.filter { it.rawStatus in listOf("confirmed", "in_progress") }.sumOf { it.party }

  if (state.driverVerifLoadError.isNotBlank()) {
    Text(
      text = state.driverVerifLoadError,
      style = MaterialTheme.typography.bodySmall,
      color = HamrohSemantic.Rose,
      modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("driver_verif_load_error"),
    )
  }

  if (isVerifBlocked) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = tokens.cardSurface,
      border =
        BorderStroke(
          1.5.dp,
          when (verif) {
            DriverVerifState.PENDING -> tokens.warning
            DriverVerifState.REJECTED -> HamrohSemantic.Rose
            else -> MaterialTheme.colorScheme.primary
          },
        ),
      modifier = Modifier.fillMaxWidth().testTag("driver_verification_status_card"),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            Icons.Outlined.VerifiedUser,
            contentDescription = null,
            tint =
              when (verif) {
                DriverVerifState.PENDING -> tokens.warning
                DriverVerifState.REJECTED -> HamrohSemantic.Rose
                else -> MaterialTheme.colorScheme.primary
              },
          )
          Text(
            text =
              when (verif) {
                DriverVerifState.UNVERIFIED -> "Haydovchi tasdiqlovi talab etiladi"
                DriverVerifState.PENDING -> "Hujjatlaringiz tekshirilmoqda"
                DriverVerifState.REJECTED -> "Ariza rad etilgan · Qayta yuborish kerak"
                DriverVerifState.APPROVED, DriverVerifState.DEBT -> ""
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text =
            when (verif) {
              DriverVerifState.UNVERIFIED ->
                "Safar e’lon qilish va yo‘lovchilarga taklif yuborish uchun haydovchilik guvohnomasi va mashina hujjatlarini yuboring."
              DriverVerifState.PENDING ->
                "Moderatorlar hujjatlaringizni ko‘rib chiqmoqda. Tasdiqlangach barcha imkoniyatlar ochiladi."
              DriverVerifState.REJECTED ->
                if (state.driverRejectionReason.isNotBlank()) {
                  "Sabab: ${state.driverRejectionReason}. Iltimos, hujjatlarni qayta yuboring."
                } else {
                  "Avvalgi hujjatlarda noaniqlik aniqlandi. Iltimos, ma’lumotlarni qayta yuboring."
                }
              DriverVerifState.APPROVED, DriverVerifState.DEBT -> ""
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (verif == DriverVerifState.UNVERIFIED || verif == DriverVerifState.REJECTED) {
          Button(
            onClick = viewModel::openDriverVerifModal,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("open_driver_verif_button"),
          ) {
            Text(
              text = if (verif == DriverVerifState.REJECTED) "Hujjatlarni qayta yuborish" else "Hujjatlarni yuborish",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  if (hasDebt) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.errorContainer,
      modifier = Modifier.fillMaxWidth().testTag("driver_debt_status_card"),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Komissiya qarzi: ${formatSum(state.walletDebt)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
          text = "Naqd safarlardan yig‘ilgan komissiyani to‘lamaguncha yangi e’lon joylashtira olmaysiz.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        TextButton(
          onClick = { viewModel.setTab(UserTab.PROFILE) },
          contentPadding = PaddingValues(horizontal = 4.dp),
          modifier = Modifier.testTag("driver_debt_wallet_button"),
        ) {
          Text(
            "Hamyonga o‘tish →",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
    }
  }

  if (canOperateAsDriver) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = tokens.successContainer,
      border = BorderStroke(1.dp, tokens.successBorder),
      modifier = Modifier.fillMaxWidth().testTag("driver_verified_status_badge"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Outlined.VerifiedUser,
          contentDescription = "Tasdiqlangan haydovchi",
          tint = tokens.success,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Tasdiqlangan haydovchi · Faol",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = tokens.onSuccessContainer,
          modifier = Modifier.weight(1f),
        )
        if (state.carInfo.isNotBlank()) {
          Text(
            text = state.carInfo,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.onSuccessContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DriverKpiCard(
      label = "Faol e’lon",
      value = activeDriverListingsCount.toString(),
      modifier = Modifier.weight(1f).fillMaxHeight(),
      onClick = viewModel::openStatsModal,
    )
    DriverKpiCard(
      label = "Band joylar",
      value = activeDriverBookingSeats.toString(),
      modifier = Modifier.weight(1f).fillMaxHeight(),
      onClick = viewModel::openStatsModal,
    )
    DriverKpiCard(
      label = "Bonus",
      value = formatNumberSpaced(state.walletBonusBalance.coerceAtLeast(0)),
      modifier = Modifier.weight(1f).fillMaxHeight(),
      onClick = viewModel::openStatsModal,
    )
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      HamrohAssetImage(
        drawableRes = R.drawable.img_car_cobalt,
        contentDescription = "Haydovchi e’loni",
        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Yo‘nalish e’lon qilish",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text =
            when {
              hasDebt -> "Komissiya qarzini yopgach ochiladi"
              verif == DriverVerifState.PENDING -> "Hujjatlar tekshirilmoqda"
              verif == DriverVerifState.UNVERIFIED || verif == DriverVerifState.REJECTED ->
                "Avval haydovchi hujjatlarini tasdiqlang"
              else -> state.carInfo.ifBlank { "Avtomobilingiz bilan qulay safar qo‘shing" }
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Button(
        onClick = { viewModel.setTab(UserTab.CREATE) },
        enabled = canOperateAsDriver,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("driver_create_listing_button"),
      ) {
        Text("E’lon", fontWeight = FontWeight.Bold)
      }
    }
  }

  val visibleRequests = state.filteredPassengerRequests

  DriverOsmMapCard(
    fromReg = state.fromReg,
    fromDist = state.fromDist,
    toReg = state.toReg,
    toDist = state.toDist,
    passengerRequests = visibleRequests,
    driverLatLon = state.driverLatLon,
    isDark = state.isDark,
    isOnline = state.isOnline,
    onGpsUpdated = viewModel::updateDriverLocation,
    onGpsError = viewModel::reportLocationError,
    onSelectRequest = { reqId -> viewModel.focusMapRequest(reqId) },
    onExpandMap = viewModel::openFullMapModal,
  )

  val focusedReq = state.focusedMapRequestId?.let { id -> visibleRequests.firstOrNull { it.id == id } }
  if (focusedReq != null) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
      modifier = Modifier.fillMaxWidth().testTag("focused_map_request_banner"),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Xaritadan tanlangan: ${focusedReq.passengerName}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${focusedReq.route} · ${focusedReq.party} kishi · ${formatSum(focusedReq.totalPrice)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (!focusedReq.offered) {
          Button(
            onClick = { viewModel.sendDriverOffer(focusedReq.id) },
            enabled = canOperateAsDriver,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Text("Taklif", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
        }
        IconButton(onClick = { viewModel.focusMapRequest(null) }) {
          Icon(Icons.Outlined.Close, contentDescription = "Yopish")
        }
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
        Text(
          text = "Yo‘lovchi so‘rovlari",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("home_requests_title"),
        )
        Text(
          text = "${visibleRequests.size} ta faol",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedButton(
        onClick = {
          if (state.aiRequestHighlights.isNotEmpty() && state.aiSortRequestsActive) {
            viewModel.toggleAiSortRequests(false)
          } else {
            viewModel.analyzeHomeRequestsWithAi()
          }
        },
        enabled = !state.aiRankingLoading,
        shape = RoundedCornerShape(100.dp),
        border =
          BorderStroke(
            1.dp,
            if (state.aiSortRequestsActive) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
          ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("home_ai_rank_button"),
      ) {
        if (state.aiRankingLoading) {
          CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
        } else {
          Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = "AI Saralash",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (state.aiSortRequestsActive) "AI Saralandi" else "AI Saralash",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChipPill(
        label = "Barchasi",
        selected = !state.driverRequestsRouteOnly,
        onClick = { viewModel.setDriverRequestsRouteOnly(false) },
        modifier = Modifier.testTag("driver_requests_all_chip"),
      )
      FilterChipPill(
        label =
          if (state.fromDist.isNotBlank() && state.toDist.isNotBlank()) {
            "${shortDistrict(state.fromDist)} – ${shortDistrict(state.toDist)}"
          } else {
            "Yo‘nalish bo‘yicha"
          },
        selected = state.driverRequestsRouteOnly,
        onClick = { viewModel.setDriverRequestsRouteOnly(true) },
        modifier = Modifier.testTag("driver_requests_filter_toggle"),
      )
    }

    if (state.aiRankingError != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth().testTag("home_ai_error_banner"),
      ) {
        Text(
          text = state.aiRankingError,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(12.dp),
        )
      }
    } else if (state.aiRankingNotice != null) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("home_ai_empty_notice"),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = state.aiRankingNotice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (visibleRequests.isEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (state.driverRequestsRouteOnly && state.passengerRequests.isNotEmpty()) {
                OutlinedButton(
                  onClick = { viewModel.setDriverRequestsRouteOnly(false) },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("home_ai_show_all_button"),
                ) {
                  Text("Barchasini ko‘rsatish", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              } else {
                OutlinedButton(
                  onClick = { viewModel.refreshAllData(isUserPull = true) },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("home_ai_refresh_button"),
                ) {
                  Text("Yangilash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }

    if (state.driverRequestsRouteOnly) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RouteFieldRow(
              label = "Qayerdan",
              region = state.fromReg.ifBlank { "Hudud" },
              district = state.fromDist.ifBlank { "Tanlang" },
              dotColor = HamrohBrand.Cobalt,
              onClick = { viewModel.openRoutePicker("from") },
              trailingReserve = 48.dp,
              modifier = Modifier.testTag("driver_filter_from_field"),
            )
            RouteFieldRow(
              label = "Qayerga",
              region = state.toReg.ifBlank { "Hudud" },
              district = state.toDist.ifBlank { "Tanlang" },
              dotColor = HamrohBrand.TealMint,
              onClick = { viewModel.openRoutePicker("to") },
              trailingReserve = 48.dp,
              modifier = Modifier.testTag("driver_filter_to_field"),
            )
          }
          Surface(
            onClick = viewModel::swapRoute,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier =
              Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(40.dp)
                .testTag("driver_filter_swap_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.Outlined.SwapVert,
                contentDescription = "Almashtirish",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }

  if (visibleRequests.isEmpty()) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text =
          if (state.driverRequestsRouteOnly) "Tanlangan yo‘nalish bo‘yicha faol yo‘lovchi so‘rovlari topilmadi."
          else "Hozircha faol yo‘lovchi so‘rovlari mavjud emas.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(18.dp),
      )
    }
  } else {
    visibleRequests.forEach { req ->
      PassengerRequestCard(
        req = req,
        highlight = state.aiRequestHighlights[req.id],
        enabled = canOperateAsDriver,
        onOffer = { viewModel.sendDriverOffer(req.id) },
        onCancelOffer = { viewModel.cancelDriverOffer(req.id) },
      )
    }
  }
}

@Composable
private fun FilterChipPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(100.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        1.dp,
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = modifier.defaultMinSize(minHeight = 36.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun RouteFieldRow(
  label: String,
  region: String,
  district: String,
  dotColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  trailingReserve: androidx.compose.ui.unit.Dp = 0.dp,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 14.dp + trailingReserve),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "$label · $region",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = district,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun DriverKpiCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val tokens = HamrohThemeTokens.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.testTag("driver_kpi_$label"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PassengerRequestCard(
  req: PassengerRequestItem,
  highlight: RequestPriorityHighlight? = null,
  enabled: Boolean,
  onOffer: () -> Unit,
  onCancelOffer: () -> Unit,
) {
  val tokens = HamrohThemeTokens.colors
  val routeParts = req.route.split(" → ")
  val fromPart = routeParts.getOrNull(0) ?: req.route
  val toPart = routeParts.getOrNull(1) ?: ""
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("passenger_req_${req.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (highlight != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth().testTag("ai_highlight_${req.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "${highlight.badge}: ${highlight.reason}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "${req.dateLabel} · ${req.time}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          HamrohRouteText(
            from = fromPart,
            to = toPart,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = formatSum(req.totalPrice),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = tokens.success,
          )
          Text(
            text = "${req.party} kishi jami",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${req.party} kishi · ${req.luggage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (req.forOther) {
          Surface(shape = RoundedCornerShape(8.dp), color = HamrohBrand.TealMint.copy(alpha = 0.16f)) {
            Text(
              text = "Birov uchun",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = HamrohBrand.TealDeep,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.padding(end = 8.dp)) {
          Text(
            text = req.passengerName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          HamrohRatingBadge(
            rating = req.rating,
            countText = req.reviewCount.toString(),
          )
        }

        if (req.offered) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = tokens.warningContainer,
            ) {
              Text(
                text = "Javob kutilmoqda",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.onWarningContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
            TextButton(
              onClick = onCancelOffer,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              modifier = Modifier.testTag("cancel_offer_${req.id}"),
            ) {
              Text(
                text = "Bekor",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = HamrohSemantic.Rose,
              )
            }
          }
        } else {
          Button(
            onClick = onOffer,
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("send_offer_${req.id}"),
          ) {
            Text("Taklif yuborish", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
