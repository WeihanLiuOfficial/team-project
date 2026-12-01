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

---

## Optical Resolving & Positional Astronomy Formulas

### 1. Positional Astronomy (Target Altitude)

Given observer latitude $\phi$ (degrees), longitude $\lambda$ (degrees, east positive), target Right
Ascension $\alpha$ (hours, converted to degrees via $\alpha_{\text{deg}} = 15 \cdot \alpha$), target
Declination $\delta$ (degrees), and UTC observation timestamp (`epochSeconds`):

```text
JD   = epochSeconds / 86400.0 + 2440587.5
d    = JD - 2451545.0                                       (days since J2000.0)
GMST = (280.46061837 + 360.98564736629 * d) mod 360         (degrees in [0, 360))
LST  = (GMST + lon_deg) mod 360                             (degrees in [0, 360))
H    = LST - (15.0 * ra_hours)                              (local hour angle, degrees)
sin(alt) = sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(H)
alt_deg  = asin(clamp(sin(alt), -1.0, 1.0))
```

Targets with `alt_deg < minAltitudeDeg` (default `15.0°`, strictly excluding targets below the
horizon) are filtered out before ranking.

### 2. Optical Limits (`TelescopeEquipment`)

From aperture $D$ (`apertureMm`), telescope focal length $f_{\text{scope}}$ (`focalLengthMm`),
eyepiece focal length $f_{\text{eyepiece}}$ (`eyepieceFocalLengthMm`), and eyepiece apparent field
of view $\text{AFOV}$ (`eyepieceAfovDeg`, default `52.0°`):

```text
Rayleigh limit (arcsec):   theta     = 138.0 / apertureMm
Limiting magnitude:        m_limit   = 2.7 + 5.0 * log10(apertureMm)
Magnification:             M         = focalLengthMm / eyepieceFocalLengthMm
True FOV (degrees):        tfovDeg   = eyepieceAfovDeg / M
True FOV (arcseconds):     tfovArcsec = tfovDeg * 3600.0
```

