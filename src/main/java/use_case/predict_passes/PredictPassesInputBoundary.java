package use_case.predict_passes;

/**
 * Entry point for the predict-passes use case.
 */
public interface PredictPassesInputBoundary {

    /** Processes a prediction request and reports its outcome through the output boundary. */
    void execute(PredictPassesInputData inputData);
}
