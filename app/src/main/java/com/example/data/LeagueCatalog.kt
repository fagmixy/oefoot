package com.example.data

import com.example.data.model.LeagueEntry

/**
 * Strict catalog of 46 leagues (priorityOrder 1 -> 46).
 * - Leagues 1..24 are the core leagues ALWAYS displayed in strict priority order (Botola Pro #1).
 * - Leagues 25..46 are conditional: shown in UI ONLY when count > 0 in the active 8-day window.
 * Includes strict 365Scores competitionIds + club validation preventing non-English clubs
 * from being misclassified into the English Premier League.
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
      competitionIds = setOf("557"),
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
      competitionIds = setOf("558"),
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
      competitionIds = setOf("624"),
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
      competitionIds = setOf("627"),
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
      competitionIds = setOf("623"),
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
      competitionIds = setOf("625"),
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
      competitionIds = setOf("572"),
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
      competitionIds = setOf("573"),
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
      competitionIds = setOf("7685"),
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
      competitionIds = setOf("7"),
      aliases = listOf("english premier league", "england premier league", "premier league", "epl", "الدوري الإنجليزي الممتاز", "الدوري الانجليزي الممتاز", "الدوري الإنجليزي", "الدوري الانجليزي", "البريميرليج"),
    ),
    LeagueEntry(
      leagueKey = "la_liga",
      priorityOrder = 11,
      nameAr = "الدوري الإسباني",
      nameEn = "La Liga",
      shortCode = "LAL",
      region = "ES",
      countryCode = "ES",
      competitionIds = setOf("11"),
      aliases = listOf("la liga", "laliga", "la liga ea sports", "primera division spain", "الدوري الإسباني", "الدوري الاسباني", "لاليجا"),
    ),
    LeagueEntry(
      leagueKey = "serie_a",
      priorityOrder = 12,
      nameAr = "الدوري الإيطالي",
      nameEn = "Serie A",
      shortCode = "SER",
      region = "IT",
      countryCode = "IT",
      competitionIds = setOf("17"),
      aliases = listOf("serie a", "italian serie a", "serie a enilive", "الدوري الإيطالي", "الدوري الايطالي", "الكالتشيو"),
    ),
    LeagueEntry(
      leagueKey = "bundesliga",
      priorityOrder = 13,
      nameAr = "الدوري الألماني",
      nameEn = "Bundesliga",
      shortCode = "BUN",
      region = "DE",
      countryCode = "DE",
      competitionIds = setOf("25"),
      aliases = listOf("bundesliga", "german bundesliga", "1 bundesliga", "الدوري الألماني", "الدوري الالماني", "البوندسليغا"),
    ),
    LeagueEntry(
      leagueKey = "ligue_1",
      priorityOrder = 14,
      nameAr = "الدوري الفرنسي",
      nameEn = "Ligue 1",
      shortCode = "L1",
      region = "FR",
      countryCode = "FR",
      competitionIds = setOf("35"),
      aliases = listOf("ligue 1", "french ligue 1", "ligue 1 mcdonalds", "ligue 1 uber eats", "الدوري الفرنسي"),
    ),
    LeagueEntry(
      leagueKey = "eredivisie",
      priorityOrder = 15,
      nameAr = "الدوري الهولندي",
      nameEn = "Eredivisie",
      shortCode = "ERE",
      region = "NL",
      countryCode = "NL",
      competitionIds = setOf("57"),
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
      competitionIds = setOf("73"),
      aliases = listOf("primeira liga", "liga portugal", "liga portugal betclic", "الدوري البرتغالي"),
    ),
    LeagueEntry(
      leagueKey = "fa_cup",
      priorityOrder = 17,
      nameAr = "كأس الاتحاد الإنجليزي",
      nameEn = "FA Cup",
      shortCode = "FAC",
      region = "GB",
      countryCode = "GB",
      competitionIds = setOf("49"),
      aliases = listOf("fa cup", "english fa cup", "emirates fa cup", "كأس الاتحاد الإنجليزي", "كاس الاتحاد الانجليزي"),
    ),
    LeagueEntry(
      leagueKey = "efl_cup",
      priorityOrder = 18,
      nameAr = "كأس الرابطة الإنجليزية",
      nameEn = "EFL Cup",
      shortCode = "EFL",
      region = "GB",
      countryCode = "GB",
      competitionIds = setOf("51"),
      aliases = listOf("efl cup", "carabao cup", "english league cup", "كأس الرابطة الإنجليزية", "كأس كاراباو", "كاس الرابطة الانجليزية"),
    ),
    LeagueEntry(
      leagueKey = "copa_del_rey",
      priorityOrder = 19,
      nameAr = "كأس ملك إسبانيا",
      nameEn = "Copa del Rey",
      shortCode = "CDR",
      region = "ES",
      countryCode = "ES",
      competitionIds = setOf("13"),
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
      competitionIds = setOf("19"),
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
      competitionIds = setOf("27"),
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
      competitionIds = setOf("37"),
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
      competitionIds = setOf("59"),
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
      competitionIds = setOf("75"),
      aliases = listOf("taca de portugal", "taça de portugal", "portuguese cup", "coupe du portugal", "كأس البرتغال", "كاس البرتغال"),
    ),
    // --- Conditional Leagues (25..46: shown ONLY when count > 0 in active 8-day window) ---
    LeagueEntry(
      leagueKey = "saudi_pro_league",
      priorityOrder = 25,
      nameAr = "الدوري السعودي",
      nameEn = "Saudi Pro League",
      shortCode = "SPL",
      region = "SA",
      countryCode = "SA",
      competitionIds = setOf("649"),
      aliases = listOf("saudi pro league", "roshn saudi league", "spl", "championnat d'arabie saoudite", "الدوري السعودي", "دوري روشن السعودي", "الدوري السعودي للمحترفين"),
    ),
    LeagueEntry(
      leagueKey = "saudi_kings_cup",
      priorityOrder = 26,
      nameAr = "كأس خادم الحرمين الشريفين",
      nameEn = "King's Cup",
      shortCode = "KSA",
      region = "SA",
      countryCode = "SA",
      competitionIds = setOf("650"),
      aliases = listOf("king's cup", "kings cup", "king cup", "saudi king cup", "custodian of the two holy mosques cup", "كأس خادم الحرمين الشريفين", "كأس الملك السعودي", "كاس الملك السعودي"),
    ),
    LeagueEntry(
      leagueKey = "afcon_qualifiers",
      priorityOrder = 27,
      nameAr = "تصفيات كأس إفريقيا",
      nameEn = "AFCON Qualifiers",
      shortCode = "AFQ",
      region = "AF",
      countryCode = "AF",
      aliases = listOf("afcon qualifiers", "africa cup of nations qualification", "qualifications can", "elim can", "تصفيات كأس إفريقيا", "تصفيات كأس أمم إفريقيا", "تصفيات امم افريقيا"),
    ),
    LeagueEntry(
      leagueKey = "euro_qualifiers",
      priorityOrder = 28,
      nameAr = "تصفيات كأس أوروبا",
      nameEn = "Euro Qualifiers",
      shortCode = "EURQ",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("euro qualifiers", "uefa euro qualification", "qualifications euro", "elim euro", "تصفيات كأس أوروبا", "تصفيات اليورو", "تصفيات أمم أوروبا"),
    ),
    LeagueEntry(
      leagueKey = "asian_cup_qualifiers",
      priorityOrder = 29,
      nameAr = "تصفيات كأس آسيا",
      nameEn = "Asian Cup Qualifiers",
      shortCode = "ASQ",
      region = "AS",
      countryCode = "AS",
      aliases = listOf("asian cup qualifiers", "afc asian cup qualification", "qualifications coupe d'asie", "تصفيات كأس آسيا", "تصفيات امم اسيا"),
    ),
    LeagueEntry(
      leagueKey = "conmebol_qualifiers",
      priorityOrder = 30,
      nameAr = "تصفيات أمريكا الجنوبية",
      nameEn = "CONMEBOL Qualifiers",
      shortCode = "CMQ",
      region = "SA_CONT",
      countryCode = "INT",
      aliases = listOf("conmebol qualifiers", "south america qualifiers", "world cup qualification conmebol", "qualifications amerique du sud", "تصفيات أمريكا الجنوبية", "تصفيات امريكا الجنوبية"),
    ),
    LeagueEntry(
      leagueKey = "world_cup_qualifiers",
      priorityOrder = 31,
      nameAr = "تصفيات كأس العالم",
      nameEn = "FIFA World Cup Qualifiers",
      shortCode = "WCQ",
      region = "INT",
      countryCode = "INT",
      aliases = listOf("fifa world cup qualifiers", "world cup qualifiers", "world cup qualification", "qualifications coupe du monde", "تصفيات كأس العالم", "تصفيات كاس العالم"),
    ),
    LeagueEntry(
      leagueKey = "uefa_nations_league",
      priorityOrder = 32,
      nameAr = "دوري الأمم الأوروبية",
      nameEn = "UEFA Nations League",
      shortCode = "UNL",
      region = "EU",
      countryCode = "EU",
      aliases = listOf("uefa nations league", "nations league", "ligue des nations", "دوري الأمم الأوروبية", "دوري الامم الاوروبية"),
    ),
    LeagueEntry(
      leagueKey = "international_friendlies",
      priorityOrder = 33,
      nameAr = "مباريات المنتخبات الودية",
      nameEn = "International Friendlies",
      shortCode = "FRN",
      region = "INT",
      countryCode = "INT",
      aliases = listOf("international friendlies", "international friendly", "matchs amicaux", "amicaux internationaux", "مباريات المنتخبات الودية", "مباريات ودية دولية", "وديات المنتخبات"),
    ),
    LeagueEntry(
      leagueKey = "argentina_primera",
      priorityOrder = 34,
      nameAr = "الدوري الأرجنتيني",
      nameEn = "Argentine Primera Division",
      shortCode = "ARG",
      region = "AR",
      countryCode = "AR",
      competitionIds = setOf("72"),
      aliases = listOf("argentine primera division", "liga profesional argentina", "primera division argentina", "torneo betano", "الدوري الأرجنتيني", "الدوري الارجنتيني"),
    ),
    LeagueEntry(
      leagueKey = "copa_argentina",
      priorityOrder = 35,
      nameAr = "كأس الأرجنتين",
      nameEn = "Copa Argentina",
      shortCode = "CARG",
      region = "AR",
      countryCode = "AR",
      aliases = listOf("copa argentina", "argentine cup", "كأس الأرجنتين", "كاس الارجنتين"),
    ),
    LeagueEntry(
      leagueKey = "brazil_serie_a",
      priorityOrder = 36,
      nameAr = "الدوري البرازيلي",
      nameEn = "Brasileiro Serie A",
      shortCode = "BRA",
      region = "BR",
      countryCode = "BR",
      competitionIds = setOf("113"),
      aliases = listOf("brasileirao", "brasileiro serie a", "brazilian serie a", "campeonato brasileiro", "الدوري البرازيلي"),
    ),
    LeagueEntry(
      leagueKey = "copa_do_brasil",
      priorityOrder = 37,
      nameAr = "كأس البرازيل",
      nameEn = "Copa do Brasil",
      shortCode = "CDB",
      region = "BR",
      countryCode = "BR",
      aliases = listOf("copa do brasil", "brazil cup", "كأس البرازيل", "كاس البرازيل"),
    ),
    LeagueEntry(
      leagueKey = "mls",
      priorityOrder = 38,
      nameAr = "الدوري الأمريكي",
      nameEn = "Major League Soccer",
      shortCode = "MLS",
      region = "US",
      countryCode = "US",
      competitionIds = setOf("104"),
      aliases = listOf("major league soccer", "mls", "usa mls", "الدوري الأمريكي", "الدوري الامريكي"),
    ),
    LeagueEntry(
      leagueKey = "us_open_cup",
      priorityOrder = 39,
      nameAr = "كأس الولايات المتحدة",
      nameEn = "US Open Cup",
      shortCode = "USOC",
      region = "US",
      countryCode = "US",
      aliases = listOf("us open cup", "lamar hunt us open cup", "كأس الولايات المتحدة", "كاس الولايات المتحدة"),
    ),
    LeagueEntry(
      leagueKey = "copa_libertadores",
      priorityOrder = 40,
      nameAr = "كأس ليبرتادوريس",
      nameEn = "Copa Libertadores",
      shortCode = "LIB",
      region = "SA_CONT",
      countryCode = "INT",
      competitionIds = setOf("102"),
      aliases = listOf("copa libertadores", "conmebol libertadores", "كأس ليبرتادوريس", "كاس ليبرتادوريس", "كوبا ليبرتادوريس"),
    ),
    LeagueEntry(
      leagueKey = "scottish_premiership",
      priorityOrder = 41,
      nameAr = "الدوري الاسكتلندي",
      nameEn = "Scottish Premiership",
      shortCode = "SCO",
      region = "GB",
      countryCode = "GB",
      competitionIds = setOf("43"),
      aliases = listOf("scottish premiership", "scotland premiership", "spfl", "الدوري الاسكتلندي", "الدوري الإسكتلندي"),
    ),
    LeagueEntry(
      leagueKey = "scottish_cup",
      priorityOrder = 42,
      nameAr = "كأس اسكتلندا",
      nameEn = "Scottish Cup",
      shortCode = "SCOC",
      region = "GB",
      countryCode = "GB",
      aliases = listOf("scottish cup", "scotland cup", "كأس اسكتلندا", "كاس اسكتلندا"),
    ),
    LeagueEntry(
      leagueKey = "belgian_pro_league",
      priorityOrder = 43,
      nameAr = "الدوري البلجيكي",
      nameEn = "Belgian Pro League",
      shortCode = "BEL",
      region = "BE",
      countryCode = "BE",
      competitionIds = setOf("63"),
      aliases = listOf("belgian pro league", "jupiler pro league", "belgium pro league", "الدوري البلجيكي"),
    ),
    LeagueEntry(
      leagueKey = "belgian_cup",
      priorityOrder = 44,
      nameAr = "كأس بلجيكا",
      nameEn = "Belgian Cup",
      shortCode = "BELC",
      region = "BE",
      countryCode = "BE",
      aliases = listOf("belgian cup", "croky cup", "beker van belgie", "coupe de belgique", "كأس بلجيكا", "كاس بلجيكا"),
    ),
    LeagueEntry(
      leagueKey = "turkish_super_lig",
      priorityOrder = 45,
      nameAr = "الدوري التركي",
      nameEn = "Turkish Super Lig",
      shortCode = "TUR",
      region = "TR",
      countryCode = "TR",
      competitionIds = setOf("52"),
      aliases = listOf("turkish super lig", "super lig", "süper lig", "trendyol super lig", "الدوري التركي"),
    ),
    LeagueEntry(
      leagueKey = "turkish_cup",
      priorityOrder = 46,
      nameAr = "كأس تركيا",
      nameEn = "Turkish Cup",
      shortCode = "TURC",
      region = "TR",
      countryCode = "TR",
      aliases = listOf("turkish cup", "turkiye kupasi", "türkiye kupası", "ziraat turkiye kupasi", "كأس تركيا", "كاس تركيا"),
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

  // Known English Premier League clubs (recent seasons + promoted clubs) for strict cross-check
  private val PREMIER_LEAGUE_CLUB_TOKENS: Set<String> = setOf(
    "arsenal", "ارسنال", "أرسنال",
    "aston villa", "استون فيلا", "أستون فيلا",
    "bournemouth", "بورنموث",
    "brentford", "برينتفورد",
    "brighton", "برايتون",
    "burnley", "بيرنلي",
    "chelsea", "تشيلسي", "تشلسي",
    "crystal palace", "كريستال بالاس",
    "everton", "ايفرتون", "إيفرتون",
    "fulham", "فولهام",
    "ipswich", "ابسويتش", "إبسويتش",
    "leeds", "ليدز",
    "leicester", "ليستر",
    "liverpool", "ليفربول",
    "luton", "لوتون",
    "manchester city", "man city", "مانشستر سيتي",
    "manchester united", "man utd", "manchester utd", "مانشستر يونايتد",
    "newcastle", "نيوكاسل",
    "nottingham forest", "nottm forest", "نوتنغهام", "نوتينغهام",
    "sheffield united", "شيفيلد",
    "southampton", "ساوثهامبتون",
    "sunderland", "سندرلاند",
    "tottenham", "spurs", "توتنهام",
    "west ham", "وست هام",
    "wolves", "wolverhampton", "وولفرهامبتون",
    "hull city", "هال سيتي",
  )

  private val FOREIGN_PREMIER_KEYWORDS: Set<String> = setOf(
    "egypt", "egyptian", "libya", "libyan", "sudan", "sudanese", "ghana", "ethiopia",
    "uganda", "jamaica", "hong kong", "thailand", "thai", "bangladesh", "bahrain",
    "azerbaijan", "israel", "south africa", "kenya", "nigeria", "algeria", "tunisia",
    "kuwait", "jordan", "iraq", "syria", "oman", "qatar", "uae", "palestine",
    "russia", "ukraine", "scotland", "scottish", "wales", "ireland", "canada",
    "مصر", "المصري", "ليبيا", "الليبي", "السودان", "السوداني", "غانا", "اثيوبيا",
    "اوغندا", "جامايكا", "هونغ كونغ", "تايلاند", "بنجلاديش", "البحرين", "اذربيجان",
    "جنوب افريقيا", "الكويت", "الاردن", "العراق", "سوريا", "عمان", "قطر", "الامارات",
    "روسيا", "اوكرانيا", "اسكتلندا", "اسكتلندي",
  )

  fun findByKey(leagueKey: String): LeagueEntry? = byKey[leagueKey]

  /**
   * Resolves a league strictly by key, exact alias, and optional 365Scores competitionId.
   * Rejects foreign "Premier League" names (Egypt, Libya, Ghana, Hong Kong, etc.).
   */
  fun resolve(
    leagueKey: String?,
    rawLeagueName: String? = null,
    competitionId: String? = null,
  ): LeagueEntry? {
    val cleanCompId = competitionId?.trim()
    if (!cleanCompId.isNullOrBlank()) {
      leagues.firstOrNull { cleanCompId in it.competitionIds }?.let { return it }
    }
    if (!leagueKey.isNullOrBlank()) {
      val cleanKey = leagueKey.trim().lowercase()
      byKey[cleanKey]?.let { entry ->
        if (entry.leagueKey == "premier_league" && !cleanCompId.isNullOrBlank() && cleanCompId !in entry.competitionIds) {
          return null
        }
        return entry
      }
      aliasLookup[normalize(leagueKey)]?.let { entry ->
        if (entry.leagueKey == "premier_league" && containsAny(normalize(leagueKey), FOREIGN_PREMIER_KEYWORDS)) {
          return null
        }
        return entry
      }
    }
    if (!rawLeagueName.isNullOrBlank()) {
      val norm = normalize(rawLeagueName)
      val matched = aliasLookup[norm] ?: return null
      if (matched.leagueKey == "premier_league" && containsAny(norm, FOREIGN_PREMIER_KEYWORDS)) {
        return null
      }
      return matched
    }
    return null
  }

  /**
   * Rejects misclassified non-English clubs from entering the English Premier League bucket.
   * Returns true if leagueKey is not premier_league OR if at least one known EPL club participates
   * and leagueLogoUrl does not carry a conflicting 365Scores competition ID.
   */
  fun isValidMatchForLeague(
    leagueKey: String,
    homeTeamAr: String,
    homeTeamEn: String,
    awayTeamAr: String,
    awayTeamEn: String,
    leagueLogoUrl: String? = null,
  ): Boolean {
    val entry = byKey[leagueKey] ?: return false
    val compId = extract365CompetitionId(leagueLogoUrl)
    if (compId != null && entry.competitionIds.isNotEmpty() && compId !in entry.competitionIds) {
      return false
    }
    if (leagueKey == "premier_league") {
      val homeCombined = normalize("$homeTeamEn $homeTeamAr")
      val awayCombined = normalize("$awayTeamEn $awayTeamAr")
      val homeKnown = containsAny(homeCombined, PREMIER_LEAGUE_CLUB_TOKENS)
      val awayKnown = containsAny(awayCombined, PREMIER_LEAGUE_CLUB_TOKENS)
      if (!homeKnown && !awayKnown) return false
    }
    return true
  }

  private fun extract365CompetitionId(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return Regex("/Competitions/(\\d+)").find(url)?.groupValues?.getOrNull(1)
  }

  private fun containsAny(text: String, tokens: Set<String>): Boolean =
    tokens.any { token -> text.contains(token) }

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
      .replace("ü", "u")
      .replace(Regex("[\\-_./']+"), " ")
      .replace(Regex("\\s+"), " ")
}
