# Sentiero Kerbagio — weekly plan

Written 2026-11-01. It is built from the approved design doc (`docs/designs/hiking-trip-planner.md`), `docs/plan.md`, Spec 1 (`docs/specs/01-midterm-slice.md`) and Spec 2 (`docs/specs/02-rest-of-mvp.md`). Nothing is built yet (no commits). Task numbers 2.1-2.17 are Spec 2's child issues, and their hours come from the specs.

## Re-plan, Mon 23 Nov
The real dates: **the midterm presentation is Tue 24 Nov** (the slice is built, and the deck and README are ready), and **the final is around Sun 20 Dec**. Weeks 1-2 are kept below as history. Weeks 3-5 are replaced by weeks 4-7.

- **Everything is in scope:** P1, P2, P3 (2.1-2.17) and the optional items. You chose this on 23 Nov.
- **That is ~71 h over 4 weeks, about 18 hours a week**, including the midterm week.
- **The build order stays P1 → P2 → P3** (`p1-complete` in week 5, `p2-complete` in week 6). If time runs out, only the end of P3 is at risk, dropped in the plan's order: the reminder (2.16) first.
- **Hard stop:** nothing new after Thu 17 Dec. Fri 18 – Sun 20 Dec is for the README, the release and the rehearsal.

## Added Sat 28 Nov: the landmark map (2.18)
The professor suggested a map of famous hiking spots with their trails. You chose to **add it without dropping anything**.
- **2.18 Landmark map with trails, 12.5 h** (full-color map with free hill shading), specified in Spec 2. It goes **right after `p2-complete` (week 6) and before P3**, so if time runs short the P3 drop order cuts polish first and the map stays.
- To make room in week 6, 2.12-2.14 move to week 7.
- **The total is now ~83 h. Weeks 6 and 7 are ~24-25 h each**, above the 18 h/week you planned. If week 6 ends more than 3 h behind, re-plan (see the bottom of this file). The drop order is unchanged: the reminder (2.16) first.
- Trail data is captured once with a script and bundled, because the live Overpass API took 28-46 s per request and then failed on 28 Nov.

## Re-plan, Sat 12 Dec
P1 and P2 are done, but all of 2.18 (12.5 h) was still open on the last weekend of week 6, with ~25 h already planned for week 7.
- **The evening-before reminder (2.16, 8 h) is dropped**, first in the plan's drop order. It stays specified in Spec 2 as future work, and the app asks for no notification permission.
- **2.18 runs Sat 12 - Mon 14 Dec:** trail data and rules first, then the rows, sheet, tab and prefill, and the MapLibre view last (the rest works without it).
- **Tue 15 - Thu 17 Dec:** 2.12-2.15 (9 h). If they run late, drop them in the plan's order: 2.15 Completed search first.
- Unchanged: nothing new after Thu 17 Dec. Fri 18 - Sun 20 Dec is for 2.17 and the rehearsal.

## Re-plan, Sat 19 Dec
**The final is Thu 7 Jan 2027**, not ~20 Dec. The dates above and in week 7 that count back from 20 Dec are history.
- **The evening-before reminder (2.16, 8 h) is back in scope.** It was dropped only for time, and it adds the course's week 10 topics: WorkManager, notifications and a runtime permission.
- **Order:** 2.15 → 2.16 → 2.17 → rehearsal. That is ~16.5 h, plus 1.5 h optional.
- **Hard stop:** no new features after Sun 3 Jan. If time runs short, the reminder is still dropped first.

## Added Sun 20 Dec: choose, prepare, remember (P4, 2.20-2.28)
P1-P3 are built, and there are two weeks left before the hard stop. You chose nine additions, specified in Spec 2:
- **Look:** green top bar (2.20), settings with theme and units (2.21)
- **Choose:** where should I go on a given day, filtered by difficulty and hours (2.27), a better day for a planned hike (2.28)
- **Prepare:** a trail on each hike, picked or drawn (2.22, 2.23), finish before dark (2.26)
- **Remember:** my hikes on the map (2.24), Lebanon Mountain Trail progress (2.25)

That is ~31 h, plus ~6.5 h for the release and rehearsal: about 18 h/week.
- **Drop order if late:** 2.28, then 2.25, then 2.23 (choosing a trail stays).
- **Hard stop unchanged:** nothing new after Sun 3 Jan, and 2.17 is never dropped.
- **Left for the "next steps" slide:** my own walking pace, packing from the trail (water, snow), a year recap, the next trail to try, the day's weather saved in the journal, "one year ago", photos.

