package interface_adapter.watchlist;

import java.util.Objects;
import use_case.watchlist.ViewWatchlistInputBoundary;

/**
 * Loads the watchlist when the user opens the watchlist tab.
 */
public final class ViewWatchlistController {

    private final ViewWatchlistInputBoundary useCase;

    public ViewWatchlistController(ViewWatchlistInputBoundary useCase) {
        this.useCase = Objects.requireNonNull(useCase);
    }

    public void execute() {
        useCase.execute();
    }
}
