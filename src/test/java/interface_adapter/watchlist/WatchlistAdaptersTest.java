package interface_adapter.watchlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CelestialHazard;
import entity.WatchlistEntry;
import interface_adapter.scan_hazards.HazardRowFormatter;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.watchlist.AddToWatchlistInputData;
import use_case.watchlist.ViewWatchlistOutputData;

/** Tests for the controllers, presenters and view model of the watchlist (UC2, UC3). */
class WatchlistAdaptersTest {

    private static final CelestialHazard CB21 = new CelestialHazard("2138971",
            "138971 (2001 CB21)", LocalDate.of(2026, 12, 7), 842, 842, 10.2, 21.05, true);
    private static final LocalDate SAVED = LocalDate.of(2026, 12, 2);

    // ---- UC2: add to watchlist ----

    @Test
    void addControllerSendsTheRowsHazard() {
        List<AddToWatchlistInputData> inputs = new ArrayList<>();
        AddToWatchlistController controller = new AddToWatchlistController(inputs::add);

        controller.execute(HazardRowFormatter.toRow(CB21));

        assertSame(CB21, inputs.get(0).getHazard());
    }

    @Test
    void addControllerSendsMissingSelectionAsNoHazard() {
        List<AddToWatchlistInputData> inputs = new ArrayList<>();

        new AddToWatchlistController(inputs::add).execute(null);

        assertNull(inputs.get(0).getHazard());
    }

    @Test
    void addPresenterConfirmsOnTheScanScreen() {
        ScanHazardsViewModel scanModel = new ScanHazardsViewModel();

        new AddToWatchlistPresenter(scanModel).prepareSuccessView("138971 (2001 CB21)");

        assertEquals("Added 138971 (2001 CB21) to the watchlist.",
                scanModel.getState().getMessage());
        assertFalse(scanModel.getState().isError());
    }

    @Test
    void addPresenterShowsErrorOnTheScanScreen() {
        ScanHazardsViewModel scanModel = new ScanHazardsViewModel();

        new AddToWatchlistPresenter(scanModel).prepareFailView("Already in the watchlist.");

        assertEquals("Already in the watchlist.", scanModel.getState().getMessage());
        assertTrue(scanModel.getState().isError());
    }

    // ---- UC3: view watchlist ----

    @Test
    void viewControllerRunsTheUseCase() {
        int[] calls = {0};

        new ViewWatchlistController(() -> calls[0]++).execute();

        assertEquals(1, calls[0]);
    }

    @Test
    void viewPresenterFormatsEntries() {
        WatchlistViewModel model = new WatchlistViewModel();

        new ViewWatchlistPresenter(model).prepareSuccessView(
                new ViewWatchlistOutputData(List.of(new WatchlistEntry(CB21, SAVED))));

        WatchlistRow row = model.getState().getRows().get(0);
        assertEquals("138971 (2001 CB21)", row.getHazard().getName());
        assertEquals("1.72", row.getHazard().getKhi());
        assertEquals("CRITICAL", row.getHazard().getThreatLevel());
        assertEquals("2026-12-02", row.getSavedOn());
        assertEquals("1 asteroid in your watchlist.", model.getState().getMessage());
        assertFalse(model.getState().isError());
    }

    @Test
    void viewPresenterCountsSeveralEntries() {
        WatchlistViewModel model = new WatchlistViewModel();
        WatchlistEntry entry = new WatchlistEntry(CB21, SAVED);

        new ViewWatchlistPresenter(model).prepareSuccessView(
                new ViewWatchlistOutputData(List.of(entry, entry)));

        assertEquals("2 asteroids in your watchlist.", model.getState().getMessage());
    }

    @Test
    void emptyWatchlistHasItsOwnMessage() {
        WatchlistViewModel model = new WatchlistViewModel();

        new ViewWatchlistPresenter(model).prepareSuccessView(
                new ViewWatchlistOutputData(List.of()));

        assertTrue(model.getState().getRows().isEmpty());
        assertEquals("Your watchlist is empty.", model.getState().getMessage());
    }

    @Test
    void unreadableWatchlistShowsEmptyListAndError() {
        WatchlistViewModel model = new WatchlistViewModel();
        ViewWatchlistPresenter presenter = new ViewWatchlistPresenter(model);
        presenter.prepareSuccessView(
                new ViewWatchlistOutputData(List.of(new WatchlistEntry(CB21, SAVED))));

        presenter.prepareFailView("Could not read the watchlist.");

        assertTrue(model.getState().getRows().isEmpty());
        assertEquals("Could not read the watchlist.", model.getState().getMessage());
        assertTrue(model.getState().isError());
    }

    @Test
    void viewModelNotifiesAndForgetsListeners() {
        WatchlistViewModel model = new WatchlistViewModel();
        List<String> events = new ArrayList<>();
        PropertyChangeListener listener = event -> events.add(event.getPropertyName());
        model.addPropertyChangeListener(listener);

        model.update(List.of(), "First", false);
        model.removePropertyChangeListener(listener);
        model.update(List.of(), "Second", false);

        assertEquals(List.of("state"), events);
        assertEquals("Loading your watchlist...", new WatchlistViewModel().getState().getMessage());
        assertThrows(UnsupportedOperationException.class,
                () -> model.getState().getRows().clear());
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(NullPointerException.class, () -> new AddToWatchlistController(null));
        assertThrows(NullPointerException.class, () -> new AddToWatchlistPresenter(null));
        assertThrows(NullPointerException.class, () -> new ViewWatchlistController(null));
        assertThrows(NullPointerException.class, () -> new ViewWatchlistPresenter(null));
    }
}
