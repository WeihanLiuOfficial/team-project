package use_case.scan_hazards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.CelestialHazard;
import entity.ThreatLevel;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests for the small data holders of the scan-hazards use case. */
class ScanHazardsDataTest {

    private static final CelestialHazard HAZARD = new CelestialHazard("1", "A",
            LocalDate.of(2026, 12, 1), 140, 140, 20, 19.5, false);

    // ---- HazardFeed ----

    @Test
    void feedStoresHazardsAndSkippedCount() {
        HazardFeed feed = new HazardFeed(List.of(HAZARD), 2);

        assertEquals(List.of(HAZARD), feed.getHazards());
        assertEquals(2, feed.getSkippedRecords());
    }

    @Test
    void feedKeepsItsOwnCopyOfTheList() {
        List<CelestialHazard> source = new ArrayList<>(List.of(HAZARD));
        HazardFeed feed = new HazardFeed(source, 0);

        source.clear();

        assertEquals(1, feed.getHazards().size());
        assertThrows(UnsupportedOperationException.class, () -> feed.getHazards().clear());
    }

    @Test
    void feedRejectsNullListAndNegativeSkippedCount() {
        assertThrows(NullPointerException.class, () -> new HazardFeed(null, 0));
        assertThrows(IllegalArgumentException.class, () -> new HazardFeed(List.of(), -1));
    }

    // ---- ScanHazardsOutputData ----

    @Test
    void outputKeepsItsOwnCopiesOfListAndCounts() {
        List<CelestialHazard> hazards = new ArrayList<>(List.of(HAZARD));
        Map<ThreatLevel, Integer> counts = new EnumMap<>(ThreatLevel.class);
        counts.put(ThreatLevel.WARNING, 1);
        ScanHazardsOutputData output = new ScanHazardsOutputData(hazards, counts, 0);

        hazards.clear();
        counts.put(ThreatLevel.WARNING, 99);

        assertEquals(List.of(HAZARD), output.getHazards());
        assertEquals(1, output.getCount(ThreatLevel.WARNING));
        assertThrows(UnsupportedOperationException.class, () -> output.getHazards().clear());
    }

    @Test
    void outputCountIsZeroForLevelsWithoutEntry() {
        ScanHazardsOutputData output = new ScanHazardsOutputData(List.of(), Map.of(), 0);

        assertEquals(0, output.getCount(ThreatLevel.CRITICAL));
    }

    // ---- ScanHazardsInputData ----

    @Test
    void inputAllowsMissingDiameterLimits() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 3);
        ScanHazardsInputData input = new ScanHazardsInputData(start, end, null, null);

        assertEquals(start, input.getStartDate());
        assertEquals(end, input.getEndDate());
        assertNull(input.getMinDiameterMeters());
        assertNull(input.getMaxDiameterMeters());
    }

    // ---- HazardScanException ----

    @Test
    void exceptionKeepsReasonMessageAndCause() {
        IOException cause = new IOException("timeout");
        HazardScanException exception = new HazardScanException(
                HazardScanException.Reason.UNREACHABLE, "No connection", cause);

        assertEquals(HazardScanException.Reason.UNREACHABLE, exception.getReason());
        assertEquals("No connection", exception.getMessage());
        assertSame(cause, exception.getCause());
    }

    @Test
    void exceptionRejectsMissingReason() {
        assertThrows(NullPointerException.class,
                () -> new HazardScanException(null, "No reason"));
    }
}
