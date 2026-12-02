package use_case.scan_hazards;

/**
 * Receives the outcome of the scan-hazards use case.
 */
public interface ScanHazardsOutputBoundary {

    /**
     * Shows the scan results.
     *
     * @param outputData the asteroids found, sorted by KHI with the highest first
     */
    void prepareSuccessView(ScanHazardsOutputData outputData);

    /**
     * Shows why the scan could not be completed.
     *
     * @param errorMessage a message for the user
     */
    void prepareFailView(String errorMessage);
}
