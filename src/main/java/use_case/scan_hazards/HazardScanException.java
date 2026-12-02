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

    public HazardScanException(Reason reason, String message) {
        this(reason, message, null);
    }

    public HazardScanException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = Objects.requireNonNull(reason, "Reason must not be null.");
    }

    public Reason getReason() {
        return reason;
    }
}
