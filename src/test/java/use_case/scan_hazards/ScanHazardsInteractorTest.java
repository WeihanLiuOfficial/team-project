package use_case.scan_hazards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.CelestialHazard;
import entity.ThreatLevel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ScanHazardsInteractorTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 1);
    private static final LocalDate END = LocalDate.of(2026, 12, 5);

    /** KHI 1.72, CRITICAL, 842 m. */
    private static final CelestialHazard LARGE = hazard("1", 842, 10.2, 21.05);
    /** KHI 0.00, WARNING, 140 m. */
    private static final CelestialHazard REFERENCE = hazard("2", 140, 20, 19.5);
    /** KHI -0.30, WATCH, 50 m. */
    private static final CelestialHazard TUNGUSKA = hazard("3", 50, 15, 1);
    /** KHI -1.43, NORMAL, 18 m. */
    private static final CelestialHazard CHELYABINSK = hazard("4", 18, 19, 1);

    private static final List<CelestialHazard> UNSORTED =
            List.of(TUNGUSKA, LARGE, CHELYABINSK, REFERENCE);

    private final RecordingPresenter presenter = new RecordingPresenter();

    // ---- Main success scenario ----

    @Test
    void sendsDateWindowToDataAccess() {
        List<LocalDate> requested = new ArrayList<>();
        ScanHazardsDataAccessInterface dataAccess = (start, end) -> {
            requested.add(start);
            requested.add(end);
            return new HazardFeed(List.of(), 0);
        };

        interactor(dataAccess).execute(input(START, END, null, null));

        assertEquals(List.of(START, END), requested);
    }

    @Test
    void sortsHazardsByKhiHighestFirst() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, null, null));

        assertSuccess();
        assertEquals(List.of(LARGE, REFERENCE, TUNGUSKA, CHELYABINSK),
                presenter.output.getHazards());
    }

    @Test
    void countsHazardsPerThreatLevel() {
        List<CelestialHazard> hazards = List.of(LARGE, REFERENCE, TUNGUSKA, TUNGUSKA);

        interactor(feedOf(hazards, 0)).execute(input(START, END, null, null));

        ScanHazardsOutputData output = presenter.output;
        assertEquals(1, output.getCount(ThreatLevel.CRITICAL));
        assertEquals(1, output.getCount(ThreatLevel.WARNING));
        assertEquals(2, output.getCount(ThreatLevel.WATCH));
        assertEquals(0, output.getCount(ThreatLevel.NORMAL));
    }

    @Test
    void nasaFlaggedSmallHazardCountsAsWatchButSortsByKhi() {
        CelestialHazard flaggedSmall = new CelestialHazard("5", "Flagged", START,
                18, 18, 19, 1, true);

        interactor(feedOf(List.of(flaggedSmall, TUNGUSKA), 0))
                .execute(input(START, END, null, null));

        assertEquals(List.of(TUNGUSKA, flaggedSmall), presenter.output.getHazards());
        assertEquals(2, presenter.output.getCount(ThreatLevel.WATCH));
        assertEquals(0, presenter.output.getCount(ThreatLevel.NORMAL));
    }

    @Test
    void hazardsWithEqualKhiKeepFeedOrder() {
        CelestialHazard twin = hazard("9", 140, 20, 19.5);

        interactor(feedOf(List.of(twin, REFERENCE), 0)).execute(input(START, END, null, null));

        assertEquals(List.of(twin, REFERENCE), presenter.output.getHazards());
    }

    @Test
    void reportsSkippedRecordsFromDataAccess() {
        interactor(feedOf(UNSORTED, 3)).execute(input(START, END, null, null));

        assertSuccess();
        assertEquals(3, presenter.output.getSkippedRecords());
    }

    @Test
    void emptyFeedProducesEmptySuccess() {
        interactor(feedOf(List.of(), 0)).execute(input(START, END, null, null));

        assertSuccess();
        assertEquals(List.of(), presenter.output.getHazards());
        for (ThreatLevel level : ThreatLevel.values()) {
            assertEquals(0, presenter.output.getCount(level));
        }
    }

    // ---- Diameter filter (BR2: inclusive) ----

    @Test
    void keepsOnlyHazardsInsideInclusiveDiameterRange() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, 50.0, 140.0));

        assertSuccess();
        assertEquals(List.of(REFERENCE, TUNGUSKA), presenter.output.getHazards());
    }

    @Test
    void minimumDiameterAloneDropsSmallerHazards() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, 100.0, null));

        assertEquals(List.of(LARGE, REFERENCE), presenter.output.getHazards());
    }

    @Test
    void maximumDiameterAloneDropsLargerHazards() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, null, 50.0));

        assertEquals(List.of(TUNGUSKA, CHELYABINSK), presenter.output.getHazards());
    }

    @Test
    void countsOnlyHazardsThatPassTheFilter() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, 100.0, null));

        assertEquals(1, presenter.output.getCount(ThreatLevel.CRITICAL));
        assertEquals(1, presenter.output.getCount(ThreatLevel.WARNING));
        assertEquals(0, presenter.output.getCount(ThreatLevel.WATCH));
        assertEquals(0, presenter.output.getCount(ThreatLevel.NORMAL));
    }

    @Test
    void noMatchingHazardIsAnEmptySuccess() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, 5000.0, null));

        assertSuccess();
        assertEquals(List.of(), presenter.output.getHazards());
    }

    @Test
    void equalMinimumAndMaximumDiameterIsAccepted() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, 140.0, 140.0));

        assertEquals(List.of(REFERENCE), presenter.output.getHazards());
    }

    @Test
    void zeroMinimumDiameterIsAccepted() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, 0.0, null));

        assertEquals(4, presenter.output.getHazards().size());
    }

    @Test
    void zeroMaximumDiameterIsAcceptedAndMatchesNothing() {
        interactor(feedOf(UNSORTED, 0)).execute(input(START, END, null, 0.0));

        assertSuccess();
        assertEquals(List.of(), presenter.output.getHazards());
    }

    // ---- Date window (extensions 4a-4c, BR1) ----

    @Test
    void sameStartAndEndDateIsAccepted() {
        interactor(feedOf(List.of(), 0)).execute(input(START, START, null, null));

        assertSuccess();
    }

    @Test
    void sevenDayWindowIsAccepted() {
        interactor(feedOf(List.of(), 0)).execute(input(START, START.plusDays(7), null, null));

        assertSuccess();
    }

    @Test
    void eightDayWindowIsRejected() {
        interactor(failIfCalled()).execute(input(START, START.plusDays(8), null, null));

        assertFailure("The date window can be at most 7 days.");
    }

    @Test
    void missingStartDateIsRejected() {
        interactor(failIfCalled()).execute(input(null, END, null, null));

        assertFailure("Please select both dates.");
    }

    @Test
    void missingEndDateIsRejected() {
        interactor(failIfCalled()).execute(input(START, null, null, null));

        assertFailure("Please select both dates.");
    }

    @Test
    void startDateAfterEndDateIsRejected() {
        interactor(failIfCalled()).execute(input(END, START, null, null));

        assertFailure("Start date must not be after end date.");
    }

    @Test
    void nullInputIsRejected() {
        interactor(failIfCalled()).execute(null);

        assertFailure("Please provide the scan details.");
    }

    // ---- Diameter validation (extension 4d) ----

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidMinimumDiameterIsRejected(double minDiameter) {
        interactor(failIfCalled()).execute(input(START, END, minDiameter, null));

        assertFailure("Minimum diameter must be a number of 0 or more.");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidMaximumDiameterIsRejected(double maxDiameter) {
        interactor(failIfCalled()).execute(input(START, END, null, maxDiameter));

        assertFailure("Maximum diameter must be a number of 0 or more.");
    }

    @Test
    void minimumDiameterLargerThanMaximumIsRejected() {
        interactor(failIfCalled()).execute(input(START, END, 200.0, 100.0));

        assertFailure("Minimum diameter must not be larger than maximum diameter.");
    }

    // ---- NASA failures (extensions 5a, 5b) ----

    @ParameterizedTest
    @CsvSource({
        "UNREACHABLE, Could not reach NASA. Please try again.",
        "REJECTED,    NASA rejected the request (check the API key or try again later)."
    })
    void dataAccessFailureIsReportedAsFailView(HazardScanException.Reason reason,
                                               String expectedMessage) {
        ScanHazardsDataAccessInterface dataAccess = (start, end) -> {
            throw new HazardScanException(reason, "Simulated failure");
        };

        interactor(dataAccess).execute(input(START, END, null, null));

        assertFailure(expectedMessage);
    }

    // ---- Construction ----

    @Test
    void rejectsMissingCollaborators() {
        ScanHazardsDataAccessInterface dataAccess = feedOf(List.of(), 0);

        assertThrows(NullPointerException.class,
                () -> new ScanHazardsInteractor(null, presenter));
        assertThrows(NullPointerException.class,
                () -> new ScanHazardsInteractor(dataAccess, null));
    }

    // ---- Helpers ----

    private ScanHazardsInteractor interactor(ScanHazardsDataAccessInterface dataAccess) {
        return new ScanHazardsInteractor(dataAccess, presenter);
    }

    private static ScanHazardsInputData input(LocalDate start, LocalDate end,
                                              Double minDiameter, Double maxDiameter) {
        return new ScanHazardsInputData(start, end, minDiameter, maxDiameter);
    }

    private static ScanHazardsDataAccessInterface feedOf(List<CelestialHazard> hazards,
                                                         int skipped) {
        return (start, end) -> new HazardFeed(hazards, skipped);
    }

    private static ScanHazardsDataAccessInterface failIfCalled() {
        return (start, end) -> {
            throw new AssertionError("Invalid input must not trigger a NASA request.");
        };
    }

    private static CelestialHazard hazard(String id, double diameter, double velocity,
                                          double missLunar) {
        return new CelestialHazard(id, "Asteroid " + id, START,
                diameter, diameter, velocity, missLunar, false);
    }

    private void assertSuccess() {
        assertEquals(1, presenter.successCalls);
        assertEquals(0, presenter.failureCalls);
        assertNull(presenter.errorMessage);
    }

    private void assertFailure(String expectedMessage) {
        assertEquals(0, presenter.successCalls);
        assertEquals(1, presenter.failureCalls);
        assertNull(presenter.output);
        assertEquals(expectedMessage, presenter.errorMessage);
    }

    private static final class RecordingPresenter implements ScanHazardsOutputBoundary {
        private ScanHazardsOutputData output;
        private String errorMessage;
        private int successCalls;
        private int failureCalls;

        @Override
        public void prepareSuccessView(ScanHazardsOutputData outputData) {
            this.output = outputData;
            successCalls++;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
            failureCalls++;
        }
    }
}
