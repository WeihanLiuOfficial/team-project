package use_case.mars_journal;

/** A recoverable failure in photo retrieval or journal storage. */
public final class JournalException extends Exception {
    /** Creates an error with a user-facing message. */
    public JournalException(String message) {
        super(message);
    }

    /** Creates an error retaining its underlying cause and user-facing message. */
    public JournalException(String message, Throwable cause) {
        super(message, cause);
    }
}
