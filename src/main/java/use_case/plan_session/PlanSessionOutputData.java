package use_case.plan_session;

import entity.ObservationSession;

import java.util.Objects;

/**
 * Immutable output snapshot produced when an observation session plan is generated.
 */
public final class PlanSessionOutputData {

    private final ObservationSession session;
    private final boolean weatherFallbackUsed;
    private final String statusBanner;

    /**
     * Constructs a {@code PlanSessionOutputData} result.
     *
     * @param session non-null generated observation session
     * @param weatherFallbackUsed {@code true} if optical-only fallback mode was activated
     * @param statusBanner non-null weather summary or offline fallback banner text
     */
    public PlanSessionOutputData(ObservationSession session,
                                 boolean weatherFallbackUsed,
                                 String statusBanner) {
        this.session = Objects.requireNonNull(session, "Session must not be null.");
        this.weatherFallbackUsed = weatherFallbackUsed;
        this.statusBanner = Objects.requireNonNull(statusBanner, "Status banner must not be null.");
    }

    /**
     * Returns the generated {@link ObservationSession} containing ranked targets.
     *
     * @return generated observation session
     */
    public ObservationSession getSession() {
        return session;
    }

    /**
     * Returns whether the plan was generated in offline optical-only fallback mode.
     *
     * @return {@code true} if 7Timer! weather data was unavailable
     */
    public boolean isWeatherFallbackUsed() {
        return weatherFallbackUsed;
    }

    /**
     * Returns the user-facing weather summary or fallback warning banner text.
     *
     * @return status banner text
     */
    public String getStatusBanner() {
        return statusBanner;
    }
}
