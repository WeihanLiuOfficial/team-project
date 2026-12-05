package app;

import data_access.NeoWsHazardDataAccessObject;
import interface_adapter.scan_hazards.ScanHazardsController;
import interface_adapter.scan_hazards.ScanHazardsPresenter;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import java.time.LocalDate;
import use_case.scan_hazards.ScanHazardsDataAccessInterface;
import use_case.scan_hazards.ScanHazardsInteractor;
import view.HazardMonitorView;

/**
 * Composition root of the NEO hazard monitor: creates the concrete objects and connects them.
 *
 * <p>This is the only place that knows which data access class is used. Replacing NASA with
 * another source means changing one line here; the use case does not change.
 */
public final class HazardMonitorAppBuilder {

    private HazardMonitorAppBuilder() {
    }

    /**
     * Builds the hazard monitor screen. The team's main window can add it as a tab.
     *
     * @param nasaApiKey the NASA API key
     * @param today the first day of the default date window
     * @return the ready-to-use screen
     */
    public static HazardMonitorView buildView(String nasaApiKey, LocalDate today) {
        ScanHazardsDataAccessInterface dataAccess = new NeoWsHazardDataAccessObject(nasaApiKey);
        ScanHazardsViewModel viewModel = new ScanHazardsViewModel();
        ScanHazardsPresenter presenter = new ScanHazardsPresenter(viewModel);
        ScanHazardsController controller = new ScanHazardsController(
                new ScanHazardsInteractor(dataAccess, presenter), presenter);
        return new HazardMonitorView(controller, viewModel, today);
    }
}
