# Member 1 — NEO Hazard Monitor & Safety Classifier

## User Story

> As an amateur astronomer, I want to scan for near-Earth asteroids approaching within a specific
> date window (up to 7 days) and view a calculated hazard threat level, so that I can identify
> potentially dangerous celestial objects to monitor.

This story is delivered by one primary use case (UC1) and a small watchlist feature (UC2, UC3)
that provides the required data persistence (save + load).

| ID  | Use case               | Package (`use_case/…`) | Priority  |
|-----|------------------------|------------------------|-----------|
| UC1 | Scan Near-Earth Hazards | `scan_hazards`         | Primary   |
| UC2 | Add Asteroid to Watchlist | `add_to_watchlist`   | Secondary |
| UC3 | View Watchlist          | `view_watchlist`       | Secondary |

---

## UC1 — Scan Near-Earth Hazards

**Primary actor:** User (amateur astronomer)
**External system:** NASA NeoWs Feed API (`/neo/rest/v1/feed`)

**Preconditions**
- The application is running and the NEO Hazard Monitor screen is open.
- A NASA API key is configured in the `NASA_API_KEY` environment variable.

**Main Success Scenario**
1. The user selects a start date and an end date (default: today to today + 7 days).
2. The user optionally enters a minimum and/or maximum diameter in metres.
3. The user clicks **Scan**.
4. The system validates the input (see Business Rules BR1–BR2).
5. The system retrieves all close approaches in the date range from NASA NeoWs.
6. For each asteroid, the system computes its Kinetic Hazard Index (KHI) and assigns a threat level
   (NORMAL, WATCH, WARNING or CRITICAL) (BR3–BR4).
7. The system keeps only asteroids inside the diameter range (BR2).
8. The system displays the asteroids in a table sorted by KHI (highest first), each row colour-coded
   by threat level, together with a count of asteroids per threat level.
9. The user selects a row; the system shows a detail card: name, estimated diameter, approach date,
   relative velocity, miss distance (km and lunar distances), NASA "potentially hazardous" flag,
   KHI and threat level.

**Extensions**
- **4a.** A date is missing → the system shows "Please select both dates." No request is sent.
- **4b.** The start date is after the end date → the system shows "Start date must not be after end
  date." No request is sent.
- **4c.** The range is longer than 7 days → the system shows "The date window can be at most 7
  days." No request is sent.
- **4d.** A diameter is negative or not a number, or min > max → the system shows an error naming
  the invalid field. No request is sent.
- **5a.** NASA cannot be reached (no network or timeout) → the system shows "Could not reach NASA.
  Please try again." Previously displayed results stay unchanged.
- **5b.** NASA rejects the request (invalid API key or rate limit exceeded) → the system shows
  "NASA rejected the request (check the API key or try again later)."
- **6a.** An asteroid record is missing or has a malformed numeric field → the system skips that
  record and notes "N records skipped due to incomplete data" under the table.
- **7a.** No asteroid matches → the system shows an empty table with "No asteroids found for this
  window."

**Postconditions**
- The scan results are displayed. Nothing is persisted.

---

## UC2 — Add Asteroid to Watchlist

**Primary actor:** User

**Preconditions**
- UC1 has displayed at least one asteroid.

**Main Success Scenario**
1. The user selects an asteroid in the results table and clicks **Add to Watchlist**.
2. The system saves a snapshot of the asteroid (NASA ID, name, approach date, diameter, velocity,
   miss distance, KHI, threat level, date saved) to local storage.
3. The system confirms "Added *name* to the watchlist."

**Extensions**
- **1a.** No row is selected → the **Add to Watchlist** button is disabled.
- **2a.** The same asteroid with the same approach date is already saved → the system shows
  "Already in the watchlist." No duplicate is created.
- **2b.** Local storage cannot be written → the system shows "Could not save the watchlist." The
  stored watchlist is unchanged.

**Postconditions**
- The asteroid is in the stored watchlist and survives an application restart.

---

## UC3 — View Watchlist

**Primary actor:** User

**Preconditions**
- The application is running.

**Main Success Scenario**
1. The user opens the **Watchlist** tab.
2. The system loads all saved asteroids from local storage.
3. The system displays them sorted by approach date (soonest first), colour-coded by threat level.

**Extensions**
- **2a.** No watchlist has been saved yet → the system shows an empty list with "Your watchlist is
  empty."
