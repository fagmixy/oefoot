#!/usr/bin/env python3
"""
OELive Background Fixtures & Standings Collector (v3)
-----------------------------------------------------
Collects clean match metadata (full EN/AR team names, scores, kickoff time 24h,
epoch millis, status, live minute, league key, club/league logos, country flag URL,
source attribution via sourceIds & sourceSnapshots) for the 46-league catalog across
the 8-day rolling Africa/Casablanca window:
  Yesterday (-1), Today (0), and the next 6 days (+1 .. +6).

All 10 configured sources:
  1. btolat      (https://www.btolat.com/)
  2. jdwal       (https://jdwal.co/)
  3. jdwel       (https://jdwel.com/)
  4. elbotola    (https://m.elbotola.com/)
  5. scores365   (https://www.365scores.com/) — primary JSON API for fixtures + standings
  6. kooora      (https://www.kooora.com/)
  7. jadwallive  (https://jadwallive.com/)
  8. filgoal     (https://www.filgoal.com)
  9. liveonsat   (https://m.liveonsat.com)
 10. livescore   (https://www.livescore.com)

Runs sources concurrently with short timeouts and fault isolation, merges by
(date, normalizedHome, normalizedAway), strips broadcast/channel/commentator/ad
metadata, guards Premier League strictly by competitionId + English club tokens,
and preserves the previous valid fixtures.json / standings.json when unreachable.
"""

from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor, TimeoutError as FuturesTimeoutError, as_completed
import hashlib
import html
import json
import os
import re
import sys
import time
from datetime import datetime, timedelta
from pathlib import Path
from typing import Any, Callable, Dict, List, Optional, Set, Tuple
from urllib.error import URLError
from urllib.request import Request, urlopen
from zoneinfo import ZoneInfo

CASABLANCA_TZ = ZoneInfo("Africa/Casablanca")
PRIMARY_TIMEOUT_SECONDS = 10
FALLBACK_TIMEOUT_SECONDS = 8
WINDOW_OFFSETS = (-1, 0, 1, 2, 3, 4, 5, 6)
STATUS_SORT_ORDER = {"LIVE": 0, "UPCOMING": 1, "FINISHED": 2}
USER_AGENT = "Mozilla/5.0 (compatible; OELiveCollector/3.0)"

# Canonical 10 source IDs matching DataSourceConfig.DEFAULT_SOURCES in Android
SOURCE_PRIORITY_ORDER = [
    "scores365",
    "btolat",
    "filgoal",
    "kooora",
    "elbotola",
    "livescore",
    "jdwal",
    "jdwel",
    "jadwallive",
    "liveonsat",
]

SOURCE_URLS: Dict[str, str] = {
    "btolat": "https://www.btolat.com/",
    "jdwal": "https://jdwal.co/",
    "jdwel": "https://jdwel.com/",
    "elbotola": "https://m.elbotola.com/",
    "scores365": "https://www.365scores.com/",
    "kooora": "https://www.kooora.com/",
    "jadwallive": "https://jadwallive.com/",
    "filgoal": "https://www.filgoal.com",
    "liveonsat": "https://m.liveonsat.com",
    "livescore": "https://www.livescore.com",
}

