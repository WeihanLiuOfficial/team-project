package use_case.predict_passes;

/**
 * Indicates that satellite pass predictions could not be retrieved.
 */
public class PassPredictionException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Describes a prediction failure with a diagnostic message. */
    public PassPredictionException(String message) {
        super(message);
    }

    /** Describes a prediction failure while preserving its underlying cause. */
    public PassPredictionException(String message, Throwable cause) {
        super(message, cause);
    }
}
