package uz.hamroh.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.hamroh.app.domain.DriverAnalyticsSummary
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohThemeTokens

@Composable
fun EarningsChartCard(
  analytics: DriverAnalyticsSummary,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val title =
    when (language) {
      AppLanguage.UZ -> "Safarlar va daromad tahlili"
      AppLanguage.RU -> "Аналитика поездок и дохода"
      AppLanguage.KK -> "Saparlar hám tabıs analitikası"
    }
  val grossLabel =
    when (language) {
      AppLanguage.UZ -> "Yalpi"
      AppLanguage.RU -> "Выручка"
      AppLanguage.KK -> "Jalpı"
    }
  val netLabel =
    when (language) {
      AppLanguage.UZ -> "Sof foyda"
      AppLanguage.RU -> "Чистый"
      AppLanguage.KK -> "Taza payda"
    }
  val commLabel =
    when (language) {
      AppLanguage.UZ -> "Komissiya"
      AppLanguage.RU -> "Комиссия"
      AppLanguage.KK -> "Komissiya"
    }

  val tokens = HamrohThemeTokens.colors
  val primaryBarColor = MaterialTheme.colorScheme.primary
  val netBarColor = HamrohBrand.TealMint
  val baselineColor = MaterialTheme.colorScheme.outlineVariant
  val completedSafe = analytics.completedCount.coerceAtLeast(0)
  val netSafe = analytics.netEarningsSum.coerceAtLeast(0)
  val grossSafe = analytics.grossEarningsSum.coerceAtLeast(0)
  val commSafe = analytics.estimatedCommissionSum.coerceAtLeast(0)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = tokens.cardSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth().testTag("driver_earnings_chart_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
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
          Icon(Icons.Outlined.BarChart, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(
          shape = RoundedCornerShape(100.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "$completedSafe ta safar",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MetricMiniBox(
          label = netLabel,
          value = formatSum(netSafe),
          accent = tokens.success,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        MetricMiniBox(
          label = grossLabel,
          value = formatSum(grossSafe),
          accent = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        MetricMiniBox(
          label = commLabel,
          value = formatSum(commSafe),
          accent = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }

      if (analytics.buckets.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              when (language) {
                AppLanguage.UZ -> "Yakunlangan safarlar paydo bo‘lgach, kunlik daromad grafigi shu yerda ko‘rinadi."
                AppLanguage.RU -> "График доходов появится после завершённых поездок."
                AppLanguage.KK -> "Juwmaqlanǵan saparlardan keyin tabıs grafigi usı jerde kórinedi."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }
      } else {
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
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              LegendDot(color = primaryBarColor, label = grossLabel)
              LegendDot(color = netBarColor, label = netLabel)
            }

            val maxGross = (analytics.buckets.maxOfOrNull { it.grossSum } ?: 1).coerceAtLeast(1)
            Canvas(
              modifier = Modifier.fillMaxWidth().height(128.dp).testTag("earnings_canvas_chart")
            ) {
              val buckets = analytics.buckets
              val slotWidth = size.width / buckets.size.coerceAtLeast(1)
              val barWidth = (slotWidth * 0.28f).coerceIn(10f, 36f)
              val gap = (barWidth * 0.25f).coerceAtLeast(4f)
              val chartBottom = size.height - 6f
              val chartHeight = (size.height - 16f).coerceAtLeast(10f)

              drawLine(
                color = baselineColor,
                start = Offset(0f, chartBottom),
                end = Offset(size.width, chartBottom),
                strokeWidth = 2f,
              )

              buckets.forEachIndexed { index, bucket ->
                val centerX = slotWidth * index + slotWidth / 2f
                val grossHeight = (bucket.grossSum.toFloat() / maxGross.toFloat()) * chartHeight
                val netHeight = (bucket.netSum.toFloat() / maxGross.toFloat()) * chartHeight

                drawRoundRect(
                  color = primaryBarColor,
                  topLeft = Offset(centerX - barWidth - gap / 2f, chartBottom - grossHeight),
                  size = Size(barWidth, grossHeight.coerceAtLeast(4f)),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                  color = netBarColor,
                  topLeft = Offset(centerX + gap / 2f, chartBottom - netHeight),
                  size = Size(barWidth, netHeight.coerceAtLeast(4f)),
                  cornerRadius = CornerRadius(6f, 6f),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              analytics.buckets.forEach { bucket ->
                Text(
                  text = bucket.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        if (analytics.recentCompletedBookings.isNotEmpty()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          analytics.recentCompletedBookings.take(3).forEach { trip ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  Icons.Outlined.CheckCircle,
                  contentDescription = null,
                  tint = tokens.success,
                  modifier = Modifier.size(16.dp),
                )
                Column {
                  Text(
                    text = trip.route,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${trip.date} · ${trip.party} kishi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Text(
                text = formatSum(trip.price.coerceAtLeast(0)),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.success,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricMiniBox(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(color)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
