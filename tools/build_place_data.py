"""Build the app's Lebanese place-name data (decision 14). Runs on a laptop, never in the app.

Why: Open-Meteo's place search knows one spelling per place, but Lebanese names are written
many ways ("Bsharri", "Bcharre", "Becharre"), and it doesn't list every village.

Input:  GeoNames' Lebanon file (https://download.geonames.org/export/dump/LB.zip, CC BY 4.0),
        unzipped to LB.txt, plus the hand-checked lists at the bottom of this file.
Output: app/src/main/resources/places/aliases.tsv   spelling -> the name Open-Meteo knows
        app/src/main/resources/places/extras.tsv    places Open-Meteo doesn't list, with coordinates
        app/src/main/resources/places/names.tsv     every name Open-Meteo knows (for the skeleton match)

How:
 1. Read every populated place (GeoNames feature class P) with its Latin-letter spellings.
 2. Ask Open-Meteo once per name (Lebanon only) whether it returns that place (within 3 km).
    Answers are cached in a JSON file, so a rerun doesn't ask again.
 3. Known to Open-Meteo: each other spelling becomes an alias for its name.
    Not known: the place becomes an "extra" with GeoNames' coordinates and all its spellings.
 4. Safety: a spelling that is another place's own name, or that points to two different
    places, is dropped, so an alias never hides a real place.

Usage:  python tools/build_place_data.py path/to/LB.txt path/to/cache.json
"""
import json
import math
import sys
import time
import unicodedata
import urllib.parse
import urllib.request
from collections import defaultdict
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "resources" / "places"

# GeoNames admin1 codes -> the region names Open-Meteo shows, so every result row looks alike.
REGIONS = {
    "04": "Beirut", "05": "Mount Lebanon", "06": "South Governorate", "07": "Nabatieh",
    "08": "Bekaa", "09": "North Lebanon", "10": "Akkar", "11": "Baalbek-Hermel Governorate",
}


def norm(s):
    """Same rule as normalizePlaceName in the app: lowercase, no accents, single spaces."""
    s = unicodedata.normalize("NFD", s)
    s = "".join(c for c in s if unicodedata.category(c) != "Mn")
    return " ".join(s.lower().replace("-", " ").replace("'", " ").replace("`", " ").split())


def usable(spelling):
    """Latin letters only, with a vowel, 3+ letters, and not an all-caps code like 'QZQ'."""
    n = norm(spelling)
    return (len(n.replace(" ", "")) >= 3 and all(c.isascii() and (c.isalpha() or c == " ") for c in n)
            and any(v in n for v in "aeiouy") and not (spelling.isupper() and len(spelling) <= 4))


def km(lat1, lon1, lat2, lon2):
    dlat, dlon = math.radians(lat2 - lat1), math.radians(lon2 - lon1)
    a = math.sin(dlat / 2) ** 2 + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) * math.sin(dlon / 2) ** 2
    return 6371 * 2 * math.asin(math.sqrt(a))


def open_meteo(name, cache):
    if name in cache:
        return cache[name]
    url = "https://geocoding-api.open-meteo.com/v1/search?" + urllib.parse.urlencode(
        {"name": name, "count": 20, "language": "en", "format": "json", "countryCode": "LB"})
    req = urllib.request.Request(url, headers={"User-Agent": "sentiero-course-project/0.1 (place data build)"})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                rows = [(x["latitude"], x["longitude"]) for x in json.load(r).get("results") or []]
            break
        except OSError:
            time.sleep(3 * (attempt + 1))
    else:
        raise SystemExit(f"Open-Meteo kept failing for {name!r}; rerun later (answers so far are cached)")
    cache[name] = rows
    time.sleep(0.13)  # stay well under Open-Meteo's free limit of 600 calls a minute
    return rows


