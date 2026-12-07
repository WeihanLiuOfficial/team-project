package use_case.scan_hazards;

import entity.CelestialHazard;
import entity.ThreatLevel;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Validates a scan request, retrieves close approaches and ranks them by hazard (UC1).
 */
public final class ScanHazardsInteractor implements ScanHazardsInputBoundary {

    /** Longest date window NASA NeoWs accepts, in days (BR1). */
    public static final int MAX_WINDOW_DAYS = 7;

    private final ScanHazardsDataAccessInterface dataAccess;
    private final ScanHazardsOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param dataAccess where the close approaches come from
     * @param presenter receives the result
     */
    public ScanHazardsInteractor(ScanHazardsDataAccessInterface dataAccess,
                                 ScanHazardsOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute(ScanHazardsInputData inputData) {
        String validationError = validateInput(inputData);
        if (validationError != null) {
            presenter.prepareFailView(validationError);
            return;
        }

        HazardFeed feed;
        try {
            feed = dataAccess.fetchHazards(inputData.getStartDate(), inputData.getEndDate());
        } catch (HazardScanException exception) {
            presenter.prepareFailView(failureMessage(exception.getReason()));
            return;
        }

        List<CelestialHazard> matching = new ArrayList<>();
        for (CelestialHazard hazard : feed.getHazards()) {
            if (isWithinDiameterRange(hazard, inputData)) {
                matching.add(hazard);
            }
        }
        matching.sort(Comparator.comparingDouble(CelestialHazard::computeKhi).reversed());

        presenter.prepareSuccessView(new ScanHazardsOutputData(
                matching, countByLevel(matching), feed.getSkippedRecords()));
    }

    /**
     * Returns an error message, or null when the input is valid (extensions 4a-4d).
     */
    private static String validateInput(ScanHazardsInputData inputData) {
        if (inputData == null) {
            return "Please provide the scan details.";
        }
        LocalDate start = inputData.getStartDate();
        LocalDate end = inputData.getEndDate();
        if (start == null || end == null) {
            return "Please select both dates.";
        }
        if (start.isAfter(end)) {
            return "Start date must not be after end date.";
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_WINDOW_DAYS) {
            return "The date window can be at most 7 days.";
        }

        Double min = inputData.getMinDiameterMeters();
        Double max = inputData.getMaxDiameterMeters();
        if (!isValidDiameterLimit(min)) {
            return "Minimum diameter must be a number of 0 or more.";
        }
        if (!isValidDiameterLimit(max)) {
            return "Maximum diameter must be a number of 0 or more.";
        }
        if (min != null && max != null && min > max) {
            return "Minimum diameter must not be larger than maximum diameter.";
        }
        return null;
    }

    /** A missing limit means "no limit" and is valid. */
    private static boolean isValidDiameterLimit(Double limit) {
        return limit == null || (Double.isFinite(limit) && limit >= 0);
    }

    /** Diameter limits are inclusive (BR2). */
    private static boolean isWithinDiameterRange(CelestialHazard hazard,
                                                 ScanHazardsInputData inputData) {
        double diameter = hazard.getDiameterMeters();
        Double min = inputData.getMinDiameterMeters();
        Double max = inputData.getMaxDiameterMeters();
        return (min == null || diameter >= min) && (max == null || diameter <= max);
    }

    private static Map<ThreatLevel, Integer> countByLevel(List<CelestialHazard> hazards) {
        Map<ThreatLevel, Integer> counts = new EnumMap<>(ThreatLevel.class);
        for (ThreatLevel level : ThreatLevel.values()) {
            counts.put(level, 0);
        }
        for (CelestialHazard hazard : hazards) {
            counts.merge(hazard.getThreatLevel(), 1, Integer::sum);
        }
        return counts;
    }

    private static String failureMessage(HazardScanException.Reason reason) {
        if (reason == HazardScanException.Reason.REJECTED) {
            return "NASA rejected the request (check the API key or try again later).";
        }
        return "Could not reach NASA. Please try again.";
    }
}
