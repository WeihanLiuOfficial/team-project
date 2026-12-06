# AstroPlan

CSC207 team project. This branch implements **Member 2: Curiosity photo exploration
and a persistent research journal** (Andy Chen).

## Member 4 documentation

See [Satellite Pass Tracker & Observing Reminders](docs/use-cases/member4-satellite-tracker.md)
for the user story, use-case flows, architecture, setup, and testing guidance.

## Member 2 user story

As an astronomy researcher, I want to search Curiosity rover photographs by Sol and
camera type and annotate interesting images, so that I can keep a persistent
research journal of Martian geological features.

## Run Member 2

Requires a JDK supporting Java 11 and Maven. In IntelliJ, import `pom.xml` as a Maven
project and run `app.MarsJournalApplication`. No NASA API key is required.

```sh
mvn clean test
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=app.MarsJournalApplication
```

By default, journal entries are saved in `~/.astroplan/research-journal.json`.
An optional first program argument selects another journal file. Use separate paths
when running multiple application instances; simultaneous writers to the same file
are not supported.

1. Enter Sol `1000`, select `NAVCAM`, and click **Search photos**.
2. Select a photo to preview it. Use Previous/Next to browse pages of 12 photos.
3. Write notes and comma-separated tags; click **Save notes / bookmark**.
4. Click **My research journal** to revisit saved photos and edit their notes or tags.
5. Close and restart the application to demonstrate that records are loaded from disk.

Empty notes are allowed for bookmarks. Tags are stripped, blank tags omitted and
exact duplicates removed; tags are case-sensitive. Changing photos or closing the
window prompts before discarding unsaved edits. A failed save retains editor contents.

![Example journal screen](docs/images/mars-journal-example.png)

The example renders a real NASA Curiosity image with sample notes.
Photo credit: NASA/JPL-Caltech. Other cameras may include MSSS imagery.

## Data and failure handling

The metadata source is NASA's public raw-image endpoint:
`https://mars.nasa.gov/api/v1/raw_image_items/`.
The adapter filters `mission=msl`, Sol and instrument IDs, including A/B camera variants.
Supported camera groups: FHAZ, RHAZ, NAVCAM and MAST. The successful metadata-page cache
is bounded to 32 pages. Image requests follow redirects and have timeouts.

JSON journal entries store photo IDs, metadata, notes and tags. Writes replace entries
by photo ID and preserve other entries. Malformed existing files produce an error
and are not overwritten. Photos themselves are not saved locally, so offline journals
retain metadata/notes but image previews may be unavailable. NASA archive coverage
can vary by Sol; an empty result is not treated as a network failure.

## Architecture and verification

See [Member 2 architecture and demo guide](docs/member2-journal.md).

```sh
mvn test
mvn -Pmember2-quality clean verify
```

The `member2-quality` profile compiles against Java 11, runs tests in headless mode,
generates JaCoCo coverage reports and enforces 100% **line coverage** for Member 2's
three entities and `use_case.mars_journal` classes. It does not impose a coverage
threshold on teammates' modules, Swing, or adapters. Open `target/site/jacoco/index.html`
to inspect the actual report; 100% core coverage does not mean the entire app is covered.

GitHub Actions runs this command on pull requests and pushes to this feature branch or
main, using Temurin 11. Test/coverage/style reports are attached as workflow artifacts.
Checkstyle in this profile only examines Member 2 production files.

The Checkstyle configuration is a basic project baseline (imports, braces, line length,
file names and equality/hash consistency), not a claim of full course style compliance.
Automated tests use local HTTP fixtures and temporary journal files, without live NASA
requests. A live NASA query and image decode were verified separately during development.

This is a standalone Member 2 launcher. Integration into the shared team navigation
remains a team integration task; satellite functionality is unchanged by this branch.