## Original assumptions (1 Nov, kept for history)
- **10 hours a week.** You didn't say how many hours you have, so this is the default. The budget check below shows what it buys.
- **5 weeks, Mon 2 Nov – Sun 6 Dec,** instead of the default 4, because the design doc assumes the final around Sun 6 Dec. When the real date is announced, I re-plan.
- **Week 1 is the midterm** (Spec 1), due on or before Sun 8 Nov. That date is fixed, so week 1 is planned at what the midterm needs, not at 10 h.

## Budget check

| Scope | Hours | Average over 5 weeks | Fits 10 h/week? |
|---|---|---|---|
| Midterm (Spec 1) | 15.5 h | all in week 1 | No: week 1 runs 5.5 h over (fixed date) |
| **Cut line** = midterm + P1 (2.1-2.7) + release (2.17) | 54.5 h | ~11 h | Only just: about 10% slack instead of 20% |
| + P2, the loop (2.8-2.11) | 70.5 h | ~14 h | No |
| + P3, polish (2.12-2.16) | 87.5 h | ~17.5 h | No |

What ships by ~6 Dec at each pace:
- **10 h/week:** the cut line. That means all four brief bullets, every API state and the journal, but not the loop.
- **~14 h/week:** the cut line plus the loop. The demo sentence ("I forgot my headlamp at Chouf…") works.
- **~18 h/week:** everything, except perhaps the reminder, which is dropped first.

Each week below schedules the cut line as its main list. **Next if you have time** points to the following items in the build queue, so any extra hour goes into the loop first and polish second.

## Build queue (one order for every pace)

Spec 1 (bare) → midterm catch-up → 2.1 → 2.2 → 2.3 → 2.4 → 2.5 → 2.6 → 2.7 → **tag `p1-complete`** → 2.8 → 2.9 → 2.10 → 2.11 → **tag `p2-complete`** → **2.18 map** → 2.12 → 2.13 → 2.14 → 2.15 → 2.16 → 2.17 (always in the last week)

Anything not built by the deadline is dropped from the end of P3: the reminder (2.16) first, then Completed search, Edit hike, Edit journal, Move back.

## Today, Sun 1 Nov (about 45 min, before week 1)
- ~~Email the professor one line that makes the API official: "For topic 8 I'll use the Open-Meteo forecast and geocoding APIs (free, no key) for weather; I found no free trail-data API." (15 min)~~ Skipped: Open-Meteo is announced at the midterm presentation instead (demo script step 1).
- [x] Create the private GitHub repo and push the planning docs (`docs/`, `DESIGN.md`, `TODOS.md`, this file) as the first commit (30 min)

## Week 1 — Mon 2 – Sun 8 Nov · Midterm: create a hike, tick it, survive a restart (Spec 1)
**Planned: 15.5 h** (5.5 h over the assumption; the date is fixed)
- [x] Project setup: Empty Activity (Compose), minSdk 26, Kotlin serialization + KSP, Room / Navigation / lifecycle dependencies, schema export (1.5 h)
- [x] Theme from DESIGN.md: colors (dynamic color off), bundled fonts + OFL files, type scale, shapes (1.5 h)
- [x] Room: the full v1 entities, converters, DAOs with the aggregate Upcoming query, database (2 h)
- [x] Domain models, `templateFor`, `createHike` in one transaction, AppContainer, SentieroApp (1.5 h)
- [x] ViewModels: Upcoming; HikeForm (validation, 80-char cap, double-tap guard); HikeDetail (absolute ticks) (2 h)
- [x] Screens: Upcoming and the New hike form (1.5 h)
- [x] Screen: Hike detail checklist, with all copy in strings.xml (1.5 h)
- [x] Navigation: typed routes; Save opens the new hike and pops the form (1 h)
- [x] Tests: TemplatesTest, HikeDetailViewModelTest, TripDaoTest; manual restart and rotation runs (2 h) *(done in the week 2 catch-up)*
- [x] Rehearse the 5-minute demo with Database Inspector open; tag `midterm-demo` and keep its APK (1 h)


**Done when:** on a fresh install, "Jabal Moussa Reserve", Sat 14 Nov, Moderate opens with 12 items. You tick 3, force-stop, reopen, and see the same 3 ticks. The 3 tests are green, `midterm-demo` is tagged, and the rehearsal fits in 5 minutes.

**Top risk:** Navigation Compose isn't in the slides *(wrong, found 5 Dec: it is week 9)*, and the first Room/KSP build errors can eat a day.

