package use_case.add_reminder;

/** A local reminder read or write failed. */
public final class ReminderStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    public ReminderStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
