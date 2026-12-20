package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.TvSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.oeliveDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "oelive_settings",
)

class SettingsStore(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
    val FIXTURES_URL = stringPreferencesKey("fixtures_url")
    val FAVORITE_MATCH_IDS = stringSetPreferencesKey("favorite_match_ids")
  }

  val settingsFlow: Flow<TvSettings> = context.oeliveDataStore.data.map { prefs ->
    TvSettings(
      language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
      isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
      use24HourFormat = prefs[Keys.USE_24_HOUR] ?: true,
      fixturesUrl = prefs[Keys.FIXTURES_URL]?.takeIf { it.isNotBlank() }
        ?: TvSettings.DEFAULT_FIXTURES_URL,
      favoriteMatchIds = prefs[Keys.FAVORITE_MATCH_IDS] ?: emptySet(),
    )
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.oeliveDataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setDarkMode(isDark: Boolean) {
    context.oeliveDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
  }

  suspend fun setUse24Hour(use24Hour: Boolean) {
    context.oeliveDataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
  }

  suspend fun setFixturesUrl(url: String) {
    val trimmed = url.trim()
    context.oeliveDataStore.edit {
      it[Keys.FIXTURES_URL] = trimmed.ifBlank { TvSettings.DEFAULT_FIXTURES_URL }
    }
  }

  suspend fun resetFixturesUrl() {
    context.oeliveDataStore.edit {
      it[Keys.FIXTURES_URL] = TvSettings.DEFAULT_FIXTURES_URL
    }
  }

  suspend fun toggleFavorite(matchId: String) {
    context.oeliveDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_MATCH_IDS] ?: emptySet()
      prefs[Keys.FAVORITE_MATCH_IDS] =
        if (current.contains(matchId)) current - matchId else current + matchId
    }
  }
}
