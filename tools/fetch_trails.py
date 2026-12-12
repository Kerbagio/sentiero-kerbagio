"""Capture the hiking trails near each landmark (decision 13). Runs on a laptop, never in the app.

Why: the live Overpass API (OpenStreetMap's query service) took 28-46 s per request and then
failed, so the app can't depend on it. This script asks once and the app bundles the answer.

Input:  tools/landmarks_seed.json   hand-picked spots, coordinates from their OpenStreetMap page
Output: app/src/main/assets/landmarks.json   the same spots, each with its nearest trails

How:
 1. For each spot, ask Overpass for the hiking routes within 10 km. Raw answers are saved in a
    cache folder, so a rerun only asks for what is missing. Delete the folder to refresh the data.
 2. A route is a list of small map ways. Join the ones that touch into segments; a gap in the
    map data starts a new segment.
 3. Simplify each segment (Douglas-Peucker, 15 m) to keep the file small.
 4. Keep the named trails that pass within 4 km of the spot, nearest first, or only the nearest one
    when none is that close. Neighbouring spots then show their own trails, not all the same ones.

Usage:  python tools/fetch_trails.py path/to/cache-folder
"""
import json
import math
import sys
import time
import urllib.parse
import urllib.request
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SEED = ROOT / "tools" / "landmarks_seed.json"
OUT = ROOT / "app" / "src" / "main" / "assets" / "landmarks.json"

SERVERS = ["https://overpass-api.de/api/interpreter", "https://overpass.private.coffee/api/interpreter"]
TRIES = 3
TIMEOUT_S = 120
PAUSE_S = 20  # fair use of a free service
RADIUS_M = 10_000
TOLERANCE_M = 15
NEAR_KM = 4
MAX_BYTES = 300_000


def ask_overpass(spot, cache_dir):
    cached = cache_dir / f"{spot['id']}.json"
    if cached.exists():
        return json.loads(cached.read_text(encoding="utf-8"))
    query = (f'[out:json][timeout:60];relation["route"="hiking"]'
             f"(around:{RADIUS_M},{spot['latitude']},{spot['longitude']});out geom;")
    for attempt in range(TRIES):
        server = SERVERS[attempt % len(SERVERS)]
        request = urllib.request.Request(server, data=urllib.parse.urlencode({"data": query}).encode(),
                                         headers={"User-Agent": "hiking-course-project/0.1 (one-off trail capture)"})
        try:
            with urllib.request.urlopen(request, timeout=TIMEOUT_S) as response:
                answer = json.load(response)
            # Overpass reports its own timeout as a 200 with a "remark", so the list may be cut short.
            if "remark" in answer:
                raise ValueError(answer["remark"])
            cached.write_text(json.dumps(answer), encoding="utf-8")
            time.sleep(PAUSE_S)
            return answer
        except (OSError, ValueError) as error:
            print(f"  {spot['id']}: try {attempt + 1} on {server} failed: {error}", flush=True)
            time.sleep(PAUSE_S)
    raise SystemExit(f"Overpass kept failing for {spot['id']}; rerun later (answers so far are cached)")


def join_ways(ways):
    """Join ways that share an end point. Ways are lists of (lat, lon), in any order or direction."""
    remaining = [list(way) for way in ways]
    segments = []
    while remaining:
        segment = remaining.pop(0)
        grew = True
        while grew:
            grew = False
            for i, way in enumerate(remaining):
                if way[0] == segment[-1]:
                    segment = segment + way[1:]
                elif way[-1] == segment[-1]:
                    segment = segment + way[-2::-1]
                elif way[-1] == segment[0]:
                    segment = way[:-1] + segment
                elif way[0] == segment[0]:
                    segment = way[:0:-1] + segment
                else:
                    continue
                remaining.pop(i)
                grew = True
                break
        segments.append(segment)
    return segments