# Strict catalog of 46 leagues (priorityOrder 1 -> 46).
# 1..24 always visible in UI; 25..46 conditional (shown when count > 0).
LEAGUE_CATALOG: List[Dict[str, Any]] = [
    {"leagueKey": "botola_pro", "priorityOrder": 1, "countryCode": "MA", "competitionIds": {"557"}, "nameAr": "البطولة الاحترافية المغربية", "nameEn": "Botola Pro", "aliases": ["botola pro", "botola", "moroccan botola", "championnat du maroc", "البطولة المغربية", "الدوري المغربي", "البطولة الاحترافية", "البطولة الاحترافية المغربية"]},
    {"leagueKey": "moroccan_throne_cup", "priorityOrder": 2, "countryCode": "MA", "competitionIds": {"558"}, "nameAr": "كأس العرش المغربية", "nameEn": "Moroccan Throne Cup", "aliases": ["moroccan throne cup", "throne cup", "coupe du trone", "coupe du trône", "كأس العرش", "كأس العرش المغربية"]},
    {"leagueKey": "caf_champions_league", "priorityOrder": 3, "countryCode": "AF", "competitionIds": {"624"}, "nameAr": "دوري أبطال أفريقيا", "nameEn": "CAF Champions League", "aliases": ["caf champions league", "caf cl", "ligue des champions caf", "دوري أبطال أفريقيا", "دوري ابطال افريقيا"]},
    {"leagueKey": "caf_confederation_cup", "priorityOrder": 4, "countryCode": "AF", "competitionIds": {"627"}, "nameAr": "كأس الكونفدرالية الأفريقي", "nameEn": "CAF Confederation Cup", "aliases": ["caf confederation cup", "confederation cup", "coupe de la confederation", "كأس الكونفدرالية", "الكونفدرالية الأفريقية", "كأس الكونفدرالية الأفريقي"]},
    {"leagueKey": "afc_champions_league_elite", "priorityOrder": 5, "countryCode": "AS", "competitionIds": {"623"}, "nameAr": "دوري أبطال آسيا للنخبة", "nameEn": "AFC Champions League Elite", "aliases": ["afc champions league elite", "acl elite", "afc champions league 1", "دوري أبطال آسيا 1", "دوري أبطال آسيا للنخبة", "دوري ابطال اسيا للنخبة"]},
    {"leagueKey": "afc_champions_league_two", "priorityOrder": 6, "countryCode": "AS", "competitionIds": {"625"}, "nameAr": "دوري أبطال آسيا 2", "nameEn": "AFC Champions League Two", "aliases": ["afc champions league two", "acl two", "afc champions league 2", "دوري أبطال آسيا 2", "دوري ابطال اسيا 2"]},
    {"leagueKey": "uefa_champions_league", "priorityOrder": 7, "countryCode": "EU", "competitionIds": {"572"}, "nameAr": "دوري أبطال أوروبا", "nameEn": "UEFA Champions League", "aliases": ["uefa champions league", "champions league", "ucl", "ligue des champions", "دوري أبطال أوروبا", "دوري ابطال اوروبا"]},
    {"leagueKey": "uefa_europa_league", "priorityOrder": 8, "countryCode": "EU", "competitionIds": {"573"}, "nameAr": "الدوري الأوروبي", "nameEn": "UEFA Europa League", "aliases": ["uefa europa league", "europa league", "uel", "ligue europa", "الدوري الأوروبي", "الدوري الاوروبي"]},
    {"leagueKey": "uefa_conference_league", "priorityOrder": 9, "countryCode": "EU", "competitionIds": {"7685"}, "nameAr": "دوري المؤتمر الأوروبي", "nameEn": "UEFA Conference League", "aliases": ["uefa conference league", "europa conference league", "uecl", "ligue conference", "دوري المؤتمر الأوروبي", "دوري المؤتمر الاوروبي"]},
    {"leagueKey": "premier_league", "priorityOrder": 10, "countryCode": "GB", "competitionIds": {"7"}, "nameAr": "الدوري الإنجليزي الممتاز", "nameEn": "Premier League", "aliases": ["english premier league", "england premier league", "premier league", "epl", "الدوري الإنجليزي الممتاز", "الدوري الانجليزي الممتاز", "الدوري الإنجليزي", "الدوري الانجليزي", "البريميرليج"]},
    {"leagueKey": "la_liga", "priorityOrder": 11, "countryCode": "ES", "competitionIds": {"11"}, "nameAr": "الدوري الإسباني", "nameEn": "La Liga", "aliases": ["la liga", "laliga", "la liga ea sports", "primera division spain", "الدوري الإسباني", "الدوري الاسباني", "لاليجا"]},
    {"leagueKey": "serie_a", "priorityOrder": 12, "countryCode": "IT", "competitionIds": {"17"}, "nameAr": "الدوري الإيطالي", "nameEn": "Serie A", "aliases": ["serie a", "italian serie a", "serie a enilive", "الدوري الإيطالي", "الدوري الايطالي", "الكالتشيو"]},
    {"leagueKey": "bundesliga", "priorityOrder": 13, "countryCode": "DE", "competitionIds": {"25"}, "nameAr": "الدوري الألماني", "nameEn": "Bundesliga", "aliases": ["bundesliga", "german bundesliga", "1 bundesliga", "الدوري الألماني", "الدوري الالماني", "البوندسليغا"]},
    {"leagueKey": "ligue_1", "priorityOrder": 14, "countryCode": "FR", "competitionIds": {"35"}, "nameAr": "الدوري الفرنسي", "nameEn": "Ligue 1", "aliases": ["ligue 1", "french ligue 1", "ligue 1 mcdonalds", "ligue 1 uber eats", "الدوري الفرنسي"]},
    {"leagueKey": "eredivisie", "priorityOrder": 15, "countryCode": "NL", "competitionIds": {"57"}, "nameAr": "الدوري الهولندي", "nameEn": "Eredivisie", "aliases": ["eredivisie", "dutch eredivisie", "الدوري الهولندي"]},
    {"leagueKey": "primeira_liga", "priorityOrder": 16, "countryCode": "PT", "competitionIds": {"73"}, "nameAr": "الدوري البرتغالي", "nameEn": "Primeira Liga", "aliases": ["primeira liga", "liga portugal", "liga portugal betclic", "الدوري البرتغالي"]},
    {"leagueKey": "fa_cup", "priorityOrder": 17, "countryCode": "GB", "competitionIds": {"49"}, "nameAr": "كأس الاتحاد الإنجليزي", "nameEn": "FA Cup", "aliases": ["fa cup", "english fa cup", "emirates fa cup", "كأس الاتحاد الإنجليزي", "كاس الاتحاد الانجليزي"]},
    {"leagueKey": "efl_cup", "priorityOrder": 18, "countryCode": "GB", "competitionIds": {"51"}, "nameAr": "كأس الرابطة الإنجليزية", "nameEn": "EFL Cup", "aliases": ["efl cup", "carabao cup", "english league cup", "كأس الرابطة الإنجليزية", "كأس كاراباو", "كاس الرابطة الانجليزية"]},
    {"leagueKey": "copa_del_rey", "priorityOrder": 19, "countryCode": "ES", "competitionIds": {"13"}, "nameAr": "كأس ملك إسبانيا", "nameEn": "Copa del Rey", "aliases": ["copa del rey", "coupe du roi", "كأس ملك إسبانيا", "كاس ملك اسبانيا"]},
    {"leagueKey": "coppa_italia", "priorityOrder": 20, "countryCode": "IT", "competitionIds": {"19"}, "nameAr": "كأس إيطاليا", "nameEn": "Coppa Italia", "aliases": ["coppa italia", "coupe d'italie", "كأس إيطاليا", "كاس ايطاليا"]},
    {"leagueKey": "dfb_pokal", "priorityOrder": 21, "countryCode": "DE", "competitionIds": {"27"}, "nameAr": "كأس ألمانيا", "nameEn": "DFB-Pokal", "aliases": ["dfb-pokal", "dfb pokal", "german cup", "coupe d'allemagne", "كأس ألمانيا", "كاس المانيا"]},
    {"leagueKey": "coupe_de_france", "priorityOrder": 22, "countryCode": "FR", "competitionIds": {"37"}, "nameAr": "كأس فرنسا", "nameEn": "Coupe de France", "aliases": ["coupe de france", "french cup", "كأس فرنسا", "كاس فرنسا"]},
    {"leagueKey": "knvb_cup", "priorityOrder": 23, "countryCode": "NL", "competitionIds": {"59"}, "nameAr": "كأس هولندا", "nameEn": "KNVB Cup", "aliases": ["knvb cup", "knvb beker", "dutch cup", "كأس هولندا", "كاس هولندا"]},
    {"leagueKey": "taca_de_portugal", "priorityOrder": 24, "countryCode": "PT", "competitionIds": {"75"}, "nameAr": "كأس البرتغال", "nameEn": "Taca de Portugal", "aliases": ["taca de portugal", "taça de portugal", "portuguese cup", "coupe du portugal", "كأس البرتغال", "كاس البرتغال"]},
    # --- Conditional Leagues (25..46) ---
    {"leagueKey": "saudi_pro_league", "priorityOrder": 25, "countryCode": "SA", "competitionIds": {"649"}, "nameAr": "الدوري السعودي", "nameEn": "Saudi Pro League", "aliases": ["saudi pro league", "roshn saudi league", "spl", "championnat d'arabie saoudite", "الدوري السعودي", "دوري روشن السعودي", "الدوري السعودي للمحترفين"]},
    {"leagueKey": "saudi_kings_cup", "priorityOrder": 26, "countryCode": "SA", "competitionIds": {"650"}, "nameAr": "كأس خادم الحرمين الشريفين", "nameEn": "King's Cup", "aliases": ["king's cup", "kings cup", "king cup", "saudi king cup", "custodian of the two holy mosques cup", "كأس خادم الحرمين الشريفين", "كأس الملك السعودي", "كاس الملك السعودي"]},
    {"leagueKey": "afcon_qualifiers", "priorityOrder": 27, "countryCode": "AF", "competitionIds": set(), "nameAr": "تصفيات كأس إفريقيا", "nameEn": "AFCON Qualifiers", "aliases": ["afcon qualifiers", "africa cup of nations qualification", "qualifications can", "elim can", "تصفيات كأس إفريقيا", "تصفيات كأس أمم إفريقيا", "تصفيات امم افريقيا"]},
    {"leagueKey": "euro_qualifiers", "priorityOrder": 28, "countryCode": "EU", "competitionIds": set(), "nameAr": "تصفيات كأس أوروبا", "nameEn": "Euro Qualifiers", "aliases": ["euro qualifiers", "uefa euro qualification", "qualifications euro", "elim euro", "تصفيات كأس أوروبا", "تصفيات اليورو", "تصفيات أمم أوروبا"]},
    {"leagueKey": "asian_cup_qualifiers", "priorityOrder": 29, "countryCode": "AS", "competitionIds": set(), "nameAr": "تصفيات كأس آسيا", "nameEn": "Asian Cup Qualifiers", "aliases": ["asian cup qualifiers", "afc asian cup qualification", "qualifications coupe d'asie", "تصفيات كأس آسيا", "تصفيات امم اسيا"]},
    {"leagueKey": "conmebol_qualifiers", "priorityOrder": 30, "countryCode": "INT", "competitionIds": set(), "nameAr": "تصفيات أمريكا الجنوبية", "nameEn": "CONMEBOL Qualifiers", "aliases": ["conmebol qualifiers", "south america qualifiers", "world cup qualification conmebol", "qualifications amerique du sud", "تصفيات أمريكا الجنوبية", "تصفيات امريكا الجنوبية"]},
    {"leagueKey": "world_cup_qualifiers", "priorityOrder": 31, "countryCode": "INT", "competitionIds": set(), "nameAr": "تصفيات كأس العالم", "nameEn": "FIFA World Cup Qualifiers", "aliases": ["fifa world cup qualifiers", "world cup qualifiers", "world cup qualification", "qualifications coupe du monde", "تصفيات كأس العالم", "تصفيات كاس العالم"]},
    {"leagueKey": "uefa_nations_league", "priorityOrder": 32, "countryCode": "EU", "competitionIds": set(), "nameAr": "دوري الأمم الأوروبية", "nameEn": "UEFA Nations League", "aliases": ["uefa nations league", "nations league", "ligue des nations", "دوري الأمم الأوروبية", "دوري الامم الاوروبية"]},
    {"leagueKey": "international_friendlies", "priorityOrder": 33, "countryCode": "INT", "competitionIds": set(), "nameAr": "مباريات المنتخبات الودية", "nameEn": "International Friendlies", "aliases": ["international friendlies", "international friendly", "matchs amicaux", "amicaux internationaux", "مباريات المنتخبات الودية", "مباريات ودية دولية", "وديات المنتخبات"]},
    {"leagueKey": "argentina_primera", "priorityOrder": 34, "countryCode": "AR", "competitionIds": {"72"}, "nameAr": "الدوري الأرجنتيني", "nameEn": "Argentine Primera Division", "aliases": ["argentine primera division", "liga profesional argentina", "primera division argentina", "torneo betano", "الدوري الأرجنتيني", "الدوري الارجنتيني"]},
    {"leagueKey": "copa_argentina", "priorityOrder": 35, "countryCode": "AR", "competitionIds": set(), "nameAr": "كأس الأرجنتين", "nameEn": "Copa Argentina", "aliases": ["copa argentina", "argentine cup", "كأس الأرجنتين", "كاس الارجنتين"]},
    {"leagueKey": "brazil_serie_a", "priorityOrder": 36, "countryCode": "BR", "competitionIds": {"113"}, "nameAr": "الدوري البرازيلي", "nameEn": "Brasileiro Serie A", "aliases": ["brasileirao", "brasileiro serie a", "brazilian serie a", "campeonato brasileiro", "الدوري البرازيلي"]},
    {"leagueKey": "copa_do_brasil", "priorityOrder": 37, "countryCode": "BR", "competitionIds": set(), "nameAr": "كأس البرازيل", "nameEn": "Copa do Brasil", "aliases": ["copa do brasil", "brazil cup", "كأس البرازيل", "كاس البرازيل"]},
    {"leagueKey": "mls", "priorityOrder": 38, "countryCode": "US", "competitionIds": {"104"}, "nameAr": "الدوري الأمريكي", "nameEn": "Major League Soccer", "aliases": ["major league soccer", "mls", "usa mls", "الدوري الأمريكي", "الدوري الامريكي"]},
    {"leagueKey": "us_open_cup", "priorityOrder": 39, "countryCode": "US", "competitionIds": set(), "nameAr": "كأس الولايات المتحدة", "nameEn": "US Open Cup", "aliases": ["us open cup", "lamar hunt us open cup", "كأس الولايات المتحدة", "كاس الولايات المتحدة"]},
    {"leagueKey": "copa_libertadores", "priorityOrder": 40, "countryCode": "INT", "competitionIds": {"102"}, "nameAr": "كأس ليبرتادوريس", "nameEn": "Copa Libertadores", "aliases": ["copa libertadores", "conmebol libertadores", "كأس ليبرتادوريس", "كاس ليبرتادوريس", "كوبا ليبرتادوريس"]},
    {"leagueKey": "scottish_premiership", "priorityOrder": 41, "countryCode": "GB", "competitionIds": {"43"}, "nameAr": "الدوري الاسكتلندي", "nameEn": "Scottish Premiership", "aliases": ["scottish premiership", "scotland premiership", "spfl", "الدوري الاسكتلندي", "الدوري الإسكتلندي"]},
    {"leagueKey": "scottish_cup", "priorityOrder": 42, "countryCode": "GB", "competitionIds": set(), "nameAr": "كأس اسكتلندا", "nameEn": "Scottish Cup", "aliases": ["scottish cup", "scotland cup", "كأس اسكتلندا", "كاس اسكتلندا"]},
    {"leagueKey": "belgian_pro_league", "priorityOrder": 43, "countryCode": "BE", "competitionIds": {"63"}, "nameAr": "الدوري البلجيكي", "nameEn": "Belgian Pro League", "aliases": ["belgian pro league", "jupiler pro league", "belgium pro league", "الدوري البلجيكي"]},
    {"leagueKey": "belgian_cup", "priorityOrder": 44, "countryCode": "BE", "competitionIds": set(), "nameAr": "كأس بلجيكا", "nameEn": "Belgian Cup", "aliases": ["belgian cup", "croky cup", "beker van belgie", "coupe de belgique", "كأس بلجيكا", "كاس بلجيكا"]},
    {"leagueKey": "turkish_super_lig", "priorityOrder": 45, "countryCode": "TR", "competitionIds": {"52"}, "nameAr": "الدوري التركي", "nameEn": "Turkish Super Lig", "aliases": ["turkish super lig", "super lig", "süper lig", "trendyol super lig", "الدوري التركي"]},
    {"leagueKey": "turkish_cup", "priorityOrder": 46, "countryCode": "TR", "competitionIds": set(), "nameAr": "كأس تركيا", "nameEn": "Turkish Cup", "aliases": ["turkish cup", "turkiye kupasi", "türkiye kupası", "ziraat turkiye kupasi", "كأس تركيا", "كاس تركيا"]},
]

