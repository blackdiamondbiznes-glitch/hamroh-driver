package uz.hamroh.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.UserTab
import uz.hamroh.app.ui.components.HamrohBottomNav
import uz.hamroh.app.ui.components.HamrohToastBanner
import uz.hamroh.app.ui.components.HamrohTopHeader
import uz.hamroh.app.ui.components.OfflineBanner
import uz.hamroh.app.ui.modals.HamrohModalsHost
import uz.hamroh.app.ui.screens.AuthScreen
import uz.hamroh.app.ui.screens.HomeScreen
import uz.hamroh.app.ui.screens.MessagesScreen
import uz.hamroh.app.ui.screens.PassengerToDriverScreen
import uz.hamroh.app.ui.screens.ProfileScreen
import uz.hamroh.app.ui.screens.ProfileSettingsScreen
import uz.hamroh.app.ui.screens.SplashLoadingScreen
import uz.hamroh.app.ui.screens.TripsScreen
import uz.hamroh.app.ui.screens.WizardScreen
import uz.hamroh.app.viewmodel.HamrohUiState
import uz.hamroh.app.viewmodel.HamrohViewModel

private enum class AppRootStage {
  NOT_CONFIGURED,
  SPLASH_LOADING,
  PASSENGER_UPGRADE,
  AUTH,
  MAIN,
}

@Composable
fun HamrohApp(
  viewModel: HamrohViewModel,
  state: HamrohUiState,
) {
  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
  ) {
    val isDesktop = maxWidth >= 860.dp

    val rootStage =
      when {
        !state.isServerConfigured -> AppRootStage.NOT_CONFIGURED
        state.isInitialLoading && !state.isAuthenticated && !state.showPassengerUpgradeScreen -> AppRootStage.SPLASH_LOADING
        state.showPassengerUpgradeScreen -> AppRootStage.PASSENGER_UPGRADE
        !state.isAuthenticated -> AppRootStage.AUTH
        else -> AppRootStage.MAIN
      }

    Crossfade(
      targetState = rootStage,
      animationSpec = tween(durationMillis = 280),
      label = "app_root_transition",
    ) { stage ->
      when (stage) {
        AppRootStage.NOT_CONFIGURED -> ServerNotConfiguredScreen(language = state.language)
        AppRootStage.SPLASH_LOADING ->
          SplashLoadingScreen(
            language = state.language,
            isDark = state.isDark,
          )
        AppRootStage.PASSENGER_UPGRADE -> {
          BackHandler { viewModel.declinePassengerUpgradeAndSignOut() }
          Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { innerPadding ->
            PassengerToDriverScreen(
              state = state,
              viewModel = viewModel,
              modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
          }
        }
        AppRootStage.AUTH -> {
          Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { innerPadding ->
            AuthScreen(
              state = state,
              viewModel = viewModel,
              modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
          }
        }
        AppRootStage.MAIN -> {
          if (state.showProfileSettings) {
            BackHandler { viewModel.closeProfileSettings() }
          } else if (state.activeTab == UserTab.MESSAGES && state.mobileChatShowingDetail && !isDesktop) {
            BackHandler { viewModel.closeMobileChatDetail() }
          } else if (state.activeTab != UserTab.HOME) {
            BackHandler { viewModel.setTab(UserTab.HOME) }
          }

          Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
              Column {
                HamrohTopHeader(
                  state = state,
                  isDesktop = isDesktop,
                  onSelectTab = viewModel::setTab,
                  onOpenNotifications = viewModel::openNotifications,
                  onToggleTheme = viewModel::toggleTheme,
                )
              }
            },
            bottomBar = {
              if (!isDesktop) {
                HamrohBottomNav(
                  activeTab = state.activeTab,
                  onSelectTab = viewModel::setTab,
                )
              }
            },
          ) { innerPadding ->
            Column(
              modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
              OfflineBanner(
                isOffline = !state.isOnline,
                onRetry = viewModel::retryNetwork,
              )

              Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
              ) {
                when (state.activeTab) {
                  UserTab.HOME ->
                    HomeScreen(
                      state = state,
                      viewModel = viewModel,
                      isDesktop = isDesktop,
                      isDriverDebt = state.walletDebt > 0,
                    )
                  UserTab.TRIPS ->
                    TripsScreen(
                      state = state,
                      viewModel = viewModel,
                      isDesktop = isDesktop,
                    )
                  UserTab.CREATE ->
                    WizardScreen(
                      state = state,
                      viewModel = viewModel,
                    )
                  UserTab.MESSAGES ->
                    MessagesScreen(
                      state = state,
                      viewModel = viewModel,
                      isDesktop = isDesktop,
                    )
                  UserTab.PROFILE ->
                    if (state.showProfileSettings) {
                      ProfileSettingsScreen(
                        state = state,
                        viewModel = viewModel,
                      )
                    } else {
                      ProfileScreen(
                        state = state,
                        viewModel = viewModel,
                      )
                    }
                }
              }
            }
          }
        }
      }
    }

    HamrohModalsHost(state = state, viewModel = viewModel)

    HamrohToastBanner(
      message = state.toastMessage,
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = if (state.isAuthenticated && !isDesktop) 94.dp else 28.dp),
    )
  }
}

@Composable
private fun ServerNotConfiguredScreen(language: AppLanguage) {
  val title =
    when (language) {
      AppLanguage.UZ -> "Server sozlanmagan"
      AppLanguage.RU -> "Сервер не настроен"
      AppLanguage.KK -> "Server sazlanbaǵan"
    }
  val body =
    when (language) {
      AppLanguage.UZ ->
        "Ilova backend bilan ishlashi uchun AI Studio Secrets panelida VITE_SUPABASE_URL va VITE_SUPABASE_ANON_KEY qiymatlarini kiriting."
      AppLanguage.RU ->
        "Для работы приложения с сервером укажите VITE_SUPABASE_URL и VITE_SUPABASE_ANON_KEY в панели Secrets AI Studio."
      AppLanguage.KK ->
        "Qosımsha server menen islewi ushın AI Studio Secrets panelinde VITE_SUPABASE_URL hám VITE_SUPABASE_ANON_KEY mánislerin kiritiń."
    }
  Box(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 4.dp,
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          Icons.Outlined.CloudOff,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(48.dp),
        )
        Text(
          title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Text(
          body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
