package use_case.add_reminder;

/** A local reminder read or write failed. */
public final class ReminderStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Describes a reminder storage failure while preserving its underlying cause. */
    public ReminderStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