# Leagues whose 365Scores standings tables are fetched
STANDINGS_LEAGUE_KEYS = [
    "botola_pro",
    "premier_league",
    "la_liga",
    "serie_a",
    "bundesliga",
    "ligue_1",
    "eredivisie",
    "primeira_liga",
    "saudi_pro_league",
    "turkish_super_lig",
    "belgian_pro_league",
    "scottish_premiership",
    "mls",
    "brazil_serie_a",
    "argentina_primera",
]

PREMIER_LEAGUE_CLUB_TOKENS: Set[str] = {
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
}

FOREIGN_PREMIER_KEYWORDS: Set[str] = {
    "egypt", "egyptian", "libya", "libyan", "sudan", "sudanese", "ghana", "ethiopia",
    "uganda", "jamaica", "hong kong", "thailand", "thai", "bangladesh", "bahrain",
    "azerbaijan", "israel", "south africa", "kenya", "nigeria", "algeria", "tunisia",
    "kuwait", "jordan", "iraq", "syria", "oman", "qatar", "uae", "palestine",
    "russia", "ukraine", "scotland", "scottish", "wales", "ireland", "canada",
    "مصر", "المصري", "ليبيا", "الليبي", "السودان", "السوداني", "غانا", "اثيوبيا",
    "اوغندا", "جامايكا", "هونغ كونغ", "تايلاند", "بنجلاديش", "البحرين", "اذربيجان",
    "جنوب افريقيا", "الكويت", "الاردن", "العراق", "سوريا", "عمان", "قطر", "الامارات",
    "روسيا", "اوكرانيا", "اسكتلندا", "اسكتلندي",
}

