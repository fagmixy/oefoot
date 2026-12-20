package com.example.data

import com.example.data.model.LeagueEntry

/**
 * Mandatory strict catalog of the 24 supported leagues (priorityOrder 1 -> 24).
 * Any fixture outside this catalog MUST be excluded.
 */
object LeagueCatalog {

  val leagues: List<LeagueEntry> = listOf(
    LeagueEntry(
      leagueKey = "botola_pro",
      priorityOrder = 1,
      nameAr = "البطولة المغربية",
      nameEn = "Botola Pro",
      shortCode = "BOT",
      region = "MA",
      aliases = listOf("botola pro", "botola", "البطولة المغربية", "الدوري المغربي", "البطولة الاحترافية", "moroccan botola"),
    ),
    LeagueEntry(
      leagueKey = "moroccan_throne_cup",
      priorityOrder = 2,
      nameAr = "كأس العرش المغربية",
      nameEn = "Moroccan Throne Cup",
      shortCode = "MTC",
      region = "MA",
      aliases = listOf("moroccan throne cup", "throne cup", "coupe du trone", "كأس العرش", "كأس العرش المغربية"),
    ),
    LeagueEntry(
      leagueKey = "caf_champions_league",
      priorityOrder = 3,
      nameAr = "دوري أبطال أفريقيا",
      nameEn = "CAF Champions League",
      shortCode = "CAF",
      region = "AF",
      aliases = listOf("caf champions league", "caf cl", "دوري أبطال أفريقيا", "دوري ابطال افريقيا"),
    ),
    LeagueEntry(
      leagueKey = "caf_confederation_cup",
      priorityOrder = 4,
      nameAr = "كأس الكونفدرالية الأفريقي",
      nameEn = "CAF Confederation Cup",
      shortCode = "CCC",
      region = "AF",
      aliases = listOf("caf confederation cup", "confederation cup", "كأس الكونفدرالية", "الكونفدرالية الأفريقية", "كأس الكونفدرالية الأفريقي"),
    ),
    LeagueEntry(
      leagueKey = "afc_champions_league_elite",
      priorityOrder = 5,
      nameAr = "دوري أبطال آسيا للنخبة",
      nameEn = "AFC Champions League Elite",
      shortCode = "ACLE",
      region = "AS",
      aliases = listOf("afc champions league elite", "acl elite", "afc champions league 1", "دوري أبطال آسيا 1", "دوري أبطال آسيا للنخبة", "دوري ابطال اسيا للنخبة"),
    ),
    LeagueEntry(
      leagueKey = "afc_champions_league_two",
      priorityOrder = 6,
      nameAr = "دوري أبطال آسيا 2",
      nameEn = "AFC Champions League Two",
      shortCode = "ACL2",
      region = "AS",
      aliases = listOf("afc champions league two", "acl two", "afc champions league 2", "دوري أبطال آسيا 2", "دوري ابطال اسيا 2"),
    ),
    LeagueEntry(
      leagueKey = "uefa_champions_league",
      priorityOrder = 7,
      nameAr = "دوري أبطال أوروبا",
      nameEn = "UEFA Champions League",
      shortCode = "UCL",
      region = "EU",
      aliases = listOf("uefa champions league", "champions league", "ucl", "دوري أبطال أوروبا", "دوري ابطال اوروبا"),
    ),
    LeagueEntry(
      leagueKey = "uefa_europa_league",
      priorityOrder = 8,
      nameAr = "الدوري الأوروبي",
      nameEn = "UEFA Europa League",
      shortCode = "UEL",
      region = "EU",
      aliases = listOf("uefa europa league", "europa league", "uel", "الدوري الأوروبي", "الدوري الاوروبي"),
    ),
    LeagueEntry(
      leagueKey = "uefa_conference_league",
      priorityOrder = 9,
      nameAr = "دوري المؤتمر الأوروبي",
      nameEn = "UEFA Conference League",
      shortCode = "UECL",
      region = "EU",
      aliases = listOf("uefa conference league", "europa conference league", "uecl", "دوري المؤتمر الأوروبي", "دوري المؤتمر الاوروبي"),
    ),
    LeagueEntry(
      leagueKey = "premier_league",
      priorityOrder = 10,
      nameAr = "الدوري الإنجليزي",
      nameEn = "Premier League",
      shortCode = "EPL",
      region = "EN",
      aliases = listOf("premier league", "english premier league", "epl", "الدوري الإنجليزي", "الدوري الانجليزي", "البريميرليج"),
    ),
    LeagueEntry(
      leagueKey = "la_liga",
      priorityOrder = 11,
      nameAr = "الدوري الإسباني",
      nameEn = "La Liga",
      shortCode = "LAL",
      region = "ES",
      aliases = listOf("la liga", "laliga", "primera division", "الدوري الإسباني", "الدوري الاسباني", "لاليجا"),
    ),
    LeagueEntry(
      leagueKey = "serie_a",
      priorityOrder = 12,
      nameAr = "الدوري الإيطالي",
      nameEn = "Serie A",
      shortCode = "SER",
      region = "IT",
      aliases = listOf("serie a", "italian serie a", "الدوري الإيطالي", "الدوري الايطالي", "الكالتشيو"),
    ),
    LeagueEntry(
      leagueKey = "bundesliga",
      priorityOrder = 13,
      nameAr = "الدوري الألماني",
      nameEn = "Bundesliga",
      shortCode = "BUN",
      region = "DE",
      aliases = listOf("bundesliga", "german bundesliga", "الدوري الألماني", "الدوري الالماني", "البوندسليغا"),
    ),
    LeagueEntry(
      leagueKey = "ligue_1",
      priorityOrder = 14,
      nameAr = "الدوري الفرنسي",
      nameEn = "Ligue 1",
      shortCode = "L1",
      region = "FR",
      aliases = listOf("ligue 1", "french ligue 1", "الدوري الفرنسي"),
    ),
    LeagueEntry(
      leagueKey = "eredivisie",
      priorityOrder = 15,
      nameAr = "الدوري الهولندي",
      nameEn = "Eredivisie",
      shortCode = "ERE",
      region = "NL",
      aliases = listOf("eredivisie", "dutch eredivisie", "الدوري الهولندي"),
    ),
    LeagueEntry(
      leagueKey = "primeira_liga",
      priorityOrder = 16,
      nameAr = "الدوري البرتغالي",
      nameEn = "Primeira Liga",
      shortCode = "PRL",
      region = "PT",
      aliases = listOf("primeira liga", "liga portugal", "الدوري البرتغالي"),
    ),
    LeagueEntry(
      leagueKey = "fa_cup",
      priorityOrder = 17,
      nameAr = "كأس الاتحاد الإنجليزي",
      nameEn = "FA Cup",
      shortCode = "FAC",
      region = "EN",
      aliases = listOf("fa cup", "english fa cup", "كأس الاتحاد الإنجليزي", "كاس الاتحاد الانجليزي"),
    ),
    LeagueEntry(
      leagueKey = "efl_cup",
      priorityOrder = 18,
      nameAr = "كأس الرابطة الإنجليزية",
      nameEn = "EFL Cup",
      shortCode = "EFL",
      region = "EN",
      aliases = listOf("efl cup", "carabao cup", "league cup", "كأس الرابطة الإنجليزية", "كأس كاراباو", "كاس الرابطة الانجليزية"),
    ),
    LeagueEntry(
      leagueKey = "copa_del_rey",
      priorityOrder = 19,
      nameAr = "كأس ملك إسبانيا",
      nameEn = "Copa del Rey",
      shortCode = "CDR",
      region = "ES",
      aliases = listOf("copa del rey", "كأس ملك إسبانيا", "كاس ملك اسبانيا"),
    ),
    LeagueEntry(
      leagueKey = "coppa_italia",
      priorityOrder = 20,
      nameAr = "كأس إيطاليا",
      nameEn = "Coppa Italia",
      shortCode = "CIT",
      region = "IT",
      aliases = listOf("coppa italia", "كأس إيطاليا", "كاس ايطاليا"),
    ),
    LeagueEntry(
      leagueKey = "dfb_pokal",
      priorityOrder = 21,
      nameAr = "كأس ألمانيا",
      nameEn = "DFB-Pokal",
      shortCode = "DFB",
      region = "DE",
      aliases = listOf("dfb-pokal", "dfb pokal", "german cup", "كأس ألمانيا", "كاس المانيا"),
    ),
    LeagueEntry(
      leagueKey = "coupe_de_france",
      priorityOrder = 22,
      nameAr = "كأس فرنسا",
      nameEn = "Coupe de France",
      shortCode = "CDF",
      region = "FR",
      aliases = listOf("coupe de france", "french cup", "كأس فرنسا", "كاس فرنسا"),
    ),
    LeagueEntry(
      leagueKey = "knvb_cup",
      priorityOrder = 23,
      nameAr = "كأس هولندا",
      nameEn = "KNVB Cup",
      shortCode = "KNV",
      region = "NL",
      aliases = listOf("knvb cup", "knvb beker", "dutch cup", "كأس هولندا", "كاس هولندا"),
    ),
    LeagueEntry(
      leagueKey = "taca_de_portugal",
      priorityOrder = 24,
      nameAr = "كأس البرتغال",
      nameEn = "Taca de Portugal",
      shortCode = "TDP",
      region = "PT",
      aliases = listOf("taca de portugal", "taça de portugal", "portuguese cup", "كأس البرتغال", "كاس البرتغال"),
    ),
  )

