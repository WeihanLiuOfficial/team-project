package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.HazardMonitorViewTest.CRITICAL;
import static view.HazardMonitorViewTest.NORMAL;
import static view.HazardMonitorViewTest.TODAY;
import static view.HazardMonitorViewTest.button;
import static view.HazardMonitorViewTest.cellColour;
import static view.HazardMonitorViewTest.find;
import static view.HazardMonitorViewTest.output;
import static view.HazardMonitorViewTest.status;

import app.HazardMonitorAppBuilder;
import data_access.JsonWatchlistDataAccessObject;
import interface_adapter.scan_hazards.ScanHazardsController;
import interface_adapter.scan_hazards.ScanHazardsPresenter;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import interface_adapter.watchlist.AddToWatchlistController;
import interface_adapter.watchlist.AddToWatchlistPresenter;
import interface_adapter.watchlist.ViewWatchlistController;
import interface_adapter.watchlist.ViewWatchlistPresenter;
import interface_adapter.watchlist.WatchlistViewModel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.watchlist.AddToWatchlistInteractor;
import use_case.watchlist.ViewWatchlistInteractor;

/**
 * UC2 and UC3 through every layer, with a real watchlist file and no network.
 */
class WatchlistFlowTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path folder;

    @Test
    void addedAsteroidAppearsInWatchlistAndSurvivesRestart() throws Exception {
        Path file = folder.resolve("watchlist.json");
        SwingUtilities.invokeAndWait(() -> {
            JsonWatchlistDataAccessObject storage = new JsonWatchlistDataAccessObject(file);
            ScanHazardsViewModel scanModel = new ScanHazardsViewModel();
            ScanHazardsPresenter scanPresenter = new ScanHazardsPresenter(scanModel);
            HazardMonitorView scanView = new HazardMonitorView(
                    new ScanHazardsController(input -> { }, scanPresenter),
                    new AddToWatchlistController(new AddToWatchlistInteractor(storage,
                            new AddToWatchlistPresenter(scanModel), CLOCK)),
                    scanModel, TODAY);

            scanPresenter.prepareSuccessView(output(CRITICAL, NORMAL));
            find(scanView, JTable.class).get(0).setRowSelectionInterval(1, 1);
            button(scanView, "Add to Watchlist").doClick();
            assertEquals("Added Pebble to the watchlist.", status(scanView).getText());

            button(scanView, "Add to Watchlist").doClick();
            assertEquals("Already in the watchlist.", status(scanView).getText());
            scanView.disposeView();

            // A new screen on the same file: like opening the application again.
            WatchlistView watchlistView = newWatchlistView(file);
            watchlistView.refresh();
            JTable table = find(watchlistView, JTable.class).get(0);
            assertEquals(1, table.getRowCount());
            assertEquals("Pebble", table.getValueAt(0, 0));
            assertEquals("NORMAL", table.getValueAt(0, 5));
            assertEquals("2026-12-02", table.getValueAt(0, 6));
            assertNotEquals(table.getBackground(), cellColour(table, 0));
            assertEquals("1 asteroid in your watchlist.", status(watchlistView).getText());
            watchlistView.disposeView();
        });
    }

    @Test
    void corruptedFileShowsErrorAndIsNotOverwritten() throws Exception {
        Path file = folder.resolve("watchlist.json");
        Files.writeString(file, "not json", StandardCharsets.UTF_8);

        SwingUtilities.invokeAndWait(() -> {
            WatchlistView view = newWatchlistView(file);
            view.refresh();

            assertEquals("Could not read the watchlist.", status(view).getText());
            assertEquals(0, find(view, JTable.class).get(0).getRowCount());
            view.disposeView();
            view.refresh();
        });
        assertEquals("not json", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void addingToCorruptedWatchlistReportsErrorAndKeepsFile() throws Exception {
        Path file = folder.resolve("watchlist.json");
        Files.writeString(file, "not json", StandardCharsets.UTF_8);

        SwingUtilities.invokeAndWait(() -> {
            ScanHazardsViewModel scanModel = new ScanHazardsViewModel();
            ScanHazardsPresenter scanPresenter = new ScanHazardsPresenter(scanModel);
            HazardMonitorView scanView = new HazardMonitorView(
                    new ScanHazardsController(input -> { }, scanPresenter),
                    new AddToWatchlistController(new AddToWatchlistInteractor(
                            new JsonWatchlistDataAccessObject(file),
                            new AddToWatchlistPresenter(scanModel), CLOCK)),
                    scanModel, TODAY);

            scanPresenter.prepareSuccessView(output(CRITICAL));
            find(scanView, JTable.class).get(0).setRowSelectionInterval(0, 0);
            button(scanView, "Add to Watchlist").doClick();

            assertEquals("Could not read the watchlist.", status(scanView).getText());
            scanView.disposeView();
        });
        assertEquals("not json", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void builderOpensEmptyWatchlistWhenTabIsSelected() throws Exception {
        Path file = folder.resolve("new").resolve("watchlist.json");
        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane tabs = HazardMonitorAppBuilder.buildTabs("test-key", file, CLOCK);
            WatchlistView watchlistView = (WatchlistView) tabs.getComponentAt(1);
            assertEquals("Loading your watchlist...", status(watchlistView).getText());
            assertEquals(TODAY.toString(),
                    find((HazardMonitorView) tabs.getComponentAt(0), JTextField.class)
                            .get(0).getText());

            tabs.setSelectedIndex(1);
            assertEquals("Your watchlist is empty.", status(watchlistView).getText());

            tabs.setSelectedIndex(0);
            HazardMonitorAppBuilder.dispose(tabs);
        });
        assertTrue(Files.notExists(file));
    }

    private static WatchlistView newWatchlistView(Path file) {
        WatchlistViewModel model = new WatchlistViewModel();
        return new WatchlistView(new ViewWatchlistController(new ViewWatchlistInteractor(
                new JsonWatchlistDataAccessObject(file), new ViewWatchlistPresenter(model))),
                model);
    }
}
