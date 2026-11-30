# Member 2 architecture and demo guide

## Implemented use cases

- Search photos: validate Sol/camera/page, fetch a page through a data-access port,
  and present results, empty states or an error.
- Save annotation: validate the selected photo and notes/tags, normalize via the
  entity, persist the photo plus annotation, then report success.
- Load journal: restore previously saved photos and annotations independently of NASA.

## Class relationships

```mermaid
classDiagram
    MarsJournalView --> JournalController
    MarsJournalView --> JournalViewModel
    JournalController --> SearchPhotosInputBoundary
    JournalController --> SaveAnnotationInputBoundary
    JournalController --> LoadJournalInputBoundary
    SearchPhotosInputBoundary <|.. SearchPhotosInteractor
    SaveAnnotationInputBoundary <|.. SaveAnnotationInteractor
    LoadJournalInputBoundary <|.. LoadJournalInteractor
    SearchPhotosInteractor --> PhotoDataAccess
    SaveAnnotationInteractor --> JournalDataAccess
    LoadJournalInteractor --> JournalDataAccess
    PhotoDataAccess <|.. MarsPhotoDataAccess
    JournalDataAccess <|.. JsonJournalDataAccess
    SearchPhotosInteractor --> JournalOutputBoundary
    SaveAnnotationInteractor --> JournalOutputBoundary
    LoadJournalInteractor --> JournalOutputBoundary
    JournalOutputBoundary <|.. JournalPresenter
    JournalPresenter --> JournalViewModel
    JournalEntry --> MissionObservation
    JournalEntry --> ResearchAnnotation
```

`MarsJournalApplication` is the composition root. Interactors refer only to inner
interfaces and domain objects, never Swing, HTTP or Gson. NASA instrument IDs and JSON
format details live in adapters. The view listens for immutable state snapshots and
renders them on the event dispatch thread; searches, file writes and image downloads
run in SwingWorkers. Image loading uses a separate presentation-layer port.

## Design examples to explain

- SRP: search, save and load are separate use cases; HTTP and JSON-file handling have
  different adapters. The presenter owns display messages and the view owns widgets.
- DIP: interactors accept data-access interfaces. Tests supply fakes while the launcher
  supplies HTTP/file adapters. They do not create their dependencies.
- The view-model notification uses an Observer-style mechanism. Do not claim this alone
  satisfies the rubric's requirement for an additional or out-of-class design pattern.
  Coordinate that requirement with the team's other modules.

## Suggested demonstration

1. Query Sol 1000/NAVCAM, select a photo, explain NASA metadata and preview.
2. Enter a multiline note and tags such as `geology, strata, geology`.
3. Save, open My research journal and show duplicate-tag removal.
4. Close and reopen the application; show the restored note and photo metadata.
5. Explain one error path (invalid Sol or unavailable image) and show a relevant test.

Do not label a locally cached image as live data; metadata pages are cached only for the
current process. Image availability is external and notes remain editable if it fails.

## Validation record

- 57 automated tests passed: entities, use-case validation/failures, local HTTP fixtures,
  metadata caching/pagination, JSON round trips/corrupt-file protection, adapters and UI.
- Java 11 compatibility is enforced by the Maven quality profile (`release=11`).
- JaCoCo: 100% line coverage for `MissionObservation`, `ResearchAnnotation`,
  `JournalEntry` and the Member 2 use-case package. Thresholds are class-scoped.
- Image-loader tests use local HTTP redirects, decode a known image and reject HTTP
  errors/non-image responses. Wrong JSON field types are rejected without overwriting data.
- The coverage gate was verified by running only image-loader tests: `verify` correctly
  failed on uncovered core classes; the complete suite passes.
- Basic Checkstyle configuration: zero violations.
- Live Sol 1000/NAVCAM: 12 photos in the first page, with a continuation page;
  first image decoded at 1024 by 1024 pixels and a saved record loaded by a fresh DAO.
- A rendered panel with a real photo and sample annotation was visually inspected.
- Independent review found two UI bugs (query context after failed search and reselecting
  a failed image); both were reproduced by failing tests and fixed.

The coverage percentage applies only to the stated classes, not the full application.
Use `mvn -Pmember2-quality clean verify` to reproduce all quality checks and open
`target/site/jacoco/index.html` for details. GitHub Actions publishes these reports.
Team-wide navigation, presentation slides and final course-specific grading checks
remain separate from this standalone module.