**Fallback:** create → tick → restart is the part you can't cut. If you're behind on Thursday, move the bundled fonts and the rotation check to week 2. Never cut the restart test.

**Next if you have time:** 2.1 (week 2). Weeks 2-4 are full, so resting is also a fine use of spare time.

## Week 2 — Mon 9 – Sun 15 Nov · Finish the midterm properly, edit the checklist, build the weather data layer
**Planned: 13.5 h** (the midterm was built bare; 2.7 Delete moved to week 5)
- [x] Midterm catch-up: the DESIGN.md theme (colors, bundled fonts, type, shapes) (1.5 h)
- [x] Midterm catch-up: TemplatesTest, HikeDetailViewModelTest, TripDaoTest (2 h)
- [x] Midterm catch-up: copy into strings.xml, 80-char cap + counter, double-tap guard, "Couldn't save" snackbar, relative date labels (1 h)
- 2.1 Checklist editing: built on 14 Nov, Accept checked in week 4 ✓
- 2.2 Weather data layer: not started → moved to week 4


**Done when:** the app uses the DESIGN.md theme and Spec 1's 3 tests pass; adding, deleting and Undo work on the emulator; `./gradlew test` passes the 12 new weather tests.

**Top risk:** the professor hasn't confirmed the API, or the converter or JSON setup fights you.

**Fallback:** fixtures and fake APIs keep every test offline, and the `WeatherRepository` interface isolates a change of provider. If you have no answer by Monday, ask the professor in person.

**Next if you have time:** start 2.3 (week 3).

## Week 3 — Mon 16 – Sun 22 Nov
No planned work was done this week. 2.1 had already been built on 14 Nov; 2.2-2.4 move to weeks 4-6.

## Week 4 — Mon 23 – Sun 29 Nov · Midterm presentation, then all the weather (P1)
**Planned: ~16.5 h**
- [x] Deck cut to 6 slides for the brief, README written, repo pushed and made public (Mon 23 Nov)
- [x] **Tue 24 Nov: present the midterm** (deck: `presentation/Sentiero-Midterm.pptx`, notes: `docs/MIDTERM_CHEATSHEET.md`)
- [x] 2.1 Accept check on the phone: add an item, delete it, Undo, zero-items text; then tick it here (0.5 h) *(passed Mon 23 Nov; tests 9/9 green)*
- [x] 2.2 Retrofit + kotlinx converter, INTERNET permission, AppContainer wiring (1 h)
- [x] 2.2 `GeocodingApi`, `ForecastApi`, DTOs with nullable fields (1 h)
- [x] 2.2 `OpenMeteoWeatherRepository`: mapping, rounding, failure classes, `Sentiero/Weather` log (1.5 h)
- [x] 2.2 Fixtures (capture Tripoli with curl) + JsonFixturesTest, WeatherRepositoryTest, PlaceTest (1.5 h) *(done Sat 28 Nov: 17/17 JVM tests green, no catch-alls; Accept 3 then passed on the phone with 2.4: `forecast … -> Failed(OFFLINE) UnknownHostException`)*
- [x] 2.3 `AreaSearchState`: search on submit, 2-letter minimum, cancel the previous job (1.5 h)
- [x] 2.3 `AreaSearchField`: Editing / Picked, results, Empty / Error + Retry (1.5 h)
- [x] 2.3 Form: "Area (optional)", the "No place selected" hint, area saved on create (1 h)
- [x] 2.3 Tests: AreaSearchStateTest ×4, HikeFormViewModelTest ×1 (1 h) *(Accept 1-8 checked on the phone Sat 28 Nov over adb; 22/22 JVM tests green; picked area confirmed in the database)*
- [x] 2.4 `ForecastCardPolicy` + ForecastCardPolicyTest ×6 (1 h)
- [x] 2.4 HikeDetailViewModel forecast state (key, job, Retry) + HikeDetailViewModelTest ×3 (2 h)
- [x] 2.4 `ForecastPanel`: every state at one minimum height, values line with UV, attribution (2 h)
- [x] 2.4 Add-area sheet (1 h) *(Accept 1-7 checked on the phone Sat 28 Nov over adb; 32/32 JVM tests green)*

- [x] *(unplanned, Sat 28 Nov)* Place search in Lebanon only, with Lebanese spellings and extra places (Spec 2 decision 14, ~4 h): `countryCode=LB`, 7,619 spellings from GeoNames, a sound-alike match, 16 OpenStreetMap places, `tools/build_place_data.py`

