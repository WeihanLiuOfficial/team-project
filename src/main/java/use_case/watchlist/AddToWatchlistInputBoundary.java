package use_case.watchlist;

/**
 * Entry point for the add-to-watchlist use case (UC2).
 */
public interface AddToWatchlistInputBoundary {

    /**
     * Saves the selected asteroid to the watchlist.
     *
     * @param inputData the selected close approach
     */
    void execute(AddToWatchlistInputData inputData);
}
