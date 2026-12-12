# Sentiero Kerbagio

A hiking trip planner and trail journal for Android ("sentiero" is Italian for trail).
Android Development final project, topic 8.

**For:** people who plan and pack for their own day hikes.

## What works now

The demonstrated feature: **create a hike, complete its packing items, and see the saved trip detail.**

- **New hike:** route name, a date from the Material 3 calendar, and a difficulty (Easy / Moderate / Hard). Save stays disabled until all three are set.
- **Packing checklist:** each hike starts with 10, 12 or 14 items depending on its difficulty. Every tick is saved immediately, and "Packing · 3 of 12" shows the progress.
- **Upcoming:** hikes sorted by date, each with its packing progress. Tap one to open it.
- **Start from your last hike:** once a hike is completed, New hike offers "Last hike: <route> (N items)" next to "Day-hike basics", and picks it by default. The new list copies the last hike's items, unpacked, with whatever you forgot last time at the top, tagged **Forgot last time** in orange; those rows fade in with a short tint when the hike opens. If that hike was deleted in the meantime, the new hike starts from the basics and says so.
- **Same route as before:** when an upcoming hike has the same route name as a completed one (any capitals or spaces), its detail shows "You hiked this on Sat 28 Nov" with the start of that hike's notes; tapping it opens that journal entry. With several, the most recent one is shown.
- **Saved on the phone:** hikes and ticks are stored in a Room (SQLite) database, so they survive closing or force-stopping the app. Only the area search and the forecast need internet. The °C | °F choice is a small setting, so it is saved with Preferences DataStore instead.
- Since the midterm: you can add your own items, and delete items with Undo.
- **Completed tab (the trail journal):** a bottom bar switches between Upcoming and Completed. Completed lists finished hikes, newest first, with two lines of notes and what you forgot ("Forgot: Headlamp +2 more"). A completed hike opens read-only in journal mode. From a hike's date on, its Upcoming row and its detail screen show **Mark as done**: a sheet asks "How did it go?", takes your notes and what you forgot (tick an item, or type one that wasn't on the list under **+ Add something you forgot**; typing an item already on the list just ticks it), and saves it all to the journal in one step, with Undo. Closing the sheet with unsaved notes asks "Discard your notes?" first.
- **Delete a hike:** the ⋮ menu on a hike's screen deletes it, with its packing list and notes, after a confirmation.
- **Area (optional)** on the New hike form: type a village or town and pick the right match from Open-Meteo's place search (for example "Bsharri, North Lebanon"). Results appear as you type, a moment after you stop (from 2 letters); Search on the keyboard searches at once. The search covers Lebanon only and understands how Lebanese names are really written: it tries what you typed, then the known spelling of 7,619 variants ("Bcharre", "Becharre" or "Besherri" find Bsharri; "Baskinta" finds Beskinta; "Jbeil" finds Byblos), then a sound-alike match for spellings in no list ("Beskenta" finds Beskinta). Places Open-Meteo doesn't list, like Laqlouq, Jeita or Qadisha Valley, come from a small built-in list with coordinates and get a forecast like any other area. The hike saves the area for its forecast. Without a pick, the hike still saves, just without an area. Offline, the field shows "Couldn't search right now." with Retry.
- **Forecast panel** on the hike detail: for a hike with an area dated within the next 16 days, it shows the day's forecast from Open-Meteo ("1° to 6° · Rain 31% · Wind 12 km/h · UV 3"). A hike without an area offers **Add area**. A hike further out says when the forecast becomes available, and a past hike shows no panel. Offline: "Couldn't load the forecast." + "You're offline." + Retry. It fetches once per area and date, so ticking items or rotating never calls the API again. Under the values, up to 3 **suggestion chips** ("+ Rain jacket", "+ Warm layer", "+ Sunscreen"…) come from the forecast's rain, cold, heat, UV and wind; tapping one adds that item to the list, and an item already on the list ("Raincoat", "Fleece"…) hides its chip. A **°C | °F** switch on the panel changes the units (°F also shows wind in mph); the choice is remembered between launches and applies to every hike.
- **Map tab:** 10 famous Lebanese hiking spots as markers on a full-color map with hill shading, and as rows below it. Tapping a marker or a row zooms to that spot and draws its nearest marked trail; the panel below lists the trails within 4 km (or just the nearest one) with their length and a rough walking time (one way at 3 km/h, without breaks or climbs). Tapping another trail draws that one instead, and the map can be zoomed and dragged the whole time. **Plan a hike here** opens the New hike form with the route name and the area already filled in, so the hike gets its forecast. The spots and trails are bundled with the app, so the rows and trail lists work offline; the map background needs internet the first time, and without it the map area says "Couldn't load the map. The list below still works." with Retry. The map never uses or asks for your location.

