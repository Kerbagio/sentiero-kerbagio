"""Capture Lebanon's best-known hiking trails for the Map tab (decision 13). Runs on a laptop, never in the app.

Why: the live Overpass API (OpenStreetMap's query service) took 28-46 s per request and then
failed, so the app can't depend on it. This script asks once and the app bundles the answer.

Input:  tools/trails_seed.json   the trails, hand-picked on OpenStreetMap. Each is a hiking route
                                 ("relation") or a few connected footpaths ("ways"), with a title,
                                 because OpenStreetMap calls every section "Lebanon Mountain Trail".
                                 "warning" marks a trail in an area that official travel advice
                                 warns about; the app says so when the trail is open.
        tools/spots_seed.json    famous spots, coordinates from their OpenStreetMap page
Output: app/src/main/assets/trails.json

How:
 1. Ask Overpass for all of these trails at once. Answers are saved in a cache folder, so a rerun
    only asks for what is missing. Delete the folder to refresh the data.
 2. A route is a list of small map ways. Join the ones that touch into segments (a gap in the map
    data starts a new one), then put the segments in walking order, from the northern end to the
    southern end like the Lebanon Mountain Trail's sections ("northward" in the seed: the other way).
 3. Ask Open-Meteo for the height every 100 m and add up the climb and the descent.
 4. Simplify each segment (Douglas-Peucker, 5 m) to keep the file small.

Usage:  python tools/fetch_trails.py path/to/cache-folder
"""
import json
import math
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import date
from itertools import permutations
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SPOTS = ROOT / "tools" / "spots_seed.json"
TRAILS = ROOT / "tools" / "trails_seed.json"
OUT = ROOT / "app" / "src" / "main" / "assets" / "trails.json"

SERVERS = ["https://overpass-api.de/api/interpreter", "https://overpass.private.coffee/api/interpreter"]
TRIES = 8
TIMEOUT_S = 120
PAUSE_S = 20  # fair use of a free service
TOLERANCE_M = 5
NEAR_KM = 4          # "Near Qadisha Valley"
SAMPLE_KM = 0.1      # one height every 100 m
MIN_CLIMB_M = 10     # ignore smaller ups and downs: they are noise in the height data
MAX_BYTES = 300_000


def ask_overpass(seeds, cache_dir):
    """Every trail in the seed file, as {OpenStreetMap id: relation or way, with its points}."""
    relations = ",".join(str(seed["relation"]) for seed in seeds if "relation" in seed)
    ways = ",".join(str(way) for seed in seeds for way in seed.get("ways", []))
    query = f"[out:json][timeout:90];(relation(id:{relations});way(id:{ways}););out geom;"
    cached = cache_dir / "overpass.json"
    if cached.exists():
        saved = json.loads(cached.read_text(encoding="utf-8"))
        if saved["query"] == query:  # a changed seed file asks again
            return {element["id"]: element for element in saved["elements"]}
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
            cached.write_text(json.dumps({"query": query, "elements": answer["elements"]}), encoding="utf-8")
            return {element["id"]: element for element in answer["elements"]}
        except (OSError, ValueError) as error:
            print(f"  Overpass try {attempt + 1} on {server} failed: {error}", flush=True)
            time.sleep(PAUSE_S)
    raise SystemExit("Overpass kept failing; rerun later")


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


def in_walking_order(segments):
    """The order and directions with the shortest jumps between segments, starting at the northern end."""
    segments = [segment for segment in segments if length_km([segment]) > 0.05]  # drop tiny leftovers
    best, best_gap = None, math.inf
    for order in permutations(range(len(segments))):
        # For each direction of the last segment: (total gap so far, the segments as walked).
        walks = [(0, [segments[order[0]]]), (0, [segments[order[0]][::-1]])]
        for i in order[1:]:
            walks = [min(((gap + km(walked[-1][-1], way[0]), walked + [way]) for gap, walked in walks), key=lambda w: w[0])
                     for way in (segments[i], segments[i][::-1])]
        gap, walked = min(walks, key=lambda w: w[0])
        if gap < best_gap:
            best, best_gap = walked, gap
    if best[0][0][0] < best[-1][-1][0]:  # it starts further south: walk it the other way
        best = [segment[::-1] for segment in best[::-1]]
    return best


def every_100_m(segment):
    points, left = [segment[0]], SAMPLE_KM
    for a, b in zip(segment, segment[1:]):
        length, done = km(a, b), 0
        while length - done >= left:
            done += left
            part = done / length
            points.append((a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part))
            left = SAMPLE_KM
        left -= length - done
    return points + [segment[-1]]