**Done when:**
- The midterm is presented and 2.1 is ticked.
- "Faraya" makes you pick (Guinea is listed first), and "zzqx" shows the Empty text.
- In airplane mode the panel shows "Couldn't load the forecast." and "You're offline.", and Retry recovers after you reconnect.
- A hike with an area dated today + 16 shows "Forecast available from …"; a hike with no area offers Add area; a past-dated hike shows no panel.

**Top risk:** the heaviest week starts with the presentation, and async state bugs (out-of-order results, refetching on rotation, a Loading that never ends) can eat time.

**Fallback:** AreaSearchStateTest's gated fake reproduces ordering bugs, so fix them in the test first. Whatever of 2.4 is left moves to Monday of week 5.

## Week 5 — Mon 30 Nov – Sun 6 Dec · Completed, Mark as done, Delete → `p1-complete`, then chips
**Planned: ~18 h**
- [x] 2.5 `observeCompleted` query + mapping + TripDaoTest ×3 (1 h)
- [x] 2.5 `Completed` route, bottom bar, `openTab` (1 h)
- [x] 2.5 CompletedScreen + ViewModel (rows, empty state), `shortDate` + DateLabelsTest (1.5 h)
- [x] 2.5 Journal mode (read-only) + due rows on Upcoming (1.5 h) *(Accept 1-6 checked on the phone Sat 28 Nov; TripDaoTest 5/5 on the phone, 50/50 JVM tests)*
- [x] 2.6 Repository: `journalSource`, the `saveJournal` transaction, `reopenHike` + tests ×3 (2 h)
- [x] 2.6 MarkDoneViewModel (draft, `hasChanges`, double-tap guard) + tests ×3 (2 h)
- [x] 2.6 MarkDoneSheet + the discard gate (2 h)
- [x] 2.6 Both hosts (pinned button on detail, row button on Upcoming) + Undo snackbar (1 h) *(Accept 1-7 checked on the phone Sat 28 Nov; found and fixed: Back skipped the discard dialog; RoomTripRepositoryTest 5/5 on the phone, 53/53 JVM tests)*
- [x] 2.7 Delete hike: ⋮ menu, confirmation dialog, cascade, `Deleted` state, cascade test; tag `p1-complete` (2 h) *(Accept 1-3 checked on the phone Sat 28 Nov; TripDaoTest 6/6)*
- [x] 2.8 Suggestion chips (P2) (4 h) *(Accept 1-3 checked on the phone Fri 4 Dec; SuggestionRulesTest 7/7, 64/64 JVM tests)*
- [x] *(unplanned, Fri 4 Dec)* °C | °F switch on the forecast panel, °F also shows mph, remembered between launches (Spec 2 decision 15, ~1.5 h)
- [x] *(unplanned, Fri 4 Dec)* Area search as you type, 400 ms after the last key press (Spec 2 decision 16, ~0.5 h)

**Done when:**
- A hike dated today can be marked done from its row and from its detail; it moves to Completed with its notes and "Forgot: …", and Undo brings it back.
- Swipe, Back and a scrim tap with typed notes all ask "Discard your notes?".
- Delete removes a hike and its items. `p1-complete` is tagged: all four brief bullets work.
- The forecast suggests packing items as chips.

**Top risk:** the Mark as done sheet (draft, discard gate, two hosts) is the most complex UI in the app.

**Fallback:** ship the detail host first; the Upcoming row button reuses the same sheet. If the week runs over, 2.8 moves to Monday of week 6.