**Out of scope:** live navigation, location tracking, emergency guidance and safety guarantees.

## How to run it

**You need:** a recent Android Studio (it includes the JDK), and an Android phone or emulator running Android 8.0 (API 26) or newer.

1. Clone the repository:
   ```
   git clone https://github.com/Kerbagio/sentiero-kerbagio.git
   ```
2. In Android Studio: **File → Open**, then pick the `sentiero-kerbagio` folder. Wait for the Gradle sync to finish.
3. Choose a device (a phone with USB debugging, or an emulator) and press **Run ▶**.

From the command line instead:
```
./gradlew installDebug        # Windows: gradlew.bat installDebug
```

**To try the feature:** tap **New hike**, enter a route name, pick a date and a difficulty, then tap **Save hike**. Tick a few items, close the app completely, and open it again: the ticks are still there.

## Tests

```
./gradlew test                  # JVM unit tests: TemplatesTest, HikeDetailViewModelTest, HikeFormViewModelTest, PlaceTest, ForecastCardPolicyTest, ForecastFormatTest, PlaceAliasesTest, ExtraPlacesTest, PlaceSkeletonTest, DateLabelsTest, CompletedRowTest, MarkDoneViewModelTest,
                                #   AreaSearchStateTest, SuggestionRulesTest, JsonFixturesTest, WeatherRepositoryTest, JournalRulesTest,
                                #   TrailRulesTest, LandmarkDataTest, LandmarkMapViewModelTest (all offline: saved JSON + fakes)
./gradlew connectedAndroidTest  # on a device: TripDaoTest, RoomTripRepositoryTest
```

## How it's built

Kotlin, Jetpack Compose, Material 3, Navigation Compose (type-safe routes), ViewModel + StateFlow, Room, Preferences DataStore (the °C | °F setting), and Retrofit with kotlinx.serialization for the Open-Meteo weather API (free, no key): place search on the New hike form and the forecast panel on the detail screen. The map is [MapLibre Native](https://maplibre.org/) (free, no key), hosted in Compose with `AndroidView`.

```
Screens (Compose) → ViewModel (StateFlow) → Repository → DAO (Room) → sentiero.db on the phone
```

| Folder | What's in it |
|---|---|
| `app/src/main/java/com/anthony/sentiero/ui/` | The screens (Upcoming, Map, Completed, New hike, hike detail), their ViewModels, and navigation |
| `app/src/main/java/com/anthony/sentiero/data/` | The repositories and the °C | °F setting (DataStore), plus the Room database, entities and DAOs in `local/`, and the Open-Meteo Retrofit interfaces and JSON types in `remote/` |
| `app/src/main/assets/landmarks.json` | The hiking spots and trails shown on the Map tab |
| `app/src/main/java/com/anthony/sentiero/domain/` | Plain models and rules: the starting packing lists (`Templates.kt`), forecast suggestions, trail lengths (`Landmarks.kt`) |
| `docs/` | Design document, specs and plan |

## Next steps toward the final

- Edit a hike, edit a journal entry, and move a completed hike back to Upcoming
- Search in the Completed tab

## Data sources

- Weather and place search: [Open-Meteo](https://open-meteo.com/) (free, no key).
- Lebanese place names and spellings: [GeoNames](https://www.geonames.org/) (CC BY 4.0).
- Extra place coordinates: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, available under the Open Database License (ODbL).
- The bundled files in `app/src/main/resources/places/` are built by `tools/build_place_data.py` from GeoNames' Lebanon file ([LB.zip](https://download.geonames.org/export/dump/LB.zip)): `python tools/build_place_data.py LB.txt cache.json` (it asks Open-Meteo once per place name, so the first run takes about 20 minutes).
- Map background: [OpenFreeMap](https://openfreemap.org/) (Liberty style, free, no key), © OpenMapTiles, data from OpenStreetMap. Hill shading: [Terrain Tiles](https://registry.opendata.aws/terrain-tiles/) (Mapzen, AWS Open Data).
- Trails on the Map tab: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors (ODbL), captured on 12 Dec 2026. To refresh them, run `python tools/fetch_trails.py path/to/cache-folder` (Python only, no extra packages; about 8 minutes). It reads the spots from `tools/landmarks_seed.json`, asks the Overpass API once per spot, and rewrites `landmarks.json`. Lines can be out of date: check the route locally before you go.
