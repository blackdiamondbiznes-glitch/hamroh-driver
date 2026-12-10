package uz.hamroh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.hamroh.app.R
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.AuthMode
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.authStrings
import uz.hamroh.app.model.settingsStrings
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
  state: HamrohUiState,
  viewModel: HamrohViewModel,
  modifier: Modifier = Modifier,
) {
  val strings = authStrings(state.language)

  Box(modifier = modifier.fillMaxSize()) {
    AuthAtmosphericBackground(
      isDark = state.isDark,
      modifier = Modifier.matchParentSize(),
    )

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AuthLanguageSelector(
          current = state.language,
          languagePreference = state.languagePreference,
          contentDesc = strings.languageSelectDesc,
          onSelect = viewModel::setLanguagePreference,
        )
        Spacer(modifier = Modifier.width(8.dp))
        AuthThemeToggleButton(
          isDark = state.isDark,
          label = if (state.isDark) strings.themeToLight else strings.themeToDark,
          contentDesc = strings.themeToggleDesc,
          onToggle = viewModel::toggleTheme,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_hamroh_brand),
          contentDescription = "Hamroh Driver",
          modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
        )
        Column {
          Text(
            text = "Hamroh Driver",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = strings.brandTagline,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (state.isDark) 0.94f else 0.97f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 4.dp,
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(AuthMode.REGISTER to strings.tabRegister, AuthMode.LOGIN to strings.tabLogin)
                .forEach { (mode, label) ->
                  val sel = state.authMode == mode
                  Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (sel) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (sel) 1.dp else 0.dp,
                    modifier =
                      Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { viewModel.switchAuthMode(mode) }
                        .testTag("auth_tab_${mode.name.lowercase()}"),
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                        color =
                          if (sel) MaterialTheme.colorScheme.onSurface
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
            }
          }

          if (state.authMode == AuthMode.REGISTER) {
            OutlinedTextField(
              value = state.authName,
              onValueChange = viewModel::updateAuthName,
              label = { Text(strings.fullNameLabel) },
              placeholder = { Text(strings.fullNamePlaceholder) },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
            )
          }

          OutlinedTextField(
            value = state.authPhone,
            onValueChange = viewModel::updateAuthPhone,
            label = { Text(strings.phoneLabel) },
            placeholder = { Text(strings.phonePlaceholder) },
            prefix = {
              Text(
                "+998 ",
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            },
            visualTransformation = UzPhoneVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("auth_phone_input"),
          )

          Column {
            OutlinedTextField(
              value = state.authPassword,
              onValueChange = viewModel::updateAuthPassword,
              label = { Text(strings.passwordLabel) },
              placeholder = { Text(strings.passwordPlaceholder) },
              visualTransformation =
                if (state.authShowPassword) VisualTransformation.None
                else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(
                  onClick = viewModel::toggleAuthPasswordVisibility,
                  modifier = Modifier.testTag("auth_toggle_password"),
                ) {
                  Icon(
                    imageVector =
                      if (state.authShowPassword) Icons.Outlined.VisibilityOff
                      else Icons.Outlined.Visibility,
                    contentDescription = strings.showPasswordDesc,
                  )
                }
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
            )
            if (state.authMode == AuthMode.REGISTER) {
              Text(
                text = strings.passwordHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
              )
            } else {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.End,
              ) {
                TextButton(
                  onClick = {
                    viewModel.openInfoModal(
                      strings.forgotPasswordTitle,
                      strings.forgotPasswordBody,
                    )
                  },
                  modifier = Modifier.testTag("auth_forgot_password"),
                ) {
                  Text(strings.forgotPassword, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }

          if (state.authMode == AuthMode.REGISTER) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = viewModel::toggleAuthTermsAccepted)
                    .padding(vertical = 2.dp),
              ) {
                Checkbox(
                  checked = state.authTermsAccepted,
                  onCheckedChange = { viewModel.toggleAuthTermsAccepted() },
                  modifier = Modifier.testTag("auth_terms_checkbox"),
                )
                Text(
                  text = strings.termsCheckboxTitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(top = 10.dp),
                )
              }

              Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = viewModel::toggleAuthOptionalConsent)
                    .padding(vertical = 2.dp),
              ) {
                Checkbox(
                  checked = state.authOptionalConsent,
                  onCheckedChange = { viewModel.toggleAuthOptionalConsent() },
                  modifier = Modifier.testTag("auth_optional_consent_checkbox"),
                )
                Column(modifier = Modifier.padding(top = 8.dp)) {
                  Text(
                    text = strings.optionalConsentTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = strings.optionalConsentSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          if (!state.authError.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = state.authError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Button(
            onClick = viewModel::submitAuth,
            enabled = !state.authLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier =
              Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("auth_submit_button"),
          ) {
            if (state.authLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Text(
                text =
                  if (state.authMode == AuthMode.REGISTER) strings.submitRegister
                  else strings.submitLogin,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = strings.termsPrefix.trimEnd(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = strings.termsLink,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier =
                    Modifier
                      .clickable { viewModel.openLegalDocument(LegalDocType.TERMS_OF_SERVICE) }
                      .testTag("auth_open_terms"),
                )
                Text(
                  text = strings.termsAnd.trim(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = strings.privacyLink,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier =
                    Modifier
                      .clickable { viewModel.openLegalDocument(LegalDocType.PRIVACY_POLICY) }
                      .testTag("auth_open_privacy"),
                )
              }
              Text(
                text = strings.legalDraftNotice,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun AuthAtmosphericBackground(
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  val baseColor = MaterialTheme.colorScheme.background
  val cobalt = HamrohBrand.Cobalt
  val teal = HamrohBrand.TealMint
  val sky = HamrohBrand.CobaltLight

  Canvas(modifier = modifier.background(baseColor)) {
    val w = size.width
    val h = size.height

    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              cobalt.copy(alpha = if (isDark) 0.24f else 0.14f),
              Color.Transparent,
            ),
          center = Offset(w * 0.12f, h * 0.10f),
          radius = w * 0.85f,
        ),
      radius = w * 0.85f,
      center = Offset(w * 0.12f, h * 0.10f),
    )

    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              teal.copy(alpha = if (isDark) 0.18f else 0.12f),
              Color.Transparent,
            ),
          center = Offset(w * 0.92f, h * 0.82f),
          radius = w * 0.78f,
        ),
      radius = w * 0.78f,
      center = Offset(w * 0.92f, h * 0.82f),
    )

    val outerPath =
      Path().apply {
        moveTo(-w * 0.10f, h * 0.78f)
        cubicTo(
          w * 0.22f,
          h * 0.52f,
          w * 0.62f,
          h * 0.94f,
          w * 1.10f,
          h * 0.34f,
        )
      }
    drawPath(
      path = outerPath,
      color = sky.copy(alpha = if (isDark) 0.16f else 0.12f),
      style = Stroke(width = w * 0.16f, cap = StrokeCap.Round),
    )

    val ribbonPath =
      Path().apply {
        moveTo(-w * 0.08f, h * 0.84f)
        cubicTo(
          w * 0.28f,
          h * 0.56f,
          w * 0.64f,
          h * 0.96f,
          w * 1.08f,
          h * 0.28f,
        )
      }
    drawPath(
      path = ribbonPath,
      color = cobalt.copy(alpha = if (isDark) 0.22f else 0.11f),
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )

    drawCircle(
      color = teal.copy(alpha = if (isDark) 0.36f else 0.28f),
      radius = 5.dp.toPx(),
      center = Offset(w * 0.82f, h * 0.19f),
    )
    drawCircle(
      color = cobalt.copy(alpha = if (isDark) 0.42f else 0.24f),
      radius = 4.dp.toPx(),
      center = Offset(w * 0.16f, h * 0.42f),
    )
  }
}

@Composable
private fun AuthLanguageSelector(
  current: AppLanguage,
  languagePreference: AppLanguage?,
  contentDesc: String,
  onSelect: (AppLanguage?) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val systemLabel = settingsStrings(current).languageSystemLabel

  Box {
    Surface(
      onClick = { expanded = true },
      shape = RoundedCornerShape(100.dp),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("auth_language_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Language,
          contentDescription = contentDesc,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = current.shortLabel,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      DropdownMenuItem(
        text = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = systemLabel,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (languagePreference == null) FontWeight.Bold else FontWeight.Medium,
              color =
                if (languagePreference == null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = current.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        onClick = {
          expanded = false
          onSelect(null)
        },
        modifier = Modifier.testTag("auth_lang_system"),
      )
      HorizontalDivider()
      AppLanguage.entries.forEach { lang ->
        DropdownMenuItem(
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = lang.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = lang.nativeName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (languagePreference == lang) FontWeight.Bold else FontWeight.Medium,
              )
            }
          },
          onClick = {
            expanded = false
            onSelect(lang)
          },
          modifier = Modifier.testTag("auth_lang_${lang.code}"),
        )
      }
    }
  }
}

@Composable
private fun AuthThemeToggleButton(
  isDark: Boolean,
  label: String,
  contentDesc: String,
  onToggle: () -> Unit,
) {
  Surface(
    onClick = onToggle,
    shape = RoundedCornerShape(100.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("auth_theme_toggle"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
        contentDescription = contentDesc,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

private class UzPhoneVisualTransformation : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val digits = text.text.take(9)
    val out = StringBuilder()
    for (i in digits.indices) {
      out.append(digits[i])
      if ((i == 1 || i == 4 || i == 6) && i < digits.length - 1) {
        out.append(' ')
      }
    }
    val formatted = out.toString()
    val mapping =
      object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int {
          val clamped = offset.coerceIn(0, digits.length)
          var spaces = 0
          for (i in 0 until clamped) {
            if ((i == 1 || i == 4 || i == 6) && i < digits.length - 1) spaces++
          }
          return (clamped + spaces).coerceAtMost(formatted.length)
        }

        override fun transformedToOriginal(offset: Int): Int {
          val clamped = offset.coerceIn(0, formatted.length)
          return formatted.substring(0, clamped).count { it.isDigit() }.coerceAtMost(digits.length)
        }
      }
    return TransformedText(AnnotatedString(formatted), mapping)
  }
}
