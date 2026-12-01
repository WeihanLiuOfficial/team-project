package use_case.plan_session;

/**
 * Checked exception raised when the 7Timer! ASTRO weather service is unreachable,
 * times out, or returns malformed forecast data.
 */
public class WeatherGatewayException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a {@code WeatherGatewayException} with a descriptive message.
     *
     * @param message detail message describing the weather gateway error
     */
    public WeatherGatewayException(String message) {
        super(message);
    }

    /**
     * Constructs a {@code WeatherGatewayException} with a message and underlying cause.
     *
     * @param message detail message describing the weather gateway error
     * @param cause underlying exception that caused the failure
     */
    public WeatherGatewayException(String message, Throwable cause) {
        super(message, cause);
    }
}
