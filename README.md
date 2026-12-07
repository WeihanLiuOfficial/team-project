# AstroPlan

## Team Information

**Course:** CSC207 Software Design (University of Toronto)  
**Group:** Group 15

### Team Members
- **Laurence Yang** (`@LaurentiusY`) — NEO Hazard Monitor & Watchlist
- **Andy Chen** (`@Andyyyyyychen`) — Mars Rover Imagery & Research Journal
- **Weihan Liu** (`@WeihanLiuOfficial`) — Observation Session Planner & Equipment Matcher
- **Jennifer Zhao** (`@ee11-13`) — Satellite & Space Station Pass Predictor

---

## Project Description

### Domain

Amateur astronomers, planetary-science enthusiasts, and backyard stargazers typically rely on disconnected websites, raw telemetry feeds, and manual spreadsheets to check near-Earth asteroid approaches, browse Mars rover imagery, evaluate tonight's sky conditions against their telescope optics, and track visible passes of the International Space Station.

**AstroPlan** is a unified Java 11 Swing desktop workspace engineered with **Clean Architecture** that brings these four distinct, non-overlapping astronomy workflows together inside a single four-tab application with local JSON persistence and resilient offline fallbacks:

1. **NEO Hazard Monitor (Tab 1):** Scans NASA NeoWs close approaches across any 1–7 day window, computes a logarithmic Kinetic Hazard Index (KHI) with color-coded threat tiers, and persists flagged asteroids to a local Watchlist.
2. **Mars Research Journal (Tab 2):** Queries NASA Curiosity rover photography by Martian Sol and camera (`MAST`, `NAVCAM`, `FHAZ`, `RHAZ`), displays redirect-safe imagery, and saves persistent research notes and deduplicated tags offline.
3. **Observation Session Planner (Tab 3):** Stores custom telescope/eyepiece profiles, calculates physical optical limits (Rayleigh resolution, limiting magnitude, magnification, true FOV), ranks 42 bundled Messier deep-sky objects with live **7Timer! ASTRO** forecasts (degrading gracefully to optical-only ranking if offline), and exports checklists to CSV and Markdown.
4. **Satellite Tracker & Reminders (Tab 4):** Predicts visible passes for the ISS, Hubble, and Tiangong via N2YO behind a 5-minute TTL cache, schedules background desktop observing alerts, and prefills Tab 3's observer coordinates and UTC time when adding a pass to **My Session**.

#### Application Screenshots

| NEO Hazard Monitor (Tab 1) | Mars Research Journal (Tab 2) |
|---|---|
| ![NEO Hazard Monitor](docs/images/astroplan-hazard-monitor.png) | ![Mars Research Journal](docs/images/astroplan-mars-journal.png) |

| Session Planner — Live 7Timer! ASTRO (Tab 3) | Session Planner — Offline Optical-Only Fallback (Tab 3) |
|---|---|
| ![Session Planner Live](docs/images/astroplan-session-planner.png) | ![Session Planner Fallback](docs/images/astroplan-session-planner-fallback.png) |

| Satellite Tracker & Reminders (Tab 4) |
|---|
| ![Satellite Tracker](docs/images/astroplan-satellite-tracker.png) |

*Mars rover photo credit: NASA/JPL-Caltech/MSSS.*

---

## User Stories

### User Story 1
> *"As an amateur astronomer, I want to scan for near-Earth asteroids approaching within a specific date window (up to 7 days) and view a calculated hazard threat level, so that I can identify potentially dangerous celestial objects to monitor."*

### User Story 2
> *"As an astronomy researcher, I want to search Curiosity rover exploration photos by Sol and camera type and annotate interesting images, so that I can maintain a persistent research journal of Martian geological features."*

### User Story 3
> *"As a backyard stargazer, I want to record my telescope equipment and generate an observation schedule matching my optical limits and tonight's sky conditions, so that I can focus on celestial targets that are physically resolvable from my location."*

### User Story 4
> *"As a satellite observer, I want to calculate upcoming visible passes of the International Space Station and major satellites for my geographic location, so that I can schedule observing alerts and add passes to my stargazing calendar."*

---

## Use Cases

