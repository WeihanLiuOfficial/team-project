package use_case.plan_session;

import entity.ObservationTarget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PositionalAstronomyCalculatorTest {

    private static final double ANGLE_TOLERANCE = 0.02;
    private static final double TORONTO_LAT = 43.65;
    private static final double TORONTO_LON = -79.38;
    private static final Instant SPEC_TIMESTAMP = Instant.parse("2026-10-15T02:00:00Z");

    private final PositionalAstronomyCalculator calculator = new PositionalAstronomyCalculator();

    @Test
    void computesJulianDateGmstAndLstMatchingSpecReference() {
        assertEquals(2461328.58333, calculator.computeJulianDate(SPEC_TIMESTAMP), 0.0001);
        assertEquals(53.62, calculator.computeGmstDeg(SPEC_TIMESTAMP), ANGLE_TOLERANCE);
        assertEquals(334.24, calculator.computeLstDeg(SPEC_TIMESTAMP, TORONTO_LON),
                ANGLE_TOLERANCE);
    }

    @Test
    void normalizesNegativeGmstForDatesBeforeJ2000() {
        Instant preJ2000 = Instant.parse("1999-01-01T00:00:00Z");
        double gmst = calculator.computeGmstDeg(preJ2000);
        double lst = calculator.computeLstDeg(preJ2000, -120.0);

        assertTrue(gmst >= 0.0 && gmst < 360.0);
        assertTrue(lst >= 0.0 && lst < 360.0);
    }

    @ParameterizedTest(name = "{0} -> alt {3} deg")
    @CsvSource({
            "M31, 0.7122,  41.27,   63.23",
            "M57, 18.8931, 33.03,   49.40",
            "M13, 16.6947, 36.46,   28.22",
            "M76, 1.7053,  51.57,   55.26",
            "M42, 5.5881,  -5.39,  -17.83"
    })
    void computesTargetAltitudesMatchingWorkedSpecExamples(String targetId,
                                                           double raHours,
                                                           double decDeg,
                                                           double expectedAltDeg) {
        ObservationTarget target = new ObservationTarget(
                targetId, targetId, "Deep Sky", raHours, decDeg, 5.0, 100.0);

        double actualAlt = calculator.computeAltitudeDeg(
                target, TORONTO_LAT, TORONTO_LON, SPEC_TIMESTAMP);

        assertEquals(expectedAltDeg, actualAlt, ANGLE_TOLERANCE);
    }

    @Test
    void placesNorthCelestialPoleAtObserverLatitude() {
        ObservationTarget polaris = new ObservationTarget(
                "NP", "North Pole", "Reference", 0.0, 90.0, 2.0, 10.0);

        assertEquals(90.0, calculator.computeAltitudeDeg(polaris, 90.0, 0.0, SPEC_TIMESTAMP),
                0.001);
        assertEquals(-90.0, calculator.computeAltitudeDeg(polaris, -90.0, 0.0, SPEC_TIMESTAMP),
                0.001);
    }

    @Test
    void rejectsNullArguments() {
        ObservationTarget target = new ObservationTarget(
                "M31", "Andromeda", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);

        assertThrows(IllegalArgumentException.class, () -> calculator.computeJulianDate(null));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.computeAltitudeDeg(null, TORONTO_LAT, TORONTO_LON, SPEC_TIMESTAMP));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.computeAltitudeDeg(target, TORONTO_LAT, TORONTO_LON, null));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-90.1, 90.1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidLatitude(double invalidLat) {
        ObservationTarget target = new ObservationTarget(
                "M31", "Andromeda", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);

        assertThrows(IllegalArgumentException.class,
                () -> calculator.computeAltitudeDeg(target, invalidLat, TORONTO_LON, SPEC_TIMESTAMP));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-180.1, 180.1, Double.NaN, Double.NEGATIVE_INFINITY})
    void rejectsInvalidLongitude(double invalidLon) {
        ObservationTarget target = new ObservationTarget(
                "M31", "Andromeda", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);

        assertThrows(IllegalArgumentException.class,
                () -> calculator.computeAltitudeDeg(target, TORONTO_LAT, invalidLon, SPEC_TIMESTAMP));
    }
}
