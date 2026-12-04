package use_case.manage_sessions;

/**
 * Checked exception raised when observation sessions cannot be read or saved.
 */
public class SessionStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a {@code SessionStorageException} with a descriptive message.
     *
     * @param message detail message describing the storage error
     */
    public SessionStorageException(String message) {
        super(message);
    }

    /**
     * Constructs a {@code SessionStorageException} with a message and underlying cause.
     *
     * @param message detail message describing the storage error
     * @param cause underlying exception that caused the failure
     */
    public SessionStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
