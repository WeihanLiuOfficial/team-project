package use_case.plan_session;

/**
 * Output boundary receiving outcomes from the observation session planning use case.
 */
public interface PlanSessionOutputBoundary {

    /**
     * Presents a successfully generated observation session schedule.
     *
     * @param outputData non-null generated session and weather/fallback banner
     */
    void prepareSuccessView(PlanSessionOutputData outputData);

    /**
     * Presents an input validation, equipment lookup, or catalog loading error.
     *
     * @param errorMessage human-readable error message
     */
    void prepareFailView(String errorMessage);
}
