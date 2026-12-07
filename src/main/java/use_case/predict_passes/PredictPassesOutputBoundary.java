package use_case.predict_passes;

/**
 * Receives the outcome of the predict-passes use case.
 */
public interface PredictPassesOutputBoundary {

    /** Presents the successfully retrieved and filtered predictions. */
    void prepareSuccessView(PredictPassesOutputData outputData);

    /** Presents a prediction or input-validation error to the user. */
    void prepareFailView(String errorMessage);
}
