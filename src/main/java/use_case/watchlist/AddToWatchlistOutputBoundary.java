package use_case.watchlist;

/**
 * Receives the outcome of the add-to-watchlist use case.
 */
public interface AddToWatchlistOutputBoundary {

    /**
     * Confirms that the asteroid was saved.
     *
     * @param hazardName the name of the saved asteroid
     */
    void prepareSuccessView(String hazardName);

    /**
     * Shows why the asteroid was not saved.
     *
     * @param errorMessage a message for the user
     */
    void prepareFailView(String errorMessage);
}