FORBIDDEN_TEXT_PATTERN = re.compile(
    r"(?i)(jdwel|jdwal|btolat|filgoal|365scores|kooora|elbotola|jadwallive|liveonsat|livescore|oefoot|https?://\S+|@\S+|donate|patreon|ko-fi|buymeacoffee|commentator|broadcaster|channel)"
)
BANNED_IMAGE_HOST_PATTERN = re.compile(r"(?i)(jdwel|jdwal|oefoot)")


def normalize_text(value: str) -> str:
    text = (
        value.strip()
        .lower()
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
    )
    text = re.sub(r"[\-_./']+", " ", text)
    return re.sub(r"\s+", " ", text).strip()


def strip_forbidden(value: Optional[str]) -> str:
    if not value:
        return ""
    cleaned = html.unescape(str(value))
    cleaned = re.sub(r"<[^>]+>", " ", cleaned)
    cleaned = FORBIDDEN_TEXT_PATTERN.sub("", cleaned)
    return re.sub(r"\s+", " ", cleaned).strip()


def sanitize_image_url(url: Optional[str]) -> Optional[str]:
    if not url or not isinstance(url, str):
        return None
    clean = url.strip()
    if clean.startswith("//"):
        clean = "https:" + clean
    if not clean.lower().startswith("https://"):
        return None
    if BANNED_IMAGE_HOST_PATTERN.search(clean):
        return None
    return clean


def country_flag_url(country_code: Optional[str]) -> Optional[str]:
    if not country_code or not isinstance(country_code, str):
        return None
    code = country_code.strip().lower()
    if len(code) == 2 and code.isascii() and code.isalpha() and code not in ("af", "as", "eu"):
        return f"https://flagcdn.com/w80/{code}.png"
    return None


def build_lookups() -> Tuple[Dict[str, Dict[str, Any]], Dict[str, Dict[str, Any]], Dict[str, Dict[str, Any]]]:
    by_key: Dict[str, Dict[str, Any]] = {}
    by_comp_id: Dict[str, Dict[str, Any]] = {}
    by_alias: Dict[str, Dict[str, Any]] = {}
    for entry in LEAGUE_CATALOG:
        by_key[entry["leagueKey"]] = entry
        for cid in entry["competitionIds"]:
            by_comp_id[str(cid)] = entry
        by_alias[normalize_text(entry["leagueKey"])] = entry
        by_alias[normalize_text(entry["nameAr"])] = entry
        by_alias[normalize_text(entry["nameEn"])] = entry
        for alias in entry["aliases"]:
            by_alias[normalize_text(alias)] = entry
    return by_key, by_comp_id, by_alias


LEAGUE_BY_KEY, COMP_ID_LOOKUP, ALIAS_LOOKUP = build_lookups()


def extract_comp_id_from_url(url: Optional[str]) -> Optional[str]:
    if not url:
        return None
    m = re.search(r"/Competitions/(\d+)", str(url))
    return m.group(1) if m else None


def resolve_league(raw_name: str, competition_id: Optional[str] = None) -> Optional[Dict[str, Any]]:
    if competition_id is not None:
        cid_str = str(competition_id).strip()
        if cid_str in COMP_ID_LOOKUP:
            return COMP_ID_LOOKUP[cid_str]
    if not raw_name:
        return None
    norm = normalize_text(raw_name)
    matched = ALIAS_LOOKUP.get(norm)
    if not matched:
        return None
    if matched["leagueKey"] == "premier_league":
        if any(kw in norm for kw in FOREIGN_PREMIER_KEYWORDS):
            return None
        if competition_id is not None and str(competition_id).strip() not in matched["competitionIds"]:
            return None
    elif competition_id is not None and matched["competitionIds"]:
        if str(competition_id).strip() not in matched["competitionIds"]:
            return None
    return matched


