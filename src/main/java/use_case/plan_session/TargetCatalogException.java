package use_case.plan_session;

/**
 * Checked exception raised when the local celestial target catalog cannot be loaded.
 */
public class TargetCatalogException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a {@code TargetCatalogException} with a descriptive message.
     *
     * @param message detail message describing the catalog failure
     */
    public TargetCatalogException(String message) {
        super(message);
    }

    /**
     * Constructs a {@code TargetCatalogException} with a message and underlying cause.
     *
     * @param message detail message describing the catalog failure
     * @param cause underlying exception that caused the failure
     */
    public TargetCatalogException(String message, Throwable cause) {
        super(message, cause);
    }
}
