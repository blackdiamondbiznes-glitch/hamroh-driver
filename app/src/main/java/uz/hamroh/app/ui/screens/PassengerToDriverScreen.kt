package uz.hamroh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.hamroh.app.R
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

@Composable
fun PassengerToDriverScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  modifier: Modifier = Modifier,
) {
  val tokens = HamrohThemeTokens.colors

  Box(
    modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 4.dp,
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().testTag("passenger_upgrade_card"),
    ) {
      Column(
        modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_hamroh_brand),
          contentDescription = "Hamroh Driver",
          modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
        )

        if (state.profileName.isNotBlank() || state.profilePhone.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Text(
              text = listOf(state.profileName, state.profilePhone).filter { it.isNotBlank() }.joinToString(" · "),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }

        Text(
          text = "Siz hozir yo'lovchi sifatida ro'yxatdan o'tgansiz. Haydovchi bo'lishni xohlaysizmi?",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("passenger_upgrade_question"),
        )

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = tokens.warningContainer,
          border = BorderStroke(1.dp, HamrohBrand.AmberWarm.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("passenger_upgrade_note"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = null,
              tint = tokens.onWarningContainer,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text =
                "Eslatma: Haydovchi bo'lganingizdan so'ng ushbu hisob faqat Hamroh Driver ilovasida ishlaydi, Hamroh Go ilovasida ishlamaydi. Keyin hujjatlar va avtomobil ma'lumotlarini tasdiqlash kerak bo'ladi.",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.onWarningContainer,
            )
          }
        }

        if (!state.passengerUpgradeError.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("passenger_upgrade_error"),
          ) {
            Text(
              text = state.passengerUpgradeError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = viewModel::confirmBecomeDriver,
            enabled = !state.isUpgradingPassengerToDriver,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("become_driver_button"),
          ) {
            if (state.isUpgradingPassengerToDriver) {
              CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
            } else {
              Icon(Icons.Outlined.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
            }
            Text("Haydovchi bo'lish", fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = viewModel::declinePassengerUpgradeAndSignOut,
            enabled = !state.isUpgradingPassengerToDriver,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("passenger_upgrade_sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Chiqish", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}
