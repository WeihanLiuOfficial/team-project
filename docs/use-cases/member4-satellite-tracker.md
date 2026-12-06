# Member 4 — Satellite Pass Tracker & Observing Reminders

## User Story

> As a satellite observer, I want to find upcoming optically visible satellite passes for my
> location and save observing reminders, so that I can plan when to watch the ISS or other
> supported satellites.

**Owner:** Jennifer Zhao (`ee11-13`).

One primary prediction use case is supported by saving, managing, and checking reminders.
UC2–UC4 below are operations exposed by the same reminder input boundary and interactor;
they are not three separate interactor classes.

| ID | Use case | Package (`use_case/…`) | Priority |
|----|----------|-----------------------|----------|
| UC1 | Find Visible Satellite Passes | `predict_passes` | Primary |
| UC2 | Add an Observing Reminder | `add_reminder` | Supporting |
| UC3 | Load and Delete Saved Observations | `add_reminder` | Supporting |
| UC4 | Check and Display Due Reminders | `add_reminder` | Supporting |

## UC1 — Find Visible Satellite Passes

**Primary actor:** User (satellite observer).

**External system:** N2YO, accessed through the application's `visualpasses` adapter.

**Preconditions**

- The Satellite Tracker screen is open and an N2YO API key is configured.
- A network connection is available for a query that is not already cached.

**Main Success Scenario**

1. The user chooses ISS, Hubble, or Tiangong.
2. The user enters latitude, longitude, altitude in metres, a forecast window of 1–7 days,
   and a minimum peak elevation. Initial values are `43.65`, `-79.38`, `100`, `3`, and `20`.
3. The user clicks **Search**. The controller parses the text, and the interactor validates
   the satellite ID and numeric ranges before accessing the prediction data source.
4. The data-access adapter obtains predictions from N2YO or the in-memory cache.
5. The parser constructs validated `SatellitePass` entities. The interactor applies the
   requested elevation and daylight rules, then sorts by start time.
6. The presenter formats times in the configured display zone, including the UTC offset.
7. The table displays satellite name, start/end time, visible duration, peak elevation,
   and start/end azimuth. The user can choose **Start time** or **Highest elevation** ordering.

**Extensions**

- Blank fields, non-numeric input, or a non-integer number of days produce an input error.
  Invalid ranges and non-finite values are rejected before an API call.
- An empty pass array, or an omitted array with an explicit `passescount` of zero, produces
  a successful empty result: “No visible passes matched your search.”
- Network failures, timeouts, rejected credentials, rate limits, and invalid responses are
  translated into the user-facing message “Unable to retrieve satellite passes. Please try
  again later.” The DAO distinguishes these causes internally.
- A response for a different satellite, malformed pass fields, or missing pass data without
  explicit zero-pass confirmation is treated as an error, not a successful empty result.
- A failed search clears the displayed prediction results. Saving a result is disabled
  while searching or when no valid row is selected.

**Postconditions**

- Matching predictions or an empty/error state are displayed. Searching does not write
  reminders to disk; the prediction cache lasts only for the current application process.

## UC2 — Add an Observing Reminder

**Primary actor:** User.

**Preconditions**

- UC1 has displayed a pass, and the user has selected its row.

**Main Success Scenario**

1. The user clicks **Add to My Session**.
2. The user chooses a whole-number lead time from 1 to 120 minutes and confirms the dialog.
3. The controller passes the selected satellite, pass times, and original search location
   to `AddReminderInteractor`. Changing table sort order preserves the row-to-pass mapping.
4. The interactor loads existing reminders, validates the new observation, checks that the
   pass has not started, and rejects an already-saved observation at the same location.
5. The interactor saves the updated reminder list through `ReminderDataAccessInterface`.
6. **My Session** displays the saved observation and confirmation message.

**Extensions**

- Cancelling the dialog creates no reminder.
- An invalid lead time, missing selection, or invalid observation data is rejected.
- A pass whose start time is at or before the current time is rejected.
- A duplicate satellite/start-time/location combination is rejected, even if a different
  lead time was chosen.
- If existing storage cannot be read, the interactor reports an error and does not attempt
  to overwrite it. If saving fails, it does not report success.

**Postconditions**

- A successfully saved reminder is persisted locally and can be loaded after restart.
- The UI starts saving asynchronously. Switching to **My Session** or prefilling the Session
  Planner is not proof of a successful write; the reminder status message reports the outcome.

## UC3 — Load and Delete Saved Observations

**Primary actor:** User.

**Preconditions**

- The connected Satellite Tracker and **My Session** panel are available.

**Main Success Scenario**

