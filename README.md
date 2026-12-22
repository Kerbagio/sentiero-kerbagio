# Sentiero Kerbagio

A hiking trip planner and trail journal for Android ("sentiero" is Italian for trail).
Android Development final project, topic 8.

**For:** people who plan and pack for their own day hikes.

<p align="center">
  <img src="docs/screenshots/upcoming.png" width="32%" alt="Upcoming hikes, each with its packing progress">
  <img src="docs/screenshots/detail.png" width="32%" alt="A hike with its weather forecast and packing list. Two items are tagged Forgot last time">
  <img src="docs/screenshots/completed.png" width="32%" alt="Completed hikes with their notes and what was forgotten">
</p>

The pictures show demo hikes.

## What works now

The demonstrated feature: **create a hike, complete its packing items, and see the saved trip detail.**

- **New hike:** route name, a date from the Material 3 calendar, and a difficulty (Easy / Moderate / Hard). Save stays disabled until all three are set.
- **Packing checklist:** each hike starts from a list you choose: **Day-hike basics** (10, 12 or 14 items depending on the difficulty), **Winter hike** (20 to 23) or **Overnight hike** (25 to 28). Every tick is saved immediately, and "Packing · 3 of 12" shows the progress.
- **Upcoming:** hikes sorted by date, each with its packing progress. Tap one to open it.
- **Light and dark:** the app follows the phone's theme, with the same deep green top bar on every screen in both.
- **Start from your last hike:** once a hike is completed, New hike offers "Last hike: Chouf Cedars Loop (14 items)" next to these lists, and picks it by default. The new list copies the last hike's items, unpacked, with whatever you forgot last time at the top, tagged **Forgot last time** in orange; those rows fade in with a short tint when the hike opens. If that hike was deleted in the meantime, the new hike starts from the basics and says so.
- **Same route as before:** when an upcoming hike has the same route name as a completed one (any capitals or spaces), its detail shows "You hiked this on Sat 28 Nov" with the start of that hike's notes; tapping it opens that journal entry. With several, the most recent one is shown.
- **Saved on the phone:** hikes and ticks are stored in a Room (SQLite) database, so they survive closing or force-stopping the app. Only the area search and the forecast need internet. The °C | °F choice is a small setting, so it is saved with Preferences DataStore instead.
- Since the midterm: you can add your own items, and delete items with Undo.
- **Completed tab (the trail journal):** a bottom bar switches between Upcoming and Completed. Completed lists finished hikes, newest first, with two lines of notes and what you forgot ("Forgot: Headlamp +2 more"). A completed hike opens read-only in journal mode. From a hike's date on, its Upcoming row and its detail screen show **Mark as done**: a sheet asks "How did it go?", takes your notes and what you forgot (tick an item, or type one that wasn't on the list under **+ Add something you forgot**; typing an item already on the list just ticks it), and saves it all to the journal in one step, with Undo. Closing the sheet with unsaved notes asks "Discard your notes?" first.
- **Evening-before reminder:** at the end of an upcoming hike's list, **Remind me the evening before** sends a notification around 18:00 the day before: "Tomorrow: Chouf Cedars Loop", with how many items are left to pack. It arrives even if the app is closed. Android 13 and newer ask for the notification permission the first time you turn it on; if it is denied, the row says so and offers **Open settings**. Changing the hike's date moves the reminder; deleting the hike or marking it as done cancels it. After 18:00 the day before, the row says it is too late. The time is approximate because WorkManager may wait a little to save battery.
- **Search the journal:** with 3 or more completed hikes, a search field at the top of Completed filters them as you type, by route name or notes, in capitals or not. Nothing found says so and offers **Clear**.
- **Delete a hike:** the ⋮ menu on a hike's screen deletes it, with its packing list and notes, after a confirmation.
- **Edit a hike:** an upcoming hike's ⋮ menu has **Edit hike**, which opens the form filled in, to change the route name, date, difficulty or area. The packing list stays exactly as it is, even when the difficulty changes; a new date or area fetches a new forecast, and clearing the area removes it. Back leaves without saving.
- **Share a hike:** an upcoming hike's ⋮ menu has **Share hike**, which opens Android's share sheet with the route, date, difficulty, area and what to bring, ready to send through any app. A completed hike has no Share, so your notes stay private.
- **Move back to Upcoming:** on a completed hike, the ⋮ menu also has "Move back to Upcoming". The hike returns to Upcoming in date order and keeps its notes and what you forgot.
- **Edit journal:** a completed hike shows **Edit journal** under its notes. It opens the same "How did it go?" sheet to change the notes and what you forgot; items added after the hike can be removed with ✕, the list's own items can't. The hike keeps its place in Completed.
- **Area (optional)** on the New hike form: type a village or town and pick the right match from Open-Meteo's place search (for example "Bsharri, North Lebanon"). Results appear as you type, a moment after you stop (from 2 letters); Search on the keyboard searches at once. The search covers Lebanon only and understands how Lebanese names are really written: it tries what you typed, then the known spelling of 7,619 variants ("Bcharre", "Becharre" or "Besherri" find Bsharri; "Baskinta" finds Beskinta; "Jbeil" finds Byblos), then a sound-alike match for spellings in no list ("Beskenta" finds Beskinta). Places Open-Meteo doesn't list, like Laqlouq, Jeita or Qadisha Valley, come from a small built-in list with coordinates and get a forecast like any other area. The hike saves the area for its forecast. Without a pick, the hike still saves, just without an area. Offline, the field shows "Couldn't search right now." with Retry.
- **Forecast panel** on the hike detail: for a hike with an area dated within the next 16 days, it shows the day's forecast from Open-Meteo ("1° to 6° · Rain 31% · Wind 12 km/h · UV 3"). A hike without an area offers **Add area**. A hike further out says when the forecast becomes available, and a past hike shows no panel. Offline: "Couldn't load the forecast." + "You're offline." + Retry. It fetches once per area and date, so ticking items or rotating never calls the API again. Under the values, up to 3 **suggestion chips** ("+ Rain jacket", "+ Warm layer", "+ Sunscreen"…) come from the forecast's rain, cold, heat, UV and wind; tapping one adds that item to the list, and an item already on the list ("Raincoat", "Fleece"…) hides its chip. A **°C | °F** switch on the panel changes the units (°F also shows wind in mph); the choice is remembered between launches and applies to every hike.
- **Map tab:** 32 hiking trails from Akkar to Rashaya, all drawn on one map with hill shading: 22 sections of the Lebanon Mountain Trail, the Baskinta Literary Trail, and well-known shorter ones such as Jabal Moussa, Horsh Ehden, the Cedars of God and the old road to Qornet es Sawda. The five trails from Maasser el Chouf to Rashaya show a travel warning when opened, because official travel advice is to avoid that area; no warning doesn't mean a trail is guaranteed safe. The color is the difficulty: green easy, blue moderate, red hard, black very hard, with a color key on the map and the name of the difficulty in every row. Each trail has a dot at both ends and a hiker in the middle. Tapping the hiker, the line or the row below zooms to that trail, fades the others, marks **Start** and **Finish**, shows the walking direction, and lists the distance, time, climb and descent. The map can be zoomed and dragged the whole time, and tapping the **Hiking trails** heading closes the list to give the map the whole screen. **Plan this hike** opens the New hike form with the name, difficulty and area already filled in, so the hike gets its forecast. The trails are bundled with the app, so the rows and details work offline; the map background needs internet the first time, and without it the map area says "Couldn't load the map. The list below still works." with Retry. The map never uses or asks for your location.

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
./gradlew test                  # JVM unit tests: TemplatesTest, HikeDetailViewModelTest, HikeFormViewModelTest, PlaceTest, ForecastCardPolicyTest, ForecastFormatTest, PlaceAliasesTest, ExtraPlacesTest, PlaceSkeletonTest, DateLabelsTest, CompletedRowTest, CompletedViewModelTest, MarkDoneViewModelTest,
                                #   AreaSearchStateTest, SuggestionRulesTest, JsonFixturesTest, WeatherRepositoryTest, JournalRulesTest,
                                #   ReminderTimeTest, ReminderRowTest, ShareHikeTest, TrailRulesTest, TrailDataTest, TrailMapViewModelTest (all offline: saved JSON + fakes)