- **2b.** The stored data cannot be read (corrupted file) → the system shows "Could not read the
  watchlist." and displays an empty list without overwriting the stored file.

**Postconditions**
- The saved watchlist is displayed. Stored data is unchanged.

---

## Business Rules

| ID  | Rule |
|-----|------|
| BR1 | The end date minus the start date must be at most 7 days (NASA NeoWs limit). |
| BR2 | An asteroid's diameter is the average of NASA's estimated minimum and maximum diameter, in metres. Diameter filters are inclusive. |
| BR3 | KHI is computed with the formula in [Kinetic Hazard Index (KHI)](#kinetic-hazard-index-khi). Diameter, velocity and miss distance must all be greater than 0; otherwise the record is skipped (UC1 extension 6a). |
| BR4 | The threat level follows the KHI thresholds in the table below. An asteroid that NASA flags as potentially hazardous (`is_potentially_hazardous_asteroid`) is never shown as NORMAL; it is raised to at least WATCH. |

---

## Kinetic Hazard Index (KHI)

### Idea

KHI compares an asteroid with a reference object that sits exactly on NASA's definition of a
Potentially Hazardous Asteroid (PHA): **140 m wide, moving at 20 km/s, passing at 0.05 AU
(19.5 lunar distances)**.

- An asteroid's impact energy is its kinetic energy, ½·m·v², and its mass grows with diameter³.
  So, compared with the reference, the energy ratio is (d / 140)³ × (v / 20)².
- A closer pass is more dangerous, so the energy ratio is divided by the distance ratio
  (D / 19.5).
- Taking log₁₀ turns "how many times more dangerous" into a simple score:
  **0 = as dangerous as the PHA reference, +1 = 10 times more, −1 = 10 times less.**

### Formula

```
KHI = 3·log10(d / 140) + 2·log10(v / 20) − log10(D / 19.5)
```

| Symbol | Meaning | Unit | NeoWs field |
|--------|---------|------|-------------|
| d | average estimated diameter (BR2) | m | `estimated_diameter.meters` (min and max) |
| v | relative velocity at close approach | km/s | `close_approach_data[0].relative_velocity.kilometers_per_second` |
| D | miss distance | lunar distances (LD) | `close_approach_data[0].miss_distance.lunar` |

The density and the unit conversions cancel out in the ratio, so no physical constants are needed.

### Threat levels

| Level | KHI range | Meaning |
|-------|-----------|---------|
| CRITICAL | KHI ≥ 1 | at least 10 times more dangerous than the PHA reference |
| WARNING | 0 ≤ KHI < 1 | at least as dangerous as the PHA reference |
| WATCH | −1 ≤ KHI < 0 | within 10 times of the PHA reference |
| NORMAL | KHI < −1 | more than 10 times less dangerous than the PHA reference |

Each lower bound is inclusive. NASA-flagged PHAs are raised to at least WATCH (BR4).

### Worked examples (also usable as unit-test cases)

| Case | d (m) | v (km/s) | D (LD) | KHI | Level |
|------|-------|----------|--------|-----|-------|
| PHA reference | 140 | 20 | 19.5 | 0.00 | WARNING (boundary) |
| Twice as wide | 280 | 20 | 19.5 | 0.90 | WARNING |
| Ten times closer | 140 | 20 | 1.95 | 1.00 | CRITICAL (boundary) |
| Tunguska-size (1908) at 1 LD | 50 | 15 | 1 | −0.30 | WATCH |
| Chelyabinsk-size (2013) at 1 LD | 18 | 19 | 1 | −1.43 | NORMAL |
| 138971 (2001 CB21), real NeoWs record | 842 | 10.2 | 21.05 | 1.72 | CRITICAL |

### Check against real data

The formula was run on 311 real close approaches from NeoWs (6 Sep – 31 Oct 2026):

| Level | Count | Share |
|-------|-------|-------|
| NORMAL | 221 | 71% |
| WATCH | 35 | 11% |
| WARNING | 39 | 13% |
| CRITICAL | 16 | 5% (about 2 per week) |

Most asteroids are NORMAL and only a few per week are CRITICAL, which is the spread a monitoring
tool needs. In this sample every CRITICAL asteroid is at least 430 m wide, because energy grows with
the cube of the diameter.

**Data note:** NeoWs sometimes lists the same asteroid twice in one feed, once under its
provisional name (e.g. "(2018 PL23)") and once under its numbered name (e.g. "719194 (2018 PL23)").
These are kept as separate rows.
