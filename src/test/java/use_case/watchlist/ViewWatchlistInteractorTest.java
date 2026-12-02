package use_case.watchlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.CelestialHazard;
import entity.WatchlistEntry;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ViewWatchlistInteractorTest {

    private static final LocalDate SAVED = LocalDate.of(2026, 12, 1);

    private final AddToWatchlistInteractorTest.FakeStorage storage =
            new AddToWatchlistInteractorTest.FakeStorage();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final ViewWatchlistInteractor interactor =
            new ViewWatchlistInteractor(storage, presenter);

    @Test
    void sortsBySoonestApproachThenName() {
        WatchlistEntry late = entry("1", "B", 9);
        WatchlistEntry earlyB = entry("2", "B", 3);
        WatchlistEntry earlyA = entry("3", "A", 3);
        storage.stored = List.of(late, earlyB, earlyA);

        interactor.execute();

        assertEquals(List.of(earlyA, earlyB, late), presenter.output.getEntries());
        assertNull(presenter.errorMessage);
    }

    @Test
    void emptyWatchlistIsAnEmptySuccess() {
        interactor.execute();

        assertEquals(List.of(), presenter.output.getEntries());
    }

    @Test
    void unreadableWatchlistIsReported() {
        storage.loadFails = true;

        interactor.execute();

        assertNull(presenter.output);
        assertEquals("Could not read the watchlist.", presenter.errorMessage);
    }

    @Test
    void outputKeepsItsOwnCopy() {
        List<WatchlistEntry> source = new ArrayList<>(List.of(entry("1", "A", 3)));
        ViewWatchlistOutputData output = new ViewWatchlistOutputData(source);

        source.clear();

        assertEquals(1, output.getEntries().size());
        assertThrows(UnsupportedOperationException.class, () -> output.getEntries().clear());
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(NullPointerException.class,
                () -> new ViewWatchlistInteractor(null, presenter));
        assertThrows(NullPointerException.class,
                () -> new ViewWatchlistInteractor(storage, null));
    }

    @Test
    void storageExceptionKeepsMessageAndCause() {
        Exception cause = new java.io.IOException("disk full");

        WatchlistStorageException exception = new WatchlistStorageException("No space", cause);

        assertEquals("No space", exception.getMessage());
        assertEquals(cause, exception.getCause());
    }

    private static WatchlistEntry entry(String id, String name, int day) {
        CelestialHazard hazard = new CelestialHazard(id, name, LocalDate.of(2026, 12, day),
                100, 100, 20, 19.5, false);
        return new WatchlistEntry(hazard, SAVED);
    }

    private static final class RecordingPresenter implements ViewWatchlistOutputBoundary {
        private ViewWatchlistOutputData output;
        private String errorMessage;

        @Override
        public void prepareSuccessView(ViewWatchlistOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
        }
    }
}
