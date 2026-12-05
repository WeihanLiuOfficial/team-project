package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CelestialHazard;
import entity.WatchlistEntry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.watchlist.WatchlistStorageException;

class JsonWatchlistDataAccessObjectTest {

    private static final WatchlistEntry CB21 = new WatchlistEntry(new CelestialHazard("2138971",
            "138971 (2001 CB21)", LocalDate.of(2026, 12, 7), 800, 884, 10.2, 21.05, true),
            LocalDate.of(2026, 12, 2));
    private static final WatchlistEntry SMALL = new WatchlistEntry(new CelestialHazard("3",
            "(2026 AB)", LocalDate.of(2026, 12, 3), 18, 18, 19, 1, false),
            LocalDate.of(2026, 12, 1));

    @TempDir
    Path folder;

    @Test
    void missingFileMeansEmptyWatchlist() throws WatchlistStorageException {
        assertEquals(List.of(), dao().loadAll());
    }

    @Test
    void savedEntriesAreLoadedBackWithSameValues() throws WatchlistStorageException {
        dao().saveAll(List.of(CB21, SMALL));

        List<WatchlistEntry> loaded = dao().loadAll();

        assertEquals(2, loaded.size());
        WatchlistEntry entry = loaded.get(0);
        CelestialHazard hazard = entry.getHazard();
        assertEquals("2138971", hazard.getId());
        assertEquals("138971 (2001 CB21)", hazard.getName());
        assertEquals(LocalDate.of(2026, 12, 7), hazard.getApproachDate());
        assertEquals(842.0, hazard.getDiameterMeters());
        assertEquals(10.2, hazard.getVelocityKmPerSecond());
        assertEquals(21.05, hazard.getMissDistanceLunar());
        assertTrue(hazard.isPotentiallyHazardous());
        assertEquals(CB21.getHazard().computeKhi(), hazard.computeKhi());
        assertEquals(LocalDate.of(2026, 12, 2), entry.getSavedOn());
        assertEquals("(2026 AB)", loaded.get(1).getHazard().getName());
    }

    @Test
    void createsMissingFolders() throws WatchlistStorageException {
        Path nested = folder.resolve("a").resolve("b").resolve("watchlist.json");

        new JsonWatchlistDataAccessObject(nested).saveAll(List.of(CB21));

        assertTrue(Files.exists(nested));
    }

    @Test
    void fileIsReadableJsonWithVersion() throws Exception {
        dao().saveAll(List.of(CB21));

        String json = Files.readString(file(), StandardCharsets.UTF_8);

        assertTrue(json.contains("\"version\": 1"), json);
        assertTrue(json.contains("\"name\": \"138971 (2001 CB21)\""), json);
        assertTrue(json.contains("\"savedOn\": \"2026-12-02\""), json);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "not json",
        "[]",
        "{\"version\":2,\"entries\":[]}",
        "{\"version\":\"1\",\"entries\":[]}",
        "{\"version\":1}",
        "{\"version\":1.5,\"entries\":[]}",
        "{\"version\":1,\"entries\":{}}",
        "{\"version\":1,\"entries\":[1]}",
        "{\"version\":1,\"entries\":[{\"id\":\"1\"}]}",
        "{\"version\":1,\"entries\":[{\"id\":\"1\",\"name\":\"A\",\"approachDate\":\"2026-12-07\","
                + "\"diameterMeters\":-5,\"velocityKmPerSecond\":1,\"missDistanceLunar\":1,"
                + "\"potentiallyHazardous\":false,\"savedOn\":\"2026-12-02\"}]}",
        "{\"version\":1,\"entries\":[{\"id\":\"1\",\"name\":\"A\",\"approachDate\":\"7 Dec\","
                + "\"diameterMeters\":5,\"velocityKmPerSecond\":1,\"missDistanceLunar\":1,"
                + "\"potentiallyHazardous\":false,\"savedOn\":\"2026-12-02\"}]}",
        "{\"version\":1,\"entries\":[{\"id\":1,\"name\":\"A\",\"approachDate\":\"2026-12-07\","
                + "\"diameterMeters\":5,\"velocityKmPerSecond\":1,\"missDistanceLunar\":1,"
                + "\"potentiallyHazardous\":\"no\",\"savedOn\":\"2026-12-02\"}]}"
    })
    void corruptedFileCannotBeRead(String content) throws IOException {
        Files.writeString(file(), content, StandardCharsets.UTF_8);

        assertThrows(WatchlistStorageException.class, () -> dao().loadAll());
    }

    @Test
    void corruptedFileIsLeftUntouchedByReading() throws IOException {
        Files.writeString(file(), "not json", StandardCharsets.UTF_8);

        assertThrows(WatchlistStorageException.class, () -> dao().loadAll());

        assertEquals("not json", Files.readString(file(), StandardCharsets.UTF_8));
    }

    @Test
    void failedReplaceKeepsStoredDataAndLeavesNoTemporaryFile() throws Exception {
        // The final "replace" step fails because the target is a folder that is not empty.
        Files.createDirectories(file());
        Path kept = file().resolve("kept.txt");
        Files.writeString(kept, "old data", StandardCharsets.UTF_8);

        assertThrows(WatchlistStorageException.class, () -> dao().saveAll(List.of(SMALL)));

        assertEquals("old data", Files.readString(kept, StandardCharsets.UTF_8));
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(List.of(file()), files.collect(Collectors.toList()));
        }
    }

    @Test
    void folderThatCannotBeCreatedIsReported() throws Exception {
        Path blocker = folder.resolve("blocked");
        Files.writeString(blocker, "a file, not a folder", StandardCharsets.UTF_8);

        JsonWatchlistDataAccessObject blocked =
                new JsonWatchlistDataAccessObject(blocker.resolve("watchlist.json"));

        assertThrows(WatchlistStorageException.class, () -> blocked.saveAll(List.of(SMALL)));
    }

    @Test
    void unreadableLocationIsReported() throws Exception {
        Files.createDirectories(file());

        assertThrows(WatchlistStorageException.class, () -> dao().loadAll());
    }

    @Test
    void savingReplacesThePreviousList() throws WatchlistStorageException {
        dao().saveAll(List.of(CB21, SMALL));
        dao().saveAll(List.of(SMALL));

        assertEquals(1, dao().loadAll().size());
    }

    private Path file() {
        return folder.resolve("watchlist.json");
    }

    private JsonWatchlistDataAccessObject dao() {
        return new JsonWatchlistDataAccessObject(file());
    }
}
