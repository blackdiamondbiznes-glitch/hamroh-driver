package uz.hamroh.app.ui.modals

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import uz.hamroh.app.domain.Format
import uz.hamroh.app.domain.UzbekistanGeoCoords
import uz.hamroh.app.model.LegalDocStatus
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.authStrings
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.model.localizedStatusLabel
import uz.hamroh.app.ui.components.RouteOsmMapView
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohSemantic
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.util.GpsIssueKind
import uz.hamroh.app.util.LocationAndIntents
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

@Composable
fun HamrohModalsHost(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  state.infoModal?.let { (title, body) ->
    AlertInfoModal(title = title, body = body, onDismiss = viewModel::closeInfoModal)
  }

  state.activeLegalDocRequest?.let { (docType, docId) ->
    val doc = viewModel.applicableLegalDocument(docType, docId)
    LegalDocumentReaderModal(
      doc = doc,
      emptyFallback = authStrings(state.language).legalNotPublishedBody,
      closeDesc = authStrings(state.language).modalCloseDesc,
      ackLabel = authStrings(state.language).modalAcknowledge,
      onDismiss = viewModel::closeLegalDocument,
    )
  }

  if (state.showReacceptanceModal) {
    val pendingDoc = viewModel.pendingReacceptanceDocument(state)
    if (pendingDoc != null) {
      LegalReacceptanceModal(
        doc = pendingDoc,
        onReadFull = {
          viewModel.openLegalDocument(pendingDoc.type, pendingDoc.id)
        },
        onAccept = viewModel::acceptPendingReacceptance,
        onDismiss = viewModel::dismissReacceptanceModal,
      )
    }
  }

  if (state.showStatsModal) {
    StatsModal(state = state, onDismiss = viewModel::closeStatsModal)
  }

  if (state.showFullMapModal) {
    FullRouteMapModal(
      state = state,
      onGpsUpdated = viewModel::updateDriverLocation,
      onGpsError = viewModel::reportLocationError,
      onSelectRequest = { reqId ->
        viewModel.focusMapRequest(reqId)
        viewModel.closeFullMapModal()
      },
      onDismiss = viewModel::closeFullMapModal,
    )
  }

  state.routePickerSide?.let { side ->
    val initialReg =
      when (side) {
        "from" -> state.fromReg
        "to" -> state.toReg
        "wizard_from" -> state.wizardDraft.fromReg
        "wizard_to" -> state.wizardDraft.toReg
        else -> ""
      }
    RoutePickerModal(
      side = side,
      initialRegion = initialReg,
      regionsMap = state.regionsMap,
      onPick = viewModel::pickRouteDistrict,
      onRetryLoad = viewModel::retryGeoLoad,
      onDismiss = viewModel::closeRoutePicker,
    )
  }

  state.datePickerTarget?.let { target ->
    val initialIso =
      if (target == "wizard") state.wizardDraft.dateISO
      else state.searchDateISO
    HamrohDatePickerModal(
      initialIso = initialIso,
      onConfirmIso = viewModel::applyPickedDateIso,
      onDismiss = viewModel::closeDatePicker,
    )
  }

  if (state.codeEntryBookingId != null) {
    BookingCodeModal(
      isComplete = state.codeEntryIsComplete,
      codeInput = state.codeInput,
      codeError = state.codeError,
      onCodeChange = viewModel::updateCodeInput,
      onSubmit = viewModel::submitDriverCode,
      onDismiss = viewModel::closeCodeEntryModal,
    )
  }

  if (state.showDriverVerifModal) {
    DriverVerificationModal(
      initialCar = state.carInfo,
      onSubmit = { model, color, plate, license ->
        viewModel.submitDriverVerification(model, color, plate, license)
      },
      onDismiss = viewModel::closeDriverVerifModal,
    )
  }

  if (state.showNotificationsModal) {
    NotificationsModal(
      state = state,
      onMarkAll = viewModel::markAllNotifsRead,
      onOpenItem = viewModel::openNotifItem,
      onDismiss = viewModel::closeNotifications,
    )
  }

  if (state.showReviewModal) {
    ReviewModal(
      state = state,
      onSetStars = viewModel::setReviewStars,
      onToggleCrit = viewModel::toggleReviewCriterion,
      onCommentChange = viewModel::updateReviewComment,
      onSubmit = viewModel::submitReview,
      onDismiss = viewModel::closeReviewModal,
    )
  }

  state.activeVerifDrawerId?.let { id ->
    val item = state.verifications.find { it.id == id }
    if (item != null) {
      AdminVerifDrawerModal(
        item = item,
        rejectReason = state.verifRejectReason,
        rejectError = state.verifRejectError,
        onRejectReasonChange = viewModel::updateVerifRejectReason,
        onApprove = { viewModel.approveVerification(id) },
        onReject = { viewModel.rejectVerification(id) },
        onDismiss = viewModel::closeVerifDrawer,
      )
    }
  }

  state.activeDisputeDrawerId?.let { id ->
    val d = state.disputes.find { it.id == id }
    if (d != null) {
      AlertInfoModal(
        title = "Nizo: #${d.id}",
        body = "Yo‘nalish: ${d.route}\nSana: ${d.tripDate}\nSumma: ${formatSum(d.finalPrice)} (${d.paymentMethod})\nHolat: ${localizedStatusLabel(d.status)}",
        onDismiss = viewModel::closeDisputeDrawer,
      )
    }
  }

  state.activeSafetyDrawerId?.let { id ->
    val s = state.safetyItems.find { it.id == id }
    if (s != null) {
      Dialog(onDismissRequest = viewModel::closeSafetyDrawer) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Xavfsizlik signali: #${s.id}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = "Bandlov: ${s.bookingId}\nKategoriya: ${s.category}\nHolat: ${localizedStatusLabel(s.status)}\nIzoh: ${s.description.ifBlank { "-" }}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = viewModel::closeSafetyDrawer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text("Yopish")
              }
              if (s.status != "resolved") {
                Button(
                  onClick = { viewModel.resolveComplaint(s.id, "Moderator hal qildi") },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Text("Hal qilindi", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LegalDocumentReaderModal(
  doc: LegalDocumentVersion?,
  emptyFallback: String,
  closeDesc: String,
  ackLabel: String,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = doc?.title ?: LegalDocType.TERMS_OF_SERVICE.titleUz,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
            )
            if (doc != null) {
              val tokens = HamrohThemeTokens.colors
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(100.dp),
                  color =
                    if (doc.status == LegalDocStatus.ACTIVE) tokens.successContainer
                    else tokens.warningContainer,
                ) {
                  Text(
                    text = "${doc.status.labelUz} · v${doc.version}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (doc.status == LegalDocStatus.ACTIVE) tokens.onSuccessContainer
                      else tokens.onWarningContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Text(
                  text = doc.effectiveDateLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = closeDesc)
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (doc == null) {
          Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(emptyFallback, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
              Text(ackLabel, fontWeight = FontWeight.Bold)
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = "Operator: ${doc.operatorLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = doc.statusNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            items(doc.sections) { sec ->
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "${sec.number}. ${sec.title}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary,
                )
                sec.bodyBlocks.forEach { block ->
                  Text(
                    text = block,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("legal_reader_close_button"),
          ) {
            Text(ackLabel, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun LegalReacceptanceModal(
  doc: LegalDocumentVersion,
  onReadFull: () -> Unit,
  onAccept: () -> Unit,
  onDismiss: () -> Unit,
) {
  var checked by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = "Yangilangan shartlar (v${doc.version})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        Text(
          text = "${doc.title} yangilandi. Kuchga kirish sanasi: ${doc.effectiveDateLabel}. Davom etish uchun tanishib chiqing va tasdiqlang.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = onReadFull,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Hujjatni to‘liq o‘qish", fontWeight = FontWeight.SemiBold)
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { checked = !checked },
        ) {
          Checkbox(checked = checked, onCheckedChange = { checked = it })
          Text(
            text = "Yangilangan ${doc.title} (${doc.version}) bilan tanishdim va roziman",
            style = MaterialTheme.typography.bodySmall,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Keyinroq")
          }
          Button(
            onClick = onAccept,
            enabled = checked,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("reacceptance_confirm_button"),
          ) {
            Text("Tasdiqlash", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun AlertInfoModal(
  title: String,
  body: String,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Tushunarli", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun StatsModal(
  state: HamrohUiState,
  onDismiss: () -> Unit,
) {
  val summary = state.analyticsSummary
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Statistika va hamyon", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        StatLine("Bonus balans", formatSum(state.walletBonusBalance))
        StatLine("Shaxsiy hisob", formatSum(state.walletPersonalBalance))
        StatLine("Komissiya qarzi", formatSum(state.walletDebt))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        StatLine("Yakunlangan safarlar", "${summary.completedCount} ta (${summary.completionRatePercent}%)")
        StatLine("Yalpi tushum", formatSum(summary.grossEarningsSum))
        StatLine("Sof daromad (taxminiy)", formatSum(summary.netEarningsSum))
        StatLine("O‘rtacha chek", formatSum(summary.averageTripFare))
        StatLine("O‘rtacha reyting", "${state.averageRating} (${state.ratingCount} baho)")
        Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Text("Yopish", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun FullRouteMapModal(
  state: HamrohUiState,
  onGpsUpdated: (Double, Double) -> Unit,
  onGpsError: (String) -> Unit,
  onSelectRequest: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val tokens = HamrohThemeTokens.colors
  val fromCoord = UzbekistanGeoCoords.resolve(state.fromReg, state.fromDist)
  val toCoord = UzbekistanGeoCoords.resolve(state.toReg, state.toDist)
  val distKm = UzbekistanGeoCoords.distanceKm(fromCoord, toCoord)

  var gpsIssue by remember { mutableStateOf<Pair<String, GpsIssueKind>?>(null) }
  var gpsLocating by remember { mutableStateOf(false) }
  var gpsCenterNonce by remember { mutableIntStateOf(0) }

  val runLocationFetch = {
    gpsLocating = true
    gpsIssue = null
    LocationAndIntents.fetchCurrentLocation(
      context = context,
      onSuccess = { lat, lon ->
        gpsLocating = false
        gpsIssue = null
        gpsCenterNonce++
        onGpsUpdated(lat, lon)
      },
      onError = { msg, kind ->
        gpsLocating = false
        gpsIssue = msg to kind
        onGpsError(msg)
      },
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
      val granted =
        grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        runLocationFetch()
      } else {
        val msg = "Joylashuv ruxsati berilmagan. Sozlamalardan ruxsat bering."
        gpsLocating = false
        gpsIssue = msg to GpsIssueKind.PERMISSION_DENIED
        onGpsError(msg)
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier =
        Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(10.dp)
          .testTag("full_route_map_modal"),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = "${state.fromDist.ifBlank { "Jo‘nash" }} → ${state.toDist.ifBlank { "Manzil" }}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Taxminiy masofa: ~$distKm km · ${state.filteredPassengerRequests.size} ta so‘rov",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = "Yopish")
          }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          RouteOsmMapView(
            fromCoord = fromCoord,
            fromLabel = state.fromDist,
            toCoord = toCoord,
            toLabel = state.toDist,
            passengerRequests = state.filteredPassengerRequests,
            driverLatLon = state.driverLatLon,
            isDark = state.isDark,
            isOnline = state.isOnline,
            allowScrollParentSteal = false,
            gpsCenterNonce = gpsCenterNonce,
            onSelectRequest = onSelectRequest,
            modifier = Modifier.fillMaxSize(),
          )
        }

        if (gpsIssue != null) {
          val (msg, kind) = gpsIssue!!
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = tokens.warningContainer,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Outlined.LocationOff, contentDescription = null, tint = tokens.warning, modifier = Modifier.size(18.dp))
              Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.onWarningContainer,
                modifier = Modifier.weight(1f),
              )
              if (kind == GpsIssueKind.PERMISSION_DENIED || kind == GpsIssueKind.GPS_DISABLED) {
                TextButton(
                  onClick = {
                    if (kind == GpsIssueKind.GPS_DISABLED) LocationAndIntents.openDeviceLocationSettings(context)
                    else LocationAndIntents.openAppLocationSettings(context)
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                  Icon(Icons.Outlined.Settings, contentDescription = null, tint = tokens.onWarningContainer, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Sozlamalar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tokens.onWarningContainer)
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              if (LocationAndIntents.hasLocationPermission(context)) {
                runLocationFetch()
              } else {
                permissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  )
                )
              }
            },
            enabled = !gpsLocating,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).testTag("full_map_gps_button"),
          ) {
            if (gpsLocating) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Outlined.MyLocation, contentDescription = "Joylashuvim", modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("Joylashuvim", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          Button(
            onClick = {
              val launched =
                LocationAndIntents.openExternalNavigator(
                  context = context,
                  lat = toCoord.lat,
                  lon = toCoord.lon,
                  label = state.toDist.ifBlank { state.toReg },
                )
              if (!launched) {
                onGpsError("Navigator ilovasi topilmadi")
              }
            },
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).testTag("full_map_navigator_button"),
          ) {
            Icon(Icons.Outlined.Navigation, contentDescription = "Navigator", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Navigator", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }
}

@Composable
private fun StatLine(k: String, v: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun RoutePickerModal(
  side: String,
  initialRegion: String,
  regionsMap: Map<String, List<String>>,
  onPick: (String, String) -> Unit,
  onRetryLoad: () -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedRegion by remember(regionsMap, side, initialRegion) {
    val preferred = initialRegion.takeIf { it.isNotBlank() && it in regionsMap }
    mutableStateOf(preferred ?: regionsMap.keys.firstOrNull().orEmpty())
  }
  val districts = regionsMap[selectedRegion].orEmpty()
  val isFrom = side == "from" || side == "wizard_from"

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isFrom) "Qayerdan jo‘naysiz?" else "Qayerga borasiz?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Yopish") }
        }
        if (regionsMap.isEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Hududlar ma’lumoti topilmadi.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = onRetryLoad,
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("Qayta yuklash", fontWeight = FontWeight.SemiBold)
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            LazyColumn(modifier = Modifier.weight(1f).height(340.dp)) {
              items(regionsMap.keys.toList()) { reg ->
                val sel = reg == selectedRegion
                Surface(
                  onClick = { selectedRegion = reg },
                  shape = RoundedCornerShape(10.dp),
                  color = if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = reg,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                  )
                }
              }
            }
            LazyColumn(modifier = Modifier.weight(1f).height(340.dp)) {
              items(districts) { dist ->
                Surface(
                  onClick = { onPick(selectedRegion, dist) },
                  shape = RoundedCornerShape(10.dp),
                  color = Color.Transparent,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = dist,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HamrohDatePickerModal(
  initialIso: String,
  onConfirmIso: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val today = remember { LocalDate.now() }
  val todayMillis = remember(today) { today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
  val initialDate =
    remember(initialIso, today) {
      runCatching { LocalDate.parse(initialIso.trim()) }.getOrNull()?.takeIf { !it.isBefore(today) } ?: today
    }
  val initialMillis = remember(initialDate) { initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
  val pickerState =
    rememberDatePickerState(
      initialSelectedDateMillis = initialMillis,
      selectableDates =
        object : SelectableDates {
          override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayMillis

          override fun isSelectableYear(year: Int): Boolean = year >= today.year
        },
    )

  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          val millis = pickerState.selectedDateMillis ?: initialMillis
          val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
          onConfirmIso(picked.toString())
        },
      ) {
        Text("Tanlash", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Bekor")
      }
    },
  ) {
    DatePicker(state = pickerState)
  }
}

@Composable
private fun BookingCodeModal(
  isComplete: Boolean,
  codeInput: String,
  codeError: String?,
  onCodeChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (isComplete) "Safarni yakunlash (kod)" else "Yo‘lovchi kodini kiriting",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text =
            if (isComplete) "Safarni yakunlash va to‘lovni qayd etish uchun tasdiqlash kodini kiriting."
            else "Safarni boshlash uchun yo‘lovchining 4-6 xonali kodini kiriting.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = codeInput,
          onValueChange = onCodeChange,
          placeholder = { Text("Kod") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("driver_code_input"),
        )
        if (codeError != null) {
          Text(codeError, style = MaterialTheme.typography.bodySmall, color = HamrohSemantic.Rose)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text("Bekor")
          }
          Button(
            onClick = onSubmit,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("driver_code_submit"),
          ) {
            Text("Tasdiqlash", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun DriverVerificationModal(
  initialCar: String,
  onSubmit: (model: String, color: String, plate: String, license: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var carModel by remember { mutableStateOf(initialCar.substringBefore("·").trim()) }
  var carColor by remember { mutableStateOf(initialCar.substringAfter("·", "").trim()) }
  var carPlate by remember { mutableStateOf("") }
  var license by remember { mutableStateOf("") }
  var formError by remember { mutableStateOf<String?>(null) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Haydovchi hujjatlari", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        OutlinedTextField(
          value = carModel,
          onValueChange = { carModel = it; formError = null },
          label = { Text("Avtomobil rusumi (masalan: Chevrolet Cobalt)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = carColor,
          onValueChange = { carColor = it; formError = null },
          label = { Text("Rangi (masalan: Oq)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = carPlate,
          onValueChange = { carPlate = it; formError = null },
          label = { Text("Davlat raqami (masalan: 70 A 452 BA)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = license,
          onValueChange = { license = it; formError = null },
          label = { Text("Guvohnoma seriya va raqami") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (formError != null) {
          Text(formError!!, style = MaterialTheme.typography.bodySmall, color = HamrohSemantic.Rose)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text("Bekor")
          }
          Button(
            onClick = {
              if (carModel.isBlank() || carPlate.isBlank() || license.isBlank()) {
                formError = "Barcha maydonlarni to‘ldiring."
              } else {
                onSubmit(carModel, carColor, carPlate, license)
              }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("submit_driver_verif_button"),
          ) {
            Text("Yuborish", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun NotificationsModal(
  state: HamrohUiState,
  onMarkAll: () -> Unit,
  onOpenItem: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Bildirishnomalar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          TextButton(onClick = onMarkAll) {
            Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Barchasi o‘qilgan")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (state.notifications.isEmpty()) {
          Text(
            text = "Hozircha bildirishnomalar yo‘q.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.notifications) { n ->
              Surface(
                onClick = { onOpenItem(n.id) },
                shape = RoundedCornerShape(14.dp),
                color =
                  if (n.read) MaterialTheme.colorScheme.surfaceContainerLow
                  else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Column(modifier = Modifier.weight(1f)) {
                    Text(n.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text(n.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReviewModal(
  state: HamrohUiState,
  onSetStars: (Int) -> Unit,
  onToggleCrit: (String) -> Unit,
  onCommentChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Safarni baholash", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        if (state.reviewRouteLabel.isNotBlank()) {
          Text(
            text = "${state.reviewRouteLabel} · ${state.reviewCounterpartyName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          (1..5).forEach { star ->
            IconButton(onClick = { onSetStars(star) }) {
              Icon(
                imageVector = if (star <= state.reviewStars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = "$star yulduz",
                tint = HamrohBrand.AmberWarm,
                modifier = Modifier.size(30.dp),
              )
            }
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Format.REVIEW_CRITERIA.forEach { (key, label) ->
            val sel = key in state.reviewCriteria
            Surface(
              onClick = { onToggleCrit(key) },
              shape = RoundedCornerShape(100.dp),
              color =
                if (sel) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
              border =
                BorderStroke(
                  1.dp,
                  if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }
        OutlinedTextField(
          value = state.reviewComment,
          onValueChange = onCommentChange,
          label = { Text("Qisqa fikr (ixtiyoriy)") },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text("Bekor")
          }
          Button(onClick = onSubmit, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text("Yuborish", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminVerifDrawerModal(
  item: uz.hamroh.app.model.VerificationItem,
  rejectReason: String,
  rejectError: Boolean,
  onRejectReasonChange: (String) -> Unit,
  onApprove: () -> Unit,
  onReject: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(item.driverName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
          IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Yopish") }
        }
        StatLine("Telefon", item.phone)
        StatLine("Hujjat", "${item.docType} · ${item.licenseNumber}")
        StatLine("PINFL", item.pinfl)
        StatLine("Avtomobil", "${item.carModel} (${item.carColor})")
        StatLine("Raqam", item.carPlate)
        StatLine("Qarz", formatSum(item.debt))
        OutlinedTextField(
          value = rejectReason,
          onValueChange = onRejectReasonChange,
          label = { Text("Rad etish sababi (rad etilsa majburiy)") },
          isError = rejectError,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onReject,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Rad etish", color = HamrohSemantic.Rose, fontWeight = FontWeight.Bold)
          }
          val tokens = HamrohThemeTokens.colors
          Button(
            onClick = onApprove,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = tokens.successContainer,
                contentColor = tokens.onSuccessContainer,
              ),
            modifier = Modifier.weight(1f),
          ) {
            Text("Tasdiqlash", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
