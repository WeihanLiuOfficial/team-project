package use_case.mars_journal;

/** A recoverable failure in photo retrieval or journal storage. */
public final class JournalException extends Exception {
    public JournalException(String message) { super(message); }
    public JournalException(String message, Throwable cause) { super(message, cause); }
}
