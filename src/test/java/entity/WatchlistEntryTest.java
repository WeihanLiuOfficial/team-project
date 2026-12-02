package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class WatchlistEntryTest {

    private static final LocalDate APPROACH = LocalDate.of(2026, 12, 7);
    private static final LocalDate SAVED = LocalDate.of(2026, 12, 2);
    private static final CelestialHazard HAZARD = hazard("2138971", APPROACH);

    @Test
    void storesHazardAndSavedDate() {
        WatchlistEntry entry = new WatchlistEntry(HAZARD, SAVED);

        assertSame(HAZARD, entry.getHazard());
        assertEquals(SAVED, entry.getSavedOn());
    }

    @Test
    void sameIdAndApproachDateIsTheSameApproach() {
        WatchlistEntry entry = new WatchlistEntry(HAZARD, SAVED);

        assertTrue(entry.isFor(hazard("2138971", APPROACH)));
    }

    @Test
    void differentIdOrApproachDateIsAnotherApproach() {
        WatchlistEntry entry = new WatchlistEntry(HAZARD, SAVED);

        assertFalse(entry.isFor(hazard("9999999", APPROACH)));
        assertFalse(entry.isFor(hazard("2138971", APPROACH.plusDays(1))));
        assertFalse(entry.isFor(null));
    }

    @Test
    void rejectsMissingValues() {
        assertThrows(IllegalArgumentException.class, () -> new WatchlistEntry(null, SAVED));
        assertThrows(IllegalArgumentException.class, () -> new WatchlistEntry(HAZARD, null));
    }

    private static CelestialHazard hazard(String id, LocalDate approachDate) {
        return new CelestialHazard(id, "138971 (2001 CB21)", approachDate,
                842, 842, 10.2, 21.05, true);
    }
}