## Week 6 — Mon 7 – Sun 13 Dec · The loop (P2) → `p2-complete`, then the landmark map
**Planned: ~24 h** (was ~19 h; 2.18 added on 28 Nov, 2.12-2.14 moved to week 7)
- [x] 2.9 Start from last hike + memory tag + arrival (6 h) *(Accept 2, 3, 4, 6 checked on the phone over adb Fri 4 Dec; Accept 1 not shown (completed hikes exist), Accept 5 covered by RoomTripRepositoryTest; 65/65 JVM tests, 13/13 on the phone)*
- [x] 2.10 Add something you forgot (4 h) *(Accept 1-4 checked on the phone over adb Sat 5 Dec on a throwaway hike, then deleted; 67/67 JVM tests, RoomTripRepositoryTest 8/8 on the phone)*
- [x] 2.11 Same-route note; tag `p2-complete` (2 h) *(Accept 1-4 checked on the phone over adb Sat 5 Dec on throwaway hikes, then deleted; JournalRulesTest 4/4, 71/71 JVM tests)*
- [x] 2.18 Capture script `tools/fetch_trails.py` + `landmarks_seed.json` → `assets/landmarks.json` (2 h) *(captured Sat 12 Dec: 10 spots, 16 different trails, 97 KB)*
- [x] 2.18 `Landmarks.kt` rules, `AssetLandmarkRepository` + LandmarkDataTest ×4, TrailRulesTest ×3 (2 h) *(78/78 JVM tests)*
- [x] 2.18 MapLibre dependency, `MapLibreView` (AndroidView + lifecycle), marker and trail layers, marker taps, hill shading (4.5 h)
- [x] 2.18 Landmark rows, the trail sheet, the tile error state + LandmarkMapViewModelTest ×2 (2 h)
- [x] 2.18 Map tab, `HikeForm(landmarkId)` prefill + HikeFormViewModelTest ×1 (1.5 h)
- [x] 2.18 README (Map tab, MapLibre + OpenFreeMap, OSM data and how to refresh it) + attribution check (0.5 h) *(Accept 1-8 checked on the phone over adb Sat 12 Dec on a throwaway hike, then deleted; found and fixed: the spinner never ended offline; 81/81 JVM tests)*
- [x] 2.18 Redesign at your request: 32 trails colored by difficulty, hikers, Start and Finish, climb and time *(checked on the phone over adb Sat 12 Dec: taps on hikers, lines and rows, zoom, rotation, Back, prefilled form, dark theme; 83/83 JVM tests)*

**Done when:** the demo sentence works: forgetting the headlamp at Chouf puts it first on the next hike's list. `p2-complete` is tagged. On the Map tab, tapping Ehden to Qannoubine shows it from Start to Finish, and **Plan this hike** opens a filled-in form whose hike shows the Ehden forecast.

**Top risk:** 2.9 touches the form, the template chips and the motion from DESIGN.md at once. MapLibre inside Compose (AndroidView, lifecycle, layers) is new and outside the slides.

**Fallback:** P2 comes first. Capture the trail data early in the week: if Overpass is down for a whole day, try the mirror the next day. The rows and the sheet work without the map view, so if the map view fights you, demo the rows + sheet + Plan a hike here first and finish the map view on Monday of week 7.

## Week 7 — Mon 14 – Sun 20 Dec · Polish, release, rehearse (final ~Sun 20 Dec)
**Planned: ~17 h, plus what is left of 2.18** (was ~25 h; 2.16 dropped on 12 Dec)
- [x] 2.12 Move back to Upcoming (P3) (1 h) *(Accept 1-2 checked on the phone over adb Thu 17 Dec on a throwaway hike, then deleted; 83/83 JVM tests)*
- [x] 2.13 Edit journal (P3) (2 h) *(Accept 1-2 checked on the phone over adb Thu 17 Dec on a throwaway hike, then deleted; RoomTripRepositoryTest 9/9 on the phone, 83/83 JVM tests)*
- [x] 2.14 Edit hike (P3) (4 h) *(Accept 1-3 checked on the phone over adb Thu 17 Dec on a throwaway hike, then deleted; also Back discards; RoomTripRepositoryTest 10/10 on the phone, 84/84 JVM tests)*
- 2.15, 2.16, 2.17 and the rehearsal moved to weeks 8-10 (see the 19 Dec re-plan)

**Done when:** 2.12-2.14 are ticked.

