package use_case.scan_hazards;

import entity.CelestialHazard;
import java.util.List;
import java.util.Objects;

/**
 * Close approaches returned by the data access layer for one date window.
 *
 * <p>Records with missing or malformed data cannot become a {@link CelestialHazard}; they are
 * left out and only counted, so the user can be told how many were skipped.
 */
public final class HazardFeed {
    private final List<CelestialHazard> hazards;
    private final int skippedRecords;

    /**
     * Creates a feed.
     *
     * @param hazards the valid close approaches
     * @param skippedRecords number of records left out because their data was incomplete
     * @throws IllegalArgumentException if {@code skippedRecords} is negative
     */
    public HazardFeed(List<CelestialHazard> hazards, int skippedRecords) {
        Objects.requireNonNull(hazards, "Hazard list must not be null.");
        if (skippedRecords < 0) {
            throw new IllegalArgumentException(
                    "Skipped records must not be negative, got: " + skippedRecords);
        }
        this.hazards = List.copyOf(hazards);
        this.skippedRecords = skippedRecords;
    }

    public List<CelestialHazard> getHazards() {
        return hazards;
    }

    public int getSkippedRecords() {
        return skippedRecords;
    }
}
