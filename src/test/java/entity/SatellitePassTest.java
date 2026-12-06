package entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class SatellitePassTest {
    private SatellitePass validPass() {
        return new SatellitePass(25544, " ISS ", 1000, 1600, 445,
                45, 90, 180, 270, false);
    }

    @Test
    void preservesValuesAndTrimsNameWithoutReplacingVisibleDuration() {
        SatellitePass pass = validPass();
        assertAll(
                () -> assertEquals(25544, pass.getSatelliteId()),
                () -> assertEquals("ISS", pass.getSatelliteName()),
                () -> assertEquals(1000, pass.getStartTime()),
                () -> assertEquals(1600, pass.getEndTime()),
                () -> assertEquals(445, pass.getDurationSeconds()),
                () -> assertEquals(45, pass.getMaxElevationDeg()),
                () -> assertEquals(90, pass.getStartAzimuth()),
                () -> assertEquals(180, pass.getMaxAzimuth()),
                () -> assertEquals(270, pass.getEndAzimuth()),
                () -> assertFalse(pass.isDaylight()));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveSatelliteId(int id) {
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                id, "ISS", 1000, 1600, 445, 45, 90, 180, 270, false));
    }

    @ParameterizedTest
    @MethodSource("invalidNames")
    void rejectsMissingName(String name) {
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, name, 1000, 1600, 445, 45, 90, 180, 270, false));
    }

    private static Stream<String> invalidNames() {
        return Stream.of(null, "", "   ");
    }

    @Test
    void rejectsNegativeStartReversedTimesAndNegativeDuration() {
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", -1, 1600, 445, 45, 90, 180, 270, false));
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", 1000, 999, 445, 45, 90, 180, 270, false));
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", 1000, 1600, -1, 45, 90, 180, 270, false));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 90.1, Double.NaN,
            Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsInvalidElevationAndCutoff(double elevation) {
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", 1000, 1600, 445, elevation, 90, 180, 270, false));
        assertThrows(IllegalArgumentException.class,
                () -> validPass().isAboveElevation(elevation));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 360.1, Double.NaN,
            Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void validatesEveryAzimuth(double angle) {
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", 1000, 1600, 445, 45, angle, 180, 270, false));
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", 1000, 1600, 445, 45, 90, angle, 270, false));
        assertThrows(IllegalArgumentException.class, () -> new SatellitePass(
                25544, "ISS", 1000, 1600, 445, 45, 90, 180, angle, false));
    }

    @Test
    void acceptsBoundaryValuesAndAppliesOptionalDaylightFilter() {
        SatellitePass low = new SatellitePass(1, "Low", 0, 0, 0, 0, 0, 360, 0, false);
        SatellitePass high = new SatellitePass(1, "High", 0, 0, 0, 90, 360, 0, 360, true);
        assertTrue(low.isAboveElevation(0));
        assertFalse(low.isAboveElevation(0.1));
        assertTrue(high.isAboveElevation(90));
        assertTrue(low.isVisibleForObserving(0, true));
        assertFalse(low.isVisibleForObserving(1, false));
        assertTrue(high.isVisibleForObserving(90, false));
        assertFalse(high.isVisibleForObserving(90, true));
        assertTrue(high.isDaylight());
    }

    @Test
    void equalityIsSymmetricAndConsistentWithHashCode() {
        SatellitePass first = validPass();
        SatellitePass second = validPass();
        assertEquals(first, first);
        assertEquals(first, second);
        assertEquals(second, first);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, null);
        assertNotEquals(first, "ISS");
        List<SatellitePass> differentValues = List.of(
                new SatellitePass(20580, "ISS", 1000, 1600, 445, 45, 90, 180, 270, false),
                new SatellitePass(25544, "HST", 1000, 1600, 445, 45, 90, 180, 270, false),
                new SatellitePass(25544, "ISS", 1001, 1600, 445, 45, 90, 180, 270, false),
                new SatellitePass(25544, "ISS", 1000, 1601, 445, 45, 90, 180, 270, false),
                new SatellitePass(25544, "ISS", 1000, 1600, 446, 45, 90, 180, 270, false),
                new SatellitePass(25544, "ISS", 1000, 1600, 445, 46, 90, 180, 270, false),
                new SatellitePass(25544, "ISS", 1000, 1600, 445, 45, 91, 180, 270, false),
                new SatellitePass(25544, "ISS", 1000, 1600, 445, 45, 90, 181, 270, false),
                new SatellitePass(25544, "ISS", 1000, 1600, 445, 45, 90, 180, 271, false),
                new SatellitePass(25544, "ISS", 1000, 1600, 445, 45, 90, 180, 270, true));
        for (SatellitePass different : differentValues) {
            assertNotEquals(first, different);
            assertNotEquals(different, first);
        }
    }

    @Test
    void diagnosticTextIncludesThePassValues() {
        String description = validPass().toString();
        for (String expected : List.of("SatellitePass{", "satelliteId=25544",
                "satelliteName='ISS'", "startTime=1000", "endTime=1600",
                "durationSeconds=445", "maxElevationDeg=45.0", "startAzimuth=90.0",
                "maxAzimuth=180.0", "endAzimuth=270.0", "daylight=false")) {
            assertTrue(description.contains(expected), expected);
        }
    }
}
