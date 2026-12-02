package interface_adapter.scan_hazards;

import entity.CelestialHazard;
import java.util.Locale;

/**
 * Formats a close approach for display. Shared by the scan and watchlist presenters, so an
 * asteroid looks the same on both screens.
 */
public final class HazardRowFormatter {

    private HazardRowFormatter() {
    }

    /**
     * Formats one close approach as a display row.
     *
     * @param hazard the close approach
     * @return the formatted row
     */
    public static HazardRow toRow(CelestialHazard hazard) {
        return new HazardRow(
                hazard,
                hazard.getId(),
                hazard.getName(),
                hazard.getApproachDate().toString(),
                format("%.0f", hazard.getDiameterMeters()),
                format("%.1f", hazard.getVelocityKmPerSecond()),
                format("%.1f", hazard.getMissDistanceLunar()),
                format("%,.0f", hazard.getMissDistanceKilometers()),
                hazard.isPotentiallyHazardous() ? "Yes" : "No",
                formatKhi(hazard.computeKhi()),
                hazard.getThreatLevel().name());
    }

    /**
     * Rounds the KHI to two decimals, but never up to the next whole number, because whole
     * numbers are the level boundaries: 0.996 shows as 0.99 (WARNING), not 1.00, and -0.004
     * as -0.01 (WATCH), not -0.00.
     */
    private static String formatKhi(double khi) {
        double rounded = Math.round(khi * 100) / 100.0;
        double nextWholeNumber = Math.floor(khi) + 1;
        if (rounded >= nextWholeNumber) {
            rounded = nextWholeNumber - 0.01;
        }
        return format("%.2f", rounded);
    }

    private static String format(String pattern, double value) {
        return String.format(Locale.ROOT, pattern, value);
    }
}
