# Member 3 — Observation Session Planner & Equipment Matcher

## User Story

> As a backyard stargazer, I want to record my telescope equipment and generate an observation
> schedule matching my optical limits and tonight's sky conditions, so that I can focus on celestial
> targets that are physically resolvable from my location.

This story is delivered by one primary planning use case (UC2), equipment profile management (UC1),
session persistence (UC3), and checklist export (UC4).

| ID  | Use case                      | Package (`use_case/…`) | Priority  |
|-----|-------------------------------|------------------------|-----------|
| UC1 | Manage Telescope Equipment    | `manage_equipment`     | Secondary |
| UC2 | Generate Observation Plan     | `plan_session`         | Primary   |
| UC3 | Save & Load Observation Plans | `manage_sessions`      | Secondary |
| UC4 | Export Session Checklist      | `export_checklist`     | Secondary |

---

## UC1 — Manage Telescope Equipment

**Primary actor:** User (backyard stargazer)

**Preconditions**
- The application is running and the Session Planner screen is open.

**Main Success Scenario**
1. The user opens the equipment configuration panel and enters an equipment name, aperture (mm),
   telescope focal length (mm), eyepiece focal length (mm), and optional eyepiece apparent field of
   view (degrees, default `52.0°`).
2. The user clicks **Save Equipment**.
3. The system validates all optical dimensions (BR1).
4. The system persists the `TelescopeEquipment` profile to local JSON storage via
   `EquipmentDataAccessInterface`.
5. The system refreshes the equipment selector, selects the saved profile, and updates the optical
   limit summary panel (Rayleigh limit, limiting stellar magnitude, magnification, and true FOV).

**Extensions**
- **1a.** The user edits or deletes an existing equipment profile → the system validates changes (on
  edit), updates local storage, and refreshes the selector.
- **3a.** The equipment name is blank → the system shows "Please enter a name for your telescope
  profile." Nothing is saved.
- **3b.** Aperture, telescope focal length, eyepiece focal length, or eyepiece AFOV is missing, not
  a finite number, or `<= 0` (or AFOV `> 120°`) → the system shows a field-specific validation
  error. Nothing is saved.
- **4a.** Local storage cannot be written → the system shows "Could not save equipment profile." The
  stored profiles remain unchanged.
- **5a.** On startup, no profiles exist yet → the system shows an empty equipment list with "Add a
  telescope profile to start planning."
- **5b.** On startup, the equipment file is corrupted → the system shows "Could not read saved
  equipment profiles." and loads an empty list without overwriting the file.

**Postconditions**
- The saved `TelescopeEquipment` profile is persisted locally and survives an application restart.

---

## UC2 — Generate Observation Plan

**Primary actor:** User (backyard stargazer)
**External systems / datasets:**
- Local bundled Messier Catalog CSV (`src/main/resources/catalog/messier_catalog.csv`)
- 7Timer! ASTRO API (`https://www.7timer.info/bin/astro.php`)

**Preconditions**
- The Session Planner screen is open and at least one `TelescopeEquipment` profile is selected.

**Main Success Scenario**
1. The user selects a `TelescopeEquipment` profile, enters observer latitude (`[-90, 90]`) and
   longitude (`[-180, 180]`), chooses an observation date/time (default: current local time), and
   optionally sets a minimum altitude cutoff (default `15.0°`, range `[0.0°, 90.0°]`).
2. The user clicks **Generate Plan**.
3. The system validates the coordinates, minimum altitude cutoff, observation timestamp, and
   selected equipment (BR1–BR2).
4. The system loads Messier targets from `TargetCatalogGatewayInterface` (local CSV).
5. For each target, the system computes its altitude angle above the horizon for the observer's
   location and timestamp (BR3) and filters out targets below the minimum altitude cutoff.
6. The system queries `WeatherGatewayInterface` (7Timer! ASTRO API) for tonight's cloud cover,
   seeing, and transparency at the observer's coordinates.
7. The system evaluates each above-horizon target using `WeatherAugmentedStrategy` (an
   implementation of `TargetEvaluationStrategy`), computing optical visibility status
   (`Resolvable`, `Faint`, or `Out of Reach`), FOV fit, and a `0–100` viewing quality score (BR4–BR6).
8. The system sorts targets by viewing quality score (highest first, breaking ties by altitude
   descending then target ID ascending).
9. The system updates the optical limit summary gauge and displays the ranked checklist table along
   with the tonight's sky conditions summary.

**Extensions**
- **3a.** No equipment profile is selected → the system shows "Please select or add a telescope
  profile first." No external call is made.
- **3b.** Latitude is outside `[-90, 90]`, longitude is outside `[-180, 180]`, or a coordinate is
  non-numeric / non-finite → the system shows a coordinate validation error. No external call is
  made.
- **3c.** Minimum altitude cutoff is outside `[0, 90]` or non-finite → the system shows "Minimum
  altitude must be between 0 and 90 degrees." No external call is made.
- **4a.** The local Messier catalog resource cannot be read or contains no valid rows → the system
  shows "Could not load the Messier target catalog."
- **4b.** Individual CSV rows have malformed coordinates or missing numeric fields → the system
  skips invalid rows and continues with valid targets.
- **6a.** **Graceful degradation (7Timer! offline/failure):** The 7Timer! ASTRO request fails, times
  out, returns a non-200 status, or returns malformed JSON → the Interactor catches the gateway
  exception, automatically falls back to `OpticalOnlyStrategy`, generates the plan using pure
  optical and altitude rules, and displays a warning banner: *"Weather service unavailable —
  showing optical-only plan."*
