#!/usr/bin/env python3
"""
OELive Background Fixtures Collector
------------------------------------
Fetches match metadata ONLY (teams, score, kickoff time, status, minute, league)
for the 24 mandatory leagues within the 4-day Africa/Casablanca window
(Yesterday, Today, Tomorrow, Day After Tomorrow).

Strictly strips broadcast channels, commentators, ads, donation links,
and any source branding before writing clean fixtures.json.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import sys
import time
from datetime import datetime, timedelta
from pathlib import Path
from typing import Any, Dict, List, Optional
from urllib.error import URLError
from urllib.request import Request, urlopen
from zoneinfo import ZoneInfo

CASABLANCA_TZ = ZoneInfo("Africa/Casablanca")
REQUEST_TIMEOUT_SECONDS = 15

# Strict mandatory catalog (priorityOrder 1 -> 24)
LEAGUE_CATALOG: List[Dict[str, Any]] = [
    {
        "leagueKey": "botola_pro",
        "priorityOrder": 1,
        "nameAr": "البطولة المغربية",
        "nameEn": "Botola Pro",
        "aliases": ["botola pro", "botola", "البطولة المغربية", "الدوري المغربي", "البطولة الاحترافية"],
    },
    {
        "leagueKey": "moroccan_throne_cup",
        "priorityOrder": 2,
        "nameAr": "كأس العرش المغربية",
        "nameEn": "Moroccan Throne Cup",
        "aliases": ["moroccan throne cup", "throne cup", "coupe du trone", "كأس العرش", "كأس العرش المغربية"],
    },
    {
        "leagueKey": "caf_champions_league",
        "priorityOrder": 3,
        "nameAr": "دوري أبطال أفريقيا",
        "nameEn": "CAF Champions League",
        "aliases": ["caf champions league", "caf cl", "دوري أبطال أفريقيا", "دوري ابطال افريقيا"],
    },
    {
        "leagueKey": "caf_confederation_cup",
        "priorityOrder": 4,
        "nameAr": "كأس الكونفدرالية الأفريقي",
        "nameEn": "CAF Confederation Cup",
        "aliases": ["caf confederation cup", "confederation cup", "كأس الكونفدرالية", "الكونفدرالية الأفريقية"],
    },
    {
        "leagueKey": "afc_champions_league_elite",
        "priorityOrder": 5,
        "nameAr": "دوري أبطال آسيا للنخبة",
        "nameEn": "AFC Champions League Elite",
        "aliases": ["afc champions league elite", "acl elite", "afc champions league 1", "دوري أبطال آسيا 1", "دوري أبطال آسيا للنخبة"],
    },
    {
        "leagueKey": "afc_champions_league_two",
        "priorityOrder": 6,
        "nameAr": "دوري أبطال آسيا 2",
        "nameEn": "AFC Champions League Two",
        "aliases": ["afc champions league two", "acl two", "afc champions league 2", "دوري أبطال آسيا 2", "دوري ابطال اسيا 2"],
    },
    {
        "leagueKey": "uefa_champions_league",
        "priorityOrder": 7,
        "nameAr": "دوري أبطال أوروبا",
        "nameEn": "UEFA Champions League",
        "aliases": ["uefa champions league", "champions league", "ucl", "دوري أبطال أوروبا", "دوري ابطال اوروبا"],
    },
    {
        "leagueKey": "uefa_europa_league",
        "priorityOrder": 8,
        "nameAr": "الدوري الأوروبي",
        "nameEn": "UEFA Europa League",
        "aliases": ["uefa europa league", "europa league", "uel", "الدوري الأوروبي", "الدوري الاوروبي"],
    },
    {
        "leagueKey": "uefa_conference_league",
        "priorityOrder": 9,
        "nameAr": "دوري المؤتمر الأوروبي",
        "nameEn": "UEFA Conference League",
        "aliases": ["uefa conference league", "europa conference league", "uecl", "دوري المؤتمر الأوروبي"],
    },
    {
        "leagueKey": "premier_league",
        "priorityOrder": 10,
        "nameAr": "الدوري الإنجليزي",
        "nameEn": "Premier League",
        "aliases": ["premier league", "english premier league", "epl", "الدوري الإنجليزي", "الدوري الانجليزي"],
    },
    {
        "leagueKey": "la_liga",
        "priorityOrder": 11,
        "nameAr": "الدوري الإسباني",
        "nameEn": "La Liga",
        "aliases": ["la liga", "laliga", "primera division", "الدوري الإسباني", "الدوري الاسباني"],
    },
    {
        "leagueKey": "serie_a",
        "priorityOrder": 12,
        "nameAr": "الدوري الإيطالي",
        "nameEn": "Serie A",
        "aliases": ["serie a", "italian serie a", "الدوري الإيطالي", "الدوري الايطالي"],
    },
    {
        "leagueKey": "bundesliga",
        "priorityOrder": 13,
        "nameAr": "الدوري الألماني",
        "nameEn": "Bundesliga",
        "aliases": ["bundesliga", "german bundesliga", "الدوري الألماني", "الدوري الالماني"],
    },
    {
        "leagueKey": "ligue_1",
        "priorityOrder": 14,
        "nameAr": "الدوري الفرنسي",
        "nameEn": "Ligue 1",
        "aliases": ["ligue 1", "french ligue 1", "الدوري الفرنسي"],
    },
    {
        "leagueKey": "eredivisie",
        "priorityOrder": 15,
        "nameAr": "الدوري الهولندي",
        "nameEn": "Eredivisie",
        "aliases": ["eredivisie", "dutch eredivisie", "الدوري الهولندي"],
    },
    {
        "leagueKey": "primeira_liga",
        "priorityOrder": 16,
        "nameAr": "الدوري البرتغالي",
        "nameEn": "Primeira Liga",
        "aliases": ["primeira liga", "liga portugal", "الدوري البرتغالي"],
    },
    {
        "leagueKey": "fa_cup",
        "priorityOrder": 17,
        "nameAr": "كأس الاتحاد الإنجليزي",
        "nameEn": "FA Cup",
        "aliases": ["fa cup", "english fa cup", "كأس الاتحاد الإنجليزي", "كاس الاتحاد الانجليزي"],
    },
    {
        "leagueKey": "efl_cup",
        "priorityOrder": 18,
        "nameAr": "كأس الرابطة الإنجليزية",
        "nameEn": "EFL Cup",
        "aliases": ["efl cup", "carabao cup", "league cup", "كأس الرابطة الإنجليزية", "كأس كاراباو"],
    },
    {
        "leagueKey": "copa_del_rey",
        "priorityOrder": 19,
        "nameAr": "كأس ملك إسبانيا",
        "nameEn": "Copa del Rey",
        "aliases": ["copa del rey", "كأس ملك إسبانيا", "كاس ملك اسبانيا"],
    },
    {
        "leagueKey": "coppa_italia",
        "priorityOrder": 20,
        "nameAr": "كأس إيطاليا",
        "nameEn": "Coppa Italia",
        "aliases": ["coppa italia", "كأس إيطاليا", "كاس ايطاليا"],
    },
    {
        "leagueKey": "dfb_pokal",
        "priorityOrder": 21,
        "nameAr": "كأس ألمانيا",
        "nameEn": "DFB-Pokal",
        "aliases": ["dfb-pokal", "dfb pokal", "german cup", "كأس ألمانيا", "كاس المانيا"],
    },
    {
        "leagueKey": "coupe_de_france",
        "priorityOrder": 22,
        "nameAr": "كأس فرنسا",
        "nameEn": "Coupe de France",
        "aliases": ["coupe de france", "french cup", "كأس فرنسا", "كاس فرنسا"],
    },
    {
        "leagueKey": "knvb_cup",
        "priorityOrder": 23,
        "nameAr": "كأس هولندا",
        "nameEn": "KNVB Cup",
        "aliases": ["knvb cup", "knvb beker", "dutch cup", "كأس هولندا", "كاس هولندا"],
    },
    {
        "leagueKey": "taca_de_portugal",
        "priorityOrder": 24,
        "nameAr": "كأس البرتغال",
        "nameEn": "Taca de Portugal",
        "aliases": ["taca de portugal", "taça de portugal", "portuguese cup", "كأس البرتغال", "كاس البرتغال"],
    },
]

FORBIDDEN_PATTERN = re.compile(
    r"(?i)(jdwel|jdwal|btolat|filgoal|365scores|oefoot|https?://\S+|@\S+|donate|patreon|ko-fi|buymeacoffee)"
)
STATUS_SORT_ORDER = {"LIVE": 0, "UPCOMING": 1, "FINISHED": 2}


def normalize_text(value: str) -> str:
    return (
        value.strip()
        .lower()
        .replace("أ", "ا")
        .replace("إ", "ا")
        .replace("آ", "ا")
        .replace("ة", "ه")
        .replace("ى", "ي")
    )


def strip_forbidden(value: Optional[str]) -> str:
    if not value:
        return ""
    cleaned = FORBIDDEN_PATTERN.sub("", value)
    return re.sub(r"\s+", " ", cleaned).strip()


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
    return ALIAS_LOOKUP.get(normalize_text(raw_name))


def casablanca_window_dates() -> List[str]:
    today = datetime.now(CASABLANCA_TZ).date()
    return [(today + timedelta(days=offset)).isoformat() for offset in (-1, 0, 1, 2)]


def http_get_json(url: str) -> Optional[Dict[str, Any]]:
    req = Request(
        url,
        headers={
            "User-Agent": "Mozilla/5.0 (compatible; OELiveCollector/1.0)",
            "Accept": "application/json,text/plain,*/*",
        },
    )
    try:
        with urlopen(req, timeout=REQUEST_TIMEOUT_SECONDS) as resp:
            raw = resp.read().decode("utf-8", errors="ignore")
            return json.loads(raw)
    except (URLError, ValueError, TimeoutError) as exc:
        print(f"[collector] skip {url}: {exc}", file=sys.stderr)
        return None


def fetch_365scores_adapter(target_date: str) -> List[Dict[str, Any]]:
    """
    Adapter targeting structured JSON endpoints for match facts ONLY.
    Discards TV channels, broadcasters, commentators, and promotional fields.
    """
    dt = datetime.fromisoformat(target_date)
    formatted = dt.strftime("%d/%m/%Y")
    url = (
        "https://webws.365scores.com/web/games/allscores/"
        f"?appTypeId=5&langId=27&timezoneName=Africa/Casablanca&userCountryId=21"
        f"&startDate={formatted}&endDate={formatted}&sports=1"
    )
    payload = http_get_json(url)
    if not payload:
        return []

    competitions = {
        c["id"]: c.get("name", "")
        for c in payload.get("competitions", [])
        if isinstance(c, dict) and "id" in c
    }

    items: List[Dict[str, Any]] = []
    for game in payload.get("games", []):
        if not isinstance(game, dict):
            continue
        comp_name = competitions.get(game.get("competitionId"), "")
        league = resolve_league(comp_name)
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

        home = game.get("homeCompetitor") or {}
        away = game.get("awayCompetitor") or {}
        home_name = strip_forbidden(home.get("name", ""))
        away_name = strip_forbidden(away.get("name", ""))
        if not home_name or not away_name:
            continue

        status_group = game.get("statusGroup")
        if status_group == 3:
            status = "LIVE"
        elif status_group == 4:
            status = "FINISHED"
        else:
            status = "UPCOMING"

        minute_val = None
        if status == "LIVE":
            raw_min = game.get("gameTimeDisplay") or game.get("shortStatusText")
            minute_val = strip_forbidden(str(raw_min)) if raw_min else None

        home_score = home.get("score")
        away_score = away.get("score")
        if isinstance(home_score, (int, float)) and home_score < 0:
            home_score = None
        if isinstance(away_score, (int, float)) and away_score < 0:
            away_score = None

        match_id_src = f"{league['leagueKey']}:{target_date}:{home_name}:{away_name}"
        match_id = hashlib.sha1(match_id_src.encode("utf-8")).hexdigest()[:16]

        items.append(
            {
                "id": match_id,
                "leagueKey": league["leagueKey"],
                "homeTeamAr": home_name,
                "homeTeamEn": strip_forbidden(home.get("symbolicName") or home_name),
                "awayTeamAr": away_name,
                "awayTeamEn": strip_forbidden(away.get("symbolicName") or away_name),
                "homeScore": int(home_score) if home_score is not None else None,
                "awayScore": int(away_score) if away_score is not None else None,
                "kickoffTime": kickoff_24,
                "date": target_date,
                "status": status,
                "minute": minute_val,
            }
        )
    return items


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


def main() -> int:
    parser = argparse.ArgumentParser(description="OELive fixtures.json collector")
    parser.add_argument("--output", default="fixtures.json", help="Target JSON path")
    parser.add_argument("--dry-run", action="store_true", help="Print summary without writing")
    args = parser.parse_args()

    window_dates = casablanca_window_dates()
    collected: List[Dict[str, Any]] = []

    for date_str in window_dates:
        collected.extend(fetch_365scores_adapter(date_str))

    cleaned = sort_matches(deduplicate(collected))
    output_path = Path(args.output)

    if not cleaned:
        print(
            "[collector] No live fixtures fetched; preserving existing output file.",
            file=sys.stderr,
        )
        return 0

    payload = {
        "version": 1,
        "timezone": "Africa/Casablanca",
        "updatedAtEpochMillis": int(time.time() * 1000),
        "matches": cleaned,
    }

    if args.dry_run:
        print(json.dumps(payload, ensure_ascii=False, indent=2))
        return 0

    output_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = output_path.with_suffix(".tmp")
    tmp_path.write_text(
        json.dumps(payload, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    os.replace(tmp_path, output_path)
    print(f"[collector] Wrote {len(cleaned)} clean fixtures to {output_path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
