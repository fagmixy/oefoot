package com.example

import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.DataSourceConfig
import com.example.data.model.DayBucket
import com.example.data.model.FixtureSourceSnapshotDto
import com.example.data.model.LeagueCategory
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.MatchesFilter
import com.example.data.model.SignatureStatus
import com.example.data.model.TvSettings
import com.example.data.model.UiLayoutMode
import com.example.data.model.UpdateState
import com.example.data.model.applyCustomLeagueOrder
import com.example.data.remote.BroadcastChannelsProvider
import com.example.data.remote.FixturesProvider
import com.example.data.time.CasablancaTime
import com.example.data.update.OEFootUpdater
import com.example.ui.TvDestination
import com.example.ui.strings.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class OEFootCoreUnitTest {

  @Test
  fun leagueCatalog_hasVerified365ScoresIdsAndCategories() {
    assertTrue(LeagueCatalog.leagues.size >= 85)
    assertEquals("botola_pro", LeagueCatalog.leagues.first().leagueKey)
    assertEquals(1, LeagueCatalog.leagues.first().priorityOrder)

    // Verified critical ID fixes (no Israeli cup 49 or swapped leagues!)
    assertEquals(setOf("7"), LeagueCatalog.findByKey("premier_league")?.competitionIds)
    assertEquals(setOf("8"), LeagueCatalog.findByKey("fa_cup")?.competitionIds)
    assertEquals(setOf("9"), LeagueCatalog.findByKey("efl_cup")?.competitionIds)
    assertEquals(setOf("5420"), LeagueCatalog.findByKey("moroccan_throne_cup")?.competitionIds)
    assertEquals(setOf("568"), LeagueCatalog.findByKey("afc_champions_league_two")?.competitionIds)
    assertEquals(setOf("5501"), LeagueCatalog.findByKey("saudi_kings_cup")?.competitionIds)
    assertEquals(setOf("20"), LeagueCatalog.findByKey("coppa_italia")?.competitionIds)
    assertEquals(setOf("28"), LeagueCatalog.findByKey("dfb_pokal")?.competitionIds)
    assertEquals(setOf("61"), LeagueCatalog.findByKey("scottish_premiership")?.competitionIds)
    assertEquals(setOf("98"), LeagueCatalog.findByKey("belgian_pro_league")?.competitionIds)
    assertEquals(setOf("78"), LeagueCatalog.findByKey("turkish_super_lig")?.competitionIds)

    // Arab, World, Cups & National additions present
    assertNotNull(LeagueCatalog.findByKey("egyptian_premier_league"))
    assertNotNull(LeagueCatalog.findByKey("tunisian_ligue_1"))
    assertNotNull(LeagueCatalog.findByKey("algerian_ligue_1"))
    assertNotNull(LeagueCatalog.findByKey("qatar_stars_league"))
    assertNotNull(LeagueCatalog.findByKey("uae_pro_league"))
    assertNotNull(LeagueCatalog.findByKey("fifa_club_world_cup"))
    assertNotNull(LeagueCatalog.findByKey("uefa_super_cup"))
    assertNotNull(LeagueCatalog.findByKey("afcon"))
    assertNotNull(LeagueCatalog.findByKey("uefa_euro"))
    assertNotNull(LeagueCatalog.findByKey("copa_america"))
    assertNotNull(LeagueCatalog.findByKey("fifa_arab_cup"))

    // Newly added Swiss, Greek, and World Cup Qualifier competitions
    assertEquals(setOf("95"), LeagueCatalog.findByKey("swiss_super_league")?.competitionIds)
    assertEquals(setOf("97"), LeagueCatalog.findByKey("swiss_cup")?.competitionIds)
    assertEquals(setOf("84"), LeagueCatalog.findByKey("greek_super_league")?.competitionIds)
    assertEquals(setOf("87"), LeagueCatalog.findByKey("greek_cup")?.competitionIds)
    assertEquals(setOf("6977"), LeagueCatalog.findByKey("afc_wc_qualifiers")?.competitionIds)
    assertEquals(setOf("613"), LeagueCatalog.findByKey("conmebol_qualifiers")?.competitionIds)
    val uefaWcq = LeagueCatalog.findByKey("uefa_wc_qualifiers")
    assertNotNull(uefaWcq)
    assertEquals("EU", uefaWcq?.countryCode)
    assertEquals("Europe", uefaWcq?.expectedCountryName)

    // Category filtering
    assertTrue(LeagueCatalog.leaguesForCategory(LeagueCategory.ARAB).any { it.leagueKey == "botola_pro" })
    assertTrue(LeagueCatalog.leaguesForCategory(LeagueCategory.NATIONAL).any { it.leagueKey == "afcon" })
    assertTrue(LeagueCatalog.leaguesForCategory(LeagueCategory.NATIONAL).any { it.leagueKey == "uefa_wc_qualifiers" })
    assertTrue(LeagueCatalog.leaguesForCategory(LeagueCategory.CUPS).any { it.leagueKey == "fa_cup" })
    assertTrue(LeagueCatalog.standingsEligibleLeagues.size >= 25)
  }

  @Test
  fun leagueCatalog_rejectsWrongCompetitionIdsAndCountries() {
    // Old wrong FA Cup competitionId 49 (Israeli State Cup) must be rejected completely
    assertNull(LeagueCatalog.resolve(null, "FA Cup", competitionId = "49", countryName = "Israel"))
    assertNull(LeagueCatalog.resolve(null, "FA Cup", competitionId = "49", countryName = "England"))
    assertEquals(
      "fa_cup",
      LeagueCatalog.resolve(null, "FA Cup", competitionId = "8", countryName = "England")?.leagueKey,
    )
    assertNull(
      LeagueCatalog.resolve(null, "Premier League", competitionId = "7", countryName = "Egypt"),
    )

    // Foreign Premier Leagues must be rejected
    assertFalse(
      LeagueCatalog.isValidMatchForLeague(
        leagueKey = "premier_league",
        homeTeamAr = "الأهلي طرابلس",
        homeTeamEn = "Al Ahly Tripoli",
        awayTeamAr = "الزمالك",
        awayTeamEn = "Zamalek SC",
      )
    )
    // Real English Premier League matches must be accepted
    assertTrue(
      LeagueCatalog.isValidMatchForLeague(
        leagueKey = "premier_league",
        homeTeamAr = "تشيلسي",
        homeTeamEn = "Chelsea",
        awayTeamAr = "أستون فيلا",
        awayTeamEn = "Aston Villa",
        leagueLogoUrl = "https://imagecache.365scores.com/image/upload/v1/Competitions/7",
        countryName = "England",
      )
    )
  }

  @Test
  fun fontScaleSlider_maps1To100Into70To160Percent() {
    assertEquals(0.70f, TvSettings.fontScaleFromPercent(1), 0.001f)
    assertEquals(1.00f, TvSettings.fontScaleFromPercent(34), 0.001f)
    assertEquals(1.60f, TvSettings.fontScaleFromPercent(100), 0.001f)
    assertEquals(0.70f, TvSettings.fontScaleFromPercent(-10), 0.001f)
    assertEquals(1.60f, TvSettings.fontScaleFromPercent(250), 0.001f)
  }

  @Test
  fun matchItem_expiresStaleLiveMatchesAfter165Minutes() {
    val kickoff = 1_700_000_000_000L
    val liveMatch = MatchItem(
      id = "live1",
      leagueKey = "premier_league",
      priorityOrder = 13,
      leagueLogoUrl = null,
      countryCode = "GB",
      countryFlagUrl = null,
      homeTeamAr = "تشيلسي",
      homeTeamEn = "Chelsea",
      homeLogoUrl = null,
      awayTeamAr = "أرسنال",
      awayTeamEn = "Arsenal",
      awayLogoUrl = null,
      homeScore = 2,
      awayScore = 1,
      kickoffTime24 = "20:00",
      kickoffEpochMillis = kickoff,
      localDateCasablanca = "2026-12-21",
      status = MatchStatus.LIVE,
      minute = "88'",
    )

    // Within 90 minutes: stays LIVE
    val stillLive = liveMatch.withStaleLiveExpired(kickoff + 90L * 60L * 1000L)
    assertEquals(MatchStatus.LIVE, stillLive.status)
    assertEquals("88'", stillLive.minute)

    // Past 165 minutes: automatically downgraded to FINISHED with minute cleared
    val expired = liveMatch.withStaleLiveExpired(kickoff + 170L * 60L * 1000L)
    assertEquals(MatchStatus.FINISHED, expired.status)
    assertNull(expired.minute)
  }

  @Test
  fun fixturesProvider_parsesIso8601OffsetsAccurately() {
    val utcEpoch = FixturesProvider.parseIso8601ToEpochMillis("2026-12-21T20:00:00+00:00")
    val zEpoch = FixturesProvider.parseIso8601ToEpochMillis("2026-12-21T20:00:00Z")
    val plus1Epoch = FixturesProvider.parseIso8601ToEpochMillis("2026-12-21T21:00:00+01:00")
    assertTrue(utcEpoch > 0L)
    assertEquals(utcEpoch, zEpoch)
    assertEquals(utcEpoch, plus1Epoch)
    assertEquals("20:00", CasablancaTime.formatEpochTime(utcEpoch, true, "GMT"))
    assertEquals("21:00", CasablancaTime.formatEpochTime(utcEpoch, true, "GMT+1"))
    val casaOffsetHours = TimeZone.getTimeZone("Africa/Casablanca").getOffset(utcEpoch) / 3_600_000
    val expectedCasaHour = (20 + casaOffsetHours).toString().padStart(2, '0')
    assertEquals("$expectedCasaHour:00", CasablancaTime.formatEpochTime(utcEpoch, true, "Africa/Casablanca"))
  }

  @Test
  fun casablancaTime_enforcesEightDayWindowAndSelectedTimezoneFormatting() {
    val prevTz = TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))

      val fixedNow = 1797854400000L // 2026-12-21T12:00:00Z
      val window = CasablancaTime.windowDates(fixedNow, "Africa/Casablanca")
      assertEquals(8, window.size)
      assertEquals(DayBucket.YESTERDAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.YESTERDAY), fixedNow))
      assertEquals(DayBucket.TODAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.TODAY), fixedNow))
      assertEquals(DayBucket.DAY_PLUS_6, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_6), fixedNow))

      val tooOld = CasablancaTime.dateForOffset(-2, fixedNow)
      val tooFar = CasablancaTime.dateForOffset(7, fixedNow)
      assertNull(CasablancaTime.resolveDayBucket(tooOld, fixedNow))
      assertNull(CasablancaTime.resolveDayBucket(tooFar, fixedNow))

      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "Africa/Casablanca"))
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "GMT"))
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "GMT+1"))
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "GMT-1"))

      val utc2330 = 1797895800000L
      assertEquals("2026-12-21", CasablancaTime.formatEpochDate(utc2330, "GMT"))
      assertEquals("2026-12-22", CasablancaTime.formatEpochDate(utc2330, "GMT+1"))
      assertEquals("2026-12-21", CasablancaTime.formatEpochDate(utc2330, "GMT-1"))

      assertEquals("21:05", CasablancaTime.formatTimeFrom24("21:05", use24Hour = true))
      assertEquals("09:05", CasablancaTime.formatTimeFrom24("21:05", use24Hour = false))
      assertTrue(CasablancaTime.formatWeekdayLabel("2026-12-27", AppLanguage.EN, "Africa/Casablanca").contains("Sun"))
    } finally {
      TimeZone.setDefault(prevTz)
    }
  }

  @Test
  fun matchItem_resolveForSources_respectsPriorityAndToggles() {
    val base = MatchItem(
      id = "m1",
      leagueKey = "botola_pro",
      priorityOrder = 1,
      leagueLogoUrl = null,
      countryCode = "MA",
      countryFlagUrl = null,
      homeTeamAr = "الوداد",
      homeTeamEn = "Wydad",
      homeLogoUrl = null,
      awayTeamAr = "الرجاء",
      awayTeamEn = "Raja",
      awayLogoUrl = null,
      homeScore = null,
      awayScore = null,
      kickoffTime24 = "20:00",
      kickoffEpochMillis = 0L,
      localDateCasablanca = "2026-12-21",
      status = MatchStatus.UPCOMING,
      minute = null,
      sourceIds = listOf("btolat", "scores365"),
      sourceSnapshots = mapOf(
        "btolat" to FixtureSourceSnapshotDto(
          homeTeamEn = "Wydad AC",
          homeLogoUrl = null,
          awayLogoUrl = null,
          homeScore = 1,
          awayScore = 0,
          status = "LIVE",
          minute = "40'",
        ),
        "scores365" to FixtureSourceSnapshotDto(
          homeTeamEn = "Wydad Casablanca",
          homeLogoUrl = "https://example.com/wydad.png",
          awayLogoUrl = "https://example.com/raja.png",
          homeScore = 2,
          awayScore = 1,
          status = "LIVE",
          minute = "55'",
        ),
      ),
    )

    val btolatFirst = listOf(
      DataSourceConfig("btolat", "Btolat", "https://www.btolat.com/", 1, enabled = true),
      DataSourceConfig("scores365", "365Scores", "https://www.365scores.com/", 2, enabled = true),
    )
    val resolved1 = base.resolveForSources(btolatFirst)
    assertNotNull(resolved1)
    assertEquals("Wydad AC", resolved1!!.homeTeamEn)
    assertEquals(1, resolved1.homeScore)
    assertEquals("40'", resolved1.minute)
    assertEquals("https://example.com/wydad.png", resolved1.homeLogoUrl)

    val allOff = listOf(
      DataSourceConfig("btolat", "Btolat", "https://www.btolat.com/", 1, enabled = false),
      DataSourceConfig("scores365", "365Scores", "https://www.365scores.com/", 2, enabled = false),
    )
    assertNull(base.resolveForSources(allOff))
  }

  @Test
  fun updater_comparesSemanticVersionsAndSanitizesReleaseNotes() {
    val updater = OEFootUpdater()
    assertTrue(updater.compareSemanticVersions("1.6", "1.5") > 0)
    assertTrue(updater.compareSemanticVersions("1.5", "1.4") > 0)
    assertTrue(updater.compareSemanticVersions("1.4", "1.3") > 0)
    assertTrue(updater.compareSemanticVersions("1.3", "1.2") > 0)
    assertTrue(updater.compareSemanticVersions("1.1.0", "1.0.9") > 0)
    assertEquals(0, updater.compareSemanticVersions("1.6", "1.6"))
    assertEquals(0, updater.compareSemanticVersions("1.5", "1.5"))
    assertTrue(updater.compareSemanticVersions("0.9.9", "1.0.0") < 0)

    val rawNotes = """
      New OELive update!
      See [Release Details](https://github.com/fagmixy/oefoot/releases/tag/v1.5)
      Direct link: https://api.github.com/repos/fagmixy/oefoot/releases/latest
      **Full Changelog**: https://github.com/fagmixy/oefoot/compare/v1.4...v1.5
      Improved performance and standings.
    """.trimIndent()
    val sanitized = OEFootUpdater.sanitizeReleaseNotes(rawNotes)
    assertFalse(sanitized.contains("http://"))
    assertFalse(sanitized.contains("https://"))
    assertFalse(sanitized.contains("github.com", ignoreCase = true))
    assertFalse(sanitized.contains("Full Changelog", ignoreCase = true))
    assertFalse(sanitized.contains("oelive", ignoreCase = true))
    assertTrue(sanitized.contains("OEFoot"))
    assertTrue(sanitized.contains("Improved performance and standings."))
  }

  @Test
  fun updater_normalizesAndComparesSha256Fingerprints() {
    val rawColon = "aa:bb:cc:dd:ee:ff:00:11:22:33:44:55:66:77:88:99:10:20:30:40:50:60:70:80:90:a0:b0:c0:d0:e0:f0:12"
    val rawNoColon = "AABBCCDDEEFF00112233445566778899102030405060708090A0B0C0D0E0F012"
    val rawPrefixed = "SHA256: $rawColon\n"
    val other = "11:22:33:44:55:66:77:88:99:00:aa:bb:cc:dd:ee:ff:10:20:30:40:50:60:70:80:90:a0:b0:c0:d0:e0:f0:99"

    val normalized = OEFootUpdater.normalizeSha256(rawNoColon)
    assertNotNull(normalized)
    assertEquals(normalized, OEFootUpdater.normalizeSha256(rawColon))
    assertEquals(normalized, OEFootUpdater.normalizeSha256(rawPrefixed))
    assertNull(OEFootUpdater.normalizeSha256("not-a-valid-sha256"))
    assertEquals("AA:BB:CC:DD … D0:E0:F0:12", OEFootUpdater.formatShortFingerprint(rawNoColon))

    assertEquals(SignatureStatus.MATCH, OEFootUpdater.compareFingerprints(rawColon, rawNoColon))
    assertEquals(SignatureStatus.MISMATCH, OEFootUpdater.compareFingerprints(rawColon, other))
    assertEquals(SignatureStatus.UNKNOWN, OEFootUpdater.compareFingerprints(rawColon, null))
    assertEquals(SignatureStatus.UNKNOWN, OEFootUpdater.compareFingerprints(null, other))
  }

  @Test
  fun uiLayoutMode_autoResolvesByDeviceFormFactor() {
    assertEquals(UiLayoutMode.AUTO, TvSettings().layoutMode)
    assertEquals(UiLayoutMode.TV, UiLayoutMode.AUTO.resolveForDevice(isTvDevice = true))
    assertEquals(UiLayoutMode.PHONE, UiLayoutMode.AUTO.resolveForDevice(isTvDevice = false))
    assertEquals(UiLayoutMode.TV, UiLayoutMode.TV.resolveForDevice(isTvDevice = false))
    assertEquals(UiLayoutMode.PHONE, UiLayoutMode.PHONE.resolveForDevice(isTvDevice = true))
  }

  @Test
  fun frenchLocalization_providesTranslatedStringsAndWeekdays() {
    assertEquals(AppLanguage.FR, AppLanguage.fromCode("fr"))
    val fr = stringsFor(AppLanguage.FR)
    assertEquals("Accueil", fr.tabHome)
    assertEquals("Direct", fr.tabLive)
    assertEquals("Classement", fr.leagueTabStandings)
    assertEquals("Paramètres", fr.tabSettings)
    assertTrue(CasablancaTime.formatWeekdayLabel("2026-12-27", AppLanguage.FR, "Africa/Casablanca").contains("Dim"))
  }

  @Test
  fun casablancaTime_supportsAutoAndGlobalZones() {
    val prev = TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Europe/Paris"))
      assertEquals("Europe/Paris", CasablancaTime.resolveEffectiveTimezoneId(TvSettings.AUTO_TIMEZONE_ID))
      val fixed = 1797883200000L // 2026-12-21T20:00:00Z
      assertEquals("21:00", CasablancaTime.formatEpochTime(fixed, true, "Europe/Paris"))
      assertEquals("21:00", CasablancaTime.formatEpochTime(fixed, true, TvSettings.AUTO_TIMEZONE_ID))
      assertEquals("15:00", CasablancaTime.formatEpochTime(fixed, true, "America/New_York"))
      val choices = CasablancaTime.availableTimezones(AppLanguage.FR, fixed)
      assertTrue(choices.first().isAuto)
      assertTrue(choices.any { it.zoneId == "Europe/Paris" })
      assertTrue(choices.any { it.zoneId == "Asia/Tokyo" })
    } finally {
      TimeZone.setDefault(prev)
    }
  }

  @Test
  fun applyCustomLeagueOrder_placesSelectedLeaguesFirstAcrossCatalog() {
    val base = LeagueCatalog.leagues
    val custom = listOf("premier_league", "la_liga")
    val ordered = applyCustomLeagueOrder(base, custom)
    assertEquals("premier_league", ordered[0].leagueKey)
    assertEquals(1, ordered[0].priorityOrder)
    assertEquals("la_liga", ordered[1].leagueKey)
    assertEquals(2, ordered[1].priorityOrder)
    assertEquals(base.size, ordered.size)
  }

  @Test
  fun navigationAndFilters_excludeStandingsTabAndFavorites() {
    val destNames = TvDestination.entries.map { it.name }.toSet()
    assertFalse("STANDINGS" in destNames)
    assertTrue("LEAGUES" in destNames)
    assertTrue("HOME" in destNames)
    assertTrue("LIVE" in destNames)
    assertTrue("MATCHES" in destNames)
    assertTrue("SETTINGS" in destNames)

    val filterNames = MatchesFilter.entries.map { it.name }.toSet()
    assertFalse("FAVORITES_ONLY" in filterNames)
    assertTrue("ALL" in filterNames)
    assertTrue("LIVE_ONLY" in filterNames)
  }

  @Test
  fun casablancaTime_formatsFullDayDateTimeWithWeekdayDateAndClock() {
    val formattedEn = CasablancaTime.formatFullDayDateTime(
      dateStr = "2026-12-23",
      kickoffEpochMillis = 0L,
      kickoffTime24 = "21:00",
      language = AppLanguage.EN,
      use24Hour = true,
      timezoneId = "Africa/Casablanca",
    )
    assertTrue(formattedEn.contains("Wednesday"))
    assertTrue(formattedEn.contains("23/12"))
    assertTrue(formattedEn.contains(" - 21:00"))
  }

  @Test
  fun broadcastChannelsProvider_parsesLiveOnSatAndJdwelAndSortsArabicFirst() {
    val sorted = BroadcastChannelsProvider.sortChannelsArabicFirst(
      listOf("Sky Sports Main Event", "beIN Sports 1 HD", "TNT Sports 1", "SSC 1", "bein sports 1 hd", "Al Kass One"),
    )
    assertEquals(5, sorted.size)
    assertTrue(sorted[0].isArabic)
    assertTrue(sorted[1].isArabic)
    assertTrue(sorted[2].isArabic)
    assertFalse(sorted[3].isArabic)
    assertFalse(sorted[4].isArabic)
    assertEquals("beIN Sports 1 HD", sorted[0].name)

    val liveOnSatHtml = """
      <div class="fix_text">
        <span>Real Madrid vs Barcelona</span>
        <a class="chan">DAZN Spain</a>
        <a class="chan">beIN Sports 1 HD</a>
      </div>
    """.trimIndent()
    val losParsed = BroadcastChannelsProvider.parseLiveOnSatHtml(liveOnSatHtml, "Real Madrid", "Barcelona")
    assertTrue(losParsed.contains("DAZN Spain"))
    assertTrue(losParsed.contains("beIN Sports 1 HD"))

    val jdwelHtml = """
      <div class="matchCard">
        <span>الوداد vs الرجاء</span>
        <span class="channel">Arryadia TNT</span>
        <span class="channel">ESPN+</span>
      </div>
    """.trimIndent()
    val jdwelParsed = BroadcastChannelsProvider.parseJdwelHtml(jdwelHtml, "Wydad", "Raja", "الوداد", "الرجاء")
    assertTrue(jdwelParsed.contains("Arryadia TNT"))
    assertTrue(jdwelParsed.contains("ESPN+"))
  }

  @Test
  fun updater_separatesPackageMismatchFromSignatureMismatch() {
    val pkgErr = OEFootUpdater.PackageMismatchException(
      message = "Package mismatch: com.fagmixy.oefoot",
      installedPackageName = "com.fagmixy.oelive",
      archivePackageName = "com.fagmixy.oefoot",
    )
    assertEquals("com.fagmixy.oelive", pkgErr.installedPackageName)
    assertEquals("com.fagmixy.oefoot", pkgErr.archivePackageName)

    val state = UpdateState.Error(
      message = pkgErr.message ?: "",
      isSignatureMismatch = false,
      isPackageMismatch = true,
      installedPackageName = pkgErr.installedPackageName,
      archivePackageName = pkgErr.archivePackageName,
    )
    assertTrue(state.isPackageMismatch)
    assertFalse(state.isSignatureMismatch)
    assertEquals("com.fagmixy.oelive", state.installedPackageName)
    assertEquals("com.fagmixy.oefoot", state.archivePackageName)
  }
}
