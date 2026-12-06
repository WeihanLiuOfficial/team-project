package use_case.scan_hazards;

import java.util.Objects;

/**
 * Indicates that the close approaches could not be retrieved from NASA.
 */
public class HazardScanException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Why the request failed; each reason gets its own message for the user. */
    public enum Reason {
        /** NASA could not be reached (no network or timeout). */
        UNREACHABLE,
        /** NASA answered but refused the request (invalid API key or rate limit). */
        REJECTED
    }

    private final Reason reason;

    /**
     * Creates the exception.
     *
     * @param reason why the scan failed
     * @param message a description of the failure
     */
    public HazardScanException(Reason reason, String message) {
        this(reason, message, null);
    }

    /**
     * Creates the exception with the error that caused it.
     *
     * @param reason why the scan failed
     * @param message a description of the failure
     * @param cause the underlying error
     */
    public HazardScanException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = Objects.requireNonNull(reason, "Reason must not be null.");
    }

    public Reason getReason() {
        return reason;
    }
}