def heights(points, cache_dir):
    """Open-Meteo's elevation API (free, no key), 100 points per request, with the answers cached."""
    cache_file = cache_dir / "heights.json"
    cache = json.loads(cache_file.read_text()) if cache_file.exists() else {}
    result = []
    for i in range(0, len(points), 100):
        part = points[i:i + 100]
        url = ("https://api.open-meteo.com/v1/elevation?latitude=" + ",".join(f"{p[0]:.5f}" for p in part)
               + "&longitude=" + ",".join(f"{p[1]:.5f}" for p in part))
        for attempt in range(6):
            if url in cache:
                break
            try:
                with urllib.request.urlopen(url, timeout=30) as response:
                    cache[url] = json.load(response)["elevation"]
                cache_file.write_text(json.dumps(cache))
                time.sleep(6)
            except urllib.error.HTTPError as error:  # 429: over the free limit per minute
                print(f"  heights: HTTP {error.code}, waiting a minute", flush=True)
                time.sleep(61)
        else:
            raise SystemExit("Open-Meteo kept refusing; rerun later (answers so far are cached)")
        result += cache[url]
    return result


def climb_and_descent(segments, cache_dir):
    profile = []  # the whole trail, so the height change across a gap in the map data counts too
    for segment in segments:
        raw = heights(every_100_m(segment), cache_dir)
        profile += [sum(raw[max(0, i - 1):i + 2]) / len(raw[max(0, i - 1):i + 2]) for i in range(len(raw))]
    up = down = 0
    level = profile[0]
    for height in profile[1:]:
        if abs(height - level) >= MIN_CLIMB_M:
            up += max(0, height - level)
            down += max(0, level - height)
            level = height
    return round(up, -1), round(down, -1)  # to 10 m: it is an estimate


def km_from_spot(spot, segments):
    here = (spot["latitude"], spot["longitude"])
    return min(distance_to_line_m(here, a, b) for s in segments for a, b in zip(s, s[1:])) / 1000


def to_trail(seed, elements, spots, cache_dir):
    if "relation" in seed:
        # Keyed by way id: a route walked out and back lists the same way twice.
        ways = {m["ref"]: m["geometry"] for m in elements[seed["relation"]]["members"]
                if m["type"] == "way" and m.get("geometry")}
    else:
        ways = {way: elements[way]["geometry"] for way in seed["ways"]}
    lines = [[(p["lat"], p["lon"]) for p in points if p] for points in ways.values()]
    segments = in_walking_order(join_ways([line for line in lines if len(line) >= 2]))
    if seed.get("northward"):
        segments = [segment[::-1] for segment in segments[::-1]]
    climb, descent = climb_and_descent(segments, cache_dir)
    return {
        "id": str(seed.get("relation") or seed["ways"][0]), "ref": seed.get("ref"), "title": seed["title"],
        "place": seed["place"], "region": seed["region"], "climbM": int(climb), "descentM": int(descent),
        "warning": seed.get("warning", False),
        "near": [spot["name"] for spot in spots if km_from_spot(spot, segments) <= NEAR_KM],
        "segments": [[[round(lat, 5), round(lon, 5)] for lat, lon in simplify(segment)] for segment in segments],
    }


def main(cache_dir):
    cache_dir.mkdir(parents=True, exist_ok=True)
    spots = json.loads(SPOTS.read_text(encoding="utf-8"))
    seeds = json.loads(TRAILS.read_text(encoding="utf-8"))
    elements = ask_overpass(seeds, cache_dir)
    trails = []
    for seed in seeds:
        trail = to_trail(seed, elements, spots, cache_dir)
        trails.append(trail)
        print(f"{trail['ref']} | {trail['title']} | {length_km(trail['segments']):.1f} km, up {trail['climbM']} m, "
              f"down {trail['descentM']} m, {len(trail['segments'])} segments, near {trail['near']}", flush=True)

    text = json.dumps({"attribution": "Trail data © OpenStreetMap contributors (ODbL)",
                       "captured": date.today().isoformat(),
                       "spots": [{k: spot[k] for k in ("name", "latitude", "longitude")} for spot in spots],
                       "trails": trails}, ensure_ascii=False, separators=(",", ":"))
    size = len(text.encode("utf-8"))
    if size > MAX_BYTES:
        raise SystemExit(f"trails.json would be {size} bytes, over the {MAX_BYTES} limit")
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(text + "\n", encoding="utf-8", newline="\n")
    print(f"Wrote {len(trails)} trails and {len(spots)} spots, {size} bytes")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