def is_valid_match_for_league(
    league_key: str,
    home_ar: str,
    home_en: str,
    away_ar: str,
    away_en: str,
    league_logo_url: Optional[str] = None,
    competition_id: Optional[str] = None,
) -> bool:
    entry = LEAGUE_BY_KEY.get(league_key)
    if not entry:
        return False
    cid = str(competition_id).strip() if competition_id is not None else extract_comp_id_from_url(league_logo_url)
    if cid and entry["competitionIds"] and cid not in entry["competitionIds"]:
        return False
    if league_key == "premier_league":
        home_norm = normalize_text(f"{home_en} {home_ar}")
        away_norm = normalize_text(f"{away_en} {away_ar}")
        if not any(tok in home_norm for tok in PREMIER_LEAGUE_CLUB_TOKENS) and not any(
            tok in away_norm for tok in PREMIER_LEAGUE_CLUB_TOKENS
        ):
            return False
    return True


def casablanca_window_dates() -> List[Tuple[int, str]]:
    today = datetime.now(CASABLANCA_TZ).date()
    return [(offset, (today + timedelta(days=offset)).isoformat()) for offset in WINDOW_OFFSETS]


def http_get_text(
    url: str,
    accept: str = "application/json,text/html,*/*",
    timeout_seconds: int = FALLBACK_TIMEOUT_SECONDS,
) -> Optional[str]:
    req = Request(
        url,
        headers={
            "User-Agent": USER_AGENT,
            "Accept": accept,
            "Accept-Language": "ar,en;q=0.9,fr;q=0.8",
        },
    )
    try:
        with urlopen(req, timeout=timeout_seconds) as resp:
            return resp.read().decode("utf-8", errors="ignore")
    except (URLError, ValueError, TimeoutError, OSError) as exc:
        print(f"[collector] skip {url}: {exc}", file=sys.stderr)
        return None


def http_get_json(url: str, timeout_seconds: int = PRIMARY_TIMEOUT_SECONDS) -> Optional[Dict[str, Any]]:
    raw = http_get_text(url, accept="application/json,text/plain,*/*", timeout_seconds=timeout_seconds)
    if not raw:
        return None
    try:
        data = json.loads(raw)
        return data if isinstance(data, dict) else None
    except ValueError as exc:
        print(f"[collector] invalid json from {url}: {exc}", file=sys.stderr)
        return None


def make_match_id(league_key: str, date_str: str, home_key: str, away_key: str) -> str:
    src = f"{league_key}:{date_str}:{normalize_text(home_key)}:{normalize_text(away_key)}"
    return hashlib.sha1(src.encode("utf-8")).hexdigest()[:16]


def make_merge_key(match: Dict[str, Any]) -> Tuple[str, str, str]:
    return (
        match["date"],
        normalize_text(match.get("homeTeamEn") or match.get("homeTeamAr") or ""),
        normalize_text(match.get("awayTeamEn") or match.get("awayTeamAr") or ""),
    )


def parse_score(value: Any) -> Optional[int]:
    if isinstance(value, bool) or value is None:
        return None
    if isinstance(value, (int, float)):
        return int(value) if value >= 0 else None
    text = str(value).strip()
    return int(text) if text.isdigit() else None


def map_365scores_status(game: Dict[str, Any]) -> Tuple[str, Optional[str]]:
    status_group = game.get("statusGroup")
    short_status = str(game.get("shortStatusText") or "").strip().upper()
    if status_group == 3:
        if "HT" in short_status or "شوط" in str(game.get("shortStatusText") or ""):
            return "LIVE", "HT"
        raw_min = game.get("gameTimeDisplay") or game.get("shortStatusText")
        minute = strip_forbidden(str(raw_min)) if raw_min else None
        return "LIVE", minute or None
    if status_group == 4:
        return "FINISHED", None
    return "UPCOMING", None


def extract_365scores_competitor_logo(comp: Dict[str, Any]) -> Optional[str]:
    comp_id = comp.get("id")
    if isinstance(comp_id, int) and comp_id > 0:
        return sanitize_image_url(
            f"https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco/v1/Competitors/{comp_id}"
        )
    return None


def extract_365scores_league_logo(comp_id: Any) -> Optional[str]:
    if isinstance(comp_id, int) and comp_id > 0:
        return sanitize_image_url(
            f"https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco/v1/Competitions/{comp_id}"
        )
    return None


def build_snapshot(match: Dict[str, Any]) -> Dict[str, Any]:
    return {
        "homeTeamAr": match.get("homeTeamAr"),
        "homeTeamEn": match.get("homeTeamEn"),
        "awayTeamAr": match.get("awayTeamAr"),
        "awayTeamEn": match.get("awayTeamEn"),
        "homeLogoUrl": match.get("homeLogoUrl"),
        "awayLogoUrl": match.get("awayLogoUrl"),
        "leagueLogoUrl": match.get("leagueLogoUrl"),
        "countryFlagUrl": match.get("countryFlagUrl"),
        "homeScore": match.get("homeScore"),
        "awayScore": match.get("awayScore"),
        "kickoffTime": match.get("kickoffTime"),
        "status": match.get("status"),
        "minute": match.get("minute"),
    }


def _normalize_fallback_status(raw: str) -> Tuple[str, Optional[str]]:
    text = raw.strip().lower()
    if ("مؤجلة" not in text) and any(tok in text for tok in ("انتهت", "finished", "ft", "ended")):
        return "FINISHED", None
    if any(tok in text for tok in ("مباشر", "جارية", "live", "in_play", "in play")):
        min_match = re.search(r"(\d{1,3}\s*['+]?\d*)", text)
        return "LIVE", f"{min_match.group(1).replace(' ', '')}'" if min_match else "LIVE"
    if any(tok in text for tok in ("استراحة", "بين الشوطين", "ht", "half")):
        return "LIVE", "HT"
    return "UPCOMING", None


