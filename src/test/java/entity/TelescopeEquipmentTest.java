package entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelescopeEquipmentTest {

    private static final double OPTICAL_TOLERANCE = 0.01;

    @Test
    void storesTrimmedFieldsAndAppliesDefaultAfov() {
        TelescopeEquipment scope = new TelescopeEquipment(
                " eq-1 ", "  8-inch Dobsonian  ", 200.0, 1200.0, 25.0);

        assertEquals("eq-1", scope.getId());
        assertEquals("8-inch Dobsonian", scope.getName());
        assertEquals(200.0, scope.getApertureMm());
        assertEquals(1200.0, scope.getFocalLengthMm());
        assertEquals(25.0, scope.getEyepieceFocalLengthMm());
        assertEquals(TelescopeEquipment.DEFAULT_EYEPIECE_AFOV_DEG, scope.getEyepieceAfovDeg());
    }

    @Test
    void acceptsBoundaryMaxAfov() {
        TelescopeEquipment scope = new TelescopeEquipment(
                "eq-wide", "Widefield", 100.0, 500.0, 20.0,
                TelescopeEquipment.MAX_EYEPIECE_AFOV_DEG);

        assertEquals(120.0, scope.getEyepieceAfovDeg());
        assertEquals(25.0, scope.getMagnification(), OPTICAL_TOLERANCE);
        assertEquals(4.8, scope.getTrueFieldOfViewDeg(), OPTICAL_TOLERANCE);
    }

    @ParameterizedTest(name = "{0} mm aperture")
    @CsvSource({
            "50.0,  600.0,  25.0, 52.0, 2.76, 11.19, 24.0, 2.17, 7800.0",
            "100.0, 1000.0, 25.0, 52.0, 1.38, 12.70, 40.0, 1.30, 4680.0",
            "200.0, 1200.0, 25.0, 52.0, 0.69, 14.21, 48.0, 1.08, 3900.0"
    })
    void computesOpticalLimitsMatchingWorkedSpecExamples(double apertureMm,
                                                         double focalLengthMm,
                                                         double eyepieceMm,
                                                         double afovDeg,
                                                         double expectedRayleigh,
                                                         double expectedLimitingMag,
                                                         double expectedMagnification,
                                                         double expectedTfovDeg,
                                                         double expectedTfovArcsec) {
        TelescopeEquipment scope = new TelescopeEquipment(
                "eq-spec", "Spec Scope", apertureMm, focalLengthMm, eyepieceMm, afovDeg);

        assertEquals(expectedRayleigh, scope.getRayleighLimitArcsec(), OPTICAL_TOLERANCE);
        assertEquals(expectedLimitingMag, scope.getLimitingMagnitude(), OPTICAL_TOLERANCE);
        assertEquals(expectedMagnification, scope.getMagnification(), OPTICAL_TOLERANCE);
        assertEquals(expectedTfovDeg, scope.getTrueFieldOfViewDeg(), OPTICAL_TOLERANCE);
        assertEquals(expectedTfovArcsec, scope.getTrueFieldOfViewArcsec(), 1.0);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void rejectsBlankId(String invalidId) {
        assertThrows(IllegalArgumentException.class, () ->
                new TelescopeEquipment(invalidId, "Scope", 100.0, 1000.0, 25.0));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void rejectsBlankName(String invalidName) {
        assertThrows(IllegalArgumentException.class, () ->
                new TelescopeEquipment("eq-1", invalidName, 100.0, 1000.0, 25.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -50.0, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidAperture(double invalidAperture) {
        assertThrows(IllegalArgumentException.class, () ->
                new TelescopeEquipment("eq-1", "Scope", invalidAperture, 1000.0, 25.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -500.0, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidFocalLength(double invalidFocalLength) {
        assertThrows(IllegalArgumentException.class, () ->
                new TelescopeEquipment("eq-1", "Scope", 100.0, invalidFocalLength, 25.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -10.0, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidEyepieceFocalLength(double invalidEyepiece) {
        assertThrows(IllegalArgumentException.class, () ->
                new TelescopeEquipment("eq-1", "Scope", 100.0, 1000.0, invalidEyepiece));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -40.0, 120.1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidAfov(double invalidAfov) {
        assertThrows(IllegalArgumentException.class, () ->
                new TelescopeEquipment("eq-1", "Scope", 100.0, 1000.0, 25.0, invalidAfov));
    }

    @Test
    void equalsHashCodeAndToStringReflectAllFields() {
        TelescopeEquipment base = new TelescopeEquipment("eq-1", "Dob", 200.0, 1200.0, 25.0, 52.0);
        TelescopeEquipment same = new TelescopeEquipment("eq-1", "Dob", 200.0, 1200.0, 25.0, 52.0);

        assertEquals(base, base);
        assertEquals(base, same);
        assertEquals(base.hashCode(), same.hashCode());
        assertNotEquals(base, null);
        assertNotEquals(base, "not-a-scope");

        assertNotEquals(base, new TelescopeEquipment("eq-2", "Dob", 200.0, 1200.0, 25.0, 52.0));
        assertNotEquals(base, new TelescopeEquipment("eq-1", "Other", 200.0, 1200.0, 25.0, 52.0));
        assertNotEquals(base, new TelescopeEquipment("eq-1", "Dob", 150.0, 1200.0, 25.0, 52.0));
        assertNotEquals(base, new TelescopeEquipment("eq-1", "Dob", 200.0, 1000.0, 25.0, 52.0));
        assertNotEquals(base, new TelescopeEquipment("eq-1", "Dob", 200.0, 1200.0, 10.0, 52.0));
        assertNotEquals(base, new TelescopeEquipment("eq-1", "Dob", 200.0, 1200.0, 25.0, 68.0));

        String text = base.toString();
        assertTrue(text.contains("eq-1"));
        assertTrue(text.contains("Dob"));
        assertTrue(text.contains("200.0"));
    }
}
