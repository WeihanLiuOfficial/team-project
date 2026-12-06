package interface_adapter.watchlist;

import java.util.Objects;
import use_case.watchlist.ViewWatchlistInputBoundary;

/**
 * Loads the watchlist when the user opens the watchlist tab.
 */
public final class ViewWatchlistController {

    private final ViewWatchlistInputBoundary useCase;

    /**
     * Creates the controller.
     *
     * @param useCase the view-watchlist use case
     */
    public ViewWatchlistController(ViewWatchlistInputBoundary useCase) {
        this.useCase = Objects.requireNonNull(useCase);
    }

    /**
     * Loads the watchlist (UC3).
     */
    public void execute() {
        useCase.execute();
    }
}