## Week 8 — Sat 19 – Sun 27 Dec · P3 done, trails on hikes
**Planned: ~19 h left** after 2.15, 2.16 and 2.19
- [x] 2.15 Completed search (P3) (2 h) *(Accept 1-3 checked on the phone over adb Sat 19 Dec, with 2 hikes in a temporary copy of the app; also rotation and the Search key; 87/87 JVM tests)*
- [x] 2.16 Evening-before reminder (P3) (8 h) *(Accept 1-6 checked on the phone (Android 14) over adb Sat 19 Dec in a temporary copy of the app with an adjustable clock; Mark as done and date moves covered by RoomTripRepositoryTest; found and fixed: Open settings appeared under the navigation bar; Accept 7, Android 8-12, not checked: no such device; 19/19 tests on the phone, 92/92 JVM tests)*
- [x] 2.19 Share hike (P3, added 20 Dec) (1 h) *(Accept 1 and 3 checked on the phone over adb Sun 20 Dec, with and without an area, on a throwaway hike, then deleted; the empty list is covered by ShareHikeTest; 94/94 JVM tests)*
- [x] 2.20 Green top bar (P4) (1 h) *(Accept 1-2 checked on the phone over adb Tue 22 Dec: all five screens, the ⋮ menu and the Mark as done sheet, in light and dark; 94/94 JVM tests)*
- [x] 2.18 Closable trail list on the Map tab, at your request *(checked on the phone over adb Tue 22 Dec: close and reopen, a trail opened while closed, Back, switching tabs, rotation; 94/94 JVM tests)*
- [x] Bug fixes from a full check of the app, at your request: text left in the forgotten-item field, Undo after two deletes, the keyboard covering fields and results, a second copy of the app from a reminder, a crash when a tick can't be saved, TalkBack names *(checked on the phone over adb Tue 22 Dec on a throwaway hike, then deleted; the failed save by unit test only; 97/97 JVM tests)*
- [x] 2.29 Winter and overnight packing lists, at your request (P4) *(Accept 1-3 checked on the phone over adb Tue 22 Dec with Hard, in light and dark, on a throwaway hike, then deleted; 101/101 JVM tests, RoomTripRepositoryTest 14/14 on the phone)*
- [ ] 2.21 Settings: theme and units (P4) (3 h)
- [ ] 2.22 A trail on each hike, database version 2 (P4) (6 h)
- [ ] 2.23 Draw my own trail (P4) (6 h)
- [ ] 2.24 My hikes on the map (P4) (3 h)

**Done when:** their Accept lists in Spec 2 pass, and the update keeps the hikes already on the phone.

**Top risk:** the migration in 2.22 touches every saved hike. Test it on a copy of the app before the real one.

**Fallback:** if 2.22 isn't solid by Sun 27 Dec, stop there, drop 2.23 and go on with 2.27, which doesn't need it.

## Week 9 — Mon 28 Dec – Sun 3 Jan · The last features, then release
**Planned: ~17 h**: features until Thu 31 Dec, release Fri 1 - Sun 3 Jan
- [ ] 2.25 Lebanon Mountain Trail progress (P4) (1.5 h)
- [ ] 2.26 Finish before dark (P4) (3 h)
- [ ] 2.27 Where should I go (P4) (5 h)
- [ ] 2.28 A better day (P4) (2.5 h)
- [ ] 2.17 Five bugs left from the 22 Dec check of the app (found by reading the code, so reproduce each one first; not counted in the hours above):
  - [ ] Unsaved journal notes and a half-filled hike form are lost if Android closes the app in the background: keep them in `SavedStateHandle` (`MarkDoneViewModel`, `HikeFormViewModel`)
  - [ ] The forecast stays on yesterday's when a hike's page is left open overnight: check the date again on resume (`HikeDetailViewModel`)
  - [ ] With only the "Hike reminders" category turned off, the app still promises a reminder: `canNotify` should check the channel too (`Notifications.kt`)
  - [ ] After moving to a new phone, reminders look on but never arrive: schedule them again at app start, or leave the database out of the backup (`AndroidManifest.xml`)
  - [ ] With the phone sideways, an open trail's numbers may get squeezed out (`TrailMapScreen.kt`)
- [ ] 2.17 Accessibility: 10-minute TalkBack pass, 200% font, 48dp targets (1 h)
- [ ] 2.17 Rotation at the 3 points, the 3 log tags, greps for catch-alls and the word "trip" (1 h)
- [ ] 2.17 Update the README (every feature, screenshots, the API, tests, scope) and a permissions review: INTERNET, plus POST_NOTIFICATIONS for 2.16 and what WorkManager adds (1 h)
- [ ] 2.17 Tag `final-demo`, attach the APK to a GitHub release (0.5 h)
- [ ] 2.17 Final-deck check: 4–6 slides covering the brief's 5 points (1.5 h)
- [ ] *(optional)* Run the JVM tests on GitHub at every push (0.5 h)
- [ ] *(optional)* Draw the architecture and one data flow for the defense (0.5 h)
- [ ] *(optional)* Write a short report, only if the course asks for one (1 h)

**Done when:** the README covers the whole app and `final-demo` is tagged with its APK.

## Week 10 — Mon 4 – Thu 7 Jan · Rehearse and present
**Planned: 1.5 h**
- [ ] Rehearse the final demo twice, timed, with Spec 2's states-on-demand recipes and defense notes (1.5 h)
- [ ] **Thu 7 Jan: present the final**

## Re-plan when
- The final date changes.
- Any week ends more than 3 h behind.
- The professor rejects Open-Meteo.

Keep ticked tasks ticked, move the rest forward and re-balance the weeks.