| Telescope profile | Aperture (mm) | Focal length (mm) | Eyepiece (mm) | AFOV (°) | Rayleigh limit (") | Limiting mag | Magnification | True FOV |
|-------------------|---------------|-------------------|---------------|----------|--------------------|--------------|---------------|----------|
| 50 mm refractor   | 50            | 600               | 25            | 52.0     | 2.76               | 11.19        | 24.0×         | 2.17° (130.0') |
| 100 mm refractor  | 100           | 1000              | 25            | 52.0     | 1.38               | 12.70        | 40.0×         | 1.30° (78.0')  |
| 200 mm Dobsonian  | 200           | 1200              | 25            | 52.0     | 0.69               | 14.21        | 48.0×         | 1.08° (65.0')  |

### 3. Optical Visibility Classification

Let $\Delta m = m_{\text{limit}} - m_{\text{target}}$ be the magnitude headroom and $s$ be the
target's angular size in arcseconds:

| Status         | Condition                                                    | Meaning |
|----------------|--------------------------------------------------------------|---------|
| `OUT_OF_REACH` | $m_{\text{target}} > m_{\text{limit}}$ or $s < \theta$       | Too faint for aperture or smaller than Rayleigh resolving limit |
| `FAINT`        | $s \ge \theta$ and $0 \le \Delta m < 1.5$                    | Theoretically detectable but near the telescope's brightness limit |
| `RESOLVABLE`   | $s \ge \theta$ and $\Delta m \ge 1.5$                        | Comfortably above both brightness and angular resolution limits |

Field-of-view fitting is tracked separately as `fitsInFov = (angularSizeArcsec <= tfovArcsec)` so
large bright objects (such as M31) remain `RESOLVABLE` while indicating they span beyond a single
eyepiece view.

---

## Target Evaluation Strategies (`TargetEvaluationStrategy`)

### `OpticalOnlyStrategy` (Offline / Fallback Mode)

Produces a `0–100` viewing quality score using altitude and optical feasibility alone:

- If status is `OUT_OF_REACH`, `opticalScore = 0.0`.
- Otherwise:

```text
altitudePts  = 40.0 * clamp(alt_deg, 0.0, 90.0) / 90.0
magnitudePts = 45.0 * clamp((m_limit - m_target) / 6.0, 0.0, 1.0)
fovPts       = 15.0 if fitsInFov else 5.0
opticalScore = altitudePts + magnitudePts + fovPts
```

### `WeatherAugmentedStrategy` (7Timer! ASTRO Mode)

7Timer! ASTRO returns forecast indices where **lower is better**:

| 7Timer! field  | Range | Best (`1`)      | Worst (`max`)     | Weight |
|----------------|-------|-----------------|-------------------|--------|
| `cloudcover`   | 1–9   | 0%–6% clear     | 94%–100% overcast | 0.50   |
| `seeing`       | 1–8   | < 0.5" steady   | > 2.5" turbulent  | 0.25   |
| `transparency` | 1–8   | < 0.3 mag clear | > 1.0 mag hazy    | 0.25   |

Normalized sky quality and combined score:

```text
cloudQuality        = (9 - cloudcover) / 8.0
seeingQuality       = (8 - seeing) / 7.0
transparencyQuality = (8 - transparency) / 7.0
weatherFactor       = 0.50 * cloudQuality + 0.25 * seeingQuality + 0.25 * transparencyQuality
score               = opticalScore * (0.25 + 0.75 * weatherFactor)
```

Under ideal skies (`1, 1, 1`), `weatherFactor = 1.0` and `score = opticalScore`. Under worst-case
overcast skies (`9, 8, 8`), `weatherFactor = 0.0` and `score = 0.25 * opticalScore`. `OUT_OF_REACH`
targets remain `0.0`.

**Deterministic sort order:** `score` descending, then `alt_deg` descending, then `targetId`
ascending.

---

## Worked Examples (Usable as Unit-Test Cases)

Reference observer & time: **Toronto (`lat = 43.65°`, `lon = -79.38°`) at `2026-10-15T02:00:00Z`**
(`JD = 2461328.58333`, `GMST = 53.62°`, `LST = 334.24°`), minimum altitude cutoff `15.0°`.

| Case | Scope | Alt (°) | Fits FOV | Status | `OpticalOnly` | `WeatherAugmented` (`c, s, t`) |
|------|-------|---------|----------|--------|---------------|--------------------------------|
| M31 Andromeda (`RA 0.7122 h`, `Dec +41.27°`, `mag 3.44`, `10680"`) | 200 mm | 63.23 | No | `RESOLVABLE` | 78.10 | 78.10 (`1,1,1`) / 50.91 (`5,4,4`) |
| M57 Ring Nebula (`RA 18.8931 h`, `Dec +33.03°`, `mag 8.80`, `86"`) | 200 mm | 49.40 | Yes | `RESOLVABLE` | 77.49 | 77.49 (`1,1,1`) |
| M13 Hercules Cluster (`RA 16.6947 h`, `Dec +36.46°`, `mag 5.80`, `1200"`) | 200 mm | 28.22 | Yes | `RESOLVABLE` | 72.54 | 72.54 (`1,1,1`) |
| M76 Little Dumbbell (`RA 1.7053 h`, `Dec +51.57°`, `mag 10.10`, `162"`) | 200 mm | 55.26 | Yes | `RESOLVABLE` | 70.35 | 70.35 (`1,1,1`) |
| M76 Little Dumbbell (smaller scope) | 50 mm | 55.26 | Yes | `FAINT` | 47.77 | 47.77 (`1,1,1`) / 11.94 (`9,8,8`) |
| M42 Orion Nebula (`RA 5.5881 h`, `Dec -5.39°`, `mag 4.00`, `5100"`) | 200 mm | -17.83 | — | Filtered out (below horizon) | — | — |
| Synthetic faint (`mag 12.00`, `120"`, at M31 coords) | 50 mm | 63.23 | Yes | `OUT_OF_REACH` | 0.00 | 0.00 (`1,1,1`) |
| Synthetic sub-Rayleigh (`mag 8.00`, `2.0"`, at M31 coords) | 50 mm | 63.23 | Yes | `OUT_OF_REACH` | 0.00 | 0.00 (`1,1,1`) |
