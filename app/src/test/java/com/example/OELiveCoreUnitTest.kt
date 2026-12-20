package com.example

import com.example.data.LeagueCatalog
import com.example.data.model.DayBucket
import com.example.data.time.CasablancaTime
import com.example.data.update.OELiveUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OELiveCoreUnitTest {

  @Test
  fun leagueCatalog_hasExact24OrderedLeagues() {
    assertEquals(24, LeagueCatalog.leagues.size)
    assertEquals((1..24).toList(), LeagueCatalog.leagues.map { it.priorityOrder })
    assertEquals("botola_pro", LeagueCatalog.leagues.first().leagueKey)
    assertEquals("taca_de_portugal", LeagueCatalog.leagues.last().leagueKey)
  }

  @Test
  fun leagueCatalog_resolvesArabicAndEnglishSynonymsAndRejectsUnknown() {
    assertEquals("botola_pro", LeagueCatalog.resolve(null, "البطولة المغربية")?.leagueKey)
    assertEquals("uefa_champions_league", LeagueCatalog.resolve(null, "UEFA Champions League")?.leagueKey)
    assertEquals("efl_cup", LeagueCatalog.resolve(null, "Carabao Cup")?.leagueKey)
    assertEquals("afc_champions_league_elite", LeagueCatalog.resolve(null, "دوري أبطال آسيا 1")?.leagueKey)
    assertNull(LeagueCatalog.resolve("unknown_friendly", "Friendly Cup"))
  }

  @Test
  fun casablancaTime_enforcesFourDayWindowAnd24HourClock() {
    val fixedNow = 1797768000000L // 2026-12-20T12:00:00Z (13:00 Africa/Casablanca)
    val window = CasablancaTime.windowDates(fixedNow)
    assertEquals(4, window.size)
    assertEquals(DayBucket.TODAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.TODAY), fixedNow))
    assertEquals(DayBucket.YESTERDAY, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.YESTERDAY), fixedNow))
    assertEquals(DayBucket.TOMORROW, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.TOMORROW), fixedNow))
    assertEquals(DayBucket.DAY_AFTER, CasablancaTime.resolveDayBucket(window.getValue(DayBucket.DAY_AFTER), fixedNow))

    val outOfWindow = CasablancaTime.dateForOffset(3, fixedNow)
    assertNull(CasablancaTime.resolveDayBucket(outOfWindow, fixedNow))
    val tooOld = CasablancaTime.dateForOffset(-2, fixedNow)
    assertNull(CasablancaTime.resolveDayBucket(tooOld, fixedNow))

    assertEquals("21:05", CasablancaTime.formatTimeFrom24("21:05", use24Hour = true))
    assertEquals("09:05", CasablancaTime.formatTimeFrom24("21:05", use24Hour = false))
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