def parse_jsonld_sports_events(body: str, source_id: str, target_date: str, day_offset: int) -> List[Dict[str, Any]]:
    items: List[Dict[str, Any]] = []
    for block in re.findall(r'<script[^>]+type=["\']application/ld\+json["\'][^>]*>(.*?)</script>', body, flags=re.S | re.I):
        try:
            parsed = json.loads(block.strip())
        except ValueError:
            continue
        events = parsed if isinstance(parsed, list) else [parsed]
        for ev in events:
            if not isinstance(ev, dict) or ev.get("@type") != "SportsEvent":
                continue
            comp_name = strip_forbidden((ev.get("superEvent") or {}).get("name") or ev.get("description") or "")
            league = resolve_league(comp_name)
            if not league:
                continue
            home = ev.get("homeTeam") or {}
            away = ev.get("awayTeam") or {}
            home_name = strip_forbidden(home.get("name") if isinstance(home, dict) else str(home))
            away_name = strip_forbidden(away.get("name") if isinstance(away, dict) else str(away))
            if not home_name or not away_name:
                continue
            if not is_valid_match_for_league(league["leagueKey"], home_name, home_name, away_name, away_name):
                continue
            start_raw = str(ev.get("startDate") or "")
            kickoff_24 = "20:00"
            epoch_ms: Optional[int] = None
            if start_raw:
                try:
                    dt_local = datetime.fromisoformat(start_raw.replace("Z", "+00:00")).astimezone(CASABLANCA_TZ)
                    kickoff_24 = dt_local.strftime("%H:%M")
                    epoch_ms = int(dt_local.timestamp() * 1000)
                except ValueError:
                    pass
            status, minute_val = _normalize_fallback_status(str(ev.get("eventStatus") or ""))
            row = {
                "id": make_match_id(league["leagueKey"], target_date, home_name, away_name),
                "leagueKey": league["leagueKey"],
                "leagueLogoUrl": None,
                "countryCode": league["countryCode"],
                "countryFlagUrl": country_flag_url(league["countryCode"]),
                "homeTeamAr": home_name,
                "homeTeamEn": home_name,
                "homeLogoUrl": sanitize_image_url(home.get("logo")) if isinstance(home, dict) else None,
                "awayTeamAr": away_name,
                "awayTeamEn": away_name,
                "awayLogoUrl": sanitize_image_url(away.get("logo")) if isinstance(away, dict) else None,
                "homeScore": None,
                "awayScore": None,
                "kickoffTime": kickoff_24,
                "kickoffEpochMillis": epoch_ms,
                "date": target_date,
                "dayOffset": day_offset,
                "status": status,
                "minute": minute_val,
                "sourceIds": [source_id],
            }
            row["sourceSnapshots"] = {source_id: build_snapshot(row)}
            items.append(row)
    return items


def fetch_365scores_adapter(target_date: str, day_offset: int) -> List[Dict[str, Any]]:
    dt = datetime.fromisoformat(target_date)
    formatted = dt.strftime("%d/%m/%Y")
    ar_url = (
        "https://webws.365scores.com/web/games/allscores/"
        f"?appTypeId=5&langId=27&timezoneName=Africa/Casablanca&userCountryId=21"
        f"&startDate={formatted}&endDate={formatted}&sports=1"
    )
    en_url = (
        "https://webws.365scores.com/web/games/allscores/"
        f"?appTypeId=5&langId=1&timezoneName=Africa/Casablanca&userCountryId=21"
        f"&startDate={formatted}&endDate={formatted}&sports=1"
    )

    with ThreadPoolExecutor(max_workers=2) as pool:
        ar_fut = pool.submit(http_get_json, ar_url, PRIMARY_TIMEOUT_SECONDS)
        en_fut = pool.submit(http_get_json, en_url, PRIMARY_TIMEOUT_SECONDS)
        try:
            payload_ar = ar_fut.result(timeout=PRIMARY_TIMEOUT_SECONDS + 2)
        except FuturesTimeoutError:
            payload_ar = None
        try:
            payload_en = en_fut.result(timeout=PRIMARY_TIMEOUT_SECONDS + 2) or {}
        except FuturesTimeoutError:
            payload_en = {}
    if not payload_ar:
        return []

    en_games = {g.get("id"): g for g in payload_en.get("games", []) if isinstance(g, dict) and "id" in g}
    comps_ar = {c["id"]: c for c in payload_ar.get("competitions", []) if isinstance(c, dict) and "id" in c}
    comps_en = {c["id"]: c for c in payload_en.get("competitions", []) if isinstance(c, dict) and "id" in c}
    countries = {c["id"]: c for c in payload_ar.get("countries", []) if isinstance(c, dict) and "id" in c}

    items: List[Dict[str, Any]] = []
    for game in payload_ar.get("games", []):
        if not isinstance(game, dict):
            continue
        comp_id = game.get("competitionId")
        comp_ar = comps_ar.get(comp_id, {})
        comp_en = comps_en.get(comp_id, {})
        league = resolve_league(comp_ar.get("name", ""), str(comp_id) if comp_id else None) or resolve_league(
            comp_en.get("name", ""), str(comp_id) if comp_id else None
        )
        if not league:
            continue

        start_raw = game.get("startTime")
        kickoff_24 = "00:00"
        epoch_ms: Optional[int] = None
        if isinstance(start_raw, str):
            try:
                parsed_dt = datetime.fromisoformat(start_raw.replace("Z", "+00:00")).astimezone(CASABLANCA_TZ)
                if parsed_dt.date().isoformat() != target_date:
                    continue
                kickoff_24 = parsed_dt.strftime("%H:%M")
                epoch_ms = int(parsed_dt.timestamp() * 1000)
            except ValueError:
                pass

        home_ar = game.get("homeCompetitor") or {}
        away_ar = game.get("awayCompetitor") or {}
        game_en = en_games.get(game.get("id"), {})
        home_en = game_en.get("homeCompetitor") or {}
        away_en = game_en.get("awayCompetitor") or {}

        home_name_ar = strip_forbidden(home_ar.get("name") or home_en.get("name") or "")
        away_name_ar = strip_forbidden(away_ar.get("name") or away_en.get("name") or "")
        home_name_en = strip_forbidden(home_en.get("name") or home_ar.get("longName") or home_ar.get("name") or "")
        away_name_en = strip_forbidden(away_en.get("name") or away_ar.get("longName") or away_ar.get("name") or "")
        if not home_name_ar or not away_name_ar:
            continue
        if len(home_name_en) <= 3 and home_ar.get("name") and len(str(home_ar.get("name")).strip()) > 3:
            home_name_en = strip_forbidden(home_ar.get("longName") or home_name_ar)
        if len(away_name_en) <= 3 and away_ar.get("name") and len(str(away_ar.get("name")).strip()) > 3:
            away_name_en = strip_forbidden(away_ar.get("longName") or away_name_ar)

        league_logo = extract_365scores_league_logo(comp_id)
        if not is_valid_match_for_league(
            league["leagueKey"], home_name_ar, home_name_en, away_name_ar, away_name_en, league_logo, str(comp_id)
        ):
            continue

        status, minute_val = map_365scores_status(game)
        home_score = parse_score(home_ar.get("score"))
        away_score = parse_score(away_ar.get("score"))
        country_obj = countries.get(comp_ar.get("countryId"), {})
        iso_code = str(country_obj.get("isoName") or league["countryCode"]).strip().upper()
        if len(iso_code) not in (2, 3):
            iso_code = league["countryCode"]

        row = {
            "id": make_match_id(league["leagueKey"], target_date, home_name_en, away_name_en),
            "leagueKey": league["leagueKey"],
            "leagueLogoUrl": league_logo,
            "countryCode": iso_code,
            "countryFlagUrl": country_flag_url(iso_code) or country_flag_url(league["countryCode"]),
            "homeTeamAr": home_name_ar,
            "homeTeamEn": home_name_en,
            "homeLogoUrl": extract_365scores_competitor_logo(home_ar),
            "awayTeamAr": away_name_ar,
            "awayTeamEn": away_name_en,
            "awayLogoUrl": extract_365scores_competitor_logo(away_ar),
            "homeScore": home_score,
            "awayScore": away_score,
            "kickoffTime": kickoff_24,
            "kickoffEpochMillis": epoch_ms,
            "date": target_date,
            "dayOffset": day_offset,
            "status": status,
            "minute": minute_val,
            "sourceIds": ["scores365"],
        }
        row["sourceSnapshots"] = {"scores365": build_snapshot(row)}
        items.append(row)
    return items


