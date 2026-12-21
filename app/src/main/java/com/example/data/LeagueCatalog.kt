package com.example.data

import com.example.data.model.LeagueEntry

/**
 * Mandatory strict catalog of 32 leagues (priorityOrder 1 -> 32).
 * - Leagues 1..24 are always displayed in strict priority order (Botola Pro #1).
 * - Leagues 25..32 are conditional: shown in UI ONLY when count > 0 in the current 7-day window.
 * Any fixture outside this catalog MUST be excluded.
 */
object LeagueCatalog {

  val leagues: List<LeagueEntry> = listOf(
    LeagueEntry(
      leagueKey = "botola_pro",
      priorityOrder = 1,
      nameAr = "البطولة الاحترافية المغربية",
      nameEn = "Botola Pro",
      shortCode = "BOT",
      region = "MA",
      countryCode = "MA",
      aliases = listOf("botola pro", "botola", "البطولة المغربية", "الدوري المغربي", "البطولة الاحترافية", "البطولة الاحترافية المغربية", "moroccan botola", "championnat du maroc"),
    ),
    LeagueEntry(
      leagueKey = "moroccan_throne_cup",
      priorityOrder = 2,
      nameAr = "كأس العرش المغربية",
      nameEn = "Moroccan Throne Cup",
      shortCode = "MTC",
      region = "MA",
      countryCode = "MA",
      aliases = listOf("moroccan throne cup", "throne cup", "coupe du trone", "coupe du trône", "كأس العرش", "كأس العرش المغربية"),
    ),
    LeagueEntry(
      leagueKey = "caf_champions_league",
      priorityOrder = 3,
      nameAr = "دوري أبطال أفريقيا",
      nameEn = "CAF Champions League",
      shortCode = "CAF",
      region = "AF",
      countryCode = "AF",
      aliases = listOf("caf champions league", "caf cl", "ligue des champions caf", "دوري أبطال أفريقيا", "دوري ابطال افريقيا"),
    ),
    LeagueEntry(
      leagueKey = "caf_confederation_cup",
      priorityOrder = 4,
      nameAr = "كأس الكونفدرالية الأفريقي",
      nameEn = "CAF Confederation Cup",
      shortCode = "CCC",
      region = "AF",
      countryCode = "AF",
      aliases = listOf("caf confederation cup", "confederation cup", "coupe de la confederation", "كأس الكونفدرالية", "الكونفدرالية الأفريقية", "كأس الكونفدرالية الأفريقي"),
    ),
    LeagueEntry(
      leagueKey = "afc_champions_league_elite",
      priorityOrder = 5,
      nameAr = "دوري أبطال آسيا للنخبة",
      nameEn = "AFC Champions League Elite",
      shortCode = "ACLE",
      region = "AS",
      countryCode = "AS",
      aliases = listOf("afc champions league elite", "acl elite", "afc champions league 1", "دوري أبطال آسيا 1", "دوري أبطال آسيا للنخبة", "دوري ابطال اسيا للنخبة"),
    ),
    LeagueEntry(
      leagueKey = "afc_champions_league_two",
      priorityOrder = 6,
      nameAr = "دوري أبطال آسيا 2",
      nameEn = "AFC Champions League Two",
      shortCode = "ACL2",
      region = "AS",
      countryCode = "AS",
      aliases = listOf("afc champions league two", "acl two", "afc champions league 2", "دوري أبطال آسيا 2", "دوري ابطال اسيا 2"),
    ),
    LeagueEntry(
      leagueKey = "uefa_champions_league",
      priorityOrder = 7,
      nameAr = "دوري أبطال أوروبا",
      nameEn = "UEFA Champions League",
      shortCode = "UCL",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("uefa champions league", "champions league", "ucl", "ligue des champions", "دوري أبطال أوروبا", "دوري ابطال اوروبا"),
    ),
    LeagueEntry(
      leagueKey = "uefa_europa_league",
      priorityOrder = 8,
      nameAr = "الدوري الأوروبي",
      nameEn = "UEFA Europa League",
      shortCode = "UEL",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("uefa europa league", "europa league", "uel", "ligue europa", "الدوري الأوروبي", "الدوري الاوروبي"),
    ),
    LeagueEntry(
      leagueKey = "uefa_conference_league",
      priorityOrder = 9,
      nameAr = "دوري المؤتمر الأوروبي",
      nameEn = "UEFA Conference League",
      shortCode = "UECL",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("uefa conference league", "europa conference league", "uecl", "ligue conference", "دوري المؤتمر الأوروبي", "دوري المؤتمر الاوروبي"),
    ),
    LeagueEntry(
      leagueKey = "premier_league",
      priorityOrder = 10,
      nameAr = "الدوري الإنجليزي الممتاز",
      nameEn = "Premier League",
      shortCode = "EPL",
      region = "GB",
      countryCode = "GB",
      aliases = listOf("premier league", "english premier league", "epl", "الدوري الإنجليزي", "الدوري الانجليزي", "البريميرليج"),
    ),
    LeagueEntry(
      leagueKey = "la_liga",
      priorityOrder = 11,
      nameAr = "الدوري الإسباني",
      nameEn = "La Liga",
      shortCode = "LAL",
      region = "ES",
      countryCode = "ES",
      aliases = listOf("la liga", "laliga", "primera division", "الدوري الإسباني", "الدوري الاسباني", "لاليجا"),
    ),
    LeagueEntry(
      leagueKey = "serie_a",
      priorityOrder = 12,
      nameAr = "الدوري الإيطالي",
      nameEn = "Serie A",
      shortCode = "SER",
      region = "IT",
      countryCode = "IT",
      aliases = listOf("serie a", "italian serie a", "الدوري الإيطالي", "الدوري الايطالي", "الكالتشيو"),
    ),
    LeagueEntry(
      leagueKey = "bundesliga",
      priorityOrder = 13,
      nameAr = "الدوري الألماني",
      nameEn = "Bundesliga",
      shortCode = "BUN",
      region = "DE",
      countryCode = "DE",
      aliases = listOf("bundesliga", "german bundesliga", "الدوري الألماني", "الدوري الالماني", "البوندسليغا"),
    ),
    LeagueEntry(
      leagueKey = "ligue_1",
      priorityOrder = 14,
      nameAr = "الدوري الفرنسي",
      nameEn = "Ligue 1",
      shortCode = "L1",
      region = "FR",
      countryCode = "FR",
      aliases = listOf("ligue 1", "french ligue 1", "الدوري الفرنسي", "ligue 1 mcdonalds"),
    ),
    LeagueEntry(
      leagueKey = "eredivisie",
      priorityOrder = 15,
      nameAr = "الدوري الهولندي",
      nameEn = "Eredivisie",
      shortCode = "ERE",
      region = "NL",
      countryCode = "NL",
      aliases = listOf("eredivisie", "dutch eredivisie", "الدوري الهولندي"),
    ),
    LeagueEntry(
      leagueKey = "primeira_liga",
      priorityOrder = 16,
      nameAr = "الدوري البرتغالي",
      nameEn = "Primeira Liga",
      shortCode = "PRL",
      region = "PT",
      countryCode = "PT",
      aliases = listOf("primeira liga", "liga portugal", "الدوري البرتغالي"),
    ),
    LeagueEntry(
      leagueKey = "fa_cup",
      priorityOrder = 17,
      nameAr = "كأس الاتحاد الإنجليزي",
      nameEn = "FA Cup",
      shortCode = "FAC",
      region = "GB",
      countryCode = "GB",
      aliases = listOf("fa cup", "english fa cup", "كأس الاتحاد الإنجليزي", "كاس الاتحاد الانجليزي"),
    ),
    LeagueEntry(
      leagueKey = "efl_cup",
      priorityOrder = 18,
      nameAr = "كأس الرابطة الإنجليزية",
      nameEn = "EFL Cup",
      shortCode = "EFL",
      region = "GB",
      countryCode = "GB",
      aliases = listOf("efl cup", "carabao cup", "league cup", "كأس الرابطة الإنجليزية", "كأس كاراباو", "كاس الرابطة الانجليزية"),
    ),
    LeagueEntry(
      leagueKey = "copa_del_rey",
      priorityOrder = 19,
      nameAr = "كأس ملك إسبانيا",
      nameEn = "Copa del Rey",
      shortCode = "CDR",
      region = "ES",
      countryCode = "ES",
      aliases = listOf("copa del rey", "coupe du roi", "كأس ملك إسبانيا", "كاس ملك اسبانيا"),
    ),
    LeagueEntry(
      leagueKey = "coppa_italia",
      priorityOrder = 20,
      nameAr = "كأس إيطاليا",
      nameEn = "Coppa Italia",
      shortCode = "CIT",
      region = "IT",
      countryCode = "IT",
      aliases = listOf("coppa italia", "coupe d'italie", "كأس إيطاليا", "كاس ايطاليا"),
    ),
    LeagueEntry(
      leagueKey = "dfb_pokal",
      priorityOrder = 21,
      nameAr = "كأس ألمانيا",
      nameEn = "DFB-Pokal",
      shortCode = "DFB",
      region = "DE",
      countryCode = "DE",
      aliases = listOf("dfb-pokal", "dfb pokal", "german cup", "coupe d'allemagne", "كأس ألمانيا", "كاس المانيا"),
    ),
    LeagueEntry(
      leagueKey = "coupe_de_france",
      priorityOrder = 22,
      nameAr = "كأس فرنسا",
      nameEn = "Coupe de France",
      shortCode = "CDF",
      region = "FR",
      countryCode = "FR",
      aliases = listOf("coupe de france", "french cup", "كأس فرنسا", "كاس فرنسا"),
    ),
    LeagueEntry(
      leagueKey = "knvb_cup",
      priorityOrder = 23,
      nameAr = "كأس هولندا",
      nameEn = "KNVB Cup",
      shortCode = "KNV",
      region = "NL",
      countryCode = "NL",
      aliases = listOf("knvb cup", "knvb beker", "dutch cup", "كأس هولندا", "كاس هولندا"),
    ),
    LeagueEntry(
      leagueKey = "taca_de_portugal",
      priorityOrder = 24,
      nameAr = "كأس البرتغال",
      nameEn = "Taca de Portugal",
      shortCode = "TDP",
      region = "PT",
      countryCode = "PT",
      aliases = listOf("taca de portugal", "taça de portugal", "portuguese cup", "coupe du portugal", "كأس البرتغال", "كاس البرتغال"),
    ),
    // --- Conditional International & Regional Leagues (25..32: shown ONLY when count > 0) ---
    LeagueEntry(
      leagueKey = "saudi_pro_league",
      priorityOrder = 25,
      nameAr = "الدوري السعودي",
      nameEn = "Saudi Pro League",
      shortCode = "SPL",
      region = "SA",
      countryCode = "SA",
      aliases = listOf("saudi pro league", "roshn saudi league", "spl", "championnat d'arabie saoudite", "الدوري السعودي", "دوري روشن السعودي", "الدوري السعودي للمحترفين"),
    ),
    LeagueEntry(
      leagueKey = "afcon_qualifiers",
      priorityOrder = 26,
      nameAr = "تصفيات كأس إفريقيا",
      nameEn = "AFCON Qualifiers",
      shortCode = "AFQ",
      region = "AF",
      countryCode = "AF",
      aliases = listOf("afcon qualifiers", "africa cup of nations qualification", "qualifications can", "elim can", "تصفيات كأس إفريقيا", "تصفيات كأس أمم إفريقيا", "تصفيات امم افريقيا"),
    ),
    LeagueEntry(
      leagueKey = "euro_qualifiers",
      priorityOrder = 27,
      nameAr = "تصفيات كأس أوروبا",
      nameEn = "Euro Qualifiers",
      shortCode = "EURQ",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("euro qualifiers", "uefa euro qualification", "qualifications euro", "elim euro", "تصفيات كأس أوروبا", "تصفيات اليورو", "تصفيات أمم أوروبا"),
    ),
    LeagueEntry(
      leagueKey = "asian_cup_qualifiers",
      priorityOrder = 28,
      nameAr = "تصفيات كأس آسيا",
      nameEn = "Asian Cup Qualifiers",
      shortCode = "ASQ",
      region = "AS",
      countryCode = "AS",
      aliases = listOf("asian cup qualifiers", "afc asian cup qualification", "qualifications coupe d'asie", "تصفيات كأس آسيا", "تصفيات امم اسيا"),
    ),
    LeagueEntry(
      leagueKey = "conmebol_qualifiers",
      priorityOrder = 29,
      nameAr = "تصفيات أمريكا الجنوبية",
      nameEn = "CONMEBOL Qualifiers",
      shortCode = "CMQ",
      region = "SA_CONT",
      countryCode = "INT",
      aliases = listOf("conmebol qualifiers", "south america qualifiers", "world cup qualification conmebol", "qualifications amerique du sud", "تصفيات أمريكا الجنوبية", "تصفيات امريكا الجنوبية"),
    ),
    LeagueEntry(
      leagueKey = "world_cup_qualifiers",
      priorityOrder = 30,
      nameAr = "تصفيات كأس العالم",
      nameEn = "FIFA World Cup Qualifiers",
      shortCode = "WCQ",
      region = "INT",
      countryCode = "INT",
      aliases = listOf("fifa world cup qualifiers", "world cup qualifiers", "world cup qualification", "qualifications coupe du monde", "تصفيات كأس العالم", "تصفيات كاس العالم"),
    ),
    LeagueEntry(
      leagueKey = "uefa_nations_league",
      priorityOrder = 31,
      nameAr = "دوري الأمم الأوروبية",
      nameEn = "UEFA Nations League",
      shortCode = "UNL",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("uefa nations league", "nations league", "ligue des nations", "دوري الأمم الأوروبية", "دوري الامم الاوروبية"),
    ),
    LeagueEntry(
      leagueKey = "international_friendlies",
      priorityOrder = 32,
      nameAr = "مباريات المنتخبات الودية",
      nameEn = "International Friendlies",
      shortCode = "FRN",
      region = "INT",
      countryCode = "INT",
      aliases = listOf("international friendlies", "international friendly", "matchs amicaux", "amicaux internationaux", "مباريات المنتخبات الودية", "مباريات ودية دولية", "وديات المنتخبات"),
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

  fun visibleLeagues(leagueCounts: Map<String, Int>): List<LeagueEntry> =
    leagues.filter { entry -> !entry.hideWhenEmpty || (leagueCounts[entry.leagueKey] ?: 0) > 0 }

  private fun normalize(value: String): String =
    value
      .trim()
      .lowercase()
      .replace("أ", "ا")
      .replace("إ", "ا")
      .replace("آ", "ا")
      .replace("ة", "ه")
      .replace("ى", "ي")
      .replace("ç", "c")
      .replace("é", "e")
      .replace("è", "e")
      .replace("ô", "o")
      .replace(Regex("[\\-_./']+"), " ")
      .replace(Regex("\\s+"), " ")
}