1. On monitoring startup, or when the user clicks **Reload / check reminders**, the system
   reads saved observations and checks whether any reminders are due.
2. The presenter lists observations by pass start time with their reminder time, observer
   coordinates, and status: `Scheduled`, `Due`, `Notified`, or `Expired`.
3. To remove an observation, the user selects it, clicks **Delete selected**, and confirms.
4. The interactor removes the selected ID, saves the updated list, and refreshes the display.

**Extensions**

- A missing storage file is treated as an empty saved list.
- Malformed JSON, unsupported file versions, invalid fields, and duplicate stored reminder
  IDs produce a storage error. Loading does not overwrite the original file.
- Cancelling deletion leaves storage unchanged. A missing selection or unknown ID is rejected.
- A failed deletion write reports a storage error rather than successful deletion.

**Postconditions**

- Saved observations are displayed, and a successful deletion survives restart.

## UC4 — Check and Display Due Reminders

**Primary actor:** Application timer; the user can also request a check manually.

**Preconditions**

- The application is running with reminder monitoring active and readable local storage.

**Main Success Scenario**

1. A Swing timer requests a reminder check every 15 seconds while the application is open.
   File access is performed by a background worker; overlapping actions are not started.
2. The interactor loads saved observations and evaluates which unnotified reminders are due.
3. It marks due observations as notified and saves that state before requesting any alerts.
4. The presenter publishes an alert message. The view displays a Swing dialog containing
   the satellite, pass start time, and observer coordinates.

**Extensions**

- Already-notified reminders are not announced again after restart.
- Observations whose passes have already started are not announced as upcoming passes.
- A storage failure prevents the alert and produces an error, allowing a later check to retry.
- Closing the application stops its timer; this is not an operating-system background service.

**Postconditions**

- Successfully processed due reminders have persisted notification state.
- This ordering prioritizes preventing repeated alerts. A crash after saving notification
  state but before displaying the dialog can still result in a missed alert.

## Business Rules and Data Semantics

| ID | Implemented rule |
|----|------------------|
| BR1 | The current UI offers ISS (`25544`), Hubble (`20580`), and Tiangong (`48274`). The use case requires a positive satellite ID. |
| BR2 | Latitude must be finite and within `[-90, 90]`; longitude within `[-180, 180]`. Altitude must be finite. Days must be an integer in `[1, 7]`; minimum peak elevation must be finite and within `[0, 90]`. |
| BR3 | Elevation filtering is inclusive: a pass qualifies when its peak elevation is at least the requested minimum. Results leave the interactor in ascending start-time order. |
| BR4 | Highest-elevation display order is descending peak elevation, with ascending start time as the tie-breaker. |
| BR5 | The production adapter requests N2YO visual passes. The parser marks them as not rejected for daylight because the provider supplies viewing opportunities. The application does not independently propagate orbits or calculate solar elevation. |
| BR6 | Pass times are stored as UTC epoch seconds. The API's visible `duration` is preserved independently of `endUTC - startUTC`; the displayed start/end interval may be longer than its visible portion. |
| BR7 | A duplicate observation has the same satellite ID, start time, latitude, longitude, and altitude. Lead time is not part of this duplicate key. |
| BR8 | `reminderTime = startTime - leadMinutes * 60`. A reminder is due when `!notified && reminderTime <= now && now < startTime`. |
| BR9 | The configured prediction cache lifetime is five minutes, with at most 64 query entries. Its key includes satellite ID, location, altitude, and days. Failed requests are not cached, and passes that have already started are removed from returned results. |

## Clean Architecture and Class Relationships

```mermaid
flowchart TD
    View[SatelliteTrackerView] --> Controller[PredictPassesController]
    Controller --> Input[PredictPassesInputBoundary]
    Interactor[PredictPassesInteractor] -. implements .-> Input
    Interactor --> Entity[SatellitePass]
    Interactor --> Port[PredictPassesDataAccessInterface]
    Cache[CachingPassDataAccessObject] -. implements .-> Port
    Cache --> Port
    Dao[N2yoPassDataAccessObject] -. implements .-> Port
    Dao --> Parser[N2yoVisualPassParser]
    Interactor --> Output[PredictPassesOutputBoundary]
    Presenter[PredictPassesPresenter] -. implements .-> Output
    Presenter --> Model[PredictPassesViewModel]
    View --> Model
```

The reminder flow follows the same separation:

```text
ReminderView -> ReminderController -> AddReminderInputBoundary
                                      implemented by AddReminderInteractor
Interactor -> ObservationReminder
Interactor -> ReminderDataAccessInterface <- JsonReminderDataAccessObject
Interactor -> AddReminderOutputBoundary <- ReminderPresenter -> ReminderViewModel
ReminderView listens for state and due-alert events from ReminderViewModel
```