def _make_html_jsonld_adapter(source_id: str, url_template: str) -> Callable[[str, int], List[Dict[str, Any]]]:
    def adapter(target_date: str, day_offset: int) -> List[Dict[str, Any]]:
        url = url_template.format(date=target_date, date_compact=target_date.replace("-", ""))
        body = http_get_text(url, accept="text/html,*/*", timeout_seconds=FALLBACK_TIMEOUT_SECONDS)
        if not body:
            return []
        return parse_jsonld_sports_events(body, source_id, target_date, day_offset)

    return adapter


ALL_ADAPTERS: Dict[str, Callable[[str, int], List[Dict[str, Any]]]] = {
    "scores365": fetch_365scores_adapter,
    "btolat": _make_html_jsonld_adapter("btolat", "https://www.btolat.com/matches?date={date}"),
    "filgoal": _make_html_jsonld_adapter("filgoal", "https://www.filgoal.com/matches/?date={date}"),
    "kooora": _make_html_jsonld_adapter("kooora", "https://www.kooora.com/?m=1&d={date}"),
    "elbotola": _make_html_jsonld_adapter("elbotola", "https://m.elbotola.com/matches/{date}/"),
    "livescore": _make_html_jsonld_adapter("livescore", "https://www.livescore.com/en/football/{date}/"),
    "jdwal": _make_html_jsonld_adapter("jdwal", "https://jdwal.co/matches/{date}"),
    "jdwel": _make_html_jsonld_adapter("jdwel", "https://jdwel.com/matches/?date={date}"),
    "jadwallive": _make_html_jsonld_adapter("jadwallive", "https://jadwallive.com/matches/{date}"),
    "liveonsat": _make_html_jsonld_adapter("liveonsat", "https://m.liveonsat.com/today.php"),
}


