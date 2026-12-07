package interface_adapter.watchlist;

import entity.WatchlistEntry;
import interface_adapter.scan_hazards.HazardRowFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.watchlist.ViewWatchlistOutputBoundary;
import use_case.watchlist.ViewWatchlistOutputData;

/**
 * Formats the saved watchlist for the watchlist screen.
 */
public final class ViewWatchlistPresenter implements ViewWatchlistOutputBoundary {

    private final WatchlistViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel the watchlist screen's view model
     */
    public ViewWatchlistPresenter(WatchlistViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(ViewWatchlistOutputData outputData) {
        List<WatchlistRow> rows = new ArrayList<>();
        for (WatchlistEntry entry : outputData.getEntries()) {
            rows.add(new WatchlistRow(HazardRowFormatter.toRow(entry.getHazard()),
                    entry.getSavedOn().toString()));
        }
        viewModel.update(rows, message(rows.size()), false);
    }

    /** Shows an empty list with the error (UC3 extension 2b). */
    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.update(List.of(), errorMessage, true);
    }

    /** UC3 extension 2a for an empty list. */
    private static String message(int count) {
        if (count == 0) {
            return "Your watchlist is empty.";
        }
        return count + (count == 1 ? " asteroid" : " asteroids") + " in your watchlist.";
    }
}
