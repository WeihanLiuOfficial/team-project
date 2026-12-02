package use_case.watchlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.CelestialHazard;
import entity.WatchlistEntry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AddToWatchlistInteractorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneOffset.UTC);
    private static final CelestialHazard CB21 = hazard("2138971", LocalDate.of(2026, 12, 7));
    private static final CelestialHazard OTHER = hazard("3542519", LocalDate.of(2026, 12, 4));

    private final FakeStorage storage = new FakeStorage();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final AddToWatchlistInteractor interactor =
            new AddToWatchlistInteractor(storage, presenter, CLOCK);

    @Test
    void savesSnapshotWithTodayAsSavedDate() {
        interactor.execute(new AddToWatchlistInputData(CB21));

        assertEquals(1, storage.saved.size());
        WatchlistEntry entry = storage.saved.get(0);
        assertSame(CB21, entry.getHazard());
        assertEquals(TODAY, entry.getSavedOn());
        assertEquals("138971 (2001 CB21)", presenter.addedName);
        assertNull(presenter.errorMessage);
    }

    @Test
    void keepsExistingEntriesWhenAdding() {
        WatchlistEntry existing = new WatchlistEntry(OTHER, TODAY.minusDays(3));
        storage.stored = List.of(existing);

        interactor.execute(new AddToWatchlistInputData(CB21));

        assertEquals(2, storage.saved.size());
        assertSame(existing, storage.saved.get(0));
        assertSame(CB21, storage.saved.get(1).getHazard());
    }

    @Test
    void sameApproachIsNotAddedTwice() {
        storage.stored = List.of(new WatchlistEntry(
                hazard("2138971", LocalDate.of(2026, 12, 7)), TODAY.minusDays(1)));

        interactor.execute(new AddToWatchlistInputData(CB21));

        assertNull(storage.saved);
        assertFailure("Already in the watchlist.");
    }

    @Test
    void missingSelectionIsRejected() {
        interactor.execute(null);
        assertFailure("Select an asteroid first.");

        RecordingPresenter second = new RecordingPresenter();
        new AddToWatchlistInteractor(storage, second, CLOCK)
                .execute(new AddToWatchlistInputData(null));
        assertEquals("Select an asteroid first.", second.errorMessage);
        assertNull(storage.saved);
    }

    @Test
    void unreadableWatchlistIsNotOverwritten() {
        storage.loadFails = true;

        interactor.execute(new AddToWatchlistInputData(CB21));

        assertNull(storage.saved);
        assertFailure("Could not read the watchlist.");
    }

    @Test
    void failedSaveIsReported() {
        storage.saveFails = true;

        interactor.execute(new AddToWatchlistInputData(CB21));

        assertFailure("Could not save the watchlist.");
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(NullPointerException.class,
                () -> new AddToWatchlistInteractor(null, presenter, CLOCK));
        assertThrows(NullPointerException.class,
                () -> new AddToWatchlistInteractor(storage, null, CLOCK));
        assertThrows(NullPointerException.class,
                () -> new AddToWatchlistInteractor(storage, presenter, null));
    }

    private void assertFailure(String expectedMessage) {
        assertNull(presenter.addedName);
        assertEquals(expectedMessage, presenter.errorMessage);
    }

    static CelestialHazard hazard(String id, LocalDate approachDate) {
        return new CelestialHazard(id, "138971 (2001 CB21)", approachDate,
                842, 842, 10.2, 21.05, true);
    }

    /** In-memory storage that can be told to fail. */
    static final class FakeStorage implements WatchlistDataAccessInterface {
        List<WatchlistEntry> stored = List.of();
        List<WatchlistEntry> saved;
        boolean loadFails;
        boolean saveFails;

        @Override
        public List<WatchlistEntry> loadAll() throws WatchlistStorageException {
            if (loadFails) {
                throw new WatchlistStorageException("Simulated read failure", null);
            }
            return stored;
        }

        @Override
        public void saveAll(List<WatchlistEntry> entries) throws WatchlistStorageException {
            if (saveFails) {
                throw new WatchlistStorageException("Simulated write failure", null);
            }
            saved = new ArrayList<>(entries);
        }
    }

    private static final class RecordingPresenter implements AddToWatchlistOutputBoundary {
        private String addedName;
        private String errorMessage;

        @Override
        public void prepareSuccessView(String hazardName) {
            addedName = hazardName;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
        }
    }
}