def merge_multi_source(rows: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    """Merges records across all 10 sources, preserving sourceIds & sourceSnapshots."""
    rank = {sid: idx for idx, sid in enumerate(SOURCE_PRIORITY_ORDER)}
    merged_map: Dict[Tuple[str, str, str], Dict[str, Any]] = {}

    for row in rows:
        key = make_merge_key(row)
        src_ids = row.get("sourceIds") or []
        snaps = row.get("sourceSnapshots") or {}
        if key not in merged_map:
            item = dict(row)
            item["sourceIds"] = list(dict.fromkeys(src_ids))
            item["sourceSnapshots"] = dict(snaps)
            merged_map[key] = item
            continue

        cur = merged_map[key]
        for sid in src_ids:
            if sid not in cur["sourceIds"]:
                cur["sourceIds"].append(sid)
        for sid, snap in snaps.items():
            cur["sourceSnapshots"][sid] = snap

        cur_best = min((rank.get(s, 99) for s in cur["sourceIds"]), default=99)
        new_best = min((rank.get(s, 99) for s in src_ids), default=99)
        if row.get("status") == "LIVE" and cur.get("status") != "LIVE":
            cur["status"] = "LIVE"
            cur["minute"] = row.get("minute") or cur.get("minute")
            if row.get("homeScore") is not None:
                cur["homeScore"] = row["homeScore"]
            if row.get("awayScore") is not None:
                cur["awayScore"] = row["awayScore"]

        # Fill missing logos, flags, scores, and kickoffs from secondary sources
        for field in ("homeLogoUrl", "awayLogoUrl", "leagueLogoUrl", "countryFlagUrl", "kickoffEpochMillis", "minute"):
            if cur.get(field) is None and row.get(field) is not None:
                cur[field] = row[field]
        for score_field in ("homeScore", "awayScore"):
            if cur.get(score_field) is None and row.get(score_field) is not None:
                cur[score_field] = row[score_field]

        # If higher-priority source arrives later, prefer its primary naming/kickoff
        if new_best < cur_best:
            for field in ("homeTeamAr", "homeTeamEn", "awayTeamAr", "awayTeamEn", "kickoffTime", "id"):
                if row.get(field):
                    cur[field] = row[field]

        cur["sourceIds"].sort(key=lambda s: rank.get(s, 99))

    return list(merged_map.values())


def collect_for_date(target_date: str, day_offset: int, include_fallbacks: bool = True) -> List[Dict[str, Any]]:
    primary = fetch_365scores_adapter(target_date, day_offset)
    collected: List[Dict[str, Any]] = list(primary)

    # Query secondary adapters concurrently only when primary returned nothing OR for today/live enrichment
    should_query_secondaries = include_fallbacks and (not primary or day_offset in (-1, 0, 1))
    if not should_query_secondaries:
        return collected

    secondary_ids = [sid for sid in ALL_ADAPTERS if sid != "scores365"]
    if not primary:
        print(
            f"[collector] primary (365Scores) empty for {target_date}; launching 9 secondary adapters",
            file=sys.stderr,
        )

    with ThreadPoolExecutor(max_workers=5) as pool:
        futures = {
            pool.submit(ALL_ADAPTERS[sid], target_date, day_offset): sid for sid in secondary_ids
        }
        try:
            for fut in as_completed(futures, timeout=FALLBACK_TIMEOUT_SECONDS + 3):
                sid = futures[fut]
                try:
                    rows = fut.result()
                    if rows:
                        print(f"[collector] source '{sid}' returned {len(rows)} fixtures for {target_date}", file=sys.stderr)
                        collected.extend(rows)
                except Exception as exc:
                    print(f"[collector] source '{sid}' failed for {target_date}: {exc}", file=sys.stderr)
        except FuturesTimeoutError:
            print(f"[collector] secondary timeout reached for {target_date}", file=sys.stderr)

    return merge_multi_source(collected)


def sort_matches(matches: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    order_map = {entry["leagueKey"]: entry["priorityOrder"] for entry in LEAGUE_CATALOG}
    return sorted(
        matches,
        key=lambda m: (
            m["date"],
            order_map.get(m["leagueKey"], 999),
            STATUS_SORT_ORDER.get(m["status"], 9),
            m["kickoffTime"],
        ),
    )


def fetch_standings_for_league(league_key: str) -> Optional[Dict[str, Any]]:
    entry = LEAGUE_BY_KEY.get(league_key)
    if not entry or not entry["competitionIds"]:
        return None
    comp_id = sorted(entry["competitionIds"])[0]
    ar_url = f"https://webws.365scores.com/web/standings/?appTypeId=5&langId=27&timezoneName=Africa/Casablanca&competitions={comp_id}"
    en_url = f"https://webws.365scores.com/web/standings/?appTypeId=5&langId=1&timezoneName=Africa/Casablanca&competitions={comp_id}"

    payload_ar = http_get_json(ar_url, timeout_seconds=PRIMARY_TIMEOUT_SECONDS)
    payload_en = http_get_json(en_url, timeout_seconds=PRIMARY_TIMEOUT_SECONDS) or {}
    if not payload_ar:
        return None

    standings_ar = payload_ar.get("standings") or []
    standings_en = payload_en.get("standings") or []
    if not standings_ar:
        return None

    table_ar = standings_ar[0].get("rows") or []
    table_en = (standings_en[0].get("rows") or []) if standings_en else []
    en_by_comp = {
        (r.get("competitor") or {}).get("id"): (r.get("competitor") or {}).get("name")
        for r in table_en
        if isinstance(r, dict)
    }

    rows: List[Dict[str, Any]] = []
    for raw in table_ar:
        if not isinstance(raw, dict):
            continue
        comp = raw.get("competitor") or {}
        team_id = comp.get("id")
        team_ar = strip_forbidden(comp.get("name") or "")
        team_en = strip_forbidden(en_by_comp.get(team_id) or team_ar)
        if not team_ar and not team_en:
            continue
        played = int(raw.get("gamePlayed") or 0)
        won = int(raw.get("gamesWon") or 0)
        drawn = int(raw.get("gamesEven") or 0)
        lost = int(raw.get("gamesLost") or 0)
        gf = int(raw.get("for") or 0)
        ga = int(raw.get("against") or 0)
        gd = int(raw.get("ratio") if raw.get("ratio") is not None else (gf - ga))
        pts = int(raw.get("points") or 0)
        rows.append(
            {
                "rank": int(raw.get("position") or (len(rows) + 1)),
                "teamAr": team_ar or team_en,
                "teamEn": team_en or team_ar,
                "teamLogoUrl": extract_365scores_competitor_logo(comp),
                "played": played,
                "won": won,
                "drawn": drawn,
                "lost": lost,
                "goalsFor": gf,
                "goalsAgainst": ga,
                "goalDiff": gd,
                "points": pts,
                "form": None,
            }
        )

    if not rows:
        return None
    rows.sort(key=lambda r: r["rank"])
    return {
        "leagueKey": league_key,
        "season": "2026/2027",
        "leagueLogoUrl": extract_365scores_league_logo(int(comp_id)),
        "rows": rows,
    }


def collect_standings() -> List[Dict[str, Any]]:
    results: List[Dict[str, Any]] = []
    with ThreadPoolExecutor(max_workers=4) as pool:
        futures = {pool.submit(fetch_standings_for_league, lk): lk for lk in STANDINGS_LEAGUE_KEYS}
        for fut in as_completed(futures):
            lk = futures[fut]
            try:
                table = fut.result()
                if table:
                    results.append(table)
            except Exception as exc:
                print(f"[collector] standings failed for {lk}: {exc}", file=sys.stderr)
    results.sort(key=lambda t: LEAGUE_BY_KEY[t["leagueKey"]]["priorityOrder"])
    return results


def write_atomic_json(path: Path, payload: Dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = path.with_suffix(".tmp")
    tmp_path.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    os.replace(tmp_path, path)


def main() -> int:
    parser = argparse.ArgumentParser(description="OELive fixtures & standings collector (8-day / 46-league / 10-source)")
    parser.add_argument("--output", default="fixtures.json", help="Primary output fixtures.json path")
    parser.add_argument("--sync-assets", default="", help="Optional asset copy path for fixtures.json")
    parser.add_argument("--standings-output", default="standings.json", help="Primary output standings.json path")
    parser.add_argument("--sync-standings-assets", default="", help="Optional asset copy path for standings.json")
    parser.add_argument("--dry-run", action="store_true", help="Print JSON summary without writing")
    args = parser.parse_args()

    collected: List[Dict[str, Any]] = []
    for offset, date_str in casablanca_window_dates():
        collected.extend(collect_for_date(date_str, offset))

    cleaned = sort_matches(merge_multi_source(collected))
    now_ms = int(time.time() * 1000)

    if cleaned:
        fixtures_payload = {
            "version": 3,
            "timezone": "Africa/Casablanca",
            "updatedAtEpochMillis": now_ms,
            "matches": cleaned,
        }
        if args.dry_run:
            print(f"[dry-run] Would write {len(cleaned)} fixtures")
        else:
            write_atomic_json(Path(args.output), fixtures_payload)
            print(f"[collector] Wrote {len(cleaned)} clean fixtures to {args.output}")
            if args.sync_assets:
                write_atomic_json(Path(args.sync_assets), fixtures_payload)
                print(f"[collector] Synced clean fixtures to {args.sync_assets}")
    else:
        print("[collector] No live fixtures fetched; preserving existing fixtures.json.", file=sys.stderr)

    standings = collect_standings()
    if standings:
        standings_payload = {
            "version": 1,
            "timezone": "Africa/Casablanca",
            "updatedAtEpochMillis": now_ms,
            "leagues": standings,
        }
        if args.dry_run:
            print(f"[dry-run] Would write {len(standings)} league standings")
        else:
            write_atomic_json(Path(args.standings_output), standings_payload)
            print(f"[collector] Wrote {len(standings)} league standings to {args.standings_output}")
            if args.sync_standings_assets:
                write_atomic_json(Path(args.sync_standings_assets), standings_payload)
                print(f"[collector] Synced standings to {args.sync_standings_assets}")
    else:
        print("[collector] No live standings fetched; preserving existing standings.json.", file=sys.stderr)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
