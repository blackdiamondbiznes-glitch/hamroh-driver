package uz.hamroh.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class HamrohExtendedColors(
  val warning: Color,
  val warningContainer: Color,
  val onWarningContainer: Color,
  val success: Color,
  val successContainer: Color,
  val onSuccessContainer: Color,
  val successBorder: Color,
  val brandAccent: Color,
  val onBrandAccent: Color,
  val brandBorder: Color,
  val brandStrongText: Color,
  val emeraldDot: Color,
  val rosePin: Color,
  val amberStar: Color,
  val cardSurface: Color,
  val subtleSurface: Color,
  val fieldSurface: Color,
  val elevatedChip: Color,
  val bannerGradientStart: Color,
  val bannerGradientEnd: Color,
  val isDark: Boolean,
)

val LocalHamrohColors =
  staticCompositionLocalOf {
    HamrohExtendedColors(
      warning = LightWarning,
      warningContainer = LightWarningContainer,
      onWarningContainer = LightOnWarningContainer,
      success = LightSuccess,
      successContainer = LightSuccessContainer,
      onSuccessContainer = LightOnSuccessContainer,
      successBorder = LightSuccessBorder,
      brandAccent = Brand500,
      onBrandAccent = Color.White,
      brandBorder = Brand200,
      brandStrongText = Brand700,
      emeraldDot = EmeraldDot,
      rosePin = RosePin,
      amberStar = AmberStar,
      cardSurface = LightSurfaceContainerLowest,
      subtleSurface = LightSurfaceContainerLow,
      fieldSurface = LightSurface,
      elevatedChip = LightSurfaceContainerHigh,
      bannerGradientStart = Brand600,
      bannerGradientEnd = Brand800,
      isDark = false,
    )
  }

private val LightExtendedColors =
  HamrohExtendedColors(
    warning = LightWarning,
    warningContainer = LightWarningContainer,
    onWarningContainer = LightOnWarningContainer,
    success = LightSuccess,
    successContainer = LightSuccessContainer,
    onSuccessContainer = LightOnSuccessContainer,
    successBorder = LightSuccessBorder,
    brandAccent = Brand500,
    onBrandAccent = Color.White,
    brandBorder = Brand200,
    brandStrongText = Brand700,
    emeraldDot = EmeraldDot,
    rosePin = RosePin,
    amberStar = AmberStar,
    cardSurface = LightSurfaceContainerLowest,
    subtleSurface = LightSurfaceContainerLow,
    fieldSurface = LightSurface,
    elevatedChip = LightSurfaceContainerHigh,
    bannerGradientStart = Brand600,
    bannerGradientEnd = Brand800,
    isDark = false,
  )

private val DarkExtendedColors =
  HamrohExtendedColors(
    warning = DarkWarning,
    warningContainer = DarkWarningContainer,
    onWarningContainer = DarkOnWarningContainer,
    success = DarkSuccess,
    successContainer = DarkSuccessContainer,
    onSuccessContainer = DarkOnSuccessContainer,
    successBorder = DarkSuccessBorder,
    brandAccent = Brand500,
    onBrandAccent = Color.White,
    brandBorder = Brand700,
    brandStrongText = DarkPrimary,
    emeraldDot = EmeraldDot,
    rosePin = RosePin,
    amberStar = AmberStar,
    cardSurface = DarkSurfaceContainerLow,
    subtleSurface = DarkSurfaceContainer,
    fieldSurface = DarkSurfaceContainer,
    elevatedChip = DarkSurfaceContainerHigh,
    bannerGradientStart = Brand700,
    bannerGradientEnd = Brand900,
    isDark = true,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = Brand500,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightSurfaceContainerLow,
    onSecondaryContainer = LightOnSurface,
    background = LightSurface,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Brand400,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceContainer,
    onSecondaryContainer = DarkOnSurface,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
  )

val HamrohShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
fun HamrohTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
  val view = LocalView.current

  if (!view.isInEditMode) {
    SideEffect {
      val window = view.context.findActivity()?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(LocalHamrohColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = HamrohTypography,
      shapes = HamrohShapes,
      content = content,
    )
  }
}

object HamrohThemeTokens {
  val colors: HamrohExtendedColors
    @Composable get() = LocalHamrohColors.current
}
