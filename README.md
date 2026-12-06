# AstroPlan

**AstroPlan** is a desktop astronomy workspace built in Java Swing (CSC207 Team Project) using Clean Architecture. It brings four non-overlapping astronomy workflows together inside a single four-tab application — from monitoring near-Earth asteroid approaches and annotating NASA Curiosity rover imagery to matching Messier deep-sky targets against telescope optics and live sky conditions and scheduling visible satellite passes.

---

## Team Members & User Stories

| Module | Owner | User Story | Specification |
|---|---|---|---|
| **1. NEO Hazard Monitor & Safety Classifier** | **Laurence Yang** (`@LaurentiusY`) | *"As an amateur astronomer, I want to scan for near-Earth asteroids approaching within a specific date window (up to 7 days) and view a calculated hazard threat level, so that I can identify potentially dangerous celestial objects to monitor."* | [member1-neo-hazard-monitor.md](docs/use-cases/member1-neo-hazard-monitor.md) |
| **2. Mars Rover Imagery & Research Journal** | **Andy Chen** (`@Andyyyyyychen`) | *"As an astronomy researcher, I want to search Curiosity rover exploration photos by Sol and camera type and annotate interesting images, so that I can maintain a persistent research journal of Martian geological features."* | [member2-journal.md](docs/member2-journal.md) |
| **3. Observation Session Planner & Equipment Matcher** | **Weihan Liu** (`@WeihanLiuOfficial`) | *"As a backyard stargazer, I want to record my telescope equipment and generate an observation schedule matching my optical limits and tonight's sky conditions, so that I can focus on celestial targets that are physically resolvable from my location."* | [member3-session-planner.md](docs/use-cases/member3-session-planner.md) |
| **4. Satellite & Space Station Pass Predictor** | **Jennifer Zhao** (`@ee11-13`) | *"As a satellite observer, I want to calculate upcoming visible passes of the International Space Station and major satellites for my geographic location, so that I can schedule observing alerts and add passes to my stargazing calendar."* | [member4-satellite-tracker.md](docs/use-cases/member4-satellite-tracker.md) |

---

## Features & Screenshots

### 1. NEO Hazard Monitor (Tab 1)
- Scans NASA NeoWs close approaches across any valid 1–7 day window with optional inclusive min/max diameter filters.
- Computes each asteroid's **Kinetic Hazard Index (KHI)** ($3\log_{10}(d/140) + 2\log_{10}(v/20) - \log_{10}(D/19.5)$) and assigns color-coded threat tiers (`CRITICAL`, `WARNING`, `WATCH`, `NORMAL`), ensuring NASA-flagged Potentially Hazardous Asteroids are never downgraded to `NORMAL`.
- Displays a detail inspection panel and persists flagged asteroids to a local **Watchlist** tab.

![NEO Hazard Monitor](docs/images/astroplan-hazard-monitor.png)

### 2. Mars Research Journal (Tab 2)
- Queries Curiosity rover raw photography by Martian Sol and camera (`MAST`, `NAVCAM`, `FHAZ`, `RHAZ`) with paginated browsing and HTTPS-redirect-safe image loading.
- Supports persistent research notes, deduplicated taxonomy tags, unsaved-change close guards, and offline reload of saved journal entries.
- *Photo credit: NASA/JPL-Caltech/MSSS.*

![Mars Research Journal](docs/images/astroplan-mars-journal.png)

### 3. Observation Session Planner & Equipment Matcher (Tab 3)
- Manages custom telescope profiles and computes **Rayleigh resolving limit**, **limiting stellar magnitude**, **magnification**, and **true field of view (TFOV)** in real time.
- Computes target altitudes from observer coordinates and UTC time against a bundled 42-object Messier catalog, combining optical feasibility with live **7Timer! ASTRO** cloud cover, seeing, and transparency scores via `WeatherAugmentedStrategy`.
- Persists telescope profiles and saved sessions across restarts and exports ranked checklists to **CSV** and **Markdown**.

![Observation Session Planner — Live 7Timer! ASTRO](docs/images/astroplan-session-planner.png)

- **Graceful Offline Fallback:** If 7Timer! ASTRO is unreachable, times out, or returns malformed data, the interactor automatically falls back to `OpticalOnlyStrategy` and surfaces an amber banner so planning never crashes during a live session.

![Observation Session Planner — Offline Optical-Only Fallback](docs/images/astroplan-session-planner-fallback.png)