- **7a.** No targets are above the minimum altitude cutoff (or all visible targets are out of
  reach) → the system displays an empty/status-flagged table with a clear message suggesting a
  lower altitude cutoff or different observation time.

**Postconditions**
- A ranked observation checklist and optical summary are displayed. Nothing is persisted until the
  user saves the session (UC3).

---

## UC3 — Save & Load Observation Plans

**Primary actor:** User

**Preconditions**
- For saving: UC2 has generated an observation plan.
- For loading: The application is running.

**Main Success Scenario**
1. The user clicks **Save Session** after generating a plan.
2. The system creates an immutable `ObservationSession` snapshot (session ID, timestamp, observer
   latitude/longitude, selected `TelescopeEquipment`, weather summary or offline-fallback note,
   planned `ObservationTarget` list, and any linked satellite pass IDs) and persists it via
   `SessionDataAccessInterface`.
3. The system confirms "Observation session saved." and refreshes the saved sessions list.
4. When the user selects a previously saved session (including after restarting the app), the system
   loads it from local JSON storage and displays its equipment summary, sky note, and target
   checklist.

**Extensions**
- **1a.** No plan has been generated yet → the **Save Session** button is disabled.
- **2a.** Local storage cannot be written → the system shows "Could not save observation session."
  Existing saved sessions are unchanged.
- **4a.** No sessions have been saved yet → the system shows an empty list with "No saved
  observation sessions yet."
- **4b.** The stored sessions file is corrupted → the system shows "Could not read saved sessions."
  and displays an empty list without overwriting the file.

**Postconditions**
- Saved sessions survive application restarts without losing equipment or target details.

---

## UC4 — Export Session Checklist

**Primary actor:** User

**Preconditions**
- A generated or loaded observation plan with at least one target is currently displayed.

**Main Success Scenario**
1. The user clicks **Export Checklist**, chooses a format (CSV or Markdown) and destination path.
2. The system formats the session header (date/time, coordinates, equipment optical limits, weather
   or fallback status) and ranked target rows into the chosen format and writes the file.
3. The system confirms the exported file path.

**Extensions**
- **1a.** The checklist is empty → the **Export Checklist** button is disabled.
- **2a.** The destination file cannot be written → the system shows "Could not export checklist to
  the selected location."

**Postconditions**
- A standalone CSV or Markdown observing checklist file is written to disk.

---

## Business Rules

| ID  | Rule |
|-----|------|
| BR1 | Equipment optical dimensions (`apertureMm`, `focalLengthMm`, `eyepieceFocalLengthMm`) must be finite and strictly positive (`> 0`). Optional `eyepieceAfovDeg` must be finite in `(0, 120]` (default `52.0°`). |
| BR2 | Observer coordinates must be finite with `latitude` in `[-90, 90]` and `longitude` in `[-180, 180]`. Minimum altitude cutoff must be finite in `[0, 90]` (default `15.0°`). |
| BR3 | Target altitude above the horizon is computed from the target's Right Ascension and Declination, observer latitude/longitude, and UTC observation timestamp via Local Sidereal Time and Hour Angle. Targets with `altitudeDeg < minAltitudeDeg` are excluded from the schedule. |
| BR4 | Optical limits are derived solely from `TelescopeEquipment`: Rayleigh limit `theta = 138.0 / apertureMm` (arcseconds), limiting magnitude `m_limit = 2.7 + 5.0 * log10(apertureMm)`, magnification `M = focalLengthMm / eyepieceFocalLengthMm`, and true FOV `tfovDeg = eyepieceAfovDeg / M`. |
| BR5 | Each above-horizon target is classified as `OUT_OF_REACH` (`magnitude > m_limit` or `angularSizeArcsec < theta`), `FAINT` (within `1.5` mag of `m_limit` while passing Rayleigh), or `RESOLVABLE` (`m_limit - magnitude >= 1.5` and `angularSizeArcsec >= theta`), plus a boolean `fitsInFov` check (`angularSizeArcsec <= tfovArcsec`). |
| BR6 | Target scoring is encapsulated behind `TargetEvaluationStrategy`. `WeatherAugmentedStrategy` runs when 7Timer! ASTRO data is available; on any weather gateway failure, timeout, or malformed response, the interactor automatically falls back to `OpticalOnlyStrategy`. |

---

## Persistence & Member 4 Integration Notes

- **Persistence format:** Matches the repository's existing JSON/Gson persistence convention
  (`JsonReminderDataAccessObject` in `data_access/`), storing equipment profiles and saved sessions
  as versioned JSON files under the user's local app directory while keeping `com.google.gson.*`
  strictly inside `data_access/`.
- **Segregated interfaces:** `EquipmentDataAccessInterface` and `SessionDataAccessInterface` live in
  `use_case/` with lightweight `InMemory` implementations for deterministic offline unit tests.
- **Member 4 (`SatellitePass` / `ObservationReminder`) alignment:** Member 4 currently persists
  satellite reminders via `ReminderDataAccessInterface` (`entity.ObservationReminder`) and surfaces
  them in a `"My Session"` tab. `ObservationSession` stores an optional list of linked satellite
  reminder IDs (immutable copy, empty by default) so Member 3 remains independent on its own branch
  while supporting clean cross-feature wiring in a unified `AppBuilder` later.
