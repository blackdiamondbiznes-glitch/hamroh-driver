package uz.hamroh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.hamroh.app.BuildConfig
import uz.hamroh.app.R
import uz.hamroh.app.domain.AdminLogic
import uz.hamroh.app.domain.Format
import uz.hamroh.app.model.AdminPage
import uz.hamroh.app.model.AdminPeriod
import uz.hamroh.app.model.LegalDocStatus
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.model.localizedStatusLabel
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohSemantic
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

@Composable
fun AdminShell(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  isDesktop: Boolean,
  modifier: Modifier = Modifier,
) {
  val visiblePages = AdminLogic.visibleAdminPages(state.adminRole, BuildConfig.DEBUG)
  val isFinanceOnly = state.adminRole.isFinanceOnly

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 1.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_hamroh_brand),
            contentDescription = "Hamroh Admin",
            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
          )
          Text(
            text = "Hamroh Admin · ${state.adminRole.label}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = viewModel::toggleTheme) {
            Icon(
              imageVector = if (state.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
              contentDescription = "Mavzu",
            )
          }
          IconButton(
            onClick = viewModel::signOutToAuth,
            modifier = Modifier.testTag("admin_logout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Logout,
              contentDescription = "Chiqish",
              tint = HamrohSemantic.Rose,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    }

    if (!isDesktop) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        visiblePages.forEach { page ->
          val sel = state.adminPage == page
          Surface(
            onClick = { viewModel.setAdminPage(page) },
            shape = RoundedCornerShape(100.dp),
            color =
              if (sel) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.testTag("admin_tab_${page.name.lowercase()}"),
          ) {
            Text(
              text = page.title,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }

    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
      if (isDesktop) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.width(240.dp).fillMaxHeight(),
        ) {
          Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            visiblePages.forEach { page ->
              val sel = state.adminPage == page
              Surface(
                onClick = { viewModel.setAdminPage(page) },
                shape = RoundedCornerShape(12.dp),
                color = if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                modifier = Modifier.fillMaxWidth().testTag("admin_nav_${page.name.lowercase()}"),
              ) {
                Text(
                  text = page.title,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (sel) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
              }
            }
          }
        }
      }

      Column(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        val currentPage = AdminLogic.coerceAllowedPage(state.adminPage, state.adminRole, BuildConfig.DEBUG)
        when (currentPage) {
          AdminPage.PANEL -> AdminDashboardView(state, viewModel, isFinanceOnly, visiblePages)
          AdminPage.VERIFICATION -> AdminVerificationsView(state, viewModel)
          AdminPage.DRIVERS -> AdminDriversView(state, viewModel)
          AdminPage.DISPUTES -> AdminDisputesView(state, viewModel)
          AdminPage.SAFETY -> AdminSafetyView(state, viewModel)
          AdminPage.SETTINGS -> AdminSettingsView(state, viewModel)
          AdminPage.LAB -> if (BuildConfig.DEBUG) AdminLabView(viewModel)
          else -> {
            val cfg = viewModel.buildAdminModuleConfig(currentPage)
            if (cfg != null) AdminModuleGenericView(state, viewModel, cfg)
          }
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun AdminDashboardView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  isFinanceOnly: Boolean,
  visiblePages: List<AdminPage>,
) {
  val metrics = state.currentPeriodMetrics
  val dashboard = state.adminDashboard

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text("Boshqaruv paneli", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      AdminPeriod.entries.forEach { period ->
        val sel = state.adminPeriod == period
        Surface(
          onClick = { viewModel.setAdminPeriod(period) },
          shape = RoundedCornerShape(100.dp),
          color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text(
            text = period.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    AdminMetricCard("Safarlar", metrics.trips, Modifier.weight(1f))
    AdminMetricCard("Jami tushum", metrics.sum, Modifier.weight(1f))
    AdminMetricCard("Komissiya", metrics.comm, Modifier.weight(1f))
    AdminMetricCard("Bonuslar", metrics.bonus, Modifier.weight(1f))
  }

  if (!isFinanceOnly) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (AdminPage.SAFETY in visiblePages) {
        val openSignals = dashboard?.openSafety ?: state.safetyItems.count { it.status == "open" }
        Surface(
          onClick = { viewModel.openAdminFiltered(AdminPage.SAFETY, "open") },
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text("Ochiq xavfsizlik signali", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
            Text("$openSignals ta signal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
          }
        }
      }
      if (AdminPage.DISPUTES in visiblePages) {
        val tokens = HamrohThemeTokens.colors
        val disputesCount = dashboard?.activeDisputes ?: state.disputes.size
        Surface(
          onClick = { viewModel.openAdminFiltered(AdminPage.DISPUTES, "disputed") },
          shape = RoundedCornerShape(16.dp),
          color = tokens.warningContainer,
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text("Bahsli bandlovlar", style = MaterialTheme.typography.labelSmall, color = tokens.onWarningContainer)
            Text("$disputesCount ta nizo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.onWarningContainer)
          }
        }
      }
      if (AdminPage.VERIFICATION in visiblePages) {
        val pendingCount = dashboard?.pendingVerifications ?: state.verifications.count { it.status == "pending" }
        Surface(
          onClick = { viewModel.openAdminFiltered(AdminPage.VERIFICATION, "pending") },
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text("Tekshiruv kutilmoqda", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text("$pendingCount ta ariza", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminMetricCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    }
  }
}

@Composable
private fun AdminVerificationsView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  Text("Haydovchilarni tasdiqlash", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf("pending" to "Kutilmoqda", "approved" to "Tasdiqlangan", "rejected" to "Rad etilgan").forEach { (k, lbl) ->
      val sel = state.verifTab == k
      Surface(
        onClick = { viewModel.setVerifTab(k) },
        shape = RoundedCornerShape(100.dp),
        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Text(
          text = lbl,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }
  }
  val filtered = state.verifications.filter { it.status == state.verifTab }
  if (filtered.isEmpty()) {
    Text(
      text = "Bu toifada arizalar topilmadi.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  } else {
    filtered.forEach { item ->
      ElevatedCard(
        onClick = { viewModel.openVerifDrawer(item.id) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("admin_verif_card_${item.id}"),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(item.driverName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${item.carModel} (${item.carPlate}) · ${item.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Surface(shape = RoundedCornerShape(100.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Text(
              localizedStatusLabel(item.status),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminDriversView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  Text("Haydovchilar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
  state.adminDrivers.forEach { driver ->
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(driver.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(driver.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(driver.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun AdminDisputesView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  Text("Nizolar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
  if (state.disputes.isEmpty()) {
    Text("Hozircha nizoli bandlovlar yo‘q.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  } else {
    state.disputes.forEach { d ->
      ElevatedCard(
        onClick = { viewModel.openDisputeDrawer(d.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("${d.route} · ${d.tripDate}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text("${d.passengers} kishi · ${formatSum(d.finalPrice)} · ${localizedStatusLabel(d.status)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

@Composable
private fun AdminSafetyView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  Text("Xavfsizlik signallari", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
  if (state.safetyItems.isEmpty()) {
    Text("Hozircha xavfsizlik signallari yo‘q.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  } else {
    state.safetyItems.forEach { s ->
      ElevatedCard(
        onClick = { viewModel.openSafetyDrawer(s.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(s.category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("${s.bookingId} · ${s.createdAt}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text(localizedStatusLabel(s.status), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun AdminSettingsView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
) {
  val isSuperAdmin = state.adminRole.isSuperAdmin
  var newVersion by remember { mutableStateOf("") }
  var operatorName by remember { mutableStateOf("") }
  var effectiveDate by remember { mutableStateOf("") }
  var taxId by remember { mutableStateOf("") }
  var legalAddress by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var supportChannel by remember { mutableStateOf("") }
  var domain by remember { mutableStateOf("") }
  var requireReacceptance by remember { mutableStateOf(true) }

  var commissionInput by remember(state.commissionPercent) { mutableStateOf(state.commissionPercent.toString()) }
  var bonusInput by remember(state.welcomeBonusAmount) { mutableStateOf(state.welcomeBonusAmount.toString()) }
  var notifTitle by remember { mutableStateOf("") }
  var notifBody by remember { mutableStateOf("") }

  Text(
    text = "Tizim va huquqiy hujjatlar boshqaruvi",
    style = MaterialTheme.typography.headlineSmall,
    fontWeight = FontWeight.ExtraBold,
  )

  if (isSuperAdmin) {
    ElevatedCard(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Platforma sozlamalari", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = commissionInput,
            onValueChange = { commissionInput = it },
            label = { Text("Komissiya (%)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { viewModel.updatePlatformSetting("commission_percent", commissionInput.trim()) },
            shape = RoundedCornerShape(10.dp),
          ) { Text("Saqlash") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = bonusInput,
            onValueChange = { bonusInput = it },
            label = { Text("Xush kelibsiz bonusi (so‘m)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { viewModel.updatePlatformSetting("welcome_bonus", bonusInput.trim()) },
            shape = RoundedCornerShape(10.dp),
          ) { Text("Saqlash") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Ommaviy bildirishnoma yuborish", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = notifTitle,
          onValueChange = { notifTitle = it },
          label = { Text("Sarlavha") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notifBody,
          onValueChange = { notifBody = it },
          label = { Text("Xabar matni") },
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            viewModel.sendAdminBroadcast(notifTitle, notifBody)
            notifTitle = ""
            notifBody = ""
          },
          shape = RoundedCornerShape(10.dp),
        ) { Text("Yuborish", fontWeight = FontWeight.Bold) }
      }
    }
  } else {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.errorContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = "Faqat o‘qish rejimi: huquqiy hujjat versiyasini yaratish va faollashtirish faqat Bosh administratorga ruxsat etilgan.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.padding(14.dp),
      )
    }
  }

  state.legalAdminError?.let { err ->
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.errorContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = err,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.weight(1f),
        )
        TextButton(onClick = viewModel::clearLegalAdminError) { Text("Yopish") }
      }
    }
  }

  Text("Hujjat versiyalari (o‘zgarmas tarix)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

  state.legalDocuments.forEach { doc ->
    ElevatedCard(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth().testTag("admin_legal_doc_${doc.id}"),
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
          val tokens = HamrohThemeTokens.colors
          Text("${doc.title} · v${doc.version}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Surface(
            shape = RoundedCornerShape(100.dp),
            color =
              when (doc.status) {
                LegalDocStatus.ACTIVE -> tokens.successContainer
                LegalDocStatus.ARCHIVED -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> tokens.warningContainer
              },
          ) {
            Text(
              text = doc.status.labelUz,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color =
                when (doc.status) {
                  LegalDocStatus.ACTIVE -> tokens.onSuccessContainer
                  LegalDocStatus.ARCHIVED -> MaterialTheme.colorScheme.onSurfaceVariant
                  else -> tokens.onWarningContainer
                },
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        Text("Operator: ${doc.operatorLabel}", style = MaterialTheme.typography.bodySmall)
        Text("Holat izohi: ${doc.statusNotice}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { viewModel.openLegalDocument(doc.type, doc.id) },
            shape = RoundedCornerShape(10.dp),
          ) {
            Text("Ko‘rish")
          }
          if (isSuperAdmin && doc.status == LegalDocStatus.DRAFT) {
            Button(
              onClick = { viewModel.markLegalDocumentReviewed(doc.id) },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("admin_legal_review_${doc.id}"),
            ) {
              Text("Yuridik ko‘rikni tasdiqlash")
            }
          }
          if (isSuperAdmin && doc.status == LegalDocStatus.PENDING_REVIEW) {
            Button(
              onClick = { viewModel.activateLegalDocument(doc.id) },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("admin_legal_activate_${doc.id}"),
            ) {
              Text("Rasmiy faollashtirish")
            }
          }
        }
      }
    }
  }

  if (isSuperAdmin) {
    ElevatedCard(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Yangi loyiha versiyasi yaratish", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = newVersion,
          onValueChange = { newVersion = it },
          label = { Text("Yangi versiya (masalan: 1.1)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = operatorName,
          onValueChange = { operatorName = it },
          label = { Text("Korxonaning to‘liq yuridik nomi") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = effectiveDate,
          onValueChange = { effectiveDate = it },
          label = { Text("Kuchga kirish sanasi") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = taxId,
            onValueChange = { taxId = it },
            label = { Text("STIR") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Elektron pochta") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = legalAddress,
          onValueChange = { legalAddress = it },
          label = { Text("Yuridik manzil") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = supportChannel,
          onValueChange = { supportChannel = it },
          label = { Text("Yordam xizmati aloqasi") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (BuildConfig.DEBUG) {
          OutlinedTextField(
            value = domain,
            onValueChange = { domain = it },
            label = { Text("Rasmiy domen") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().clickable { requireReacceptance = !requireReacceptance },
        ) {
          Checkbox(checked = requireReacceptance, onCheckedChange = { requireReacceptance = it })
          Text("Mavjud foydalanuvchilardan qayta rozilik talab qilinsin", style = MaterialTheme.typography.bodySmall)
        }
        Button(
          onClick = {
            viewModel.createLegalDraftVersion(
              type = LegalDocType.TERMS_OF_SERVICE,
              newVersion = newVersion,
              operatorName = operatorName,
              effectiveDateLabel = effectiveDate,
              requiresReacceptance = requireReacceptance,
              taxId = taxId,
              legalAddress = legalAddress,
              email = email,
              supportChannel = supportChannel,
              domain = if (BuildConfig.DEBUG) domain else "",
            )
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_create_legal_draft_button"),
        ) {
          Text("Yangi loyiha yaratish", fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  Text("Huquqiy audit jurnali", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
  state.legalAuditLogs.forEach { log ->
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("${log.action} · v${log.version}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("${log.actorRole} · ${log.atIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(log.detail, style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}

@Composable
private fun AdminLabView(viewModel: HamrohViewModel) {
  Text("Test Lab (Debug)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Diagnostika va sinov vositalari (faqat DEBUG yig‘mada ko‘rinadi)", style = MaterialTheme.typography.bodyMedium)
      OutlinedButton(onClick = viewModel::refreshAdminData) {
        Text("Admin ma’lumotlarini qayta yuklash")
      }
    }
  }
}

@Composable
private fun AdminModuleGenericView(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  cfg: uz.hamroh.app.model.AdminModuleConfig,
) {
  Text(cfg.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
  Text(cfg.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

  OutlinedTextField(
    value = state.adminModSearch,
    onValueChange = viewModel::updateAdminModSearch,
    label = { Text("Qidirish") },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )

  val shown =
    cfg.items.filter { item ->
      val matchesFilter =
        state.adminModFilter == "Barchasi" ||
          item.status.equals(state.adminModFilter, ignoreCase = true)
      val matchesQuery =
        state.adminModSearch.isBlank() ||
          item.title.contains(state.adminModSearch, ignoreCase = true) ||
          item.sub.contains(state.adminModSearch, ignoreCase = true)
      matchesFilter && matchesQuery
    }

  if (shown.isEmpty()) {
    Text("Ma’lumot topilmadi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  } else {
    shown.forEach { item ->
      Surface(
        onClick = { viewModel.openAdminModDetail(item.id) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(item.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(item.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            if (cfg.page == AdminPage.USERS && item.userId != null && !state.adminRole.isFinanceOnly) {
              val isBlocked = item.rawStatus.equals("blocked", ignoreCase = true)
              OutlinedButton(
                onClick = { viewModel.toggleUserBlock(item.userId, isBlocked) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text(if (isBlocked) "Ochish" else "Bloklash", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    }
  }
}