### 4. Satellite Pass Tracker & Reminders (Tab 4)
- Predicts upcoming optically visible passes for **ISS (25544)**, **Hubble (20580)**, and **Tiangong (48274)** over a 1–7 day window with elevation filtering, local time-zone conversion, and a 5-minute TTL response cache to respect N2YO rate limits.
- Saves observing reminders in **My Session** with background desktop alerts checked every 15 seconds across all AstroPlan tabs.
- **Cross-Tab Integration:** Clicking **Add to My Session** saves the satellite reminder and automatically prefills Tab 3's observer latitude, longitude, and UTC timestamp so you can generate a matching Messier checklist for the same night in one click.

![Satellite Tracker](docs/images/astroplan-satellite-tracker.png)

---

## External APIs & Datasets

| Feature | Service / Dataset | Endpoint / Resource | API Key | Resilience |
|---|---|---|---|---|
| **NEO Hazard Monitor** | NASA NeoWs Feed API | `https://api.nasa.gov/neo/rest/v1/feed` | `NASA_API_KEY` ([api.nasa.gov](https://api.nasa.gov/)) | Skips malformed records with count; inline Connect panel if key unset |
| **Mars Research Journal** | NASA Mars Raw Images API | `https://mars.nasa.gov/api/v1/raw_image_items/` | None required | HTTPS redirect-safe loader; in-session page caching; offline saved journal |
| **Session Planner** | 7Timer! ASTRO API + Local Messier Catalog | `http://www.7timer.info/bin/api.pl` (`product=astro`) + `src/main/resources/catalog/messier_catalog.csv` | None required | Automatic degradation to `OpticalOnlyStrategy` on network/API failure |
| **Satellite Tracker** | N2YO Visual Passes REST API | `https://api.n2yo.com/rest/v1/satellite/visualpasses/` | `N2YO_API_KEY` ([n2yo.com/api](https://www.n2yo.com/api/)) | 5-minute TTL query cache; inline Connect panel if key unset |

---

## Architecture & Design Patterns

AstroPlan enforces **Clean Architecture** with strictly inward-pointing dependencies:

```text
src/main/java/
├── entity/             # Pure domain models & physics formulas (no Swing/HTTP/JSON)
├── use_case/           # Interactors, input/output boundaries, DTOs, segregated DAO/gateway ports
├── interface_adapter/  # Controllers, Presenters, observable ViewModels
├── data_access/        # HTTP gateways, parsers, caching decorator, JSON & file DAOs
├── view/               # Swing panels & dialogs observing ViewModels via PropertyChangeListener
└── app/                # Composition roots (AstroPlanAppBuilder, AstroPlanApplication, per-module builders)
```

Key design patterns applied beyond basic starter structure:
- **Strategy Pattern:** `TargetEvaluationStrategy` (`WeatherAugmentedStrategy` vs. `OpticalOnlyStrategy`) encapsulates optical and weather scoring in `use_case/plan_session`, letting `PlanSessionInteractor` swap modes without branching on scoring internals.
- **Decorator / Caching Proxy:** `CachingPassDataAccessObject` wraps `PredictPassesDataAccessInterface` transparently to enforce a 5-minute cache for N2YO API rate limits.
- **Dependency Inversion & Interface Segregation:** Each interactor depends only on narrow persistence/gateway interfaces defined inside its own `use_case` package, enabling fast deterministic offline tests with in-memory fakes and loopback HTTP fixtures.
- **Composition Root:** `AstroPlanAppBuilder` wires all four modules, shared lifecycle hooks, and cross-tab callbacks in one place without coupling individual feature slices together.

---

## Setup & Running AstroPlan

### Prerequisites
- **JDK 11+**
- **Maven 3.8+** (or IntelliJ IDEA with bundled Maven)

### API Key Configuration (Optional — 3 Ways)
Tabs 2 (**Mars Research Journal**) and 3 (**Session Planner**) work immediately with **no API keys**. For Tabs 1 and 4, AstroPlan resolves `NASA_API_KEY` and `N2YO_API_KEY` in this priority order:
1. **OS / IntelliJ Environment Variables** (`NASA_API_KEY`, `N2YO_API_KEY`).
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

## Testing & Verification

All **639** automated JUnit 5 tests run offline and deterministically (using in-memory fakes, `@TempDir` file storage, loopback HTTP servers, and headless Swing UI tests):

```sh
mvn clean test
```

To generate a JaCoCo code-coverage report (`target/site/jacoco/index.html`):

```sh
mvn clean org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.14:report
```

To run Member 2's dedicated Maven quality profile (Java 11 release check, Checkstyle, and 100% coverage gate):

```sh
mvn -Pmember2-quality clean verify
```
