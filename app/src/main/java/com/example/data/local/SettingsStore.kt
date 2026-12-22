package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
import com.example.data.model.DataSourceConfig
import com.example.data.model.FontColorPreset
import com.example.data.model.FontScalePreset
import com.example.data.model.TvSettings
import com.example.data.model.TvTimezoneOption
import com.example.data.model.UiLayoutMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.oefootDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "oefoot_settings",
)

class SettingsStore(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
    val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    val FONT_SCALE = stringPreferencesKey("font_scale_preset")
    val FONT_SIZE_PERCENT = intPreferencesKey("font_size_percent")
    val FONT_COLOR = stringPreferencesKey("font_color_preset")
    val BORDER_COLOR = stringPreferencesKey("border_color_preset")
    val BACKGROUND_COLOR = stringPreferencesKey("background_color_preset")
    val LAYOUT_MODE = stringPreferencesKey("ui_layout_mode")
    val CUSTOM_LEAGUE_ORDER = stringPreferencesKey("custom_league_order")
    val SOURCE_CONFIGS = stringPreferencesKey("source_configs_v1")
    val FIXTURES_URL = stringPreferencesKey("fixtures_url")
    val STANDINGS_URL = stringPreferencesKey("standings_url")
    val FAVORITE_MATCH_IDS = stringSetPreferencesKey("favorite_match_ids")
  }

  val settingsFlow: Flow<TvSettings> = context.oefootDataStore.data.map { prefs ->
    val isDarkPref = prefs[Keys.IS_DARK_MODE] ?: true
    val bgRaw = prefs[Keys.BACKGROUND_COLOR]
    val bgPreset = if (bgRaw != null) {
      BackgroundColorPreset.fromCode(bgRaw)
    } else if (isDarkPref) {
      BackgroundColorPreset.DEEP_BLACK
    } else {
      BackgroundColorPreset.CLEAN_LIGHT
    }
      val storedPercent = prefs[Keys.FONT_SIZE_PERCENT]
      val legacyPreset = FontScalePreset.fromCode(prefs[Keys.FONT_SCALE])
      val resolvedPercent = storedPercent?.coerceIn(1, 100) ?: when (legacyPreset) {
        FontScalePreset.LARGE -> 50
        FontScalePreset.XLARGE -> 65
        else -> TvSettings.DEFAULT_FONT_SIZE_PERCENT
      }
      TvSettings(
      language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
      isDarkMode = !bgPreset.isLightBackground,
      use24HourFormat = prefs[Keys.USE_24_HOUR] ?: true,
      timezoneId = prefs[Keys.TIMEZONE_ID]?.trim()?.takeIf { it.isNotEmpty() } ?: "Africa/Casablanca",
      fontScalePreset = legacyPreset,
      fontSizePercent = resolvedPercent,
      fontColorPreset = FontColorPreset.fromCode(prefs[Keys.FONT_COLOR]),
      borderColorPreset = BorderColorPreset.fromCode(prefs[Keys.BORDER_COLOR]),
      backgroundColorPreset = bgPreset,
      layoutMode = UiLayoutMode.fromCode(prefs[Keys.LAYOUT_MODE]),
      customLeagueOrder = decodeLeagueOrder(prefs[Keys.CUSTOM_LEAGUE_ORDER]),
      sourceConfigs = decodeSources(prefs[Keys.SOURCE_CONFIGS]),
      fixturesUrl = prefs[Keys.FIXTURES_URL]?.takeIf { it.isNotBlank() }
        ?: TvSettings.DEFAULT_FIXTURES_URL,
      standingsUrl = prefs[Keys.STANDINGS_URL]?.takeIf { it.isNotBlank() }
        ?: TvSettings.DEFAULT_STANDINGS_URL,
      favoriteMatchIds = prefs[Keys.FAVORITE_MATCH_IDS] ?: emptySet(),
    )
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.oefootDataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setDarkMode(isDark: Boolean) {
    context.oefootDataStore.edit { prefs ->
      prefs[Keys.IS_DARK_MODE] = isDark
      val currentBg = BackgroundColorPreset.fromCode(prefs[Keys.BACKGROUND_COLOR])
      if (isDark && currentBg.isLightBackground) {
        prefs[Keys.BACKGROUND_COLOR] = BackgroundColorPreset.DEEP_BLACK.code
      } else if (!isDark && !currentBg.isLightBackground) {
        prefs[Keys.BACKGROUND_COLOR] = BackgroundColorPreset.CLEAN_LIGHT.code
      }
    }
  }

  suspend fun setUse24Hour(use24Hour: Boolean) {
    context.oefootDataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
  }

  suspend fun setTimezone(option: TvTimezoneOption) {
    setTimezoneId(option.zoneId)
  }

  suspend fun setTimezoneId(zoneId: String) {
    val clean = zoneId.trim().ifBlank { "Africa/Casablanca" }
    context.oefootDataStore.edit { it[Keys.TIMEZONE_ID] = clean }
  }

  suspend fun setFontScale(preset: FontScalePreset) {
    context.oefootDataStore.edit { it[Keys.FONT_SCALE] = preset.code }
  }

  suspend fun setFontSizePercent(percent: Int) {
    val clamped = percent.coerceIn(1, 100)
    context.oefootDataStore.edit { prefs ->
      prefs[Keys.FONT_SIZE_PERCENT] = clamped
      prefs[Keys.FONT_SCALE] = when {
        clamped >= 60 -> FontScalePreset.XLARGE.code
        clamped >= 44 -> FontScalePreset.LARGE.code
        else -> FontScalePreset.MEDIUM.code
      }
    }
  }

  suspend fun setFontColor(preset: FontColorPreset) {
    context.oefootDataStore.edit { it[Keys.FONT_COLOR] = preset.code }
  }

  suspend fun setBorderColor(preset: BorderColorPreset) {
    context.oefootDataStore.edit { it[Keys.BORDER_COLOR] = preset.code }
  }

  suspend fun setBackgroundColor(preset: BackgroundColorPreset) {
    context.oefootDataStore.edit { prefs ->
      prefs[Keys.BACKGROUND_COLOR] = preset.code
      prefs[Keys.IS_DARK_MODE] = !preset.isLightBackground
    }
  }

  suspend fun setLayoutMode(mode: UiLayoutMode) {
    context.oefootDataStore.edit { it[Keys.LAYOUT_MODE] = mode.code }
  }

  suspend fun moveLeague(leagueKey: String, delta: Int, baseOrderedKeys: List<String>) {
    context.oefootDataStore.edit { prefs ->
      val current = buildMutableLeagueOrder(prefs[Keys.CUSTOM_LEAGUE_ORDER], baseOrderedKeys)
      val idx = current.indexOf(leagueKey)
      if (idx == -1) return@edit
      val target = (idx + delta).coerceIn(0, current.lastIndex)
      if (target == idx) return@edit
      val item = current.removeAt(idx)
      current.add(target, item)
      prefs[Keys.CUSTOM_LEAGUE_ORDER] = current.joinToString("|")
    }
  }

  suspend fun moveLeagueToTop(leagueKey: String, baseOrderedKeys: List<String>) {
    context.oefootDataStore.edit { prefs ->
      val current = buildMutableLeagueOrder(prefs[Keys.CUSTOM_LEAGUE_ORDER], baseOrderedKeys)
      val idx = current.indexOf(leagueKey)
      if (idx <= 0) return@edit
      val item = current.removeAt(idx)
      current.add(0, item)
      prefs[Keys.CUSTOM_LEAGUE_ORDER] = current.joinToString("|")
    }
  }

  suspend fun resetLeagueOrder() {
    context.oefootDataStore.edit { it.remove(Keys.CUSTOM_LEAGUE_ORDER) }
  }

  suspend fun saveCustomLeagueOrder(orderedKeys: List<String>) {
    val clean = orderedKeys.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    context.oefootDataStore.edit { prefs ->
      if (clean.isEmpty()) {
        prefs.remove(Keys.CUSTOM_LEAGUE_ORDER)
      } else {
        prefs[Keys.CUSTOM_LEAGUE_ORDER] = clean.joinToString("|")
      }
    }
  }

  suspend fun saveSourceConfigs(configs: List<DataSourceConfig>) {
    val normalized = DataSourceConfig.normalize(configs)
    context.oefootDataStore.edit { it[Keys.SOURCE_CONFIGS] = encodeSources(normalized) }
  }

  suspend fun moveSource(sourceId: String, delta: Int) {
    context.oefootDataStore.edit { prefs ->
      val list = decodeSources(prefs[Keys.SOURCE_CONFIGS]).toMutableList()
      val idx = list.indexOfFirst { it.id == sourceId }
      if (idx == -1) return@edit
      val target = (idx + delta).coerceIn(0, list.lastIndex)
      if (target == idx) return@edit
      val item = list.removeAt(idx)
      list.add(target, item)
      prefs[Keys.SOURCE_CONFIGS] = encodeSources(list.mapIndexed { i, s -> s.copy(priority = i + 1) })
    }
  }

  suspend fun toggleSourceEnabled(sourceId: String) {
    context.oefootDataStore.edit { prefs ->
      val list = decodeSources(prefs[Keys.SOURCE_CONFIGS]).map { src ->
        if (src.id == sourceId) src.copy(enabled = !src.enabled) else src
      }
      prefs[Keys.SOURCE_CONFIGS] = encodeSources(DataSourceConfig.normalize(list))
    }
  }

  suspend fun setFixturesUrl(url: String) {
    val trimmed = url.trim()
    context.oefootDataStore.edit {
      it[Keys.FIXTURES_URL] = trimmed.ifBlank { TvSettings.DEFAULT_FIXTURES_URL }
    }
  }

  suspend fun resetFixturesUrl() {
    context.oefootDataStore.edit {
      it[Keys.FIXTURES_URL] = TvSettings.DEFAULT_FIXTURES_URL
    }
  }

  suspend fun toggleFavorite(matchId: String) {
    context.oefootDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_MATCH_IDS] ?: emptySet()
      prefs[Keys.FAVORITE_MATCH_IDS] =
        if (current.contains(matchId)) current - matchId else current + matchId
    }
  }

  private fun encodeSources(list: List<DataSourceConfig>): String =
    list.sortedBy { it.priority }.joinToString("|") { src ->
      "${src.id}:${if (src.enabled) 1 else 0}"
    }

  private fun decodeSources(raw: String?): List<DataSourceConfig> {
    if (raw.isNullOrBlank()) return DataSourceConfig.DEFAULT_SOURCES
    val defaultsById = DataSourceConfig.DEFAULT_SOURCES.associateBy { it.id }
    val parsed = raw.split("|").mapIndexedNotNull { index, token ->
      val parts = token.split(":")
      val id = parts.getOrNull(0)?.trim().orEmpty()
      val base = defaultsById[id] ?: return@mapIndexedNotNull null
      val enabled = parts.getOrNull(1)?.trim() != "0"
      base.copy(priority = index + 1, enabled = enabled)
    }
    return DataSourceConfig.normalize(parsed)
  }

  private fun decodeLeagueOrder(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
  }

  private fun buildMutableLeagueOrder(raw: String?, baseOrderedKeys: List<String>): MutableList<String> {
    val stored = decodeLeagueOrder(raw)
    val merged = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    for (k in stored) {
      if (k in baseOrderedKeys && seen.add(k)) merged.add(k)
    }
    for (k in baseOrderedKeys) {
      if (seen.add(k)) merged.add(k)
    }
    return merged
  }
}
