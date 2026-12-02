package use_case.watchlist;

/**
 * Receives the outcome of the view-watchlist use case.
 */
public interface ViewWatchlistOutputBoundary {

    /**
     * Shows the saved watchlist.
     *
     * @param outputData the saved entries, soonest approach first
     */
    void prepareSuccessView(ViewWatchlistOutputData outputData);

    /**
     * Shows why the watchlist could not be loaded.
     *
     * @param errorMessage a message for the user
     */
    void prepareFailView(String errorMessage);
}