def distance_to_line_m(p, a, b):
    """Distance from p to the line a-b on a flat local map, accurate enough over a few km."""
    metres = 111_195
    squeeze = math.cos(math.radians(a[0]))
    px, py = (p[1] - a[1]) * squeeze * metres, (p[0] - a[0]) * metres
    bx, by = (b[1] - a[1]) * squeeze * metres, (b[0] - a[0]) * metres
    length2 = bx * bx + by * by
    t = 0 if length2 == 0 else max(0, min(1, (px * bx + py * by) / length2))
    return math.hypot(px - t * bx, py - t * by)


def simplify(points):
    """Douglas-Peucker: keep the farthest point while it is more than the tolerance off the line."""
    keep = {0, len(points) - 1}
    todo = [(0, len(points) - 1)]
    while todo:
        first, last = todo.pop()
        if last - first < 2:
            continue
        far = max(range(first + 1, last), key=lambda i: distance_to_line_m(points[i], points[first], points[last]))
        if distance_to_line_m(points[far], points[first], points[last]) > TOLERANCE_M:
            keep.add(far)
            todo += [(first, far), (far, last)]
    return [points[i] for i in sorted(keep)]


def km(a, b):
    """Same haversine formula as haversineKm in the app."""
    dlat, dlon = math.radians(b[0] - a[0]), math.radians(b[1] - a[1])
    h = math.sin(dlat / 2) ** 2 + math.cos(math.radians(a[0])) * math.cos(math.radians(b[0])) * math.sin(dlon / 2) ** 2
    return 6371.0088 * 2 * math.asin(math.sqrt(h))


def length_km(segments):
    return sum(km(a, b) for segment in segments for a, b in zip(segment, segment[1:]))


def km_from_spot(spot, segments):
    here = (spot["latitude"], spot["longitude"])
    return min(distance_to_line_m(here, a, b) for s in segments for a, b in zip(s, s[1:])) / 1000


def to_trail(relation, spot):
    """One OSM relation -> one trail, or None when it has no name or no drawn ways."""
    tags = relation.get("tags", {})
    name = tags.get("name:en") or tags.get("name")
    # Keyed by way id: a route walked out and back lists the same way twice.
    ways = {m["ref"]: [(p["lat"], p["lon"]) for p in m["geometry"] if p]
            for m in relation.get("members", []) if m["type"] == "way" and m.get("geometry")}
    segments = join_ways([way for way in ways.values() if len(way) >= 2])
    if not name or not segments:
        return None
    rounded = [[[round(lat, 5), round(lon, 5)] for lat, lon in simplify(segment)] for segment in segments]
    return {"osmId": relation["id"], "name": name.strip(), "ref": tags.get("ref"),
            "kmFromSpot": round(km_from_spot(spot, rounded), 1), "segments": rounded}


def main(cache_dir):
    cache_dir.mkdir(parents=True, exist_ok=True)
    landmarks = []
    for spot in json.loads(SEED.read_text(encoding="utf-8")):
        relations = {r["id"]: r for r in ask_overpass(spot, cache_dir)["elements"]}  # no duplicate ids
        trails = [trail for trail in (to_trail(r, spot) for r in relations.values()) if trail]
        trails.sort(key=lambda trail: trail["kmFromSpot"])
        trails = [trail for trail in trails if trail["kmFromSpot"] <= NEAR_KM] or trails[:1]
        print(f"{spot['name']}: {len(relations)} routes, kept {len(trails)}", flush=True)
        for trail in trails:
            print(f"    {trail['ref']} | {trail['name']} | {length_km(trail['segments']):.1f} km, "
                  f"{trail['kmFromSpot']} km away, "
                  f"{len(trail['segments'])} segments", flush=True)
        if trails:
            landmarks.append({k: spot[k] for k in ("id", "name", "region", "latitude", "longitude")} | {"trails": trails})

    text = json.dumps({"attribution": "Trail data © OpenStreetMap contributors (ODbL)",
                       "captured": date.today().isoformat(), "landmarks": landmarks},
                      ensure_ascii=False, separators=(",", ":"))
    size = len(text.encode("utf-8"))
    if size > MAX_BYTES:
        raise SystemExit(f"landmarks.json would be {size} bytes, over the {MAX_BYTES} limit")
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(text + "\n", encoding="utf-8", newline="\n")
    print(f"Wrote {len(landmarks)} spots, {size} bytes")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
