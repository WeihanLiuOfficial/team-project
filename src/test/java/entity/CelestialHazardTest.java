package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CelestialHazardTest {

    private static final double KHI_TOLERANCE = 0.005;
    private static final LocalDate APPROACH_DATE = LocalDate.of(2026, 10, 1);

    private static CelestialHazard hazard(double diameter, double velocity, double missLunar,
                                          boolean potentiallyHazardous) {
        return new CelestialHazard("3542519", "(2010 PK9)", APPROACH_DATE,
                diameter, diameter, velocity, missLunar, potentiallyHazardous);
    }

    // ---- Construction and getters ----

    @Test
    void storesAllFieldsAndTrimsIdAndName() {
        CelestialHazard h = new CelestialHazard(" 2138971 ", "  138971 (2001 CB21)  ",
                APPROACH_DATE, 800, 884, 10.2, 21.05, true);

        assertEquals("2138971", h.getId());
        assertEquals("138971 (2001 CB21)", h.getName());
        assertEquals(APPROACH_DATE, h.getApproachDate());
        assertEquals(10.2, h.getVelocityKmPerSecond());
        assertEquals(21.05, h.getMissDistanceLunar());
        assertTrue(h.isPotentiallyHazardous());
    }

    @Test
    void diameterIsAverageOfEstimatedMinAndMax() {
        CelestialHazard h = new CelestialHazard("1", "A", APPROACH_DATE, 100, 200, 20, 19.5, false);

        assertEquals(150.0, h.getDiameterMeters());
    }

    @Test
    void convertsMissDistanceToKilometres() {
        CelestialHazard h = hazard(140, 20, 2, false);

        assertEquals(768_800.0, h.getMissDistanceKilometers());
    }

    // ---- KHI formula and threat levels (worked examples from the use case spec) ----

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "PHA reference,           140, 20,   19.5,   0.00, WARNING",
        "Twice as wide,           280, 20,   19.5,   0.90, WARNING",
        "Ten times closer,        140, 20,   1.95,   1.00, CRITICAL",
        "Ten times farther,       140, 20,   195,   -1.00, WATCH",
        "Tunguska-size at 1 LD,    50, 15,   1,     -0.30, WATCH",
        "Chelyabinsk-size at 1 LD, 18, 19,   1,     -1.43, NORMAL",
        "138971 (2001 CB21),      842, 10.2, 21.05,  1.72, CRITICAL"
    })
    void computesKhiAndThreatLevelForWorkedExamples(String label, double diameter, double velocity,
                                                    double missLunar, double expectedKhi,
                                                    ThreatLevel expectedLevel) {
        CelestialHazard h = hazard(diameter, velocity, missLunar, false);

        assertEquals(expectedKhi, h.computeKhi(), KHI_TOLERANCE);
        assertEquals(expectedLevel, h.getThreatLevel());
    }

    @Test
    void nasaFlaggedHazardIsRaisedFromNormalToWatch() {
        CelestialHazard h = hazard(18, 19, 1, true);

        assertEquals(ThreatLevel.WATCH, h.getThreatLevel());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "Tunguska-size at 1 LD, 50,  15,   1,     WATCH",
        "Twice as wide,         280, 20,   19.5,  WARNING",
        "138971 (2001 CB21),    842, 10.2, 21.05, CRITICAL"
    })
    void nasaFlagDoesNotChangeLevelsAboveNormal(String label, double diameter, double velocity,
                                                double missLunar, ThreatLevel expectedLevel) {
        CelestialHazard h = hazard(diameter, velocity, missLunar, true);

        assertEquals(expectedLevel, h.getThreatLevel());
    }

    @Test
    void unflaggedNormalHazardStaysNormal() {
        CelestialHazard h = hazard(18, 19, 1, false);

        assertFalse(h.isPotentiallyHazardous());
        assertEquals(ThreatLevel.NORMAL, h.getThreatLevel());
    }

    // ---- Validation (invalid records are skipped by the use case, BR3) ----

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingId(String id) {
        assertThrows(IllegalArgumentException.class, () ->
                new CelestialHazard(id, "A", APPROACH_DATE, 100, 100, 20, 19.5, false));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingName(String name) {
        assertThrows(IllegalArgumentException.class, () ->
                new CelestialHazard("1", name, APPROACH_DATE, 100, 100, 20, 19.5, false));
    }

    @Test
    void rejectsMissingApproachDate() {
        assertThrows(IllegalArgumentException.class, () ->
                new CelestialHazard("1", "A", null, 100, 100, 20, 19.5, false));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -10, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidMinDiameter(double minDiameter) {
        assertThrows(IllegalArgumentException.class, () ->
                new CelestialHazard("1", "A", APPROACH_DATE, minDiameter, 100, 20, 19.5, false));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -10, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidMaxDiameter(double maxDiameter) {
        assertThrows(IllegalArgumentException.class, () ->
                new CelestialHazard("1", "A", APPROACH_DATE, 1, maxDiameter, 20, 19.5, false));
    }

    @Test
    void rejectsMaxDiameterSmallerThanMin() {
        assertThrows(IllegalArgumentException.class, () ->
                new CelestialHazard("1", "A", APPROACH_DATE, 200, 100, 20, 19.5, false));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -5, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidVelocity(double velocity) {
        assertThrows(IllegalArgumentException.class, () -> hazard(100, velocity, 19.5, false));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidMissDistance(double missLunar) {
        assertThrows(IllegalArgumentException.class, () -> hazard(100, 20, missLunar, false));
    }
}
