package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.qr.ExportFormat
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.QrThemeId
import com.example.ui.theme.ThemeAppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "qrstudio_prefs")

data class UserPreferences(
  val selectedThemeId: QrThemeId? = null,
  val appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.SYSTEM,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val onboardingCompleted: Boolean = false,
  val scannerVibration: Boolean = true,
  val scannerSound: Boolean = true,
  val defaultFrontCamera: Boolean = false,
  val defaultExportFormat: ExportFormat = ExportFormat.PNG,
  val defaultExportResolution: Int = 1024,
  val githubRepo: String = "",
  val githubToken: String = "",
)

class PreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME_ID = stringPreferencesKey("theme_id")
    val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
    val LANGUAGE = stringPreferencesKey("language")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val SCAN_VIBRATION = booleanPreferencesKey("scan_vibration")
    val SCAN_SOUND = booleanPreferencesKey("scan_sound")
    val FRONT_CAMERA = booleanPreferencesKey("front_camera")
    val EXPORT_FORMAT = stringPreferencesKey("export_format")
    val EXPORT_RES = intPreferencesKey("export_res")
    val GITHUB_REPO = stringPreferencesKey("github_repo")
    val GITHUB_TOKEN = stringPreferencesKey("github_token")
  }

  val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    UserPreferences(
      selectedThemeId = prefs[Keys.THEME_ID]?.let { name -> QrThemeId.entries.firstOrNull { it.name == name } },
      appearanceMode = prefs[Keys.APPEARANCE_MODE]?.let { name ->
        ThemeAppearanceMode.entries.firstOrNull { it.name == name }
      } ?: ThemeAppearanceMode.SYSTEM,
      language = prefs[Keys.LANGUAGE]?.let { code ->
        AppLanguage.entries.firstOrNull { it.code == code }
      } ?: AppLanguage.ENGLISH,
      onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
      scannerVibration = prefs[Keys.SCAN_VIBRATION] ?: true,
      scannerSound = prefs[Keys.SCAN_SOUND] ?: true,
      defaultFrontCamera = prefs[Keys.FRONT_CAMERA] ?: false,
      defaultExportFormat = prefs[Keys.EXPORT_FORMAT]?.let { f ->
        ExportFormat.entries.firstOrNull { it.name == f }
      } ?: ExportFormat.PNG,
      defaultExportResolution = prefs[Keys.EXPORT_RES] ?: 1024,
      githubRepo = prefs[Keys.GITHUB_REPO] ?: "",
      githubToken = prefs[Keys.GITHUB_TOKEN] ?: "",
    )
  }

  suspend fun setTheme(themeId: QrThemeId) {
    context.dataStore.edit {
      it[Keys.THEME_ID] = themeId.name
      it[Keys.APPEARANCE_MODE] = if (themeId == QrThemeId.MIDNIGHT) {
        ThemeAppearanceMode.DARK.name
      } else {
        ThemeAppearanceMode.LIGHT.name
      }
    }
  }

  suspend fun setAppearanceMode(mode: ThemeAppearanceMode) {
    context.dataStore.edit {
      it[Keys.APPEARANCE_MODE] = mode.name
      if (mode == ThemeAppearanceMode.SYSTEM) {
        it.remove(Keys.THEME_ID)
      }
    }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setOnboardingCompleted(completed: Boolean = true) {
    context.dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
  }

  suspend fun setScannerVibration(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SCAN_VIBRATION] = enabled }
  }

  suspend fun setScannerSound(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SCAN_SOUND] = enabled }
  }

  suspend fun setDefaultFrontCamera(front: Boolean) {
    context.dataStore.edit { it[Keys.FRONT_CAMERA] = front }
  }

  suspend fun setDefaultExportFormat(format: ExportFormat) {
    context.dataStore.edit { it[Keys.EXPORT_FORMAT] = format.name }
  }

  suspend fun setDefaultExportResolution(res: Int) {
    context.dataStore.edit { it[Keys.EXPORT_RES] = res }
  }

  suspend fun setGithubRepo(repo: String) {
    context.dataStore.edit { it[Keys.GITHUB_REPO] = repo.trim() }
  }

  suspend fun setGithubSource(repo: String, token: String) {
    context.dataStore.edit {
      it[Keys.GITHUB_REPO] = repo.trim()
      it[Keys.GITHUB_TOKEN] = token.trim()
    }
  }
}
