package com.example

import com.example.data.LeagueCatalog
import com.example.data.model.DayBucket
import com.example.data.model.MatchStatus
import com.example.data.time.CasablancaTime
import com.example.data.update.OELiveUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OELiveCoreUnitTest {

  @Test
  fun leagueCatalog_hasExact32OrderedLeagues() {
    assertEquals(32, LeagueCatalog.leagues.size)
    assertEquals((1..32).toList(), LeagueCatalog.leagues.map { it.priorityOrder })
    assertEquals("botola_pro", LeagueCatalog.leagues.first().leagueKey)
    assertEquals("taca_de_portugal", LeagueCatalog.leagues[23].leagueKey)
    assertEquals("saudi_pro_league", LeagueCatalog.leagues[24].leagueKey)
    assertEquals("international_friendlies", LeagueCatalog.leagues.last().leagueKey)
  }

  @Test
  fun leagueCatalog_hidesLeagues25To32WhenEmptyAndShowsWhenPopulated() {
    val emptyVisible = LeagueCatalog.visibleLeagues(emptyMap())
    assertEquals(24, emptyVisible.size)
    assertFalse(emptyVisible.any { it.priorityOrder >= 25 })

    val withSaudiAndAfcon = LeagueCatalog.visibleLeagues(
      mapOf(
        "saudi_pro_league" to 2,
        "afcon_qualifiers" to 1,
        "world_cup_qualifiers" to 0,
      )
    )
    assertEquals(26, withSaudiAndAfcon.size)
    assertTrue(withSaudiAndAfcon.any { it.leagueKey == "saudi_pro_league" })
    assertTrue(withSaudiAndAfcon.any { it.leagueKey == "afcon_qualifiers" })
    assertFalse(withSaudiAndAfcon.any { it.leagueKey == "world_cup_qualifiers" })
  }

  @Test
  fun leagueCatalog_resolvesArabicEnglishFrenchAliasesAndRejectsUnknown() {
    assertEquals("botola_pro", LeagueCatalog.resolve(null, "البطولة المغربية")?.leagueKey)
    assertEquals("uefa_champions_league", LeagueCatalog.resolve(null, "UEFA Champions League")?.leagueKey)
    assertEquals("efl_cup", LeagueCatalog.resolve(null, "Carabao Cup")?.leagueKey)
    assertEquals("afc_champions_league_elite", LeagueCatalog.resolve(null, "دوري أبطال آسيا 1")?.leagueKey)
    assertEquals("saudi_pro_league", LeagueCatalog.resolve(null, "دوري روشن السعودي")?.leagueKey)
    assertEquals("afcon_qualifiers", LeagueCatalog.resolve(null, "qualifications can")?.leagueKey)
    assertEquals("international_friendlies", LeagueCatalog.resolve(null, "مباريات المنتخبات الودية")?.leagueKey)
    assertNull(LeagueCatalog.resolve("unknown_local_cup", "Unknown Amateur Cup"))
  }

  @Test
  fun casablancaTime_enforcesSevenDayWindowAnd24HourClock() {
    val fixedNow = 1797854400000L // 2026-12-21T12:00:00Z (13:00 Africa/Casablanca)
    val window = CasablancaTime.windowDates(fixedNow)
    assertEquals(7, window.size)
    assertEquals(DayBucket.YESTERDAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.YESTERDAY), fixedNow))
    assertEquals(DayBucket.TODAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.TODAY), fixedNow))
    assertEquals(DayBucket.DAY_PLUS_1, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_1), fixedNow))
    assertEquals(DayBucket.DAY_PLUS_2, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_2), fixedNow))
    assertEquals(DayBucket.DAY_PLUS_3, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_3), fixedNow))
    assertEquals(DayBucket.DAY_PLUS_4, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_4), fixedNow))
    assertEquals(DayBucket.DAY_PLUS_5, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_PLUS_5), fixedNow))

    val tooOld = CasablancaTime.dateForOffset(-2, fixedNow)
    val tooFar = CasablancaTime.dateForOffset(6, fixedNow)
    assertNull(CasablancaTime.resolveDayBucket(tooOld, fixedNow))
    assertNull(CasablancaTime.resolveDayBucket(tooFar, fixedNow))

    assertEquals("21:05", CasablancaTime.formatTimeFrom24("21:05", use24Hour = true))
    assertEquals("09:05", CasablancaTime.formatTimeFrom24("21:05", use24Hour = false))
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
