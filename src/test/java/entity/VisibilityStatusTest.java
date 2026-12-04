package entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VisibilityStatusTest {

    private static final TelescopeEquipment SMALL_SCOPE =
            new TelescopeEquipment("eq-50", "50mm Refractor", 50.0, 600.0, 25.0);

    private static final TelescopeEquipment LARGE_SCOPE =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0);

    @Test
    void exposesExpectedDisplayLabels() {
        assertEquals("Resolvable", VisibilityStatus.RESOLVABLE.getDisplayLabel());
        assertEquals("Faint", VisibilityStatus.FAINT.getDisplayLabel());
        assertEquals("Out of Reach", VisibilityStatus.OUT_OF_REACH.getDisplayLabel());
    }

    @ParameterizedTest(name = "200mm: mag={0}, size={1}\" -> {2}")
    @CsvSource({
            "3.44,  10680.0, RESOLVABLE",
            "8.80,  86.0,    RESOLVABLE",
            "10.10, 162.0,   RESOLVABLE",
            "13.50, 50.0,    FAINT",
            "14.50, 50.0,    OUT_OF_REACH",
            "8.00,  0.50,    OUT_OF_REACH"
    })
    void classifiesTargetsFor200mmScope(double apparentMagnitude,
                                        double angularSizeArcsec,
                                        VisibilityStatus expectedStatus) {
        assertEquals(expectedStatus,
                VisibilityStatus.classify(apparentMagnitude, angularSizeArcsec, LARGE_SCOPE));
    }

    @ParameterizedTest(name = "50mm: mag={0}, size={1}\" -> {2}")
    @CsvSource({
            "10.10, 162.0, FAINT",
            "12.00, 120.0, OUT_OF_REACH",
            "8.00,  2.0,   OUT_OF_REACH",
            "5.80,  1200.0, RESOLVABLE"
    })
    void classifiesTargetsFor50mmScope(double apparentMagnitude,
                                       double angularSizeArcsec,
                                       VisibilityStatus expectedStatus) {
        assertEquals(expectedStatus,
                VisibilityStatus.classify(apparentMagnitude, angularSizeArcsec, SMALL_SCOPE));
    }

    @Test
    void handlesExactMagnitudeAndRayleighBoundaries() {
        double limitingMagnitude = SMALL_SCOPE.getLimitingMagnitude();
        double rayleighLimit = SMALL_SCOPE.getRayleighLimitArcsec();

        assertEquals(VisibilityStatus.RESOLVABLE,
                VisibilityStatus.classify(
                        limitingMagnitude - VisibilityStatus.FAINT_MARGIN_MAGNITUDE,
                        rayleighLimit,
                        SMALL_SCOPE));

        assertEquals(VisibilityStatus.FAINT,
                VisibilityStatus.classify(limitingMagnitude, rayleighLimit, SMALL_SCOPE));

        assertEquals(VisibilityStatus.OUT_OF_REACH,
                VisibilityStatus.classify(
                        limitingMagnitude + 0.001, rayleighLimit, SMALL_SCOPE));

        assertEquals(VisibilityStatus.OUT_OF_REACH,
                VisibilityStatus.classify(
                        limitingMagnitude - 3.0, rayleighLimit - 0.001, SMALL_SCOPE));
    }

    @Test
    void rejectsNullEquipment() {
        assertThrows(IllegalArgumentException.class, () ->
                VisibilityStatus.classify(5.0, 100.0, null));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsNonFiniteMagnitude(double invalidMagnitude) {
        assertThrows(IllegalArgumentException.class, () ->
                VisibilityStatus.classify(invalidMagnitude, 100.0, SMALL_SCOPE));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidAngularSize(double invalidSize) {
        assertThrows(IllegalArgumentException.class, () ->
                VisibilityStatus.classify(5.0, invalidSize, SMALL_SCOPE));
    }
}
