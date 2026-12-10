package uz.hamroh.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import uz.hamroh.app.ai.configureAppCheck
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.ThemePreference
import uz.hamroh.app.ui.theme.HamrohTheme
import uz.hamroh.app.viewmodel.HamrohViewModel
import uz.hamroh.app.viewmodel.HamrohViewModelFactory

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    val factory = HamrohViewModelFactory(applicationContext)
    setContent {
      val viewModel: HamrohViewModel = viewModel(factory = factory)
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val configuration = LocalConfiguration.current
      val systemLanguage = remember(configuration) { AppLanguage.fromConfiguration(configuration) }

      LaunchedEffect(systemDark) {
        viewModel.syncSystemTheme(systemDark)
      }
      LaunchedEffect(systemLanguage) {
        viewModel.syncSystemLanguage(systemLanguage)
      }

      val effectiveDark =
        when (uiState.themePreference) {
          ThemePreference.SYSTEM -> systemDark
          ThemePreference.LIGHT -> false
          ThemePreference.DARK -> true
        }

      LaunchedEffect(effectiveDark) {
        enableEdgeToEdge(
          statusBarStyle =
            if (effectiveDark) {
              SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
              SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
              )
            },
          navigationBarStyle =
            if (effectiveDark) {
              SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
              SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
              )
            },
        )
      }

      HamrohTheme(darkTheme = effectiveDark) {
        HamrohApp(viewModel = viewModel, state = uiState)
      }
    }
  }
}