def main(lb_txt, cache_path):
    cache_file = Path(cache_path)
    cache = json.loads(cache_file.read_text(encoding="utf-8")) if cache_file.exists() else {}

    # 1. Populated places and their spellings.
    places = []
    for line in open(lb_txt, encoding="utf-8"):
        f = line.rstrip("\n").split("\t")
        if f[6] != "P" or f[7] in ("PPLH", "PPLCH", "PPLQ", "PPLW"):  # skip historical, abandoned, destroyed places
            continue
        spellings = {norm(f[1]), norm(f[2])} | {norm(a) for a in f[3].split(",") if a and usable(a)}
        places.append({"name": f[1], "lat": float(f[4]), "lon": float(f[5]),
                       "region": REGIONS.get(f[10], ""), "spellings": {s for s in spellings if s}})
    own_names = defaultdict(set)  # normalized own name -> the place names that really carry it
    for p in places:
        own_names[norm(p["name"])].add(p["name"])

    # 2. Which places Open-Meteo returns under their own name.
    names = sorted({p["name"] for p in places})
    for i, name in enumerate(names, 1):
        open_meteo(name, cache)
        if i % 200 == 0:
            print(f"  checked {i}/{len(names)} names", flush=True)
            cache_file.write_text(json.dumps(cache, ensure_ascii=False), encoding="utf-8")
    cache_file.write_text(json.dumps(cache, ensure_ascii=False), encoding="utf-8")
    for p in places:
        p["in_api"] = any(km(p["lat"], p["lon"], la, lo) <= 3 for la, lo in cache[p["name"]])

    # 3. Aliases (to an Open-Meteo name) and extras (bundled coordinates).
    targets = defaultdict(set)  # spelling -> {("api", name)} or {("extra", index)}
    extras = []
    for p in places:
        if p["in_api"]:
            for s in p["spellings"]:
                if s != norm(p["name"]):
                    targets[s].add(("api", p["name"]))
        else:
            extras.append(p)
            for s in p["spellings"]:
                targets[s].add(("extra", len(extras) - 1))

    # Hand-checked aliases win over GeoNames (each was verified against the live API).
    for target, spellings in CURATED_ALIASES.items():
        for s in spellings:
            targets[s] = {("api", target)}

    # 4. Safety: drop spellings that point two ways or that are another place's own name.
    aliases = {}
    keep_extra_spellings = defaultdict(set)
    for s, t in targets.items():
        if len({x[1] for x in t if x[0] == "api"}) + len({x[1] for x in t if x[0] == "extra"}) != 1:
            continue
        kind, value = next(iter(t))
        if kind == "api":
            if s in own_names and value not in own_names[s] and s not in CURATED_SPELLINGS:
                continue  # e.g. "hadath" is a real place too: don't redirect it
            aliases[s] = value
        else:
            keep_extra_spellings[value].add(s)

    extra_rows = []
    for i, p in enumerate(extras):
        spellings = keep_extra_spellings[i] | {norm(p["name"])}
        extra_rows.append((p["name"], p["region"], round(p["lat"], 5), round(p["lon"], 5), sorted(spellings)))

    # Hand-checked OpenStreetMap places that GeoNames doesn't have as a populated place.
    known = {s for row in extra_rows for s in row[4]} | set(aliases)
    api_places = [p for p in places if p["in_api"]]
    for name, region, lat, lon, spellings in CURATED_EXTRAS:
        spellings = {norm(s) for s in spellings} | {norm(name)}
        # Covered if Open-Meteo knows a place within 3 km under one of these spellings
        # (e.g. our "Baskinta" is GeoNames' "Beskinta"): then its other spellings become aliases.
        cover = next((p for p in api_places if km(lat, lon, p["lat"], p["lon"]) <= 3
                      and (spellings & p["spellings"] or any(aliases.get(s) == p["name"] for s in spellings))), None)
        if cover:
            for s in spellings:
                if s not in aliases and s != norm(cover["name"]) and s not in own_names:
                    aliases[s] = cover["name"]
            continue
        if any(s in known for s in spellings):
            continue  # a spelling already points somewhere else: leave it alone
        extra_rows.append((name, region, lat, lon, sorted(spellings)))

    OUT.mkdir(parents=True, exist_ok=True)
    with open(OUT / "aliases.tsv", "w", encoding="utf-8", newline="\n") as f:
        f.write("# spelling\tname Open-Meteo knows. Generated by tools/build_place_data.py from GeoNames (CC BY 4.0).\n")
        for s in sorted(aliases):
            f.write(f"{s}\t{aliases[s]}\n")
    with open(OUT / "extras.tsv", "w", encoding="utf-8", newline="\n") as f:
        f.write("# name\tregion\tlatitude\tlongitude\tspellings. Generated by tools/build_place_data.py from GeoNames (CC BY 4.0) and OpenStreetMap (ODbL).\n")
        for name, region, lat, lon, spellings in sorted(extra_rows, key=lambda r: norm(r[0])):
            f.write(f"{name}\t{region}\t{lat}\t{lon}\t{'|'.join(spellings)}\n")
    api_names = sorted({p["name"] for p in places if p["in_api"]} | set(CURATED_ALIASES), key=norm)
    with open(OUT / "names.tsv", "w", encoding="utf-8", newline="\n") as f:
        f.write("# every place name Open-Meteo returns in Lebanon. Generated by tools/build_place_data.py from GeoNames (CC BY 4.0).\n")
        f.write("\n".join(api_names) + "\n")
    in_api = sum(p["in_api"] for p in places)
    print(f"places: {len(places)} (Open-Meteo knows {in_api}), aliases: {len(aliases)}, extras: {len(extra_rows)}")


# Hand-checked on 28 Nov 2026 against the live API (target finds a Lebanese place; each
# spelling alone finds none). These win over GeoNames when the two disagree.
CURATED_ALIASES = json.loads(Path(__file__).with_name("curated_aliases.json").read_text(encoding="utf-8"))
CURATED_SPELLINGS = {s for spellings in CURATED_ALIASES.values() for s in spellings}
# Hand-checked OpenStreetMap places (Nominatim, 28 Nov 2026): valleys, peaks, reserves and
# villages that neither Open-Meteo nor GeoNames lists as a populated place.
CURATED_EXTRAS = [tuple(row) for row in json.loads(Path(__file__).with_name("curated_extras.json").read_text(encoding="utf-8"))]

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