### Use Case 1 — Scan Near-Earth Hazards & Asteroid Watchlist (Member 1)
- **Primary Actor:** Amateur astronomer
- **Packages:** `use_case.scan_hazards`, `use_case.watchlist`
- **Full Specification:** [member1-neo-hazard-monitor.md](docs/use-cases/member1-neo-hazard-monitor.md)
- **Main Flow:**
  1. The user enters a start and end date (up to 7 days) and optional inclusive min/max diameter limits, then clicks **Scan**.
  2. `ScanHazardsInteractor` validates the window (`start <= end`, `<= 7` days) and diameter bounds, then fetches close approaches through `ScanHazardsDataAccessInterface`.
  3. Each valid asteroid is constructed as an immutable `CelestialHazard` entity, scored via its Kinetic Hazard Index ($\text{KHI} = 3\log_{10}(d/140) + 2\log_{10}(v/20) - \log_{10}(D/19.5)$), assigned a `ThreatLevel` (`CRITICAL`, `WARNING`, `WATCH`, `NORMAL`, ensuring NASA-flagged Potentially Hazardous Asteroids are never downgraded to `NORMAL`), filtered, and ranked descending by KHI.
  4. The user inspects details and clicks **Add to Watchlist** (`AddToWatchlistInteractor`) to persist deduplicated entries to `~/.astroplan/watchlist.json`, and reloads saved asteroids via `ViewWatchlistInteractor`.
- **Error / Edge Handling:** Invalid dates or diameters show inline validation errors; malformed NASA records are skipped and counted; HTTP rejection vs. unreachable network failures report distinct user-friendly messages.

### Use Case 2 — Mars Rover Photo Search & Research Journal (Member 2)
- **Primary Actor:** Astronomy researcher
- **Package:** `use_case.mars_journal`
- **Full Specification:** [member2-journal.md](docs/member2-journal.md)
- **Main Flow:**
  1. The user enters a non-negative Martian Sol and chooses a Curiosity camera (`FHAZ`, `RHAZ`, `NAVCAM`, or `MAST`), then clicks **Search photos**.
  2. `SearchPhotosInteractor` validates the query and fetches paginated `MissionObservation` records via `PhotoDataAccess` (`MarsPhotoDataAccess`), while `HttpPhotoImageLoader` safely loads thumbnails across HTTPS redirects.
  3. The user selects a photograph, writes research notes and comma-separated taxonomy tags, and clicks **Save notes / bookmark** (`SaveAnnotationInteractor`), persisting a validated `JournalEntry` to `~/.astroplan/research-journal.json` via `JournalDataAccess`.
  4. `LoadJournalInteractor` reloads saved entries automatically on startup and allows full offline browsing without contacting NASA.
- **Error / Edge Handling:** `JsonJournalDataAccess` parses with Gson `Strictness.STRICT`, surfacing errors without overwriting corrupted files; `MarsJournalView` prompts before discarding unsaved edits on window close.

### Use Case 3 — Observation Session Planner & Equipment Matcher (Member 3)
- **Primary Actor:** Backyard stargazer
- **Packages:** `use_case.manage_equipment`, `use_case.plan_session`, `use_case.manage_sessions`, `use_case.export_checklist`
- **Full Specification:** [member3-session-planner.md](docs/use-cases/member3-session-planner.md)
- **Main Flow:**
  1. The user adds, edits, or selects a saved `TelescopeEquipment` profile (`ManageEquipmentInteractor`), viewing live Rayleigh resolving limit ($138'' / D$), limiting stellar magnitude ($2.7 + 5\log_{10}D$), magnification, and true field of view (TFOV).
  2. The user enters observer latitude, longitude, UTC timestamp, and minimum altitude cutoff, then clicks **Generate Plan**.
  3. `PlanSessionInteractor` loads the selected telescope via `EquipmentDataAccessInterface` and the 42-object Messier catalog via `TargetCatalogGatewayInterface`, queries live sky conditions through `WeatherGatewayInterface` (7Timer! ASTRO), computes target altitudes with `PositionalAstronomyCalculator`, and ranks above-horizon objects using `WeatherAugmentedStrategy`.
  4. The user can save/reload sessions (`ManageSessionsInteractor` → `~/.astroplan/sessions.json`) and export checklists to CSV or Markdown (`ExportChecklistInteractor`).
