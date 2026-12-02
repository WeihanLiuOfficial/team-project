package use_case.scan_hazards;

/**
 * Entry point for the scan-hazards use case (UC1).
 */
public interface ScanHazardsInputBoundary {

    /**
     * Scans for near-Earth asteroids in the requested date window.
     *
     * @param inputData the date window and optional diameter limits
     */
    void execute(ScanHazardsInputData inputData);
}
