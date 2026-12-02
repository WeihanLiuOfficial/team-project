package use_case.scan_hazards;

import java.time.LocalDate;

/**
 * Input values for scanning near-Earth asteroids.
 *
 * <p>The values are not validated here; {@link ScanHazardsInteractor} checks them.
 */
public final class ScanHazardsInputData {
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Double minDiameterMeters;
    private final Double maxDiameterMeters;

    /**
     * Creates a scan request.
     *
     * @param startDate first day of the window
     * @param endDate last day of the window
     * @param minDiameterMeters smallest diameter to keep in metres, or {@code null} for no limit
     * @param maxDiameterMeters largest diameter to keep in metres, or {@code null} for no limit
     */
    public ScanHazardsInputData(LocalDate startDate,
                                LocalDate endDate,
                                Double minDiameterMeters,
                                Double maxDiameterMeters) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.minDiameterMeters = minDiameterMeters;
        this.maxDiameterMeters = maxDiameterMeters;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    /** Returns the smallest diameter to keep in metres, or {@code null} for no limit. */
    public Double getMinDiameterMeters() {
        return minDiameterMeters;
    }

    /** Returns the largest diameter to keep in metres, or {@code null} for no limit. */
    public Double getMaxDiameterMeters() {
        return maxDiameterMeters;
    }
}