- **Graceful Fallback:** If 7Timer! ASTRO times out, is unreachable, or returns malformed data (`WeatherGatewayException`), `PlanSessionInteractor` automatically switches to `OpticalOnlyStrategy` and displays an amber warning banner so session planning never crashes offline.

### Use Case 4 — Satellite Pass Prediction & Observing Reminders (Member 4)
- **Primary Actor:** Satellite observer
- **Packages:** `use_case.predict_passes`, `use_case.add_reminder`
- **Full Specification:** [member4-satellite-tracker.md](docs/use-cases/member4-satellite-tracker.md)
- **Main Flow:**
  1. The user selects a satellite (`ISS` `25544`, `Hubble` `20580`, or `Tiangong` `48274`), enters observer latitude, longitude, altitude, days (`1–7`), and minimum elevation cutoff, and clicks **Search**.
  2. `PredictPassesInteractor` validates parameters and retrieves passes through `PredictPassesDataAccessInterface` (implemented by `CachingPassDataAccessObject` wrapping `N2yoPassDataAccessObject` with a 5-minute TTL, 64-entry LRU cache).
  3. Passes are filtered via `SatellitePass.isVisibleForObserving(...)` and sorted chronologically, with local time-zone formatting in `PredictPassesPresenter`.
  4. Clicking **Add to My Session** runs `AddReminderInteractor`, persisting an `ObservationReminder` to `~/.satellite-tracker/reminders.json`, monitoring upcoming alerts every 15 seconds across all AstroPlan tabs, and triggering `AstroPlanAppBuilder`'s callback to prefill Tab 3's observer coordinates and UTC time for that pass.
- **Error / Edge Handling:** Invalid coordinates/day counts return clear validation messages; failed API requests are never cached; already-started passes are filtered out on cache reads; duplicate reminders for the same pass/location are rejected.

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case | Supporting Use Cases |
|---|---|---|
| **Laurence Yang** | Scan Near-Earth Hazards (`use_case.scan_hazards`) | Add to Watchlist, View Watchlist (`use_case.watchlist`) |
| **Andy Chen** | Search Curiosity Photos & Save Research Annotations (`use_case.mars_journal`) | Load Offline Research Journal (`use_case.mars_journal`) |
| **Weihan Liu** | Generate Observation Session Plan (`use_case.plan_session`) | Manage Equipment (`manage_equipment`), Save/Load Sessions (`manage_sessions`), Export CSV/Markdown (`export_checklist`) |
| **Jennifer Zhao** | Predict Visible Satellite Passes (`use_case.predict_passes`) | Add/Monitor Observing Reminders (`use_case.add_reminder`) + Tab 4 → Tab 3 Session Prefill |

---

## Entities

All 13 classes under `src/main/java/entity/` are immutable pure-Java domain models (importing only standard `java.time` and `java.util` — zero Swing, HTTP, or Gson dependencies) that enforce enterprise invariants at construction time:

### Entity 1: `CelestialHazard` (with `ThreatLevel` & `WatchlistEntry`)
- **Fields:** `id`, `name`, `approachDate`, `diameterMeters` (average of min/max estimates), `velocityKmPerSecond`, `missDistanceLunar`, `potentiallyHazardous`.
- **Business Rules & Invariants:** Rejects blank IDs/names, null dates, `maxDiameter < minDiameter`, and non-positive/non-finite measurements. `computeKhi()` computes the logarithmic Kinetic Hazard Index relative to NASA's 140 m / 20 km/s / 19.5 LD reference object. `getThreatLevel()` delegates to `ThreatLevel.fromKhi(...)` (`CRITICAL >= 1`, `WARNING >= 0`, `WATCH >= -1`, `NORMAL < -1`) and ensures NASA-flagged PHAs are never downgraded to `NORMAL`. `WatchlistEntry` pairs a `CelestialHazard` with `savedOn` and checks duplicates via `isFor(...)`.

