#!/usr/bin/env python3
"""
OELive Background Fixtures Collector
------------------------------------
Fetches clean match metadata ONLY (full team names, scores, kickoff time 24h,
status, live minute, league key, club/league logos, country code & flag URL)
for the 32 supported leagues within the 7-day Africa/Casablanca rolling window:
  Yesterday (-1), Today (0), and the next 5 days (+1 .. +5).

Source priority:
  1. 365Scores JSON API (primary) — Arabic + English full names, logos & live states
  2. Btolat (fallback) — HTML/JSON match cards
  3. Filgoal (fallback) — HTML/JSON match cards

Strictly strips broadcast channels, commentators, ads, donation links,
and banned source branding from text fields before writing clean fixtures.json.
Preserves the previous valid fixtures.json when no valid matches can be fetched.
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
from typing import Any, Dict, List, Optional, Tuple
from urllib.error import URLError
from urllib.request import Request, urlopen
from zoneinfo import ZoneInfo

CASABLANCA_TZ = ZoneInfo("Africa/Casablanca")
PRIMARY_TIMEOUT_SECONDS = 12
FALLBACK_TIMEOUT_SECONDS = 10
REQUEST_TIMEOUT_SECONDS = PRIMARY_TIMEOUT_SECONDS

# Strict catalog of 32 leagues (priorityOrder 1 -> 32).
# Leagues 1..24 are always visible; 25..32 are conditional (shown in UI when count > 0).
LEAGUE_CATALOG: List[Dict[str, Any]] = [
    {
        "leagueKey": "botola_pro",
        "priorityOrder": 1,
        "countryCode": "MA",
        "nameAr": "البطولة الاحترافية المغربية",
        "nameEn": "Botola Pro",
        "aliases": [
            "botola pro", "botola", "moroccan botola", "championnat du maroc",
            "البطولة المغربية", "الدوري المغربي", "البطولة الاحترافية", "البطولة الاحترافية المغربية",
        ],
    },
    {
        "leagueKey": "moroccan_throne_cup",
        "priorityOrder": 2,
        "countryCode": "MA",
        "nameAr": "كأس العرش المغربية",
        "nameEn": "Moroccan Throne Cup",
        "aliases": [
            "moroccan throne cup", "throne cup", "coupe du trone", "coupe du trône",
            "كأس العرش", "كأس العرش المغربية",
        ],
    },
    {
        "leagueKey": "caf_champions_league",
        "priorityOrder": 3,
        "countryCode": "AF",
        "nameAr": "دوري أبطال أفريقيا",
        "nameEn": "CAF Champions League",
        "aliases": [
            "caf champions league", "caf cl", "ligue des champions caf",
            "دوري أبطال أفريقيا", "دوري ابطال افريقيا",
        ],
    },
    {
        "leagueKey": "caf_confederation_cup",
        "priorityOrder": 4,
        "countryCode": "AF",
        "nameAr": "كأس الكونفدرالية الأفريقي",
        "nameEn": "CAF Confederation Cup",
        "aliases": [
            "caf confederation cup", "confederation cup", "coupe de la confederation",
            "كأس الكونفدرالية", "الكونفدرالية الأفريقية", "كأس الكونفدرالية الأفريقي",
        ],
    },
    {
        "leagueKey": "afc_champions_league_elite",
        "priorityOrder": 5,
        "countryCode": "AS",
        "nameAr": "دوري أبطال آسيا للنخبة",
        "nameEn": "AFC Champions League Elite",
        "aliases": [
            "afc champions league elite", "acl elite", "afc champions league 1",
            "دوري أبطال آسيا 1", "دوري أبطال آسيا للنخبة", "دوري ابطال اسيا للنخبة",
        ],
    },
    {
        "leagueKey": "afc_champions_league_two",
        "priorityOrder": 6,
        "countryCode": "AS",
        "nameAr": "دوري أبطال آسيا 2",
        "nameEn": "AFC Champions League Two",
        "aliases": [
            "afc champions league two", "acl two", "afc champions league 2",
            "دوري أبطال آسيا 2", "دوري ابطال اسيا 2",
        ],
    },
    {
        "leagueKey": "uefa_champions_league",
        "priorityOrder": 7,
        "countryCode": "EU",
        "nameAr": "دوري أبطال أوروبا",
        "nameEn": "UEFA Champions League",
        "aliases": [
            "uefa champions league", "champions league", "ucl", "ligue des champions",
            "دوري أبطال أوروبا", "دوري ابطال اوروبا",
        ],
    },
    {
        "leagueKey": "uefa_europa_league",
        "priorityOrder": 8,
        "countryCode": "EU",
        "nameAr": "الدوري الأوروبي",
        "nameEn": "UEFA Europa League",
        "aliases": [
            "uefa europa league", "europa league", "uel", "ligue europa",
            "الدوري الأوروبي", "الدوري الاوروبي",
        ],
    },
    {
        "leagueKey": "uefa_conference_league",
        "priorityOrder": 9,
        "countryCode": "EU",
        "nameAr": "دوري المؤتمر الأوروبي",
        "nameEn": "UEFA Conference League",
        "aliases": [
            "uefa conference league", "europa conference league", "uecl", "ligue conference",
            "دوري المؤتمر الأوروبي", "دوري المؤتمر الاوروبي",
        ],
    },
    {
        "leagueKey": "premier_league",
        "priorityOrder": 10,
        "countryCode": "GB",
        "nameAr": "الدوري الإنجليزي الممتاز",
        "nameEn": "Premier League",
        "aliases": [
            "premier league", "english premier league", "epl",
            "الدوري الإنجليزي", "الدوري الانجليزي", "الدوري الإنجليزي الممتاز", "البريميرليج",
        ],
    },
    {
        "leagueKey": "la_liga",
        "priorityOrder": 11,
        "countryCode": "ES",
        "nameAr": "الدوري الإسباني",
        "nameEn": "La Liga",
        "aliases": [
            "la liga", "laliga", "primera division",
            "الدوري الإسباني", "الدوري الاسباني", "لاليجا",
        ],
    },
    {
        "leagueKey": "serie_a",
        "priorityOrder": 12,
        "countryCode": "IT",
        "nameAr": "الدوري الإيطالي",
        "nameEn": "Serie A",
        "aliases": [
            "serie a", "italian serie a",
            "الدوري الإيطالي", "الدوري الايطالي", "الكالتشيو",
        ],
    },
    {
        "leagueKey": "bundesliga",
        "priorityOrder": 13,
        "countryCode": "DE",
        "nameAr": "الدوري الألماني",
        "nameEn": "Bundesliga",
        "aliases": [
            "bundesliga", "german bundesliga",
            "الدوري الألماني", "الدوري الالماني", "البوندسليغا",
        ],
    },
    {
        "leagueKey": "ligue_1",
        "priorityOrder": 14,
        "countryCode": "FR",
        "nameAr": "الدوري الفرنسي",
        "nameEn": "Ligue 1",
        "aliases": [
            "ligue 1", "french ligue 1", "ligue 1 mcdonalds", "الدوري الفرنسي",
        ],
    },
    {
        "leagueKey": "eredivisie",
        "priorityOrder": 15,
        "countryCode": "NL",
        "nameAr": "الدوري الهولندي",
        "nameEn": "Eredivisie",
        "aliases": ["eredivisie", "dutch eredivisie", "الدوري الهولندي"],
    },
    {
        "leagueKey": "primeira_liga",
        "priorityOrder": 16,
        "countryCode": "PT",
        "nameAr": "الدوري البرتغالي",
        "nameEn": "Primeira Liga",
        "aliases": ["primeira liga", "liga portugal", "الدوري البرتغالي"],
    },
    {
        "leagueKey": "fa_cup",
        "priorityOrder": 17,
        "countryCode": "GB",
        "nameAr": "كأس الاتحاد الإنجليزي",
        "nameEn": "FA Cup",
        "aliases": [
            "fa cup", "english fa cup", "كأس الاتحاد الإنجليزي", "كاس الاتحاد الانجليزي",
        ],
    },
    {
        "leagueKey": "efl_cup",
        "priorityOrder": 18,
        "countryCode": "GB",
        "nameAr": "كأس الرابطة الإنجليزية",
        "nameEn": "EFL Cup",
        "aliases": [
            "efl cup", "carabao cup", "league cup",
            "كأس الرابطة الإنجليزية", "كأس كاراباو", "كاس الرابطة الانجليزية",
        ],
    },
    {
        "leagueKey": "copa_del_rey",
        "priorityOrder": 19,
        "countryCode": "ES",
        "nameAr": "كأس ملك إسبانيا",
        "nameEn": "Copa del Rey",
        "aliases": [
            "copa del rey", "coupe du roi", "كأس ملك إسبانيا", "كاس ملك اسبانيا",
        ],
    },
    {
        "leagueKey": "coppa_italia",
        "priorityOrder": 20,
        "countryCode": "IT",
        "nameAr": "كأس إيطاليا",
        "nameEn": "Coppa Italia",
        "aliases": [
            "coppa italia", "coupe d'italie", "كأس إيطاليا", "كاس ايطاليا",
        ],
    },
    {
        "leagueKey": "dfb_pokal",
        "priorityOrder": 21,
        "countryCode": "DE",
        "nameAr": "كأس ألمانيا",
        "nameEn": "DFB-Pokal",
        "aliases": [
            "dfb-pokal", "dfb pokal", "german cup", "coupe d'allemagne",
            "كأس ألمانيا", "كاس المانيا",
        ],
    },
    {
        "leagueKey": "coupe_de_france",
        "priorityOrder": 22,
        "countryCode": "FR",
        "nameAr": "كأس فرنسا",
        "nameEn": "Coupe de France",
        "aliases": ["coupe de france", "french cup", "كأس فرنسا", "كاس فرنسا"],
    },
    {
        "leagueKey": "knvb_cup",
        "priorityOrder": 23,
        "countryCode": "NL",
        "nameAr": "كأس هولندا",
        "nameEn": "KNVB Cup",
        "aliases": ["knvb cup", "knvb beker", "dutch cup", "كأس هولندا", "كاس هولندا"],
    },
    {
        "leagueKey": "taca_de_portugal",
        "priorityOrder": 24,
        "countryCode": "PT",
        "nameAr": "كأس البرتغال",
        "nameEn": "Taca de Portugal",
        "aliases": [
            "taca de portugal", "taça de portugal", "portuguese cup",
            "coupe du portugal", "كأس البرتغال", "كاس البرتغال",
        ],
    },
    # --- Conditional Regional & International Leagues (25..32) ---
    {
        "leagueKey": "saudi_pro_league",
        "priorityOrder": 25,
        "countryCode": "SA",
        "nameAr": "الدوري السعودي",
        "nameEn": "Saudi Pro League",
        "aliases": [
            "saudi pro league", "roshn saudi league", "spl",
            "championnat d'arabie saoudite",
            "الدوري السعودي", "دوري روشن السعودي", "الدوري السعودي للمحترفين",
        ],
    },
    {
        "leagueKey": "afcon_qualifiers",
        "priorityOrder": 26,
        "countryCode": "AF",
        "nameAr": "تصفيات كأس إفريقيا",
        "nameEn": "AFCON Qualifiers",
        "aliases": [
            "afcon qualifiers", "africa cup of nations qualification",
            "qualifications can", "elim can",
            "تصفيات كأس إفريقيا", "تصفيات كأس أمم إفريقيا", "تصفيات امم افريقيا",
        ],
    },
    {
        "leagueKey": "euro_qualifiers",
        "priorityOrder": 27,
        "countryCode": "EU",
        "nameAr": "تصفيات كأس أوروبا",
        "nameEn": "Euro Qualifiers",
        "aliases": [
            "euro qualifiers", "uefa euro qualification",
            "qualifications euro", "elim euro",
            "تصفيات كأس أوروبا", "تصفيات اليورو", "تصفيات أمم أوروبا",
        ],
    },
    {
        "leagueKey": "asian_cup_qualifiers",
        "priorityOrder": 28,
        "countryCode": "AS",
        "nameAr": "تصفيات كأس آسيا",
        "nameEn": "Asian Cup Qualifiers",
        "aliases": [
            "asian cup qualifiers", "afc asian cup qualification",
            "qualifications coupe d'asie", "تصفيات كأس آسيا", "تصفيات امم اسيا",
        ],
    },
    {
        "leagueKey": "conmebol_qualifiers",
        "priorityOrder": 29,
        "countryCode": "INT",
        "nameAr": "تصفيات أمريكا الجنوبية",
        "nameEn": "CONMEBOL Qualifiers",
        "aliases": [
            "conmebol qualifiers", "south america qualifiers",
            "world cup qualification conmebol", "qualifications amerique du sud",
            "تصفيات أمريكا الجنوبية", "تصفيات امريكا الجنوبية",
        ],
    },
    {
        "leagueKey": "world_cup_qualifiers",
        "priorityOrder": 30,
        "countryCode": "INT",
        "nameAr": "تصفيات كأس العالم",
        "nameEn": "FIFA World Cup Qualifiers",
        "aliases": [
            "fifa world cup qualifiers", "world cup qualifiers", "world cup qualification",
            "qualifications coupe du monde", "تصفيات كأس العالم", "تصفيات كاس العالم",
        ],
    },
    {
        "leagueKey": "uefa_nations_league",
        "priorityOrder": 31,
        "countryCode": "EU",
        "nameAr": "دوري الأمم الأوروبية",
        "nameEn": "UEFA Nations League",
        "aliases": [
            "uefa nations league", "nations league", "ligue des nations",
            "دوري الأمم الأوروبية", "دوري الامم الاوروبية",
        ],
    },
    {
        "leagueKey": "international_friendlies",
        "priorityOrder": 32,
        "countryCode": "INT",
        "nameAr": "مباريات المنتخبات الودية",
        "nameEn": "International Friendlies",
        "aliases": [
            "international friendlies", "international friendly",
            "matchs amicaux", "amicaux internationaux",
            "مباريات المنتخبات الودية", "مباريات ودية دولية", "وديات المنتخبات",
        ],
    },
]

FORBIDDEN_TEXT_PATTERN = re.compile(
    r"(?i)(jdwel|jdwal|btolat|filgoal|365scores|oefoot|https?://\S+|@\S+|donate|patreon|ko-fi|buymeacoffee|commentator|broadcaster|channel)"
)
BANNED_IMAGE_HOST_PATTERN = re.compile(r"(?i)(jdwel|jdwal|oefoot)")
STATUS_SORT_ORDER = {"LIVE": 0, "UPCOMING": 1, "FINISHED": 2}
WINDOW_OFFSETS = (-1, 0, 1, 2, 3, 4, 5)
USER_AGENT = "Mozilla/5.0 (compatible; OELiveCollector/2.0)"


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
    if len(code) == 2 and code.isascii() and code.isalpha():
        return f"https://flagcdn.com/w80/{code}.png"
    return None


def build_alias_lookup() -> Dict[str, Dict[str, Any]]:
    lookup: Dict[str, Dict[str, Any]] = {}
    for entry in LEAGUE_CATALOG:
        lookup[normalize_text(entry["leagueKey"])] = entry
        lookup[normalize_text(entry["nameAr"])] = entry
        lookup[normalize_text(entry["nameEn"])] = entry
        for alias in entry["aliases"]:
            lookup[normalize_text(alias)] = entry
    return lookup


ALIAS_LOOKUP = build_alias_lookup()


def resolve_league(raw_name: str) -> Optional[Dict[str, Any]]:
    if not raw_name:
        return None
    return ALIAS_LOOKUP.get(normalize_text(raw_name))


def casablanca_window_dates() -> List[Tuple[int, str]]:
    today = datetime.now(CASABLANCA_TZ).date()
    return [(offset, (today + timedelta(days=offset)).isoformat()) for offset in WINDOW_OFFSETS]


def http_get_text(
    url: str,
    accept: str = "application/json,text/html,*/*",
    timeout_seconds: int = REQUEST_TIMEOUT_SECONDS,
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


def parse_score(value: Any) -> Optional[int]:
    if isinstance(value, bool) or value is None:
        return None
    if isinstance(value, (int, float)):
        return int(value) if value >= 0 else None
    text = str(value).strip()
    if text.isdigit():
        return int(text)
    return None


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
    return sanitize_image_url(comp.get("imageVersion") if isinstance(comp.get("imageVersion"), str) else None)


def extract_365scores_league_logo(comp_id: Any) -> Optional[str]:
    if isinstance(comp_id, int) and comp_id > 0:
        return sanitize_image_url(
            f"https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco/v1/Competitions/{comp_id}"
        )
    return None


def fetch_365scores_adapter(target_date: str, day_offset: int) -> List[Dict[str, Any]]:
    """Primary adapter: 365Scores JSON (AR + EN full names, club/league logos, live states)."""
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

    # Fetch Arabic & English feeds concurrently so both languages receive FULL team names.
    with ThreadPoolExecutor(max_workers=2) as pool:
        ar_future = pool.submit(http_get_json, ar_url, PRIMARY_TIMEOUT_SECONDS)
        en_future = pool.submit(http_get_json, en_url, PRIMARY_TIMEOUT_SECONDS)
        try:
            payload_ar = ar_future.result(timeout=PRIMARY_TIMEOUT_SECONDS + 2)
        except FuturesTimeoutError:
            payload_ar = None
        try:
            payload_en = en_future.result(timeout=PRIMARY_TIMEOUT_SECONDS + 2) or {}
        except FuturesTimeoutError:
            payload_en = {}
    if not payload_ar:
        return []
    en_games: Dict[Any, Dict[str, Any]] = {
        g.get("id"): g for g in payload_en.get("games", []) if isinstance(g, dict) and "id" in g
    }

    competitions_ar = {
        c["id"]: c for c in payload_ar.get("competitions", []) if isinstance(c, dict) and "id" in c
    }
    competitions_en = {
        c["id"]: c for c in payload_en.get("competitions", []) if isinstance(c, dict) and "id" in c
    }
    countries = {
        c["id"]: c for c in payload_ar.get("countries", []) if isinstance(c, dict) and "id" in c
    }

    items: List[Dict[str, Any]] = []
    for game in payload_ar.get("games", []):
        if not isinstance(game, dict):
            continue
        comp_id = game.get("competitionId")
        comp_ar = competitions_ar.get(comp_id, {})
        comp_en = competitions_en.get(comp_id, {})
        league = resolve_league(comp_ar.get("name", "")) or resolve_league(comp_en.get("name", ""))
        if not league:
            continue

        start_raw = game.get("startTime")
        kickoff_24 = "00:00"
        if isinstance(start_raw, str):
            try:
                parsed_dt = datetime.fromisoformat(start_raw.replace("Z", "+00:00")).astimezone(CASABLANCA_TZ)
                if parsed_dt.date().isoformat() != target_date:
                    continue
                kickoff_24 = parsed_dt.strftime("%H:%M")
            except ValueError:
                pass

        home_ar = game.get("homeCompetitor") or {}
        away_ar = game.get("awayCompetitor") or {}
        game_en = en_games.get(game.get("id"), {})
        home_en = game_en.get("homeCompetitor") or {}
        away_en = game_en.get("awayCompetitor") or {}

        # Always prefer full team names (never short symbolic codes unless full name is absent).
        home_name_ar = strip_forbidden(home_ar.get("name") or home_en.get("name") or "")
        away_name_ar = strip_forbidden(away_ar.get("name") or away_en.get("name") or "")
        home_name_en = strip_forbidden(home_en.get("name") or home_ar.get("longName") or home_ar.get("name") or "")
        away_name_en = strip_forbidden(away_en.get("name") or away_ar.get("longName") or away_ar.get("name") or "")
        if not home_name_ar or not away_name_ar:
            continue
        # Guard against rare 2-3 char uppercase abbreviations when a fuller name exists
        if len(home_name_en) <= 3 and home_ar.get("name") and len(str(home_ar.get("name")).strip()) > 3:
            home_name_en = strip_forbidden(home_ar.get("longName") or home_name_ar)
        if len(away_name_en) <= 3 and away_ar.get("name") and len(str(away_ar.get("name")).strip()) > 3:
            away_name_en = strip_forbidden(away_ar.get("longName") or away_name_ar)

        status, minute_val = map_365scores_status(game)
        home_score = parse_score(home_ar.get("score"))
        away_score = parse_score(away_ar.get("score"))

        country_obj = countries.get(comp_ar.get("countryId"), {})
        iso_code = str(country_obj.get("isoName") or league["countryCode"]).strip().upper()
        if len(iso_code) not in (2, 3):
            iso_code = league["countryCode"]

        items.append(
            {
                "id": make_match_id(league["leagueKey"], target_date, home_name_en, away_name_en),
                "leagueKey": league["leagueKey"],
                "leagueLogoUrl": extract_365scores_league_logo(comp_id),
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
                "date": target_date,
                "dayOffset": day_offset,
                "status": status,
                "minute": minute_val,
            }
        )
    return items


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


def fetch_btolat_fallback(target_date: str, day_offset: int) -> List[Dict[str, Any]]:
    """Fallback adapter 1: Btolat match schedule page parser (metadata only)."""
    url = f"https://www.btolat.com/matches?date={target_date}"
    body = http_get_text(url, accept="text/html,*/*", timeout_seconds=FALLBACK_TIMEOUT_SECONDS)
    if not body:
        return []

    # Parse structured JSON-LD SportsEvent blocks if present.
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
            start_raw = str(ev.get("startDate") or "")
            kickoff_24 = "20:00"
            if start_raw:
                try:
                    dt_local = datetime.fromisoformat(start_raw.replace("Z", "+00:00")).astimezone(CASABLANCA_TZ)
                    kickoff_24 = dt_local.strftime("%H:%M")
                except ValueError:
                    pass
            status, minute_val = _normalize_fallback_status(str(ev.get("eventStatus") or ""))
            items.append(
                {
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
                    "date": target_date,
                    "dayOffset": day_offset,
                    "status": status,
                    "minute": minute_val,
                }
            )
    return items


def fetch_filgoal_fallback(target_date: str, day_offset: int) -> List[Dict[str, Any]]:
    """Fallback adapter 2: Filgoal match center parser (metadata only)."""
    url = f"https://www.filgoal.com/matches/?date={target_date}"
    body = http_get_text(url, accept="text/html,*/*", timeout_seconds=FALLBACK_TIMEOUT_SECONDS)
    if not body:
        return []

    items: List[Dict[str, Any]] = []
    # Match structured JSON-LD SportsEvent entries without pulling broadcaster/channel blocks.
    for block in re.findall(r'<script[^>]+type=["\']application/ld\+json["\'][^>]*>(.*?)</script>', body, flags=re.S | re.I):
        try:
            parsed = json.loads(block.strip())
        except ValueError:
            continue
        events = parsed if isinstance(parsed, list) else [parsed]
        for ev in events:
            if not isinstance(ev, dict) or ev.get("@type") != "SportsEvent":
                continue
            comp_name = strip_forbidden((ev.get("superEvent") or {}).get("name") or "")
            league = resolve_league(comp_name)
            if not league:
                continue
            home = ev.get("homeTeam") or {}
            away = ev.get("awayTeam") or {}
            home_name = strip_forbidden(home.get("name") if isinstance(home, dict) else str(home))
            away_name = strip_forbidden(away.get("name") if isinstance(away, dict) else str(away))
            if not home_name or not away_name:
                continue
            start_raw = str(ev.get("startDate") or "")
            kickoff_24 = "20:00"
            if start_raw:
                try:
                    dt_local = datetime.fromisoformat(start_raw.replace("Z", "+00:00")).astimezone(CASABLANCA_TZ)
                    kickoff_24 = dt_local.strftime("%H:%M")
                except ValueError:
                    pass
            status, minute_val = _normalize_fallback_status(str(ev.get("eventStatus") or ""))
            items.append(
                {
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
                    "date": target_date,
                    "dayOffset": day_offset,
                    "status": status,
                    "minute": minute_val,
                }
            )
    return items


def collect_for_date(target_date: str, day_offset: int) -> List[Dict[str, Any]]:
    primary = fetch_365scores_adapter(target_date, day_offset)
    if primary:
        return primary
    print(
        f"[collector] primary (365Scores) empty/failed for {target_date}; launching async fallbacks ({FALLBACK_TIMEOUT_SECONDS}s timeout)",
        file=sys.stderr,
    )
    fallback_results: List[Dict[str, Any]] = []
    with ThreadPoolExecutor(max_workers=2) as pool:
        futures = {
            pool.submit(fetch_btolat_fallback, target_date, day_offset): "btolat",
            pool.submit(fetch_filgoal_fallback, target_date, day_offset): "filgoal",
        }
        try:
            for fut in as_completed(futures, timeout=FALLBACK_TIMEOUT_SECONDS + 3):
                src = futures[fut]
                try:
                    rows = fut.result()
                    if rows:
                        print(f"[collector] fallback '{src}' returned {len(rows)} fixtures for {target_date}", file=sys.stderr)
                        fallback_results.extend(rows)
                        if fallback_results:
                            break
                except Exception as exc:
                    print(f"[collector] fallback '{src}' failed for {target_date}: {exc}", file=sys.stderr)
        except FuturesTimeoutError:
            print(f"[collector] fallback timeout reached for {target_date}", file=sys.stderr)
    return fallback_results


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


def deduplicate(matches: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    seen: Dict[str, Dict[str, Any]] = {}
    for item in matches:
        key = item["id"]
        if key not in seen or item["status"] == "LIVE":
            seen[key] = item
    return list(seen.values())


def write_atomic_json(path: Path, payload: Dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = path.with_suffix(".tmp")
    tmp_path.write_text(
        json.dumps(payload, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    os.replace(tmp_path, path)


def main() -> int:
    parser = argparse.ArgumentParser(description="OELive fixtures.json collector (7-day / 32-league)")
    parser.add_argument("--output", default="fixtures.json", help="Primary output fixtures.json path")
    parser.add_argument(
        "--sync-assets",
        default="",
        help="Optional asset copy path (e.g. app/src/main/assets/fixtures.json) to keep synced",
    )
    parser.add_argument("--dry-run", action="store_true", help="Print JSON summary without writing")
    args = parser.parse_args()

    collected: List[Dict[str, Any]] = []
    for offset, date_str in casablanca_window_dates():
        collected.extend(collect_for_date(date_str, offset))

    cleaned = sort_matches(deduplicate(collected))
    output_path = Path(args.output)

    if not cleaned:
        print(
            "[collector] No live fixtures fetched; preserving existing output file.",
            file=sys.stderr,
        )
        return 0

    payload = {
        "version": 2,
        "timezone": "Africa/Casablanca",
        "updatedAtEpochMillis": int(time.time() * 1000),
        "matches": cleaned,
    }

    if args.dry_run:
        print(json.dumps(payload, ensure_ascii=False, indent=2))
        return 0

    write_atomic_json(output_path, payload)
    print(f"[collector] Wrote {len(cleaned)} clean fixtures to {output_path}")

    if args.sync_assets:
        assets_path = Path(args.sync_assets)
        write_atomic_json(assets_path, payload)
        print(f"[collector] Synced clean fixtures to {assets_path}")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
