package uz.hamroh.app.data.local

import android.content.Context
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
import uz.hamroh.app.model.LegalAcceptanceRecord

private val Context.hamrohPrefsDataStore by preferencesDataStore(name = "hamroh_prefs")

class LocalPrefsStore(private val context: Context) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  val isDarkFlow: Flow<Boolean> =
    context.hamrohPrefsDataStore.data.map { prefs -> prefs[KEY_IS_DARK] ?: false }

  val languageFlow: Flow<AppLanguage> =
    context.hamrohPrefsDataStore.data.map { prefs ->
      AppLanguage.fromCode(prefs[KEY_LANGUAGE])
    }

  suspend fun getIsDark(): Boolean = isDarkFlow.first()

  suspend fun setIsDark(isDark: Boolean) {
    context.hamrohPrefsDataStore.edit { prefs -> prefs[KEY_IS_DARK] = isDark }
  }

  suspend fun getLanguage(): AppLanguage = languageFlow.first()

  suspend fun setLanguage(language: AppLanguage) {
    context.hamrohPrefsDataStore.edit { prefs -> prefs[KEY_LANGUAGE] = language.code }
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
    private val KEY_LANGUAGE = stringPreferencesKey("language_code")
    private val KEY_GEO_CACHE = stringPreferencesKey("geo_districts_cache")
  }
}