- **Dependency inversion:** Interactors depend on interfaces owned by `use_case`, not on
  Swing, `HttpClient`, or Gson. Tests substitute fake data sources and a controlled clock.
- **Responsibility separation:** Controllers convert input; interactors apply business rules;
  presenters format results; views manage Swing interaction; adapters handle HTTP and JSON.
- **Caching decorator:** `CachingPassDataAccessObject` implements the same prediction port
  as the wrapped source, adding caching without changing the prediction interactor.
- **Observer mechanism:** View models publish property-change events. Views render updates
  on the Swing event dispatch thread, while HTTP and file operations run in background workers.
- **Composition roots:** `SatelliteTrackerAppBuilder` wires the standalone feature.
  `AstroPlanAppBuilder` wires the shared application and cross-feature callbacks.

## API, Persistence, and Team Integration

The current DAO constructs requests with this path under its N2YO API base:

```text
visualpasses/{satelliteId}/{latitude}/{longitude}/{altitudeMeters}/{days}/1/&apiKey={key}
```

The client uses a ten-second connection timeout and a thirty-second request timeout. API keys
are configured at runtime; reminder files contain observation data, not credentials.

Reminders are stored in `~/.satellite-tracker/reminders.json`. The JSON document contains a
version (`1`) and a list of reminders: ID, satellite ID/name, start/end times, observer
coordinates/altitude, lead minutes, and notification state. Loading reconstructs validated
entities. Saving writes a temporary file and attempts an atomic replacement, with a normal
replacement fallback when atomic moves are unsupported. Concurrent application instances
writing the same file are not coordinated.

In the unified application, confirming **Add to My Session** starts the reminder save and
prefills Member 3's observer latitude, longitude, and observation time from the selected pass.
This callback belongs to `AstroPlanAppBuilder`. It does not automatically save a Member 3
observation plan or create an event in an external calendar.

## Running and Demonstrating the Feature

Use JDK 11 and import the Maven project in IntelliJ.

- **Unified app:** Run `app.AstroPlanApplication`. It resolves `N2YO_API_KEY` from the environment,
  then a local `.env` file; an inline Connect panel is available when no key was configured.
- **Standalone feature:** Set `N2YO_API_KEY` in the run configuration's environment variables
  and run `app.SatelliteTrackerApplication`. This launcher reads the environment variable.

Suggested presentation sequence:

1. Search for ISS passes with the default observer values; describe the elevation filter and
   the distinction between the full pass interval and visible duration.
2. Change the result sort order and save a selected upcoming pass with a reminder lead time.
3. Show **My Session**, restart the application, and demonstrate persistence.
4. Demonstrate an invalid input and a duplicate-save rejection.
5. Explain the reminder timer using deterministic tests if no real pass is due during the demo.

Actual results depend on the location, forecast time, and provider availability. An empty
result is valid. The display time zone is the configured/system zone, not automatically
inferred from latitude and longitude. No screenshot files are needed for this guide.

## Testing and Coverage Evidence

Run the existing suite from the repository root:

```sh
mvn -Djava.awt.headless=true clean test
```

| Area | Existing test evidence |
|------|------------------------|
| Prediction rules | `PredictPassesInteractorTest`: validation, filtering, ordering, and data-source failures. |
| HTTP and JSON | `N2yoPassDataAccessObjectTest` and `N2yoVisualPassParserTest`: local HTTP fixtures, response validation, errors, and empty predictions. |
| Caching | `CachingPassDataAccessObjectTest`: reuse, expiry, and failure handling with a controlled clock. |
| Reminders | `ObservationReminderTest`, `AddReminderInteractorTest`, and `JsonReminderDataAccessObjectTest`: due times, duplicate handling, persistence, and storage failures. |
| Presentation and UI | Controller/presenter tests, `ReminderFlowTest`, and `SatelliteTrackerViewTest`, including selection after sorting. |

[PR #44](https://github.com/WeihanLiuOfficial/team-project/pull/44) adds direct `SatellitePassTest`
and `PassPredictionExceptionTest` coverage and extends reminder validation/failure tests.
Those additions are on a separate test branch until merged; test totals depend on which
commits are present. Coverage percentages should be reported from the tested revision,
distinguishing line coverage from branch coverage.

To generate a fresh JaCoCo report without changing the Maven configuration:

```sh
mvn -Djava.awt.headless=true clean org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.14:report
```

Inspect the satellite/reminder entities and both use-case packages in
`target/site/jacoco/index.html`. Member 2's quality profile has a Member 2-specific coverage
gate; passing that gate alone does not certify Member 4 coverage.
