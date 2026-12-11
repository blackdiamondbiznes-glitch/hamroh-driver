package uz.hamroh.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.hamroh.app.R
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.authStrings
import uz.hamroh.app.ui.theme.AmberStar
import uz.hamroh.app.ui.theme.Brand400
import uz.hamroh.app.ui.theme.Brand500

private val RoadCyanGlow = Color(0xFF38BDF8)

@Composable
fun SplashLoadingScreen(
  language: AppLanguage,
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = remember(language) { authStrings(language) }
  val statusLabel =
    remember(language) {
      when (language) {
        AppLanguage.UZ -> "Yo‘nalishlar va hisob tayyorlanmoqda"
        AppLanguage.RU -> "Загружаем маршруты и профиль"
        AppLanguage.KK -> "Jónelisler hám esap tayarlanbaqta"
      }
    }
  val roleBadge =
    remember(language) {
      when (language) {
        AppLanguage.UZ -> "HAYDOVCHI ILOVASI"
        AppLanguage.RU -> "ДЛЯ ВОДИТЕЛЕЙ"
        AppLanguage.KK -> "AYDAWSHÍ QOSÍMSHASÍ"
      }
    }

  val entranceAlpha = remember { Animatable(0f) }
  val entranceScale = remember { Animatable(0.82f) }
  val textSlidePx = remember { Animatable(24f) }

  LaunchedEffect(Unit) {
    launch { entranceAlpha.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing)) }
    launch {
      entranceScale.animateTo(
        targetValue = 1f,
        animationSpec =
          spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
      )
    }
    launch { textSlidePx.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing)) }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
  val orbitAngle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(animation = tween(4200, easing = LinearEasing)),
      label = "orbit_angle",
    )
  val pulseProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(animation = tween(1900, easing = FastOutSlowInEasing)),
      label = "pulse_progress",
    )
  val floatDp by
    infiniteTransition.animateFloat(
      initialValue = -3.5f,
      targetValue = 3.5f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(1800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "float_dp",
    )
  val routeProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(animation = tween(1450, easing = FastOutSlowInEasing)),
      label = "route_beam",
    )
  val dotsPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 4f,
      animationSpec = infiniteRepeatable(animation = tween(1600, easing = LinearEasing)),
      label = "dots_phase",
    )
  val dotsSuffix = ".".repeat((dotsPhase.toInt() % 4))

  val bgTop = if (isDark) Color(0xFF0A101C) else Color(0xFFF3F6FB)
  val bgBottom = if (isDark) Color(0xFF0E1729) else Color(0xFFE7EFFD)

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .testTag("splash_loading_screen")
        .drawBehind {
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(bgTop, bgBottom, bgTop),
              )
          )
          val center = Offset(size.width * 0.5f, size.height * 0.43f)
          val maxRadius = size.minDimension * (0.48f + 0.04f * pulseProgress)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    RoadCyanGlow.copy(alpha = if (isDark) 0.16f else 0.12f),
                    Brand500.copy(alpha = if (isDark) 0.08f else 0.06f),
                    Color.Transparent,
                  ),
                center = center,
                radius = maxRadius,
              ),
            center = center,
            radius = maxRadius,
          )
          val amberOrigin = Offset(size.width * 0.78f, size.height * 0.25f)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    AmberStar.copy(alpha = if (isDark) 0.10f else 0.08f),
                    Color.Transparent,
                  ),
                center = amberOrigin,
                radius = size.minDimension * 0.36f,
              ),
            center = amberOrigin,
            radius = size.minDimension * 0.36f,
          )
        }
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 24.dp, vertical = 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 360.dp)
          .fillMaxWidth()
          .graphicsLayer {
            alpha = entranceAlpha.value
          },
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Animated Hero Logo Stage
      Box(
        modifier =
          Modifier
            .size(144.dp)
            .graphicsLayer {
              scaleX = entranceScale.value
              scaleY = entranceScale.value
              translationY = floatDp.dp.toPx()
            },
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cx = size.width / 2f
          val cy = size.height / 2f

          // Expanding GPS radar sonar ring
          val sonarRadius = (size.minDimension * 0.34f) + (size.minDimension * 0.15f * pulseProgress)
          val sonarAlpha = (1f - pulseProgress) * (if (isDark) 0.42f else 0.32f)
          drawCircle(
            color = RoadCyanGlow.copy(alpha = sonarAlpha),
            radius = sonarRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx()),
          )

          // Orbiting dual-tone navigation arcs
          val arcDiameter = size.minDimension * 0.84f
          val arcTopLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
          val arcSize = Size(arcDiameter, arcDiameter)
          drawArc(
            brush =
              Brush.sweepGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    RoadCyanGlow.copy(alpha = 0.85f),
                    Brand400.copy(alpha = 0.7f),
                    Color.Transparent,
                  )
              ),
            startAngle = orbitAngle,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
          )
          drawArc(
            color = AmberStar.copy(alpha = 0.8f),
            startAngle = orbitAngle + 185f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
          )
        }

        Surface(
          shape = RoundedCornerShape(26.dp),
          color = Color(0xFF0E1623),
          shadowElevation = if (isDark) 12.dp else 8.dp,
          border =
            BorderStroke(
              1.2.dp,
              Brush.linearGradient(
                colors = listOf(RoadCyanGlow.copy(alpha = 0.55f), AmberStar.copy(alpha = 0.55f))
              ),
            ),
          modifier = Modifier.size(94.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_hamroh_brand),
            contentDescription = "Hamroh Driver",
            modifier =
              Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .testTag("splash_brand_logo"),
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Role Pill + Brand Title + Tagline
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier.graphicsLayer {
            translationY = textSlidePx.value
          },
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.10f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .drawBehind { drawCircle(AmberStar) }
            )
            Text(
              text = roleBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Text(
          text = "Hamroh Driver",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.5).sp,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("splash_brand_title"),
        )

        Text(
          text = strings.brandTagline,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(34.dp))

      // Animated Intercity Route Progress Track
      Canvas(
        modifier =
          Modifier
            .widthIn(max = 220.dp)
            .fillMaxWidth()
            .height(14.dp)
            .testTag("splash_progress_track"),
      ) {
        val trackHeight = 5.dp.toPx()
        val cy = size.height / 2f
        val top = cy - trackHeight / 2f
        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

        // Base road track
        drawRoundRect(
          color =
            if (isDark) Color(0xFF1F2B42)
            else Color(0xFFD7E2F4),
          topLeft = Offset(0f, top),
          size = Size(size.width, trackHeight),
          cornerRadius = radius,
        )

        // Traveling luminous highway beam
        val beamWidth = size.width * 0.42f
        val startX = (size.width + beamWidth) * routeProgress - beamWidth
        val clampedStart = startX.coerceIn(0f, size.width)
        val clampedEnd = (startX + beamWidth).coerceIn(0f, size.width)
        val visibleWidth = clampedEnd - clampedStart
        if (visibleWidth > 1f) {
          drawRoundRect(
            brush =
              Brush.horizontalGradient(
                colors = listOf(RoadCyanGlow, Brand500, AmberStar),
                startX = clampedStart,
                endX = clampedEnd,
              ),
            topLeft = Offset(clampedStart, top),
            size = Size(visibleWidth, trackHeight),
            cornerRadius = radius,
          )
        }

        // Origin cyan pin + active traveling arrow beacon
        val pinRadius = 3.2.dp.toPx()
        drawCircle(
          color = RoadCyanGlow.copy(alpha = 0.75f),
          radius = pinRadius,
          center = Offset(pinRadius, cy),
        )
        drawCircle(
          color = AmberStar.copy(alpha = 0.85f),
          radius = pinRadius,
          center = Offset(size.width - pinRadius, cy),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = "$statusLabel$dotsSuffix",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
    }
  }
}
