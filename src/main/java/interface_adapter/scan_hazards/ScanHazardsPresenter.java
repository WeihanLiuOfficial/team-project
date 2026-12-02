package interface_adapter.scan_hazards;

import entity.CelestialHazard;
import entity.ThreatLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import use_case.scan_hazards.ScanHazardsOutputBoundary;
import use_case.scan_hazards.ScanHazardsOutputData;

/**
 * Formats scan results for the hazard monitor screen.
 */
public final class ScanHazardsPresenter implements ScanHazardsOutputBoundary {

    private final ScanHazardsViewModel viewModel;

    public ScanHazardsPresenter(ScanHazardsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(ScanHazardsOutputData outputData) {
        List<HazardRow> rows = new ArrayList<>();
        for (CelestialHazard hazard : outputData.getHazards()) {
            rows.add(toRow(hazard));
        }
        viewModel.setResults(rows, summary(outputData) + skippedNote(outputData));
    }

    /** Shows the error but keeps the previous results on screen (UC1 extension 5a). */
    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setMessage(errorMessage, true);
    }

    private static HazardRow toRow(CelestialHazard hazard) {
        return new HazardRow(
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

    /** UC1 step 8 (count per threat level) and extension 7a (nothing found). */
    private static String summary(ScanHazardsOutputData outputData) {
        int total = outputData.getHazards().size();
        if (total == 0) {
            return "No asteroids found for this window.";
        }
        return String.format(Locale.ROOT,
                "Found %d %s: %d CRITICAL, %d WARNING, %d WATCH, %d NORMAL.",
                total, total == 1 ? "asteroid" : "asteroids",
                outputData.getCount(ThreatLevel.CRITICAL),
                outputData.getCount(ThreatLevel.WARNING),
                outputData.getCount(ThreatLevel.WATCH),
                outputData.getCount(ThreatLevel.NORMAL));
    }

    /** UC1 extension 6a. */
    private static String skippedNote(ScanHazardsOutputData outputData) {
        int skipped = outputData.getSkippedRecords();
        if (skipped == 0) {
            return "";
        }
        return " " + skipped + (skipped == 1 ? " record" : " records")
                + " skipped due to incomplete data.";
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
