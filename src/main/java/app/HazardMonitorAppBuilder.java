package app;

import data_access.JsonWatchlistDataAccessObject;
import data_access.NeoWsHazardDataAccessObject;
import interface_adapter.scan_hazards.ScanHazardsController;
import interface_adapter.scan_hazards.ScanHazardsPresenter;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import interface_adapter.watchlist.AddToWatchlistController;
import interface_adapter.watchlist.AddToWatchlistPresenter;
import interface_adapter.watchlist.ViewWatchlistController;
import interface_adapter.watchlist.ViewWatchlistPresenter;
import interface_adapter.watchlist.WatchlistViewModel;
import java.awt.Component;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import javax.swing.JTabbedPane;
import use_case.scan_hazards.ScanHazardsDataAccessInterface;
import use_case.scan_hazards.ScanHazardsInteractor;
import use_case.watchlist.AddToWatchlistInteractor;
import use_case.watchlist.ViewWatchlistInteractor;
import use_case.watchlist.WatchlistDataAccessInterface;
import view.HazardMonitorView;
import view.WatchlistView;

/**
 * Composition root of the NEO hazard monitor: creates the concrete objects and connects them.
 *
 * <p>This is the only place that knows which data access classes are used. Replacing NASA or
 * the JSON file with another source means changing one line here; the use cases do not change.
 */
public final class HazardMonitorAppBuilder {

    private HazardMonitorAppBuilder() {
    }

    /**
     * Builds the hazard monitor with its "Scan" and "Watchlist" tabs. The team's main window
     * can add the returned component as one tab.
     *
     * @param nasaApiKey the NASA API key
     * @param watchlistFile where the watchlist is stored
     * @param clock gives today's date (default scan window and "saved on" date)
     * @return the ready-to-use tabs
     */
    public static JTabbedPane buildTabs(String nasaApiKey, Path watchlistFile, Clock clock) {
        ScanHazardsDataAccessInterface neoData = new NeoWsHazardDataAccessObject(nasaApiKey);
        WatchlistDataAccessInterface watchlistData =
                new JsonWatchlistDataAccessObject(watchlistFile);

        ScanHazardsViewModel scanModel = new ScanHazardsViewModel();
        ScanHazardsPresenter scanPresenter = new ScanHazardsPresenter(scanModel);
        ScanHazardsController scanController = new ScanHazardsController(
                new ScanHazardsInteractor(neoData, scanPresenter), scanPresenter);
        AddToWatchlistController addController = new AddToWatchlistController(
                new AddToWatchlistInteractor(watchlistData,
                        new AddToWatchlistPresenter(scanModel), clock));
        HazardMonitorView scanView = new HazardMonitorView(
                scanController, addController, scanModel, LocalDate.now(clock));

        WatchlistViewModel watchlistModel = new WatchlistViewModel();
        ViewWatchlistController watchlistController = new ViewWatchlistController(
                new ViewWatchlistInteractor(watchlistData,
                        new ViewWatchlistPresenter(watchlistModel)));
        WatchlistView watchlistView = new WatchlistView(watchlistController, watchlistModel);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Scan", scanView);
        tabs.addTab("Watchlist", watchlistView);
        // UC3 steps 1-2: opening the Watchlist tab loads the saved asteroids.
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == watchlistView) {
                watchlistView.refresh();
            }
        });
        return tabs;
    }

    /**
     * Releases the listeners of every screen in the tabs, e.g. when the window closes.
     *
     * @param tabs tabs created by {@link #buildTabs}
     */
    public static void dispose(JTabbedPane tabs) {
        for (Component tab : tabs.getComponents()) {
            if (tab instanceof HazardMonitorView) {
                ((HazardMonitorView) tab).disposeView();
            }
            else if (tab instanceof WatchlistView) {
                ((WatchlistView) tab).disposeView();
            }
        }
    }
}
