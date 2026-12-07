package interface_adapter.watchlist;

import interface_adapter.scan_hazards.ScanHazardsViewModel;
import java.util.Objects;
import use_case.watchlist.AddToWatchlistOutputBoundary;

/**
 * Shows the outcome of "Add to Watchlist" on the scan screen, where the user clicked it.
 */
public final class AddToWatchlistPresenter implements AddToWatchlistOutputBoundary {

    private final ScanHazardsViewModel scanViewModel;

    /**
     * Creates the presenter.
     *
     * @param scanViewModel the scan screen's view model, which shows the result
     */
    public AddToWatchlistPresenter(ScanHazardsViewModel scanViewModel) {
        this.scanViewModel = Objects.requireNonNull(scanViewModel);
    }

    @Override
    public void prepareSuccessView(String hazardName) {
        scanViewModel.setMessage("Added " + hazardName + " to the watchlist.", false);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        scanViewModel.setMessage(errorMessage, true);
    }
}
