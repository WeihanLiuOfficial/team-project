package use_case.plan_session;

/**
 * Input boundary for generating an optical/weather-matched observation session plan.
 */
public interface PlanSessionInputBoundary {

    /**
     * Generates a ranked observation session schedule for the given request parameters.
     *
     * @param inputData session planning request parameters
     */
    void execute(PlanSessionInputData inputData);
}
