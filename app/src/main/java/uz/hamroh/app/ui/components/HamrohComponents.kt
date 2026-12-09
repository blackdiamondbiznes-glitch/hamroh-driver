package uz.hamroh.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.hamroh.app.R
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.ui.theme.HamrohSemantic
import uz.hamroh.app.viewmodel.HamrohUiState

@Composable
fun HamrohAssetImage(
  @DrawableRes drawableRes: Int,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  Image(
    painter = painterResource(id = drawableRes),
    contentDescription = contentDescription,
    modifier = modifier,
    contentScale = contentScale,
  )
}

@Composable
fun HamrohTopHeader(
  state: HamrohUiState,
  isDesktop: Boolean,
  onSelectTab: (UserTab) -> Unit,
  onOpenNotifications: () -> Unit,
  onToggleTheme: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.statusBarsPadding()) {
      Row(
        modifier =
          Modifier
            .widthIn(max = 1160.dp)
            .fillMaxWidth()
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = if (isDesktop) 24.dp else 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.clickable { onSelectTab(UserTab.HOME) },
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_hamroh_brand),
            contentDescription = "Hamroh Driver",
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
          )
          Text(
            text = "Hamroh Driver",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
          )
        }

        if (isDesktop) {
          Spacer(modifier = Modifier.width(8.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UserTab.entries.forEach { tab ->
              val selected = state.activeTab == tab
              Surface(
                shape = RoundedCornerShape(100.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else Color.Transparent,
                modifier =
                  Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("desktop_nav_${tab.name.lowercase()}"),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.weight(1f))

        Box {
          IconButton(
            onClick = onOpenNotifications,
            modifier = Modifier.size(44.dp).testTag("notifications_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Notifications,
              contentDescription = "Bildirishnomalar",
            )
          }
          if (state.unreadNotifCount > 0) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.TopEnd)
                  .padding(top = 6.dp, end = 6.dp)
                  .size(18.dp)
                  .clip(CircleShape)
                  .background(HamrohSemantic.Rose),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = state.unreadNotifCount.toString(),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        IconButton(
          onClick = onToggleTheme,
          modifier = Modifier.size(44.dp).testTag("theme_toggle_button"),
        ) {
          Icon(
            imageVector = if (state.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = "Mavzu",
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
fun OfflineBanner(
  isOffline: Boolean,
  onRetry: () -> Unit,
) {
  AnimatedVisibility(visible = isOffline) {
    Surface(
      color = MaterialTheme.colorScheme.errorContainer,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          Icons.Outlined.WifiOff,
          contentDescription = "Aloqa yo‘q",
          tint = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Internet aloqasi yo‘q. Ma’lumotlar yangilanmadi.",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = onRetry,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier.testTag("retry_network_button"),
        ) {
          Text(
            "Qayta urinish",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
    }
  }
}

@Composable
fun HamrohBottomNav(
  activeTab: UserTab,
  onSelectTab: (UserTab) -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    shadowElevation = 8.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        UserTab.entries.forEach { tab ->
          val selected = activeTab == tab
          val icon =
            when (tab) {
              UserTab.HOME -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
              UserTab.TRIPS ->
                if (selected) Icons.Filled.DirectionsCar else Icons.Outlined.DirectionsCar
              UserTab.CREATE ->
                if (selected) Icons.Filled.AddCircle else Icons.Outlined.AddCircleOutline
              UserTab.MESSAGES ->
                if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
              UserTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
            }
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
              Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectTab(tab) }
                .padding(vertical = 4.dp)
                .testTag("bottom_nav_${tab.name.lowercase()}"),
          ) {
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(100.dp))
                  .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                  )
                  .padding(horizontal = 14.dp, vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = tab.label,
                tint =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
            }
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun HamrohToastBanner(
  message: String?,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = message != null,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    if (message != null) {
      Surface(
        shape = RoundedCornerShape(100.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(horizontal = 20.dp),
      ) {
        Text(
          text = message,
          color = MaterialTheme.colorScheme.inverseOnSurface,
          style = MaterialTheme.typography.labelLarge,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
        )
      }
    }
  }
}

@Composable
fun HamrohInlineTextLink(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TextButton(
    onClick = onClick,
    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    modifier = modifier,
  ) {
    Text(
      text = label,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun HamrohRouteText(
  from: String,
  to: String,
  style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleSmall,
  fontWeight: FontWeight = FontWeight.Bold,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = 2,
) {
  val cleanFrom = from.trim()
  val cleanTo = to.trim()
  Text(
    text = if (cleanTo.isNotEmpty()) "$cleanFrom – $cleanTo" else cleanFrom,
    style = style,
    fontWeight = fontWeight,
    color = color,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
  )
}

@Composable
fun HamrohRatingBadge(
  rating: Double,
  countText: String? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    modifier = modifier,
  ) {
    Icon(
      imageVector = Icons.Outlined.Star,
      contentDescription = null,
      tint = HamrohBrand.AmberWarm,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = if (countText != null) "$rating ($countText)" else rating.toString(),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.Medium,
    )
  }
}
