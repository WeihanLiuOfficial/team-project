package use_case.watchlist;

/**
 * Indicates that the stored watchlist could not be read or written.
 */
public class WatchlistStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    public WatchlistStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