### Entity 2: `MissionObservation` (with `ResearchAnnotation` & `JournalEntry`)
- **Fields:** `MissionObservation` holds `photoId`, `sol` (`>= 0`), `camera`, `dateTaken`, and `imageUrl`. `ResearchAnnotation` holds `photoId`, `notes`, and an unmodifiable deduplicated `Set<String> tags`. `JournalEntry` pairs a `MissionObservation` and `ResearchAnnotation`.
- **Business Rules & Invariants:** `MissionObservation` validates that `imageUrl` is a well-formed `http`/`https` URI with a non-null host. `ResearchAnnotation` strips whitespace and ignores blank tags while preserving first-occurrence order. `JournalEntry` enforces matching `photoId` values across photo and annotation.

### Entity 3: `TelescopeEquipment`
- **Fields:** `id`, `name`, `apertureMm`, `focalLengthMm`, `eyepieceFocalLengthMm`, `eyepieceAfovDeg` (default `52.0°`, range `(0, 120]`).
- **Business Rules & Invariants:** Validates positive finite optical dimensions and computes physical observing capabilities: `getRayleighLimitArcsec()` (`138.0 / apertureMm`), `getLimitingMagnitude()` (`2.7 + 5.0 * log10(apertureMm)`), `getMagnification()`, and `getTrueFieldOfViewDeg()`.

### Entity 4: `ObservationTarget` (with `TargetEvaluation` & `VisibilityStatus`)
- **Fields:** `targetId`, `name`, `objectType`, `rightAscensionHours` (`[0, 24)`), `declinationDeg` (`[-90, 90]`), `apparentMagnitude`, `angularSizeArcsec` (`> 0`), and optional immutable `TargetEvaluation` (`altitudeDeg`, `visibilityStatus`, `fitsInFov`, `viewingScore` in `[0, 100]`).
- **Business Rules & Invariants:** Enforces valid celestial coordinates and positive angular diameter; attaches evaluations immutably via `withEvaluation(...)`. `VisibilityStatus.classify(...)` compares target brightness and angular size against telescope limits (`RESOLVABLE`, `FAINT` within 1.5 mag of limit, or `OUT_OF_REACH`).

### Entity 5: `ObservationSession`
- **Fields:** `sessionId`, `observationTime`, `observerLatitude` (`[-90, 90]`), `observerLongitude` (`[-180, 180]`), `equipment`, `weatherSummary`, `offlineFallback`, unmodifiable `plannedTargets`, and deduplicated `linkedReminderIds`.
- **Business Rules & Invariants:** Validates coordinates and non-null collections with defensive copying; supports immutable linking of Member 4 reminders via `withLinkedReminderId(...)`.

### Entity 6: `SatellitePass` (with `ObservationReminder`)
- **Fields:** `SatellitePass` stores `satelliteId` (positive NORAD ID), `satelliteName`, ordered Unix UTC `startTime`/`endTime`, `durationSeconds`, `maxElevationDeg` (`[0, 90]`), start/max/end azimuths (`[0, 360]`), and `daylight`. `ObservationReminder` stores pass timing, observer location, `leadMinutes` (`[1, 120]`), and `notified` state.
- **Business Rules & Invariants:** `SatellitePass` checks horizon and daylight visibility via `isAboveElevation(...)` and `isVisibleForObserving(...)`. `ObservationReminder` computes `getReminderTime()`, checks due alerts via `isDue(now)`, deduplicates via `isSameObservation(...)`, and transitions state immutably via `markNotified()`.

---

## API Usage

