package uz.hamroh.app.data.local

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uz.hamroh.app.data.model.GeoDistrictDto
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.DriverDashboardSnapshot
import uz.hamroh.app.model.ThemePreference

private val Context.hamrohPrefsDataStore by preferencesDataStore(name = "hamroh_prefs")

class LocalPrefsStore(private val context: Context) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  fun isSystemDark(): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES

  fun systemLanguage(): AppLanguage = AppLanguage.fromContext(context)

  val themePreferenceFlow: Flow<ThemePreference> =
    context.hamrohPrefsDataStore.data.map { prefs ->
      val modeCode = prefs[KEY_THEME_MODE]
      if (!modeCode.isNullOrBlank()) {
        ThemePreference.fromCode(modeCode)
      } else {
        when (prefs[KEY_IS_DARK]) {
          true -> ThemePreference.DARK
          false -> ThemePreference.LIGHT
          null -> ThemePreference.SYSTEM
        }
      }
    }

  val isDarkFlow: Flow<Boolean> =
    themePreferenceFlow.map { pref ->
      when (pref) {
        ThemePreference.SYSTEM -> isSystemDark()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
      }
    }

  val languageOverrideFlow: Flow<AppLanguage?> =
    context.hamrohPrefsDataStore.data.map { prefs ->
      val code = prefs[KEY_LANGUAGE]
      if (code.isNullOrBlank()) null else AppLanguage.fromCode(code)
    }

  val languageFlow: Flow<AppLanguage> =
    languageOverrideFlow.map { overrideLang -> overrideLang ?: systemLanguage() }

  suspend fun getThemePreference(): ThemePreference = themePreferenceFlow.first()

  suspend fun setThemePreference(preference: ThemePreference) {
    context.hamrohPrefsDataStore.edit { prefs ->
      prefs[KEY_THEME_MODE] = preference.code
      prefs.remove(KEY_IS_DARK)
    }
  }

  suspend fun getIsDark(): Boolean = isDarkFlow.first()

  suspend fun setIsDark(isDark: Boolean) {
    setThemePreference(if (isDark) ThemePreference.DARK else ThemePreference.LIGHT)
  }

  suspend fun getLanguageOverride(): AppLanguage? = languageOverrideFlow.first()

  suspend fun setLanguageOverride(language: AppLanguage?) {
    context.hamrohPrefsDataStore.edit { prefs ->
      if (language == null) {
        prefs.remove(KEY_LANGUAGE)
      } else {
        prefs[KEY_LANGUAGE] = language.code
      }
    }
  }

  suspend fun getLanguage(): AppLanguage = languageFlow.first()

  suspend fun setLanguage(language: AppLanguage) {
    setLanguageOverride(language)
  }

  suspend fun getCachedGeoDistricts(): List<GeoDistrictDto> {
    val raw = context.hamrohPrefsDataStore.data.map { it[KEY_GEO_CACHE] }.first() ?: return emptyList()
    return runCatching { json.decodeFromString<List<GeoDistrictDto>>(raw) }.getOrDefault(emptyList())
  }

  suspend fun saveCachedGeoDistricts(districts: List<GeoDistrictDto>) {
    if (districts.isEmpty()) return
    context.hamrohPrefsDataStore.edit { prefs ->
      prefs[KEY_GEO_CACHE] = json.encodeToString(districts)
    }
  }

  suspend fun getLocalOptionalConsent(userId: String): Boolean? =
    context.hamrohPrefsDataStore.data.map { it[booleanPreferencesKey("opt_consent_$userId")] }.first()

  suspend fun setLocalOptionalConsent(userId: String, granted: Boolean) {
    context.hamrohPrefsDataStore.edit { prefs ->
      prefs[booleanPreferencesKey("opt_consent_$userId")] = granted
    }
  }

  suspend fun getLocalAcceptedLegalVersion(userId: String): String? =
    context.hamrohPrefsDataStore.data.map { it[stringPreferencesKey("legal_ver_$userId")] }.first()

  suspend fun setLocalAcceptedLegalVersion(userId: String, version: String) {
    context.hamrohPrefsDataStore.edit { prefs ->
      prefs[stringPreferencesKey("legal_ver_$userId")] = version
    }
  }

  suspend fun getCachedDriverSnapshot(userId: String): DriverDashboardSnapshot? {
    if (userId.isBlank()) return null
    val raw =
      context.hamrohPrefsDataStore.data.map { it[stringPreferencesKey("driver_snap_$userId")] }.first()
        ?: return null
    return runCatching { json.decodeFromString<DriverDashboardSnapshot>(raw) }.getOrNull()
  }

  suspend fun saveCachedDriverSnapshot(userId: String, snapshot: DriverDashboardSnapshot) {
    if (userId.isBlank()) return
    context.hamrohPrefsDataStore.edit { prefs ->
      prefs[stringPreferencesKey("driver_snap_$userId")] = json.encodeToString(snapshot)
    }
  }

  companion object {
    private val KEY_IS_DARK = booleanPreferencesKey("is_dark")
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_LANGUAGE = stringPreferencesKey("language_code")
    private val KEY_GEO_CACHE = stringPreferencesKey("geo_districts_cache")
  }
}