  private val byKey: Map<String, LeagueEntry> = leagues.associateBy { it.leagueKey }

  private val aliasLookup: Map<String, LeagueEntry> = buildMap {
    for (entry in leagues) {
      put(normalize(entry.leagueKey), entry)
      put(normalize(entry.nameAr), entry)
      put(normalize(entry.nameEn), entry)
      for (alias in entry.aliases) {
        put(normalize(alias), entry)
      }
    }
  }

  fun findByKey(leagueKey: String): LeagueEntry? = byKey[leagueKey]

  fun resolve(leagueKey: String?, rawLeagueName: String? = null): LeagueEntry? {
    if (!leagueKey.isNullOrBlank()) {
      byKey[leagueKey.trim().lowercase()]?.let { return it }
      aliasLookup[normalize(leagueKey)]?.let { return it }
    }
    if (!rawLeagueName.isNullOrBlank()) {
      val norm = normalize(rawLeagueName)
      aliasLookup[norm]?.let { return it }
    }
    return null
  }

  private fun normalize(value: String): String =
    value
      .trim()
      .lowercase()
      .replace("أ", "ا")
      .replace("إ", "ا")
      .replace("آ", "ا")
      .replace("ة", "ه")
      .replace("ى", "ي")
      .replace(Regex("[\\-_./]+"), " ")
      .replace(Regex("\\s+"), " ")
}