### 1. NASA Near Earth Object Web Service (NeoWs)
- **API Name:** NASA Asteroids — NeoWs Feed API
- **Documentation:** [NASA Open APIs Portal (Asteroids — NeoWs)](https://api.nasa.gov/) · [CNEOS Close Approach Reference](https://cneos.jpl.nasa.gov/)
- **Endpoint:** `https://api.nasa.gov/neo/rest/v1/feed`
- **Authentication:** `NASA_API_KEY` (resolved from OS env var, local `.env`, or Tab 1's inline Connect panel; sent in request headers rather than URLs)
- **How it is used in the program:** `NeoWsHazardDataAccessObject` fetches asteroid close approaches for a validated 1–7 day date range, and `NeoWsFeedParser` maps JSON records into `CelestialHazard` entities for KHI threat classification and Watchlist saving. Malformed records are safely skipped and counted.

### 2. NASA Mars Curiosity Raw Images API
- **API Name:** NASA Mars Science Laboratory (Curiosity) Raw Images API
- **Documentation:** [NASA Mars Curiosity Raw Images](https://mars.nasa.gov/msl/multimedia/raw-images/)
- **Endpoint:** `https://mars.nasa.gov/api/v1/raw_image_items/`
- **Authentication:** None required
- **How it is used in the program:** `MarsPhotoDataAccess` queries paginated raw rover photography by Sol and camera instrument (`FHAZ`, `RHAZ`, `NAVCAM`, `MAST`) to produce `MissionObservation` entities. `HttpPhotoImageLoader` downloads imagery safely across HTTP-to-HTTPS redirects while keeping saved research journals readable offline.

### 3. 7Timer! ASTRO Weather API (+ Local Messier Catalog CSV)
- **API Name:** 7Timer! ASTRO Numerical Weather Prediction API
- **Documentation:** [7Timer! API Wiki & Product Specification](https://github.com/Yeqzids/7timer-issues/wiki/Wiki)
- **Endpoint / Resource:** `http://www.7timer.info/bin/api.pl` (`product=astro`, `output=json`) + bundled `src/main/resources/catalog/messier_catalog.csv`
- **Authentication:** None required
- **How it is used in the program:** `SevenTimerWeatherGateway` and `SevenTimerAstroParser` retrieve cloud cover, astronomical seeing, and atmospheric transparency for the observer's latitude and longitude (`SkyConditions`). `PlanSessionInteractor` combines these forecasts with the 42-object Messier CSV catalog via `WeatherAugmentedStrategy`, falling back automatically to `OpticalOnlyStrategy` if 7Timer! is unavailable.

### 4. N2YO Satellite Visual Passes API
- **API Name:** N2YO REST API v1 (Visual Passes)
- **Documentation:** [N2YO Satellite Tracking REST API Documentation](https://www.n2yo.com/api/)
- **Endpoint:** `https://api.n2yo.com/rest/v1/satellite/visualpasses/{id}/{lat}/{lng}/{alt}/{days}/{min_visibility}`
- **Authentication:** `N2YO_API_KEY` (resolved from OS env var, local `.env`, or Tab 4's inline Connect panel)
- **How it is used in the program:** `N2yoPassDataAccessObject` and `N2yoVisualPassParser` retrieve upcoming optically visible passes for ISS (`25544`), Hubble (`20580`), and Tiangong (`48274`) as `SatellitePass` entities. `CachingPassDataAccessObject` wraps the DAO with a 5-minute TTL, 64-entry LRU cache to stay within hourly API quotas.

---

## Design Diagrams

### UML Class Diagram

#### Core Domain Entities (`entity/`)
```mermaid
classDiagram
    class CelestialHazard {
        -String id
        -String name
        -LocalDate approachDate
        -double diameterMeters
        -double velocityKmPerSecond
        -double missDistanceLunar
        -boolean potentiallyHazardous
        +computeKhi() double
        +getThreatLevel() ThreatLevel
    }
    class ThreatLevel {
        <<enumeration>>
        NORMAL
        WATCH
        WARNING
        CRITICAL
        +fromKhi(double) ThreatLevel
    }
    class WatchlistEntry {
        -CelestialHazard hazard
        -LocalDate savedOn
        +isFor(CelestialHazard) boolean
    }
    class MissionObservation {
        -String photoId
        -int sol
        -String camera
        -Instant dateTaken
        -String imageUrl
    }
    class ResearchAnnotation {
        -String photoId
        -String notes
        -Set~String~ tags
    }
    class JournalEntry {
        -MissionObservation photo
        -ResearchAnnotation annotation
    }
    class TelescopeEquipment {
        -String id
        -String name
        -double apertureMm
        -double focalLengthMm
        -double eyepieceFocalLengthMm
        -double eyepieceAfovDeg
        +getRayleighLimitArcsec() double
        +getLimitingMagnitude() double
        +getMagnification() double
        +getTrueFieldOfViewDeg() double
    }
    class ObservationTarget {
        -String targetId
        -String name
        -double rightAscensionHours
        -double declinationDeg
        -double apparentMagnitude
        -double angularSizeArcsec
        +withEvaluation(TargetEvaluation) ObservationTarget
    }
    class TargetEvaluation {
        -double altitudeDeg
        -VisibilityStatus visibilityStatus
        -boolean fitsInFov
        -double viewingScore
    }
    class ObservationSession {
        -String sessionId
        -Instant observationTime
        -double observerLatitude
        -double observerLongitude
        -boolean offlineFallback
        +withLinkedReminderId(String) ObservationSession
    }
    class SatellitePass {
        -int satelliteId
        -String satelliteName
        -long startTime
        -long endTime
        -double maxElevationDeg
        -boolean daylight
        +isAboveElevation(double) boolean
        +isVisibleForObserving(double, boolean) boolean
    }
    class ObservationReminder {
        -String id
        -int satelliteId
        -long startTime
        -int leadMinutes
        -boolean notified
        +isDue(long) boolean
        +markNotified() ObservationReminder
    }

    WatchlistEntry --> CelestialHazard
    CelestialHazard ..> ThreatLevel
    JournalEntry *-- MissionObservation
    JournalEntry *-- ResearchAnnotation
    ObservationSession *-- TelescopeEquipment
    ObservationSession *-- ObservationTarget
    ObservationTarget *-- TargetEvaluation
    ObservationReminder ..> SatellitePass
```

#### Clean Architecture Vertical Slice & Strategy Pattern (`use_case.plan_session`)
```mermaid
classDiagram
    class SessionPlannerView {
        +actionPerformed()
        +propertyChange()
    }
    class SessionPlannerController {
        +generatePlan()
    }
    class SessionPlannerPresenter {
        +prepareSuccessView(PlanSessionOutputData)
        +prepareFailView(String)
    }
    class SessionPlannerViewModel {
        +firePropertyChanged()
    }
    class PlanSessionInputBoundary {
        <<interface>>
        +execute(PlanSessionInputData)
    }
    class PlanSessionOutputBoundary {
        <<interface>>
        +prepareSuccessView(PlanSessionOutputData)
        +prepareFailView(String)
    }
    class PlanSessionInteractor {
        +execute(PlanSessionInputData)
    }
    class TargetEvaluationStrategy {
        <<interface>>
        +evaluate(ObservationTarget, TelescopeEquipment, double, SkyConditions) ObservationTarget
    }
    class WeatherAugmentedStrategy {
        +evaluate(...) ObservationTarget
    }
    class OpticalOnlyStrategy {
        +evaluate(...) ObservationTarget
    }
    class EquipmentDataAccessInterface {
        <<interface>>
        +findById(String) Optional
    }
    class TargetCatalogGatewayInterface {
        <<interface>>
        +loadTargets() List
    }
    class WeatherGatewayInterface {
        <<interface>>
        +fetchSkyConditions(double, double, Instant) SkyConditions
    }
    class JsonEquipmentDataAccessObject
    class MessierCatalogCsvGateway
    class SevenTimerWeatherGateway

    SessionPlannerView --> SessionPlannerController
    SessionPlannerView ..> SessionPlannerViewModel : observes
    SessionPlannerController --> PlanSessionInputBoundary
    PlanSessionInteractor ..|> PlanSessionInputBoundary
    PlanSessionInteractor --> PlanSessionOutputBoundary
    PlanSessionInteractor --> TargetEvaluationStrategy
    PlanSessionInteractor --> EquipmentDataAccessInterface
    PlanSessionInteractor --> TargetCatalogGatewayInterface
    PlanSessionInteractor --> WeatherGatewayInterface
    SessionPlannerPresenter ..|> PlanSessionOutputBoundary
    SessionPlannerPresenter --> SessionPlannerViewModel
    WeatherAugmentedStrategy ..|> TargetEvaluationStrategy
    OpticalOnlyStrategy ..|> TargetEvaluationStrategy
    WeatherAugmentedStrategy --> OpticalOnlyStrategy : reuses baseline
    JsonEquipmentDataAccessObject ..|> EquipmentDataAccessInterface
    MessierCatalogCsvGateway ..|> TargetCatalogGatewayInterface
    SevenTimerWeatherGateway ..|> WeatherGatewayInterface
```

#### Caching Decorator Pattern (`use_case.predict_passes`)
```mermaid
classDiagram
    class PredictPassesInteractor {
        +execute(PredictPassesInputData)
    }
    class PredictPassesDataAccessInterface {
        <<interface>>
        +fetchPasses(int, double, double, double, int) List
    }
    class N2yoPassDataAccessObject {
        +fetchPasses(...) List
    }
    class CachingPassDataAccessObject {
        -PredictPassesDataAccessInterface source
        -Clock clock
        -Duration lifetime
        +fetchPasses(...) List
    }

    PredictPassesInteractor --> PredictPassesDataAccessInterface
    N2yoPassDataAccessObject ..|> PredictPassesDataAccessInterface
    CachingPassDataAccessObject ..|> PredictPassesDataAccessInterface
    CachingPassDataAccessObject o--> PredictPassesDataAccessInterface : wraps
```

### Sequence Diagrams

#### Sequence 1: Generating an Observation Plan (Live 7Timer! ASTRO & Offline Fallback)
```mermaid
sequenceDiagram
    actor User
    participant View as SessionPlannerView
    participant Ctrl as SessionPlannerController
    participant Int as PlanSessionInteractor
    participant EqDAO as EquipmentDataAccessInterface
    participant Cat as TargetCatalogGatewayInterface
    participant Wx as WeatherGatewayInterface
    participant Strat as TargetEvaluationStrategy
    participant Pres as SessionPlannerPresenter
    participant VM as SessionPlannerViewModel

    User->>View: Click "Generate Plan"
    View->>Ctrl: generatePlan(equipmentId, lat, lon, time, minAlt)
    Ctrl->>Int: execute(PlanSessionInputData)
    Int->>EqDAO: findById(equipmentId)
    EqDAO-->>Int: TelescopeEquipment
    Int->>Cat: loadTargets()
    Cat-->>Int: 42 Messier ObservationTargets
    Int->>Wx: fetchSkyConditions(lat, lon, time)
    alt 7Timer! ASTRO succeeds
        Wx-->>Int: SkyConditions
        Int->>Strat: WeatherAugmentedStrategy.evaluate(...)
    else WeatherGatewayException (offline/timeout)
        Wx--xInt: WeatherGatewayException
        Int->>Strat: OpticalOnlyStrategy.evaluate(...) [amber fallback banner]
    end
    Strat-->>Int: Ranked ObservationTargets
    Int->>Pres: prepareSuccessView(PlanSessionOutputData)
    Pres->>VM: updateState & firePropertyChanged()
    VM-->>View: Repaint ranked table & status banner
```

#### Sequence 2: Satellite Pass Prediction, Caching & Cross-Tab Session Prefill (Tab 4 → Tab 3)
```mermaid
sequenceDiagram
    actor User
    participant SatView as SatelliteTrackerView
    participant PredInt as PredictPassesInteractor
    participant Cache as CachingPassDataAccessObject
    participant N2YO as N2yoPassDataAccessObject
    participant RemInt as AddReminderInteractor
    participant RemDAO as JsonReminderDataAccessObject
    participant Builder as AstroPlanAppBuilder
    participant PlanView as SessionPlannerView

    User->>SatView: Click "Search" (ISS, Toronto, 7 days)
    SatView->>PredInt: execute(PredictPassesInputData)
    PredInt->>Cache: fetchPasses(25544, lat, lon, alt, 7)
    alt Cache miss or TTL expired (> 5 min)
        Cache->>N2YO: fetchPasses(...)
        N2YO-->>Cache: List<SatellitePass>
        Cache-->>PredInt: Cached non-expired passes
    else Cache hit (<= 5 min)
        Cache-->>PredInt: Cached non-expired passes (0 API calls)
    end
    PredInt-->>SatView: Render visible passes
    User->>SatView: Select pass & click "Add to My Session"
    SatView->>RemInt: execute(AddReminderInputData)
    RemInt->>RemDAO: saveAll(reminders)
    RemDAO-->>RemInt: Persisted to reminders.json
    SatView->>Builder: onPassAdded callback(PassSelection)
    Builder->>PlanView: prefillObserverAndTime(lat, lon, startTime, label)
```

---

## How to Run

### Prerequisites
- **JDK 11+**
- **Maven 3.8+** (or IntelliJ IDEA with bundled Maven)

### API Key Configuration (Optional — 3 Ways)
Tabs 2 (**Mars Research Journal**) and 3 (**Session Planner**) work immediately with **no API keys**. For Tabs 1 and 4, AstroPlan resolves `NASA_API_KEY` and `N2YO_API_KEY` in this priority order:
1. **OS / IntelliJ Environment Variables:** Set `NASA_API_KEY` and `N2YO_API_KEY`.
2. **Local `.env` file (gitignored):** Copy `.env.example` to `.env` in the repository root and paste your keys:
   ```dotenv
   NASA_API_KEY=your_nasa_api_key
   N2YO_API_KEY=your_n2yo_api_key
   ```
3. **In-App Connect Panel:** Launch AstroPlan with no keys configured — Tabs 1 and 4 display an inline password field and **Connect** button to unlock them at runtime without restarting.

### Launch the Unified Application
In IntelliJ IDEA, import `pom.xml` as a Maven project and run **`app.AstroPlanApplication`**, or run from the command line:

```sh
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=app.AstroPlanApplication
```

Individual standalone launchers are also available under `app`:
- `app.HazardMonitorApplication` (Member 1)
- `app.MarsJournalApplication` (Member 2)
- `app.SessionPlannerApplication` (Member 3)
- `app.SatelliteTrackerApplication` (Member 4)

### Local Data Persistence Paths
| Feature | Local Storage Path |
|---|---|
| NEO Watchlist | `~/.astroplan/watchlist.json` |
| Mars Research Journal | `~/.astroplan/research-journal.json` |
| Telescope Equipment & Sessions | `~/.astroplan/equipment.json`, `~/.astroplan/sessions.json` |
| Satellite Observing Reminders | `~/.satellite-tracker/reminders.json` |

---

## Notes

### Clean Architecture & Design Patterns
AstroPlan enforces strict inward-pointing dependencies across six top-level packages:

```text
src/main/java/
├── entity/             # Pure immutable domain models & physics formulas (0 Swing/HTTP/Gson imports)
├── use_case/           # Interactors, input/output boundaries, DTOs, segregated DAO/gateway ports
├── interface_adapter/  # Controllers, Presenters, observable ViewModels
├── data_access/        # HTTP gateways, parsers, caching decorator, Gson JSON & file DAOs
├── view/               # Swing panels & dialogs observing ViewModels via PropertyChangeListener
└── app/                # Composition roots (AstroPlanAppBuilder, AstroPlanApplication, per-module builders)
```

Key design patterns applied beyond course starter structure:
- **Strategy Pattern:** `TargetEvaluationStrategy` (`WeatherAugmentedStrategy` vs. `OpticalOnlyStrategy`) in `use_case.plan_session` enables resilient offline fallback and satisfies the Open/Closed Principle.
- **Decorator / Caching Proxy:** `CachingPassDataAccessObject` wraps `PredictPassesDataAccessInterface` transparently to enforce a 5-minute TTL, 64-entry LRU cache for N2YO rate limits without modifying `PredictPassesInteractor`.
- **Interface Segregation & Dependency Inversion:** Each use case defines its own 1–3 method persistence/gateway port inside `use_case/`, enabling fast offline unit tests with in-memory fakes.
- **Composition Root:** `AstroPlanAppBuilder` wires all four modules, coordinated startup/close lifecycle hooks, and cross-tab callbacks in one outermost class.

### Testing, Code Coverage & Checkstyle Verification
All **669** automated JUnit 5 tests run offline and deterministically (using in-memory fakes, `@TempDir` file storage, loopback HTTP servers, and headless Swing tests), achieving **100% line coverage across all 58 `entity` and `use_case` classes**:

```sh
# Run the full offline JUnit 5 test suite
mvn clean test

# Run shared team Checkstyle rules (Checkstyle 10.26.1, config/checkstyle.xml)
mvn checkstyle:check

# Generate a JaCoCo coverage report (target/site/jacoco/index.html)
mvn clean org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.14:report

# Run Member 2's dedicated Java 11 quality gate (Checkstyle + 100% coverage)
mvn -Pmember2-quality clean verify
```
