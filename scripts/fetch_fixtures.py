#!/usr/bin/env python3
"""
OEFoot Background Fixtures & Standings Collector (v3)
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
USER_AGENT = "Mozilla/5.0 (compatible; OEFootCollector/3.0)"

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

# Verified catalog of Arab, European, World, National Team & Cup/Super Cup competitions
# anchored to exact live-verified 365Scores competitionIds + expectedCountryName checks.
LEAGUE_CATALOG: List[Dict[str, Any]] = [
    {"leagueKey": "botola_pro", "priorityOrder": 1, "countryCode": "MA", "expectedCountry": "Morocco", "competitionIds": {"557"}, "nameAr": "البطولة الاحترافية المغربية", "nameEn": "Botola Pro", "aliases": ["botola pro", "botola", "moroccan botola", "البطولة المغربية", "الدوري المغربي"]},
    {"leagueKey": "moroccan_throne_cup", "priorityOrder": 2, "countryCode": "MA", "expectedCountry": "Morocco", "competitionIds": {"5420"}, "nameAr": "كأس العرش المغربية", "nameEn": "Moroccan Throne Cup", "aliases": ["moroccan throne cup", "throne cup", "coupe du trone", "كأس العرش المغربية"]},
    {"leagueKey": "moroccan_excellence_cup", "priorityOrder": 3, "countryCode": "MA", "expectedCountry": "Morocco", "competitionIds": {"8286"}, "nameAr": "كأس التميز المغربي", "nameEn": "Moroccan Excellence Cup", "aliases": ["moroccan excellence cup", "كأس التميز المغربي"]},
    {"leagueKey": "caf_champions_league", "priorityOrder": 4, "countryCode": "AF", "expectedCountry": "Africa", "competitionIds": {"624"}, "nameAr": "دوري أبطال أفريقيا", "nameEn": "CAF Champions League", "aliases": ["caf champions league", "دوري أبطال أفريقيا"]},
    {"leagueKey": "caf_confederation_cup", "priorityOrder": 5, "countryCode": "AF", "expectedCountry": "Africa", "competitionIds": {"627"}, "nameAr": "كأس الكونفدرالية الأفريقي", "nameEn": "CAF Confederation Cup", "aliases": ["caf confederation cup", "كأس الكونفدرالية الأفريقي"]},
    {"leagueKey": "caf_super_cup", "priorityOrder": 6, "countryCode": "AF", "expectedCountry": "Africa", "competitionIds": {"5581"}, "nameAr": "كأس السوبر الأفريقي", "nameEn": "CAF Super Cup", "aliases": ["caf super cup", "كأس السوبر الأفريقي"]},
    {"leagueKey": "afc_champions_league_elite", "priorityOrder": 7, "countryCode": "AS", "expectedCountry": "Asia", "competitionIds": {"623"}, "nameAr": "دوري أبطال آسيا للنخبة", "nameEn": "AFC Champions League Elite", "aliases": ["afc champions league elite", "دوري أبطال آسيا للنخبة"]},
    {"leagueKey": "afc_champions_league_two", "priorityOrder": 8, "countryCode": "AS", "expectedCountry": "Asia", "competitionIds": {"568"}, "nameAr": "دوري أبطال آسيا 2", "nameEn": "AFC Champions League Two", "aliases": ["afc champions league two", "دوري أبطال آسيا 2"]},
    {"leagueKey": "uefa_champions_league", "priorityOrder": 9, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"572"}, "nameAr": "دوري أبطال أوروبا", "nameEn": "UEFA Champions League", "aliases": ["uefa champions league", "champions league", "ucl", "دوري أبطال أوروبا"]},
    {"leagueKey": "uefa_europa_league", "priorityOrder": 10, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"573"}, "nameAr": "الدوري الأوروبي", "nameEn": "UEFA Europa League", "aliases": ["uefa europa league", "europa league", "الدوري الأوروبي"]},
    {"leagueKey": "uefa_conference_league", "priorityOrder": 11, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"7685"}, "nameAr": "دوري المؤتمر الأوروبي", "nameEn": "UEFA Conference League", "aliases": ["uefa conference league", "دوري المؤتمر الأوروبي"]},
    {"leagueKey": "uefa_super_cup", "priorityOrder": 12, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"472"}, "nameAr": "كأس السوبر الأوروبي", "nameEn": "UEFA Super Cup", "aliases": ["uefa super cup", "كأس السوبر الأوروبي"]},
    {"leagueKey": "premier_league", "priorityOrder": 13, "countryCode": "GB", "expectedCountry": "England", "competitionIds": {"7"}, "nameAr": "الدوري الإنجليزي الممتاز", "nameEn": "Premier League", "aliases": ["english premier league", "premier league", "epl", "الدوري الإنجليزي الممتاز"]},
    {"leagueKey": "la_liga", "priorityOrder": 14, "countryCode": "ES", "expectedCountry": "Spain", "competitionIds": {"11"}, "nameAr": "الدوري الإسباني", "nameEn": "La Liga", "aliases": ["la liga", "laliga", "الدوري الإسباني"]},
    {"leagueKey": "serie_a", "priorityOrder": 15, "countryCode": "IT", "expectedCountry": "Italy", "competitionIds": {"17"}, "nameAr": "الدوري الإيطالي", "nameEn": "Serie A", "aliases": ["serie a", "الدوري الإيطالي"]},
    {"leagueKey": "bundesliga", "priorityOrder": 16, "countryCode": "DE", "expectedCountry": "Germany", "competitionIds": {"25"}, "nameAr": "الدوري الألماني", "nameEn": "Bundesliga", "aliases": ["bundesliga", "الدوري الألماني"]},
    {"leagueKey": "ligue_1", "priorityOrder": 17, "countryCode": "FR", "expectedCountry": "France", "competitionIds": {"35"}, "nameAr": "الدوري الفرنسي", "nameEn": "Ligue 1", "aliases": ["ligue 1", "الدوري الفرنسي"]},
    {"leagueKey": "eredivisie", "priorityOrder": 18, "countryCode": "NL", "expectedCountry": "Netherlands", "competitionIds": {"57"}, "nameAr": "الدوري الهولندي", "nameEn": "Eredivisie", "aliases": ["eredivisie", "الدوري الهولندي"]},
    {"leagueKey": "primeira_liga", "priorityOrder": 19, "countryCode": "PT", "expectedCountry": "Portugal", "competitionIds": {"73"}, "nameAr": "الدوري البرتغالي", "nameEn": "Primeira Liga", "aliases": ["primeira liga", "liga portugal", "الدوري البرتغالي"]},
    {"leagueKey": "fa_cup", "priorityOrder": 20, "countryCode": "GB", "expectedCountry": "England", "competitionIds": {"8"}, "nameAr": "كأس الاتحاد الإنجليزي", "nameEn": "FA Cup", "aliases": ["fa cup", "english fa cup", "emirates fa cup", "كأس الاتحاد الإنجليزي"]},
    {"leagueKey": "efl_cup", "priorityOrder": 21, "countryCode": "GB", "expectedCountry": "England", "competitionIds": {"9"}, "nameAr": "كأس الرابطة الإنجليزية", "nameEn": "EFL Cup", "aliases": ["efl cup", "carabao cup", "كأس الرابطة الإنجليزية"]},
    {"leagueKey": "community_shield", "priorityOrder": 22, "countryCode": "GB", "expectedCountry": "England", "competitionIds": {"10"}, "nameAr": "درع المجتمع الإنجليزي", "nameEn": "FA Community Shield", "aliases": ["community shield", "درع المجتمع الإنجليزي"]},
    {"leagueKey": "copa_del_rey", "priorityOrder": 23, "countryCode": "ES", "expectedCountry": "Spain", "competitionIds": {"13"}, "nameAr": "كأس ملك إسبانيا", "nameEn": "Copa del Rey", "aliases": ["copa del rey", "كأس ملك إسبانيا"]},
    {"leagueKey": "coppa_italia", "priorityOrder": 24, "countryCode": "IT", "expectedCountry": "Italy", "competitionIds": {"20"}, "nameAr": "كأس إيطاليا", "nameEn": "Coppa Italia", "aliases": ["coppa italia", "كأس إيطاليا"]},
    {"leagueKey": "supercopa_spain", "priorityOrder": 25, "countryCode": "ES", "expectedCountry": "Spain", "competitionIds": {"15"}, "nameAr": "كأس السوبر الإسباني", "nameEn": "Supercopa de Espana", "aliases": ["supercopa de espana", "كأس السوبر الإسباني"]},
    {"leagueKey": "supercoppa_italiana", "priorityOrder": 26, "countryCode": "IT", "expectedCountry": "Italy", "competitionIds": {"23"}, "nameAr": "كأس السوبر الإيطالي", "nameEn": "Supercoppa Italiana", "aliases": ["supercoppa italiana", "كأس السوبر الإيطالي"]},
    {"leagueKey": "dfb_pokal", "priorityOrder": 27, "countryCode": "DE", "expectedCountry": "Germany", "competitionIds": {"28"}, "nameAr": "كأس ألمانيا", "nameEn": "DFB-Pokal", "aliases": ["dfb pokal", "كأس ألمانيا"]},
    {"leagueKey": "dfl_supercup", "priorityOrder": 28, "countryCode": "DE", "expectedCountry": "Germany", "competitionIds": {"32"}, "nameAr": "كأس السوبر الألماني", "nameEn": "DFL-Supercup", "aliases": ["dfl supercup", "كأس السوبر الألماني"]},
    {"leagueKey": "coupe_de_france", "priorityOrder": 29, "countryCode": "FR", "expectedCountry": "France", "competitionIds": {"37"}, "nameAr": "كأس فرنسا", "nameEn": "Coupe de France", "aliases": ["coupe de france", "كأس فرنسا"]},
    {"leagueKey": "trophee_des_champions", "priorityOrder": 30, "countryCode": "FR", "expectedCountry": "France", "competitionIds": {"40"}, "nameAr": "كأس السوبر الفرنسي", "nameEn": "Trophee des Champions", "aliases": ["trophee des champions", "كأس السوبر الفرنسي"]},
    {"leagueKey": "knvb_cup", "priorityOrder": 31, "countryCode": "NL", "expectedCountry": "Netherlands", "competitionIds": {"59"}, "nameAr": "كأس هولندا", "nameEn": "KNVB Cup", "aliases": ["knvb cup", "كأس هولندا"]},
    {"leagueKey": "taca_de_portugal", "priorityOrder": 32, "countryCode": "PT", "expectedCountry": "Portugal", "competitionIds": {"75"}, "nameAr": "كأس البرتغال", "nameEn": "Taca de Portugal", "aliases": ["taca de portugal", "كأس البرتغال"]},
    {"leagueKey": "portuguese_league_cup", "priorityOrder": 33, "countryCode": "PT", "expectedCountry": "Portugal", "competitionIds": {"76"}, "nameAr": "كأس الرابطة البرتغالية", "nameEn": "Taca da Liga", "aliases": ["taca da liga", "كأس الرابطة البرتغالية"]},
    {"leagueKey": "portugal_super_cup", "priorityOrder": 34, "countryCode": "PT", "expectedCountry": "Portugal", "competitionIds": {"77"}, "nameAr": "كأس السوبر البرتغالي", "nameEn": "Supertaca", "aliases": ["portugal super cup", "كأس السوبر البرتغالي"]},
    {"leagueKey": "fifa_club_world_cup", "priorityOrder": 35, "countryCode": "INT", "expectedCountry": "International", "competitionIds": {"5096"}, "nameAr": "كأس العالم للأندية", "nameEn": "FIFA Club World Cup", "aliases": ["club world cup", "كأس العالم للأندية"]},
    {"leagueKey": "fifa_intercontinental_cup", "priorityOrder": 36, "countryCode": "INT", "expectedCountry": "International", "competitionIds": {"8268"}, "nameAr": "كأس القارات للأندية", "nameEn": "FIFA Intercontinental Cup", "aliases": ["intercontinental cup", "كأس القارات للأندية"]},
    {"leagueKey": "saudi_pro_league", "priorityOrder": 37, "countryCode": "SA", "expectedCountry": "Saudi Arabia", "competitionIds": {"649"}, "nameAr": "الدوري السعودي", "nameEn": "Saudi Pro League", "aliases": ["saudi pro league", "الدوري السعودي", "دوري روشن السعودي"]},
    {"leagueKey": "saudi_kings_cup", "priorityOrder": 38, "countryCode": "SA", "expectedCountry": "Saudi Arabia", "competitionIds": {"5501"}, "nameAr": "كأس خادم الحرمين الشريفين", "nameEn": "Saudi King's Cup", "aliases": ["king's cup", "كأس الملك السعودي"]},
    {"leagueKey": "saudi_super_cup", "priorityOrder": 39, "countryCode": "SA", "expectedCountry": "Saudi Arabia", "competitionIds": {"6164"}, "nameAr": "كأس السوبر السعودي", "nameEn": "Saudi Super Cup", "aliases": ["saudi super cup", "كأس السوبر السعودي"]},
    {"leagueKey": "egyptian_premier_league", "priorityOrder": 40, "countryCode": "EG", "expectedCountry": "Egypt", "competitionIds": {"552"}, "nameAr": "الدوري المصري الممتاز", "nameEn": "Egyptian Premier League", "aliases": ["egyptian premier league", "الدوري المصري"]},
    {"leagueKey": "egypt_cup", "priorityOrder": 41, "countryCode": "EG", "expectedCountry": "Egypt", "competitionIds": {"553"}, "nameAr": "كأس مصر", "nameEn": "Egypt Cup", "aliases": ["egypt cup", "كأس مصر"]},
    {"leagueKey": "egypt_super_cup", "priorityOrder": 42, "countryCode": "EG", "expectedCountry": "Egypt", "competitionIds": {"5595"}, "nameAr": "كأس السوبر المصري", "nameEn": "Egyptian Super Cup", "aliases": ["egypt super cup", "كأس السوبر المصري"]},
    {"leagueKey": "egypt_league_cup", "priorityOrder": 43, "countryCode": "EG", "expectedCountry": "Egypt", "competitionIds": {"7808"}, "nameAr": "كأس رابطة الأندية المصرية", "nameEn": "Egyptian League Cup", "aliases": ["egypt league cup", "كأس الرابطة المصرية"]},
    {"leagueKey": "tunisian_ligue_1", "priorityOrder": 44, "countryCode": "TN", "expectedCountry": "Tunisia", "competitionIds": {"554"}, "nameAr": "الرابطة التونسية المحترفة", "nameEn": "Tunisian Ligue 1", "aliases": ["tunisian ligue 1", "الدوري التونسي"]},
    {"leagueKey": "coupe_de_tunisie", "priorityOrder": 45, "countryCode": "TN", "expectedCountry": "Tunisia", "competitionIds": {"5558"}, "nameAr": "كأس تونس", "nameEn": "Tunisian Cup", "aliases": ["coupe de tunisie", "كأس تونس"]},
    {"leagueKey": "tunisia_super_cup", "priorityOrder": 46, "countryCode": "TN", "expectedCountry": "Tunisia", "competitionIds": {"7203"}, "nameAr": "كأس السوبر التونسي", "nameEn": "Tunisian Super Cup", "aliases": ["tunisian super cup", "كأس السوبر التونسي"]},
    {"leagueKey": "algerian_ligue_1", "priorityOrder": 47, "countryCode": "DZ", "expectedCountry": "Algeria", "competitionIds": {"560"}, "nameAr": "الرابطة الجزائرية المحترفة", "nameEn": "Algerian Ligue 1", "aliases": ["algerian ligue 1", "الدوري الجزائري"]},
    {"leagueKey": "algerian_cup", "priorityOrder": 48, "countryCode": "DZ", "expectedCountry": "Algeria", "competitionIds": {"558"}, "nameAr": "كأس الجزائر", "nameEn": "Algerian Cup", "aliases": ["algerian cup", "كأس الجزائر"]},
    {"leagueKey": "algeria_super_cup", "priorityOrder": 49, "countryCode": "DZ", "expectedCountry": "Algeria", "competitionIds": {"6165"}, "nameAr": "كأس السوبر الجزائري", "nameEn": "Algerian Super Cup", "aliases": ["algerian super cup", "كأس السوبر الجزائري"]},
    {"leagueKey": "qatar_stars_league", "priorityOrder": 50, "countryCode": "QA", "expectedCountry": "Qatar", "competitionIds": {"408"}, "nameAr": "دوري نجوم قطر", "nameEn": "Qatar Stars League", "aliases": ["qatar stars league", "الدوري القطري"]},
    {"leagueKey": "qatar_amir_cup", "priorityOrder": 51, "countryCode": "QA", "expectedCountry": "Qatar", "competitionIds": {"6242"}, "nameAr": "كأس الأمير القطري", "nameEn": "Qatar Amir Cup", "aliases": ["qatar amir cup", "كأس الأمير القطري"]},
    {"leagueKey": "qatar_cup", "priorityOrder": 52, "countryCode": "QA", "expectedCountry": "Qatar", "competitionIds": {"5832"}, "nameAr": "كأس قطر", "nameEn": "Qatar Cup", "aliases": ["qatar cup", "كأس قطر"]},
    {"leagueKey": "uae_pro_league", "priorityOrder": 53, "countryCode": "AE", "expectedCountry": "UAE", "competitionIds": {"549"}, "nameAr": "دوري أدنوك الإماراتي", "nameEn": "UAE Pro League", "aliases": ["uae pro league", "الدوري الإماراتي"]},
    {"leagueKey": "uae_presidents_cup", "priorityOrder": 54, "countryCode": "AE", "expectedCountry": "UAE", "competitionIds": {"6346"}, "nameAr": "كأس رئيس الدولة الإماراتي", "nameEn": "UAE President's Cup", "aliases": ["uae presidents cup", "كأس رئيس الدولة الإماراتي"]},
    {"leagueKey": "uae_super_cup", "priorityOrder": 55, "countryCode": "AE", "expectedCountry": "UAE", "competitionIds": {"5447"}, "nameAr": "كأس السوبر الإماراتي", "nameEn": "UAE Super Cup", "aliases": ["uae super cup", "كأس السوبر الإماراتي"]},
    {"leagueKey": "arab_club_champions_cup", "priorityOrder": 56, "countryCode": "INT", "expectedCountry": "Asia", "competitionIds": {"6840"}, "nameAr": "كأس العرب للأندية الأبطال", "nameEn": "Arab Club Champions Cup", "aliases": ["arab club champions cup", "كأس العرب للأندية"]},
    {"leagueKey": "qatar_uae_super_cup", "priorityOrder": 57, "countryCode": "INT", "expectedCountry": "Asia", "competitionIds": {"8094"}, "nameAr": "كأس السوبر القطري الإماراتي", "nameEn": "Qatar-UAE Super Cup", "aliases": ["qatar uae super cup", "كأس السوبر القطري الإماراتي"]},
    {"leagueKey": "arabian_gulf_cup", "priorityOrder": 58, "countryCode": "INT", "expectedCountry": "Asia", "competitionIds": {"5452"}, "nameAr": "كأس الخليج العربي", "nameEn": "Arabian Gulf Cup", "aliases": ["arabian gulf cup", "كأس الخليج"]},
    {"leagueKey": "fifa_world_cup", "priorityOrder": 59, "countryCode": "INT", "expectedCountry": "International", "competitionIds": {"5930"}, "nameAr": "كأس العالم", "nameEn": "FIFA World Cup", "aliases": ["fifa world cup", "كأس العالم"]},
    {"leagueKey": "afcon", "priorityOrder": 60, "countryCode": "AF", "expectedCountry": "Africa", "competitionIds": {"167"}, "nameAr": "كأس أمم أفريقيا", "nameEn": "Africa Cup of Nations", "aliases": ["afcon", "africa cup of nations", "كأس أمم أفريقيا"]},
    {"leagueKey": "uefa_euro", "priorityOrder": 61, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"6316"}, "nameAr": "كأس أمم أوروبا (اليورو)", "nameEn": "UEFA Euro", "aliases": ["uefa euro", "كأس أمم أوروبا"]},
    {"leagueKey": "copa_america", "priorityOrder": 62, "countryCode": "INT", "expectedCountry": "South America", "competitionIds": {"595"}, "nameAr": "كوبا أمريكا", "nameEn": "Copa America", "aliases": ["copa america", "كوبا أمريكا"]},
    {"leagueKey": "fifa_arab_cup", "priorityOrder": 63, "countryCode": "INT", "expectedCountry": "International", "competitionIds": {"7674"}, "nameAr": "كأس العرب للمنتخبات", "nameEn": "FIFA Arab Cup", "aliases": ["fifa arab cup", "arab cup", "كأس العرب للمنتخبات"]},
    {"leagueKey": "asian_cup", "priorityOrder": 64, "countryCode": "AS", "expectedCountry": "Asia", "competitionIds": {"6196"}, "nameAr": "كأس آسيا", "nameEn": "AFC Asian Cup", "aliases": ["afc asian cup", "asian cup", "كأس آسيا"]},
    {"leagueKey": "uefa_nations_league", "priorityOrder": 65, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"7016"}, "nameAr": "دوري الأمم الأوروبية", "nameEn": "UEFA Nations League", "aliases": ["uefa nations league", "دوري الأمم الأوروبية"]},
    {"leagueKey": "afcon_qualifiers", "priorityOrder": 66, "countryCode": "AF", "expectedCountry": "Africa", "competitionIds": {"588"}, "nameAr": "تصفيات كأس إفريقيا", "nameEn": "AFCON Qualifiers", "aliases": ["afcon qualifiers", "تصفيات كأس إفريقيا"]},
    {"leagueKey": "euro_qualifiers", "priorityOrder": 67, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": {"6071"}, "nameAr": "تصفيات كأس أوروبا", "nameEn": "Euro Qualifiers", "aliases": ["euro qualifiers", "تصفيات كأس أوروبا"]},
    {"leagueKey": "asian_cup_qualifiers", "priorityOrder": 68, "countryCode": "AS", "expectedCountry": "Asia", "competitionIds": {"5472"}, "nameAr": "تصفيات كأس آسيا", "nameEn": "Asian Cup Qualifiers", "aliases": ["asian cup qualifiers", "تصفيات كأس آسيا"]},
    {"leagueKey": "conmebol_qualifiers", "priorityOrder": 69, "countryCode": "INT", "expectedCountry": "South America", "competitionIds": {"613"}, "nameAr": "تصفيات أمريكا الجنوبية لكأس العالم", "nameEn": "CONMEBOL WC Qualifiers", "aliases": ["conmebol qualifiers", "world cup qualification conmebol", "تصفيات أمريكا الجنوبية", "تصفيات أمريكا الجنوبية لكأس العالم"]},
    {"leagueKey": "caf_wc_qualifiers", "priorityOrder": 70, "countryCode": "AF", "expectedCountry": "Africa", "competitionIds": {"645"}, "nameAr": "تصفيات أفريقيا لكأس العالم", "nameEn": "CAF WC Qualifiers", "aliases": ["caf wc qualifiers", "تصفيات أفريقيا لكأس العالم"]},
    {"leagueKey": "concacaf_wc_qualifiers", "priorityOrder": 71, "countryCode": "INT", "expectedCountry": "North America", "competitionIds": {"611"}, "nameAr": "تصفيات كونكاكاف لكأس العالم", "nameEn": "CONCACAF WC Qualifiers", "aliases": ["concacaf wc qualifiers"]},
    {"leagueKey": "international_friendlies", "priorityOrder": 72, "countryCode": "INT", "expectedCountry": "International", "competitionIds": {"570"}, "nameAr": "مباريات المنتخبات الودية", "nameEn": "International Friendlies", "aliases": ["international friendlies", "مباريات المنتخبات الودية"]},
    {"leagueKey": "scottish_premiership", "priorityOrder": 73, "countryCode": "GB", "expectedCountry": "Scotland", "competitionIds": {"61"}, "nameAr": "الدوري الاسكتلندي", "nameEn": "Scottish Premiership", "aliases": ["scottish premiership", "الدوري الاسكتلندي"]},
    {"leagueKey": "scottish_cup", "priorityOrder": 74, "countryCode": "GB", "expectedCountry": "Scotland", "competitionIds": {"63"}, "nameAr": "كأس اسكتلندا", "nameEn": "Scottish Cup", "aliases": ["scottish cup", "كأس اسكتلندا"]},
    {"leagueKey": "scottish_league_cup", "priorityOrder": 75, "countryCode": "GB", "expectedCountry": "Scotland", "competitionIds": {"64"}, "nameAr": "كأس الرابطة الاسكتلندية", "nameEn": "Scottish League Cup", "aliases": ["scottish league cup"]},
    {"leagueKey": "belgian_pro_league", "priorityOrder": 76, "countryCode": "BE", "expectedCountry": "Belgium", "competitionIds": {"98"}, "nameAr": "الدوري البلجيكي", "nameEn": "Belgian Pro League", "aliases": ["belgian pro league", "jupiler pro league", "الدوري البلجيكي"]},
    {"leagueKey": "belgian_cup", "priorityOrder": 77, "countryCode": "BE", "expectedCountry": "Belgium", "competitionIds": {"100"}, "nameAr": "كأس بلجيكا", "nameEn": "Belgian Cup", "aliases": ["belgian cup", "كأس بلجيكا"]},
    {"leagueKey": "belgian_super_cup", "priorityOrder": 78, "countryCode": "BE", "expectedCountry": "Belgium", "competitionIds": {"6152"}, "nameAr": "كأس السوبر البلجيكي", "nameEn": "Belgian Super Cup", "aliases": ["belgian super cup"]},
    {"leagueKey": "turkish_super_lig", "priorityOrder": 79, "countryCode": "TR", "expectedCountry": "Turkiye", "competitionIds": {"78"}, "nameAr": "الدوري التركي", "nameEn": "Turkish Super Lig", "aliases": ["turkish super lig", "super lig", "الدوري التركي"]},
    {"leagueKey": "turkish_cup", "priorityOrder": 80, "countryCode": "TR", "expectedCountry": "Turkiye", "competitionIds": {"80"}, "nameAr": "كأس تركيا", "nameEn": "Turkish Cup", "aliases": ["turkish cup", "كأس تركيا"]},
    {"leagueKey": "turkish_super_cup", "priorityOrder": 81, "countryCode": "TR", "expectedCountry": "Turkiye", "competitionIds": {"82"}, "nameAr": "كأس السوبر التركي", "nameEn": "Turkish Super Cup", "aliases": ["turkish super cup"]},
    {"leagueKey": "copa_libertadores", "priorityOrder": 82, "countryCode": "INT", "expectedCountry": "South America", "competitionIds": {"102"}, "nameAr": "كأس ليبرتادوريس", "nameEn": "Copa Libertadores", "aliases": ["copa libertadores", "كأس ليبرتادوريس"]},
    {"leagueKey": "concacaf_champions_cup", "priorityOrder": 83, "countryCode": "INT", "expectedCountry": "North America", "competitionIds": {"171"}, "nameAr": "دوري أبطال كونكاكاف", "nameEn": "CONCACAF Champions Cup", "aliases": ["concacaf champions cup"]},
    {"leagueKey": "argentina_primera", "priorityOrder": 84, "countryCode": "AR", "expectedCountry": "Argentina", "competitionIds": {"72"}, "nameAr": "الدوري الأرجنتيني", "nameEn": "Argentine Primera Division", "aliases": ["argentine primera division", "الدوري الأرجنتيني"]},
    {"leagueKey": "copa_argentina", "priorityOrder": 85, "countryCode": "AR", "expectedCountry": "Argentina", "competitionIds": {"640"}, "nameAr": "كأس الأرجنتين", "nameEn": "Copa Argentina", "aliases": ["copa argentina", "كأس الأرجنتين"]},
    {"leagueKey": "brazil_serie_a", "priorityOrder": 86, "countryCode": "BR", "expectedCountry": "Brazil", "competitionIds": {"113"}, "nameAr": "الدوري البرازيلي", "nameEn": "Brasileiro Serie A", "aliases": ["brasileiro serie a", "brasileirao", "الدوري البرازيلي"]},
    {"leagueKey": "copa_do_brasil", "priorityOrder": 87, "countryCode": "BR", "expectedCountry": "Brazil", "competitionIds": {"115"}, "nameAr": "كأس البرازيل", "nameEn": "Copa do Brasil", "aliases": ["copa do brasil", "كأس البرازيل"]},
    {"leagueKey": "mls", "priorityOrder": 88, "countryCode": "US", "expectedCountry": "USA", "competitionIds": {"104"}, "nameAr": "الدوري الأمريكي", "nameEn": "Major League Soccer", "aliases": ["major league soccer", "mls", "الدوري الأمريكي"]},
    {"leagueKey": "us_open_cup", "priorityOrder": 89, "countryCode": "US", "expectedCountry": "USA", "competitionIds": {"348"}, "nameAr": "كأس الولايات المتحدة", "nameEn": "US Open Cup", "aliases": ["us open cup", "كأس الولايات المتحدة"]},
    {"leagueKey": "swiss_super_league", "priorityOrder": 90, "countryCode": "CH", "expectedCountry": "Switzerland", "competitionIds": {"95"}, "nameAr": "الدوري السويسري", "nameEn": "Swiss Super League", "aliases": ["swiss super league", "credit suisse super league", "الدوري السويسري"]},
    {"leagueKey": "swiss_cup", "priorityOrder": 91, "countryCode": "CH", "expectedCountry": "Switzerland", "competitionIds": {"97"}, "nameAr": "كأس سويسرا", "nameEn": "Swiss Cup", "aliases": ["swiss cup", "schweizer pokal", "كأس سويسرا"]},
    {"leagueKey": "greek_super_league", "priorityOrder": 92, "countryCode": "GR", "expectedCountry": "Greece", "competitionIds": {"84"}, "nameAr": "الدوري اليوناني", "nameEn": "Greek Super League", "aliases": ["greek super league", "super league greece", "الدوري اليوناني"]},
    {"leagueKey": "greek_cup", "priorityOrder": 93, "countryCode": "GR", "expectedCountry": "Greece", "competitionIds": {"87"}, "nameAr": "كأس اليونان", "nameEn": "Greek Cup", "aliases": ["greek cup", "greece cup", "كأس اليونان"]},
    {"leagueKey": "uefa_wc_qualifiers", "priorityOrder": 94, "countryCode": "EU", "expectedCountry": "Europe", "competitionIds": set(), "nameAr": "تصفيات أوروبا لكأس العالم", "nameEn": "UEFA WC Qualifiers", "aliases": ["uefa wc qualification", "world cup qualification uefa", "تصفيات أوروبا المؤهلة لكأس العالم"]},
    {"leagueKey": "afc_wc_qualifiers", "priorityOrder": 95, "countryCode": "AS", "expectedCountry": "Asia", "competitionIds": {"6977"}, "nameAr": "تصفيات آسيا لكأس العالم", "nameEn": "AFC WC Qualifiers", "aliases": ["afc wc qualification", "world cup qualification afc", "تصفيات آسيا المؤهلة لكأس العالم"]},
]

STALE_LIVE_MAX_MS = 165 * 60 * 1000

# All leagues/tournaments eligible for live 365Scores standings tables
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
    "egyptian_premier_league",
    "tunisian_ligue_1",
    "algerian_ligue_1",
    "qatar_stars_league",
    "uae_pro_league",
    "uefa_champions_league",
    "uefa_europa_league",
    "uefa_conference_league",
    "caf_champions_league",
    "caf_confederation_cup",
    "afc_champions_league_elite",
    "afc_champions_league_two",
    "turkish_super_lig",
    "belgian_pro_league",
    "scottish_premiership",
    "swiss_super_league",
    "greek_super_league",
    "uefa_wc_qualifiers",
    "afc_wc_qualifiers",
    "conmebol_qualifiers",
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


def _matches_expected_country(entry: Dict[str, Any], country_name: Optional[str]) -> bool:
    expected = str(entry.get("expectedCountry") or "").strip().lower()
    if not expected or not country_name:
        return True
    actual = str(country_name).strip().lower()
    aliases = {
        "uae": {"uae", "united arab emirates", "الإمارات", "الامارات"},
        "turkiye": {"turkiye", "turkey", "تركيا"},
        "usa": {"usa", "united states", "الولايات المتحدة"},
        "england": {"england", "إنجلترا", "انجلترا"},
        "spain": {"spain", "إسبانيا", "اسبانيا"},
        "italy": {"italy", "إيطاليا", "ايطاليا"},
        "germany": {"germany", "ألمانيا", "المانيا"},
        "france": {"france", "فرنسا"},
        "morocco": {"morocco", "المغرب"},
        "saudi arabia": {"saudi arabia", "السعودية"},
        "egypt": {"egypt", "مصر"},
        "tunisia": {"tunisia", "تونس"},
        "algeria": {"algeria", "الجزائر"},
        "qatar": {"qatar", "قطر"},
        "scotland": {"scotland", "اسكتلندا"},
        "belgium": {"belgium", "بلجيكا"},
        "netherlands": {"netherlands", "هولندا"},
        "portugal": {"portugal", "البرتغال"},
        "argentina": {"argentina", "الأرجنتين", "الارجنتين"},
        "brazil": {"brazil", "البرازيل"},
    }
    if actual == expected:
        return True
    if expected in aliases and actual in aliases[expected]:
        return True
    # Only reject when both look like English country names and disagree
    if actual.isascii() and expected.isascii():
        return actual == expected
    return True


def resolve_league(raw_name: str, competition_id: Optional[str] = None, country_name: Optional[str] = None) -> Optional[Dict[str, Any]]:
    if competition_id is not None:
        cid_str = str(competition_id).strip()
        if cid_str in COMP_ID_LOOKUP:
            entry = COMP_ID_LOOKUP[cid_str]
            return entry if _matches_expected_country(entry, country_name) else None
        # Strict: explicit unknown competitionId must NOT fall back to fuzzy alias matching
        return None
    if not raw_name:
        return None
    norm = normalize_text(raw_name)
    matched = ALIAS_LOOKUP.get(norm)
    if not matched:
        return None
    if matched["leagueKey"] == "premier_league":
        if any(kw in norm for kw in FOREIGN_PREMIER_KEYWORDS):
            return None
    return matched if _matches_expected_country(matched, country_name) else None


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


def map_365scores_status(game: Dict[str, Any], epoch_ms: Optional[int] = None) -> Tuple[str, Optional[str]]:
    status_group = game.get("statusGroup")
    short_status = str(game.get("shortStatusText") or "").strip().upper()
    if status_group == 4 or short_status in ("FT", "ENDED", "AET", "PEN", "FINAL"):
        return "FINISHED", None
    if status_group == 3:
        now_ms = int(time.time() * 1000)
        if epoch_ms and (now_ms - epoch_ms) > STALE_LIVE_MAX_MS:
            return "FINISHED", None
        if "HT" in short_status or "شوط" in str(game.get("shortStatusText") or ""):
            return "LIVE", "HT"
        raw_min = game.get("gameTimeDisplay") or game.get("shortStatusText")
        minute = strip_forbidden(str(raw_min)) if raw_min else None
        return "LIVE", minute or None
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
        countries_en = {c["id"]: c for c in payload_en.get("countries", []) if isinstance(c, dict) and "id" in c}
        country_name_en = (countries_en.get(comp_en.get("countryId")) or countries.get(comp_ar.get("countryId")) or {}).get("name")
        league = resolve_league(
            comp_en.get("name", "") or comp_ar.get("name", ""),
            str(comp_id) if comp_id else None,
            country_name=country_name_en,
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

        status, minute_val = map_365scores_status(game, epoch_ms)
        home_score = None if status == "UPCOMING" else parse_score(home_ar.get("score"))
        away_score = None if status == "UPCOMING" else parse_score(away_ar.get("score"))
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

    table_groups = [s for s in standings_ar if isinstance(s, dict) and s.get("rows") and str(s.get("competitionId")) == str(comp_id)]
    if not table_groups:
        table_groups = [standings_ar[0]]
    en_by_comp: Dict[Any, str] = {}
    for st_en in standings_en:
        if not isinstance(st_en, dict):
            continue
        for r in (st_en.get("rows") or []):
            if isinstance(r, dict):
                c = r.get("competitor") or {}
                if c.get("id") and c.get("name"):
                    en_by_comp[c.get("id")] = c.get("name")

    has_multiple = len(table_groups) > 1
    rows: List[Dict[str, Any]] = []
    for st_obj in table_groups:
        grp_map = {g.get("num"): strip_forbidden(g.get("name") or "") for g in (st_obj.get("groups") or []) if isinstance(g, dict)}
        default_grp = strip_forbidden(st_obj.get("displayName") or st_obj.get("name") or "") if has_multiple else None
        for raw in (st_obj.get("rows") or []):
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
            grp_label = grp_map.get(raw.get("groupNum")) or (default_grp or None)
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
                    "groupName": grp_label,
                }
            )

    if not rows:
        return None
    season_num = standings_ar[0].get("seasonNum")
    season_label = f"{season_num}/{season_num + 1}" if isinstance(season_num, int) and season_num > 2000 else "2026/2027"
    return {
        "leagueKey": league_key,
        "season": season_label,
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
    parser = argparse.ArgumentParser(description="OEFoot fixtures & standings collector (8-day / 46-league / 10-source)")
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