./gradlew connectedAndroidTest  # on a device: TripDaoTest, RoomTripRepositoryTest
```

## How it's built

Kotlin, Jetpack Compose, Material 3, Navigation Compose (type-safe routes), ViewModel + StateFlow, Room, Preferences DataStore (the °C | °F setting), and Retrofit with kotlinx.serialization for the Open-Meteo weather API (free, no key): place search on the New hike form and the forecast panel on the detail screen. The evening-before reminder is a WorkManager job that shows a notification. The map is [MapLibre Native](https://maplibre.org/) (free, no key), hosted in Compose with `AndroidView`.

```
Screens (Compose) → ViewModel (StateFlow) → Repository → DAO (Room) → sentiero.db on the phone
```

**Permissions:** internet (forecast, place search, map) and notifications (only if you turn a reminder on). WorkManager and MapLibre add a few that Android grants without asking, such as running again after a restart and checking the network. The app never asks for your location.

| Folder | What's in it |
|---|---|
| `app/src/main/java/com/anthony/sentiero/ui/` | The screens (Upcoming, Map, Completed, New hike, hike detail), their ViewModels, and navigation |
| `app/src/main/java/com/anthony/sentiero/data/` | The repositories and the °C | °F setting (DataStore), plus the Room database, entities and DAOs in `local/`, and the Open-Meteo Retrofit interfaces and JSON types in `remote/` |
| `app/src/main/java/com/anthony/sentiero/reminder/` | The evening-before reminder: scheduling the WorkManager job, the worker, and the notification |
| `app/src/main/assets/trails.json` | The hiking trails shown on the Map tab |
| `app/src/main/java/com/anthony/sentiero/domain/` | Plain models and rules: the starting packing lists (`Templates.kt`), forecast suggestions, trail difficulty, time and length (`Trails.kt`) |
| `docs/` | Design document, specs and plan |

## Next steps toward the final

- **Look:** settings for the theme (same as phone, light, dark) and the units
- **Choose:** "Where should I go?" shows one day's forecast at every trail on the map, filtered by difficulty and hours; a planned hike with rain offers a drier day nearby
- **Prepare:** a trail on each hike, picked from the map or drawn by hand, and an estimate of when you'd finish compared with sunset
- **Remember:** your completed hikes on the map, and your progress on the Lebanon Mountain Trail
- Release: accessibility check, final demo tag and APK

## Data sources

- Weather and place search: [Open-Meteo](https://open-meteo.com/) (free, no key).
- Lebanese place names and spellings: [GeoNames](https://www.geonames.org/) (CC BY 4.0).
- Extra place coordinates: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, available under the Open Database License (ODbL).
- The bundled files in `app/src/main/resources/places/` are built by `tools/build_place_data.py` from GeoNames' Lebanon file ([LB.zip](https://download.geonames.org/export/dump/LB.zip)): `python tools/build_place_data.py LB.txt cache.json` (it asks Open-Meteo once per place name, so the first run takes about 20 minutes).
- Map background: [OpenFreeMap](https://openfreemap.org/) (Liberty style, free, no key), © OpenMapTiles, data from OpenStreetMap. Hill shading: [Terrain Tiles](https://registry.opendata.aws/terrain-tiles/) (Mapzen, AWS Open Data).
- Trails on the Map tab: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors (ODbL), captured on 12 Dec 2026. Section names: [Lebanon Mountain Trail on Wikipedia](https://en.wikipedia.org/wiki/Lebanon_Mountain_Trail). Climb and descent: added up from [Open-Meteo's elevation API](https://open-meteo.com/en/docs/elevation-api), one height every 100 m. A dotted line means the exact path is missing from OpenStreetMap there.
- To refresh the trails, run `python tools/fetch_trails.py path/to/cache-folder` (Python only, no extra packages). It reads `tools/spots_seed.json` and `tools/trails_seed.json`, asks the Overpass API once for all the trails and Open-Meteo for the heights, and rewrites `trails.json`. Open-Meteo has an hourly limit: if it refuses, run the script again an hour later and it continues from the cache. Lines can be out of date: check the route locally before you go.
- Which trails get the travel warning: the [UK's travel advice for Lebanon](https://www.gov.uk/foreign-travel-advice/lebanon), read on 12 Dec 2026. Check it again before adding a trail.
- Trail difficulty: [Shenandoah National Park's hiking difficulty formula](https://www.nps.gov/shen/planyourvisit/how-to-determine-hiking-difficulty.htm) (climb and distance), with its two lowest levels joined as Easy. Walking time: 15 minutes per km plus 10 minutes per 100 m of climb, a form of [Naismith's rule](https://en.wikipedia.org/wiki/Naismith%27s_rule), without breaks. Both are estimates, not safety advice.
- Packing lists: the winter list follows the US National Park Service's [winter hiking essentials](https://www.nps.gov/articles/000/winterhikingtips.htm), and the overnight list the Appalachian Trail Conservancy's [backpacking checklist](https://appalachiantrail.org/wp-content/uploads/2026/10/Overnight_Backpacking_Checklist-ATC.pdf), both read on 22 Dec 2026 and shortened for this app. They are a starting point, not safety advice.
- Icons: [Material Symbols](https://github.com/google/material-design-icons) (Apache 2.0).
