package com.example

import com.example.data.LeagueCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.DataSourceConfig
import com.example.data.model.DayBucket
import com.example.data.model.FixtureSourceSnapshotDto
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.time.CasablancaTime
import com.example.data.update.OELiveUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class OELiveCoreUnitTest {

  @Test
  fun leagueCatalog_hasExact46OrderedLeagues() {
    assertEquals(46, LeagueCatalog.leagues.size)
    assertEquals((1..46).toList(), LeagueCatalog.leagues.map { it.priorityOrder })
    assertEquals("botola_pro", LeagueCatalog.leagues.first().leagueKey)
    assertEquals("taca_de_portugal", LeagueCatalog.leagues[23].leagueKey)
    assertEquals("saudi_pro_league", LeagueCatalog.leagues[24].leagueKey)
    assertEquals("turkish_cup", LeagueCatalog.leagues.last().leagueKey)
  }

  @Test
  fun leagueCatalog_hidesLeagues25To46WhenEmptyAndShowsWhenPopulated() {
    val emptyVisible = LeagueCatalog.visibleLeagues(emptyMap())
    assertEquals(24, emptyVisible.size)
    assertFalse(emptyVisible.any { it.priorityOrder >= 25 })

    val withExtras = LeagueCatalog.visibleLeagues(
      mapOf(
        "saudi_pro_league" to 2,
        "mls" to 3,
        "turkish_super_lig" to 1,
        "world_cup_qualifiers" to 0,
      )
    )
    assertEquals(27, withExtras.size)
    assertTrue(withExtras.any { it.leagueKey == "saudi_pro_league" })
    assertTrue(withExtras.any { it.leagueKey == "mls" })
    assertTrue(withExtras.any { it.leagueKey == "turkish_super_lig" })
    assertFalse(withExtras.any { it.leagueKey == "world_cup_qualifiers" })
  }

  @Test
  fun leagueCatalog_resolvesAliasesAndGuardsPremierLeagueStrictly() {
    assertEquals("botola_pro", LeagueCatalog.resolve(null, "البطولة المغربية")?.leagueKey)
    assertEquals("uefa_champions_league", LeagueCatalog.resolve(null, "UEFA Champions League")?.leagueKey)
    assertEquals("efl_cup", LeagueCatalog.resolve(null, "Carabao Cup")?.leagueKey)
    assertEquals("saudi_pro_league", LeagueCatalog.resolve(null, "دوري روشن السعودي")?.leagueKey)
    assertEquals("turkish_super_lig", LeagueCatalog.resolve(null, "Trendyol Super Lig")?.leagueKey)
    assertNull(LeagueCatalog.resolve("unknown_local_cup", "Unknown Amateur Cup"))

    // Foreign Premier Leagues must be rejected
    assertNull(LeagueCatalog.resolve(null, "Egyptian Premier League"))
    assertFalse(
      LeagueCatalog.isValidMatchForLeague(
        leagueKey = "premier_league",
        homeTeamAr = "الأهلي طرابلس",
        homeTeamEn = "Al Ahly Tripoli",
        awayTeamAr = "الزمالك",
        awayTeamEn = "Zamalek SC",
      )
    )
    assertFalse(
      LeagueCatalog.isValidMatchForLeague(
        leagueKey = "premier_league",
        homeTeamAr = "بانكوك يونايتد",
        homeTeamEn = "Bangkok United",
        awayTeamAr = "أرسنال",
        awayTeamEn = "Arsenal",
        leagueLogoUrl = "https://imagecache.365scores.com/image/upload/v1/Competitions/5481",
      )
    )
    // Real English Premier League matches must be accepted
    assertTrue(
      LeagueCatalog.isValidMatchForLeague(
        leagueKey = "premier_league",
        homeTeamAr = "أرسنال",
        homeTeamEn = "Arsenal",
        awayTeamAr = "تشيلسي",
        awayTeamEn = "Chelsea",
        leagueLogoUrl = "https://imagecache.365scores.com/image/upload/v1/Competitions/7",
      )
    )
  }

  @Test
  fun casablancaTime_enforcesEightDayWindowAndSelectedTimezoneFormatting() {
    val prevTz = TimeZone.getDefault()
    try {
      // Simulate a device located west of UTC (PST) — ensures Today never shifts to yesterday!
      TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))

      val fixedNow = 1797854400000L // 2026-12-21T12:00:00Z (13:00 Africa/Casablanca)
      val window = CasablancaTime.windowDates(fixedNow, "Africa/Casablanca")
      assertEquals(8, window.size)
      assertEquals(DayBucket.YESTERDAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.YESTERDAY), fixedNow))
      assertEquals(DayBucket.TODAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.TODAY), fixedNow))
      assertEquals(DayBucket.DAY_PLUS_6, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_6), fixedNow))

      val tooOld = CasablancaTime.dateForOffset(-2, fixedNow)
      val tooFar = CasablancaTime.dateForOffset(7, fixedNow)
      assertNull(CasablancaTime.resolveDayBucket(tooOld, fixedNow))
      assertNull(CasablancaTime.resolveDayBucket(tooFar, fixedNow))

      // Exact date labels must not shift back to 20/12 under America/Los_Angeles JVM TZ
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "Africa/Casablanca"))
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "GMT"))
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "GMT+1"))
      assertEquals("21/12", CasablancaTime.formatShortDateLabel("2026-12-21", "GMT-1"))

      // Epoch-based date projection shifts properly when UTC instant crosses midnight
      val utc2330 = 1797895800000L // 2026-12-21T23:30:00Z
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

    // Priority #1 = btolat wins on name/score/minute, fills missing logos from scores365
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

    // Priority #1 = scores365 wins on all fields
    val scoresFirst = listOf(
      DataSourceConfig("scores365", "365Scores", "https://www.365scores.com/", 1, enabled = true),
      DataSourceConfig("btolat", "Btolat", "https://www.btolat.com/", 2, enabled = true),
    )
    val resolved2 = base.resolveForSources(scoresFirst)
    assertNotNull(resolved2)
    assertEquals("Wydad Casablanca", resolved2!!.homeTeamEn)
    assertEquals(2, resolved2.homeScore)
    assertEquals("55'", resolved2.minute)

    // All contributing sources disabled -> match hidden
    val allOff = listOf(
      DataSourceConfig("btolat", "Btolat", "https://www.btolat.com/", 1, enabled = false),
      DataSourceConfig("scores365", "365Scores", "https://www.365scores.com/", 2, enabled = false),
    )
    assertNull(base.resolveForSources(allOff))
  }

  @Test
  fun matchStatus_mapsLiveAliasesCorrectly() {
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("LIVE"))
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("IN_PLAY"))
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("HT"))
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("1H"))
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("2H"))
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("ET"))
    assertEquals(MatchStatus.LIVE, MatchStatus.fromRaw("PEN"))
    assertEquals(MatchStatus.FINISHED, MatchStatus.fromRaw("FT"))
    assertEquals(MatchStatus.UPCOMING, MatchStatus.fromRaw("SCHEDULED"))
  }

  @Test
  fun updater_comparesSemanticVersionsCorrectly() {
    val updater = OELiveUpdater()
    assertTrue(updater.compareSemanticVersions("1.0.1", "1.0.0") > 0)
    assertTrue(updater.compareSemanticVersions("1.1.0", "1.0.9") > 0)
    assertEquals(0, updater.compareSemanticVersions("1.0.0", "1.0.0"))
    assertTrue(updater.compareSemanticVersions("0.9.9", "1.0.0") < 0)
    assertNotNull(LeagueCatalog.findByKey("moroccan_throne_cup"))
  }
}
