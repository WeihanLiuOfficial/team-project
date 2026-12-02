package use_case.scan_hazards;

import entity.CelestialHazard;
import entity.ThreatLevel;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Results of a successful scan.
 */
public final class ScanHazardsOutputData {
    private final List<CelestialHazard> hazards;
    private final Map<ThreatLevel, Integer> levelCounts;
    private final int skippedRecords;

    /**
     * Creates the scan results.
     *
     * @param hazards the asteroids to display, in display order
     * @param levelCounts number of displayed asteroids per threat level
     * @param skippedRecords number of NASA records skipped because their data was incomplete
     */
    public ScanHazardsOutputData(List<CelestialHazard> hazards,
                                 Map<ThreatLevel, Integer> levelCounts,
                                 int skippedRecords) {
        Objects.requireNonNull(hazards, "Hazard list must not be null.");
        Objects.requireNonNull(levelCounts, "Level counts must not be null.");
        this.hazards = List.copyOf(hazards);
        EnumMap<ThreatLevel, Integer> counts = new EnumMap<>(ThreatLevel.class);
        counts.putAll(levelCounts);
        this.levelCounts = Collections.unmodifiableMap(counts);
        this.skippedRecords = skippedRecords;
    }

    /** Returns the asteroids to display, sorted by KHI with the highest first. */
    public List<CelestialHazard> getHazards() {
        return hazards;
    }

    /**
     * Returns how many displayed asteroids have the given threat level.
     *
     * @param level the threat level
     * @return the number of asteroids, 0 if there are none
     */
    public int getCount(ThreatLevel level) {
        return levelCounts.getOrDefault(level, 0);
    }

    /** Returns how many NASA records were skipped because their data was incomplete. */
    public int getSkippedRecords() {
        return skippedRecords;
    }
}
