package use_case.watchlist;

/**
 * Indicates that the stored watchlist could not be read or written.
 */
public class WatchlistStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a description of the failure
     * @param cause the underlying error
     */
    public WatchlistStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
