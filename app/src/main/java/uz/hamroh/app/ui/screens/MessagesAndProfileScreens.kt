package uz.hamroh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.hamroh.app.R
import uz.hamroh.app.domain.UzbekistanGeoCoords
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.ChatThread
import uz.hamroh.app.model.DriverVerifState
import uz.hamroh.app.model.LegalDocStatus
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.model.formatSumOrZero
import uz.hamroh.app.model.settingsStrings
import uz.hamroh.app.ui.components.EarningsChartCard
import uz.hamroh.app.ui.components.HamrohAssetImage
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohSemantic
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.util.LocationAndIntents
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

@Composable
fun MessagesScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  isDesktop: Boolean,
) {
  if (state.threads.isEmpty()) {
    Box(
      modifier = Modifier.fillMaxSize().padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Hozircha suhbatlar yo‘q",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Yo‘lovchi so‘roviga taklif yuborilgandan yoki bandlov kelgandan keyin suhbat shu yerda ochiladi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    return
  }

  val activeThread =
    state.threads.find { it.id == state.activeThreadId } ?: state.threads.first()

  if (isDesktop) {
    Row(
      modifier = Modifier.widthIn(max = 1160.dp).fillMaxSize().padding(24.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      ThreadListPane(
        threads = state.threads,
        activeId = activeThread.id,
        onSelect = { viewModel.selectChatThread(it, false) },
        modifier = Modifier.width(340.dp).fillMaxHeight(),
      )
      ChatDetailPane(
        state = state,
        thread = activeThread,
        isMobile = false,
        viewModel = viewModel,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  } else {
    if (!state.mobileChatShowingDetail) {
      ThreadListPane(
        threads = state.threads,
        activeId = activeThread.id,
        onSelect = { viewModel.selectChatThread(it, true) },
        modifier = Modifier.fillMaxSize().padding(16.dp),
      )
    } else {
      ChatDetailPane(
        state = state,
        thread = activeThread,
        isMobile = true,
        viewModel = viewModel,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun ThreadListPane(
  threads: List<ChatThread>,
  activeId: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Text(
        text = "Xabarlar",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(16.dp),
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(threads) { th ->
          val sel = th.id == activeId
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  if (sel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                  else Color.Transparent
                )
                .clickable { onSelect(th.id) }
                .padding(14.dp)
                .testTag("thread_item_${th.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = th.name.take(2).uppercase(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = th.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = th.timeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = th.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      }
    }
  }
}

@Composable
private fun ChatDetailPane(
  state: HamrohUiState,
  thread: ChatThread,
  isMobile: Boolean,
  viewModel: HamrohViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val tokens = HamrohThemeTokens.colors
  val hasDebt = state.walletDebt > 0 || state.driverVerifState == DriverVerifState.DEBT
  val canOperateAsDriver = state.driverVerifState == DriverVerifState.APPROVED && !hasDebt
  val bothConfirmed = thread.myConfirmed && thread.otherConfirmed
  val subtitleParts = thread.subtitle.split(" → ")
  val subtitleDisplay =
    if (subtitleParts.size >= 2) "${subtitleParts[0]} – ${subtitleParts[1]}" else thread.subtitle
  val routePart = thread.subtitle.substringBefore(" · ").trim()
  Surface(
    shape = if (isMobile) RoundedCornerShape(0.dp) else RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = if (isMobile) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isMobile) {
          IconButton(
            onClick = viewModel::closeMobileChatDetail,
            modifier = Modifier.testTag("chat_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Orqaga")
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = thread.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = subtitleDisplay,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (bothConfirmed && thread.phone.isNotBlank()) {
          IconButton(
            onClick = { LocationAndIntents.dialPhone(context, thread.phone) },
            modifier = Modifier.testTag("chat_call_button"),
          ) {
            Icon(
              Icons.Outlined.Phone,
              contentDescription = "Qo‘ng‘iroq qilish",
              tint = tokens.success,
            )
          }
        }
        IconButton(
          onClick = {
            val (_, dest) = UzbekistanGeoCoords.resolveRoute(routePart)
            val label = routePart.split("→").lastOrNull()?.trim().orEmpty()
            LocationAndIntents.openExternalNavigator(context, dest.lat, dest.lon, label)
          },
          modifier = Modifier.testTag("chat_navigator_button"),
        ) {
          Icon(
            Icons.Outlined.Navigation,
            contentDescription = "Navigator",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Surface(
        color = if (bothConfirmed) tokens.successContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (bothConfirmed) Icons.Outlined.Phone else Icons.Outlined.Lock,
            contentDescription = null,
            tint = if (bothConfirmed) tokens.success else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                when {
                  bothConfirmed && thread.phone.isNotBlank() ->
                    "Ikki tomon tasdiqladi! Aloqa: ${thread.phone}"
                  bothConfirmed ->
                    "Ikki tomon tasdiqladi! Safar holati faol."
                  thread.myConfirmed -> "Siz tasdiqladingiz · Ikkinchi tomon kutilmoqda"
                  else -> "Aloqa ikki tomonlama tasdiqdan keyin ochiladi"
                },
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Bold,
              color = if (bothConfirmed) tokens.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${formatSum(thread.pricePerSeat)} / kishi · ${thread.seats} joy",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (!thread.myConfirmed) {
            Button(
              onClick = viewModel::confirmTripTerms,
              enabled = canOperateAsDriver,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("confirm_terms_button"),
            ) {
              Text("Tasdiqlash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      if (!canOperateAsDriver) {
        Surface(
          color =
            when {
              hasDebt || state.driverVerifState == DriverVerifState.REJECTED -> MaterialTheme.colorScheme.errorContainer
              state.driverVerifState == DriverVerifState.PENDING -> tokens.warningContainer
              else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            },
          modifier = Modifier.fillMaxWidth().testTag("chat_driver_gate_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text =
                when {
                  hasDebt -> "Komissiya qarzi yopilmaguncha kelishuv va narx takliflari cheklangan."
                  state.driverVerifState == DriverVerifState.PENDING -> "Hujjatlaringiz tekshirilmoqda"
                  state.driverVerifState == DriverVerifState.REJECTED ->
                    if (state.driverRejectionReason.isNotBlank()) {
                      "Ariza rad etilgan: ${state.driverRejectionReason}"
                    } else {
                      "Ariza rad etilgan. Hujjatlarni qayta yuboring."
                    }
                  else -> "Haydovchi hujjatlari tasdiqlanmagan."
                },
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.weight(1f),
            )
            if (!hasDebt && state.driverVerifState != DriverVerifState.PENDING) {
              TextButton(
                onClick = viewModel::openDriverVerifModal,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("chat_open_verif_button"),
              ) {
                Text(
                  text =
                    if (state.driverVerifState == DriverVerifState.REJECTED) "Qayta yuborish"
                    else "Hujjat yuborish",
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      if (state.chatErrorVisible) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Xabarlarni yuklashda xatolik yuz berdi.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = viewModel::retryChatLoad) {
              Text("Qayta urinish", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(thread.messages) { msg ->
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (msg.fromMe) Alignment.End else Alignment.Start,
          ) {
            Surface(
              shape =
                RoundedCornerShape(
                  topStart = 16.dp,
                  topEnd = 16.dp,
                  bottomStart = if (msg.fromMe) 16.dp else 4.dp,
                  bottomEnd = if (msg.fromMe) 4.dp else 16.dp,
                ),
              color =
                if (msg.fromMe) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.widthIn(max = 310.dp),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (msg.kind == "proposal" && msg.proposedPrice != null) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color =
                      if (msg.fromMe) Color.White.copy(alpha = 0.2f)
                      else MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text = "Narx taklifi: ${formatSum(msg.proposedPrice)}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color =
                        if (msg.fromMe) Color.White
                        else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                Text(
                  text = msg.text,
                  style = MaterialTheme.typography.bodyMedium,
                  color =
                    if (msg.fromMe) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                )
                if (msg.kind == "proposal" &&
                  !msg.fromMe &&
                  (msg.proposalStatus.isNullOrBlank() || msg.proposalStatus == "pending")
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { viewModel.respondToProposal(msg.id, true) },
                      enabled = canOperateAsDriver,
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.testTag("accept_proposal_${msg.id}"),
                    ) {
                      Text("Qabul", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                      onClick = { viewModel.respondToProposal(msg.id, false) },
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.testTag("reject_proposal_${msg.id}"),
                    ) {
                      Text("Rad etish", style = MaterialTheme.typography.labelSmall, color = HamrohSemantic.Rose)
                    }
                  }
                }
              }
            }
            Text(
              text = msg.meta,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
            )
            if (!msg.fromMe && msg.text.isNotBlank()) {
              val msgKey = msg.id.ifBlank { "${msg.createdAt}_${msg.text.hashCode()}" }
              val translated = state.chatTranslations[msgKey]
              val isTranslating = state.translatingMessageId == msgKey
              if (translated != null) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                  modifier = Modifier.widthIn(max = 310.dp).padding(top = 4.dp).testTag("chat_translated_$msgKey"),
                ) {
                  Text(
                    text = translated,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              } else {
                TextButton(
                  onClick = { viewModel.translateChatMessage(msgKey, msg.text) },
                  enabled = state.translatingMessageId == null,
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                  modifier = Modifier.testTag("chat_translate_btn_$msgKey"),
                ) {
                  if (isTranslating) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                  } else {
                    Icon(Icons.Outlined.Translate, contentDescription = "Tarjima", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                  }
                  Text("Tarjima", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }

      if (state.chatTranslateError != null || state.chatAiRepliesError != null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth().testTag("chat_ai_error_banner"),
        ) {
          Text(
            text = state.chatTranslateError ?: state.chatAiRepliesError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      val quickList =
        if (state.chatAiReplies.isNotEmpty()) state.chatAiReplies
        else listOf("Qayerda uchrashamiz?", "Soat nechada chiqamiz?", "Narxni kelishamizmi?")

      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = viewModel::generateChatAiReplies,
          shape = RoundedCornerShape(100.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("chat_ai_replies_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (state.chatAiRepliesLoading) {
              CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
            } else {
              Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = "AI Javoblar",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text = "AI Javob",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        quickList.forEach { quick ->
          Surface(
            onClick = { viewModel.insertQuickReply(quick) },
            shape = RoundedCornerShape(100.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text = quick,
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = state.chatInput,
          onValueChange = viewModel::updateChatInput,
          placeholder = { Text("Xabar yozing...") },
          singleLine = true,
          shape = RoundedCornerShape(100.dp),
          modifier = Modifier.weight(1f).testTag("chat_input"),
        )
        OutlinedButton(
          onClick = { viewModel.sendOfferMsg() },
          enabled = canOperateAsDriver,
          shape = RoundedCornerShape(100.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier.testTag("send_proposal_button"),
        ) {
          Text("Taklif", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        IconButton(
          onClick = viewModel::sendChatMsg,
          modifier =
            Modifier
              .size(46.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .testTag("chat_send_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Send,
            contentDescription = "Yuborish",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
fun ProfileScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  val tokens = HamrohThemeTokens.colors
  val completedTripsCount = state.bookings.count { it.rawStatus == "completed" }

  Column(
    modifier =
      Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(60.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = state.profileInitials,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = state.profileName.ifBlank { "Foydalanuvchi" },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = state.profilePhone,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp),
          ) {
            Icon(Icons.Outlined.Star, contentDescription = null, tint = HamrohBrand.AmberWarm, modifier = Modifier.size(16.dp))
            Text(
              text = "${state.averageRating} (${state.ratingCount} baho) · $completedTripsCount ta safar",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    WalletCard(state = state, viewModel = viewModel)

    EarningsChartCard(
      analytics = state.analyticsSummary,
      language = state.language,
    )

    DriverAiInsightsCard(state = state, viewModel = viewModel)

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth().testTag("profile_driver_status_card"),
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          ) {
            Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Haydovchi maqomi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Surface(
            shape = RoundedCornerShape(100.dp),
            color =
              when (state.driverVerifState) {
                DriverVerifState.APPROVED -> tokens.successContainer
                DriverVerifState.DEBT, DriverVerifState.REJECTED -> MaterialTheme.colorScheme.errorContainer
                DriverVerifState.PENDING -> tokens.warningContainer
                DriverVerifState.UNVERIFIED -> MaterialTheme.colorScheme.primaryContainer
              },
          ) {
            Text(
              text = state.driverVerifState.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color =
                when (state.driverVerifState) {
                  DriverVerifState.APPROVED -> tokens.onSuccessContainer
                  DriverVerifState.DEBT, DriverVerifState.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
                  DriverVerifState.PENDING -> tokens.onWarningContainer
                  DriverVerifState.UNVERIFIED -> MaterialTheme.colorScheme.primary
                },
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        Text(
          text = state.carInfo.takeIf { it.isNotBlank() } ?: "Avtomobil ma’lumoti kiritilmagan",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.driverVerifState == DriverVerifState.PENDING) {
          Text(
            text = "Hujjatlaringiz tekshirilmoqda.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.warning,
          )
        } else if (state.driverVerifState == DriverVerifState.REJECTED) {
          Text(
            text =
              if (state.driverRejectionReason.isNotBlank()) {
                "Rad etish sababi: ${state.driverRejectionReason}"
              } else {
                "Hujjatlarda noaniqlik aniqlandi. Iltimos, qayta yuboring."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else if (state.driverVerifState == DriverVerifState.DEBT) {
          Text(
            text = "Komissiya qarzi (${formatSumOrZero(state.walletDebt)}) yopilgach e’lon joylash ochiladi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        if (state.driverVerifState == DriverVerifState.UNVERIFIED || state.driverVerifState == DriverVerifState.REJECTED) {
          OutlinedButton(
            onClick = viewModel::openDriverVerifModal,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("profile_driver_verif_button"),
          ) {
            Text(
              text =
                if (state.driverVerifState == DriverVerifState.REJECTED) "Hujjatlarni qayta yuborish"
                else "Hujjatlarni yuborish",
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        ProfileMenuRow(
          icon = Icons.Outlined.BarChart,
          title = "Statistika va hamyon tarixi",
          onClick = viewModel::openStatsModal,
          tag = "profile_stats_row",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ProfileMenuRow(
          icon = Icons.Outlined.Settings,
          title = "Sozlamalar",
          subtitle = "${state.language.nativeName} · Qoidalar va roziliklar",
          onClick = viewModel::openProfileSettings,
          tag = "profile_settings_row",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ProfileMenuRow(
          icon = Icons.AutoMirrored.Outlined.Logout,
          title = "Hisobdan chiqish",
          tint = HamrohSemantic.Rose,
          onClick = viewModel::signOutToAuth,
          tag = "profile_logout_row",
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
fun ProfileSettingsScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  val tokens = HamrohThemeTokens.colors
  val strings = settingsStrings(state.language)
  val termsDoc = viewModel.applicableLegalDocument(LegalDocType.TERMS_OF_SERVICE)
  val privacyDoc = viewModel.applicableLegalDocument(LegalDocType.PRIVACY_POLICY)
  val pendingReaccept = viewModel.pendingReacceptanceDocument(state)
  val optionalGranted = viewModel.currentUserOptionalConsent(state)
  val history = viewModel.currentUserAcceptanceHistory(state)

  Column(
    modifier =
      Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(
        onClick = viewModel::closeProfileSettings,
        modifier = Modifier.testTag("settings_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.backDesc)
      }
      Text(
        text = strings.screenTitle,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
      )
    }

    if (pendingReaccept != null) {
      Surface(
        onClick = viewModel::openReacceptanceModal,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth().testTag("settings_pending_reacceptance_banner"),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Yangilangan shartlar (${pendingReaccept.version}) tasdiqlanmagan",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              text = "Tanishish va tasdiqlash uchun bosing",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }
    }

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
        val followsSystemLang = state.languagePreference == null
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f)) {
            Text(strings.languageSectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(strings.languageSectionDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Surface(
            onClick = { viewModel.setLanguagePreference(null) },
            shape = RoundedCornerShape(12.dp),
            color =
              if (followsSystemLang) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerLow,
            border =
              BorderStroke(
                1.dp,
                if (followsSystemLang) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("settings_lang_system"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Text(
                text =
                  if (followsSystemLang) "${strings.languageSystemLabel} · ${state.language.shortLabel}"
                  else strings.languageSystemLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (followsSystemLang) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (followsSystemLang) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AppLanguage.entries.forEach { lang ->
            val explicitSelected = state.languagePreference == lang
            val effectiveActive = state.language == lang
            Surface(
              onClick = { viewModel.setLanguagePreference(lang) },
              shape = RoundedCornerShape(12.dp),
              color =
                when {
                  explicitSelected -> MaterialTheme.colorScheme.primaryContainer
                  effectiveActive && followsSystemLang -> MaterialTheme.colorScheme.surfaceContainerHigh
                  else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
              border =
                BorderStroke(
                  1.dp,
                  when {
                    explicitSelected -> MaterialTheme.colorScheme.primary
                    effectiveActive && followsSystemLang -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                  },
                ),
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("settings_lang_${lang.code}"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = lang.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color =
                    if (effectiveActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = lang.nativeName,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (effectiveActive) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector =
              when (state.themePreference) {
                ThemePreference.SYSTEM -> Icons.Outlined.BrightnessAuto
                ThemePreference.LIGHT -> Icons.Outlined.LightMode
                ThemePreference.DARK -> Icons.Outlined.DarkMode
              },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(strings.darkModeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text =
                when (state.themePreference) {
                  ThemePreference.SYSTEM ->
                    "${strings.themeSystemDesc} (${if (state.isDark) strings.themeDarkLabel else strings.themeLightLabel})"
                  ThemePreference.DARK -> strings.darkModeDescOn
                  ThemePreference.LIGHT -> strings.darkModeDescOff
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val themeChoices =
            listOf(
              Triple(ThemePreference.SYSTEM, Icons.Outlined.BrightnessAuto, strings.themeSystemLabel),
              Triple(ThemePreference.LIGHT, Icons.Outlined.LightMode, strings.themeLightLabel),
              Triple(ThemePreference.DARK, Icons.Outlined.DarkMode, strings.themeDarkLabel),
            )
          themeChoices.forEach { (pref, icon, label) ->
            val selected = state.themePreference == pref
            Surface(
              onClick = { viewModel.setThemePreference(pref) },
              shape = RoundedCornerShape(12.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
              border =
                BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
                ),
              modifier =
                Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("settings_theme_${pref.code}"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(strings.legalSectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(strings.legalSectionDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        if (termsDoc != null) {
          LegalDocumentSummaryCard(
            title = termsDoc.title,
            version = termsDoc.version,
            status = termsDoc.status,
            effectiveLabel = termsDoc.effectiveDateLabel,
            actionLabel = strings.readFullDoc,
            onOpen = { viewModel.openLegalDocument(LegalDocType.TERMS_OF_SERVICE, termsDoc.id) },
            testTag = "settings_open_terms_doc",
          )
        }

        if (privacyDoc != null) {
          LegalDocumentSummaryCard(
            title = strings.privacyNoticeTitle,
            version = privacyDoc.version,
            status = privacyDoc.status,
            effectiveLabel = privacyDoc.effectiveDateLabel,
            actionLabel = strings.readFullDoc,
            onOpen = { viewModel.openLegalDocument(LegalDocType.PRIVACY_POLICY, privacyDoc.id) },
            testTag = "settings_open_privacy_doc",
          )
        }
      }
    }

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
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(strings.consentsSectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(strings.consentsSectionDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.optionalConsentTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(strings.optionalConsentDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
              checked = optionalGranted,
              onCheckedChange = viewModel::toggleUserOptionalConsent,
              modifier = Modifier.testTag("settings_optional_consent_switch"),
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(strings.acceptanceHistoryTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

        if (history.isEmpty()) {
          Text(strings.acceptanceHistoryEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          history.take(6).forEach { rec ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Outlined.CheckCircle,
                  contentDescription = null,
                  tint = if (rec.granted) tokens.success else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${rec.documentType.titleUz} · v${rec.documentVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${rec.acceptanceKind.labelUz} · ${rec.method.labelUz} · ${if (rec.granted) "Rozilik" else "Bekor qilindi"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = rec.acceptedAtIso.take(10),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        Text(
          text = strings.runtimeStorageNote,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        ProfileMenuRow(
          icon = Icons.Outlined.Security,
          title = strings.sosSafetyBtn,
          onClick = {
            viewModel.openInfoModal(
              "Xavfsizlik va SOS",
              "Safar davomida shubhali holat yuz bersa, yaqin insonlaringizga mashina raqami va yo‘nalishni yuboring yoki 102 raqamiga qo‘ng‘iroq qiling.",
            )
          },
          tag = "settings_sos_row",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ProfileMenuRow(
          icon = Icons.Outlined.SupportAgent,
          title = strings.supportBtn,
          onClick = {
            viewModel.openInfoModal(
              "Yordam xizmati",
              "Hamroh qo‘llab-quvvatlash markazi har kuni 08:00 dan 22:00 gacha xizmatingizda.",
            )
          },
          tag = "settings_support_row",
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun LegalDocumentSummaryCard(
  title: String,
  version: String,
  status: LegalDocStatus,
  effectiveLabel: String,
  actionLabel: String,
  onOpen: () -> Unit,
  testTag: String,
) {
  val tokens = HamrohThemeTokens.colors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Surface(
          shape = RoundedCornerShape(100.dp),
          color =
            if (status == LegalDocStatus.ACTIVE) tokens.successContainer
            else tokens.warningContainer,
        ) {
          Text(
            text = "${status.labelUz} · v$version",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (status == LegalDocStatus.ACTIVE) tokens.onSuccessContainer else tokens.onWarningContainer,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }
      Text(
        text = "Kuchga kirish sanasi: $effectiveLabel",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = onOpen,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().testTag(testTag),
      ) {
        Text(actionLabel, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun WalletCard(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  val debtSafe = state.walletDebt.coerceAtLeast(0)
  val bonusSafe = state.walletBonusBalance.coerceAtLeast(0)
  val personalSafe = state.walletPersonalBalance.coerceAtLeast(0)
  val isDebt = debtSafe > 0
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color.Transparent,
    modifier = Modifier.fillMaxWidth().testTag("wallet_card"),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(
            Brush.linearGradient(
              colors =
                if (isDebt) listOf(Color(0xFF9F1239), Color(0xFFBE123C))
                else listOf(HamrohBrand.CobaltDark, HamrohBrand.Cobalt)
            )
          )
    ) {
      HamrohAssetImage(
        drawableRes = R.drawable.img_wallet_bonus,
        contentDescription = null,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier
            .matchParentSize()
            .background(
              if (isDebt) Color(0xFF9F1239).copy(alpha = 0.85f)
              else HamrohBrand.CobaltDark.copy(alpha = 0.82f)
            )
      )
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Hamroh hamyoni",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = Color.White.copy(alpha = 0.18f),
          ) {
            Text(
              text = if (isDebt) "Qarz: ${formatSumOrZero(debtSafe)}" else "Faol balans",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Bonus hisob",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = formatSumOrZero(bonusSafe),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("wallet_bonus_balance"),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Shaxsiy hisob",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = formatSumOrZero(personalSafe),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("wallet_personal_balance"),
            )
          }
        }

        if (isDebt) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Outlined.ReportProblem, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(18.dp))
            Text(
              text = "Qarzni to‘lash orqali haydovchi e’lonlarini qayta faollashtiring.",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
              modifier = Modifier.weight(1f),
            )
            Surface(
              onClick = {
                viewModel.openInfoModal(
                  "Hamyonni to‘ldirish",
                  "Click / Payme orqali to‘lov funksiyasi tez orada ishga tushadi.",
                )
              },
              shape = RoundedCornerShape(10.dp),
              color = Color.White,
            ) {
              Text(
                text = "To‘lash",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = HamrohSemantic.Rose,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileMenuRow(
  icon: ImageVector,
  title: String,
  subtitle: String? = null,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  onClick: () -> Unit,
  tag: String,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 56.dp)
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = if (tint == HamrohSemantic.Rose) tint else MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = tint,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun DriverAiInsightsCard(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  val tokens = HamrohThemeTokens.colors
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("profile_ai_insights_card"),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        ) {
          Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = "AI Tahlil",
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "AI Daromad va safar tahlili",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Button(
          onClick = viewModel::generateProfileAiInsights,
          enabled = !state.profileAiLoading,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("profile_ai_analyze_button"),
        ) {
          if (state.profileAiLoading) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
          } else {
            Text("AI Tahlil", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
        }
      }

      if (state.profileAiError != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth().testTag("profile_ai_error"),
        ) {
          Text(
            text = state.profileAiError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      } else if (state.profileAiNotice != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("profile_ai_empty_notice"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = state.profileAiNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedButton(
              onClick = { viewModel.setTab(UserTab.HOME) },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("profile_ai_empty_cta"),
            ) {
              Text(
                text = "Yo‘lovchi so‘rovlariga o‘tish",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      } else if (state.profileAiInsight.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth().testTag("profile_ai_insight_body"),
        ) {
          Text(
            text = state.profileAiInsight,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
          )
        }
      } else {
        Text(
          text = "Yakunlangan safarlaringiz, sof tushum va komissiya bo‘yicha shaxsiy AI tavsiyalarni oling.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
