package entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObservationTargetTest {

    private static ObservationTarget sampleAndromeda() {
        return new ObservationTarget(
                "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);
    }

    @Test
    void storesTrimmedCatalogFieldsAndStartsUnevaluated() {
        ObservationTarget target = new ObservationTarget(
                " M31 ", "  Andromeda Galaxy ", " Galaxy ", 0.7122, 41.27, 3.44, 10680.0);

        assertEquals("M31", target.getTargetId());
        assertEquals("Andromeda Galaxy", target.getName());
        assertEquals("Galaxy", target.getObjectType());
        assertEquals(0.7122, target.getRightAscensionHours());
        assertEquals(0.7122 * 15.0, target.getRightAscensionDeg(), 1e-9);
        assertEquals(41.27, target.getDeclinationDeg());
        assertEquals(3.44, target.getApparentMagnitude());
        assertEquals(10680.0, target.getAngularSizeArcsec());
        assertFalse(target.isEvaluated());
        assertTrue(target.getEvaluation().isEmpty());
    }

    @Test
    void acceptsBoundaryCoordinatesAndNegativeMagnitude() {
        ObservationTarget northPoleBright = new ObservationTarget(
                "STAR-1", "Sirius-like", "Star", 0.0, 90.0, -1.46, 1.0);
        ObservationTarget southPoleTarget = new ObservationTarget(
                "STAR-2", "South Target", "Cluster", 23.9999, -90.0, 0.0, 60.0);

        assertEquals(0.0, northPoleBright.getRightAscensionDeg());
        assertEquals(-1.46, northPoleBright.getApparentMagnitude());
        assertEquals(-90.0, southPoleTarget.getDeclinationDeg());
    }

    @Test
    void attachesEvaluationImmutably() {
        ObservationTarget base = sampleAndromeda();
        TargetEvaluation evaluation = new TargetEvaluation(
                63.23, VisibilityStatus.RESOLVABLE, false, 78.10);

        ObservationTarget evaluated = base.withEvaluation(evaluation);

        assertFalse(base.isEvaluated());
        assertTrue(evaluated.isEvaluated());
        assertTrue(evaluated.getEvaluation().isPresent());
        assertEquals(evaluation, evaluated.getEvaluation().get());
        assertEquals(63.23, evaluation.getAltitudeDeg());
        assertEquals(VisibilityStatus.RESOLVABLE, evaluation.getVisibilityStatus());
        assertFalse(evaluation.isFitsInFov());
        assertEquals(78.10, evaluation.getViewingScore());
    }

    @Test
    void rejectsNullEvaluationAttachment() {
        ObservationTarget base = sampleAndromeda();

        assertThrows(IllegalArgumentException.class, () -> base.withEvaluation(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n"})
    void rejectsBlankTargetId(String invalidId) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget(invalidId, "Name", "Galaxy", 1.0, 10.0, 5.0, 60.0));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsBlankName(String invalidName) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget("M1", invalidName, "Nebula", 1.0, 10.0, 5.0, 60.0));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsBlankObjectType(String invalidType) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget("M1", "Crab Nebula", invalidType, 1.0, 10.0, 5.0, 60.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 24.0, 25.0, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidRightAscension(double invalidRa) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget("M1", "Crab Nebula", "Nebula", invalidRa, 22.0, 8.4, 360.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-90.1, 90.1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidDeclination(double invalidDec) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget("M1", "Crab Nebula", "Nebula", 5.5, invalidDec, 8.4, 360.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsNonFiniteMagnitude(double invalidMag) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget("M1", "Crab Nebula", "Nebula", 5.5, 22.0, invalidMag, 360.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -10.0, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidAngularSize(double invalidSize) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationTarget("M1", "Crab Nebula", "Nebula", 5.5, 22.0, 8.4, invalidSize));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-90.1, 90.1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void targetEvaluationRejectsInvalidAltitude(double invalidAlt) {
        assertThrows(IllegalArgumentException.class, () ->
                new TargetEvaluation(invalidAlt, VisibilityStatus.RESOLVABLE, true, 50.0));
    }

    @Test
    void targetEvaluationRejectsNullStatus() {
        assertThrows(IllegalArgumentException.class, () ->
                new TargetEvaluation(45.0, null, true, 50.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 100.1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void targetEvaluationRejectsInvalidScore(double invalidScore) {
        assertThrows(IllegalArgumentException.class, () ->
                new TargetEvaluation(45.0, VisibilityStatus.RESOLVABLE, true, invalidScore));
    }

    @Test
    void targetEvaluationEqualsHashCodeAndToString() {
        TargetEvaluation base = new TargetEvaluation(
                49.40, VisibilityStatus.RESOLVABLE, true, 77.49);
        TargetEvaluation same = new TargetEvaluation(
                49.40, VisibilityStatus.RESOLVABLE, true, 77.49);

        assertEquals(base, base);
        assertEquals(base, same);
        assertEquals(base.hashCode(), same.hashCode());
        assertNotEquals(base, null);
        assertNotEquals(base, "eval");

        assertNotEquals(base, new TargetEvaluation(50.0, VisibilityStatus.RESOLVABLE, true, 77.49));
        assertNotEquals(base, new TargetEvaluation(49.40, VisibilityStatus.FAINT, true, 77.49));
        assertNotEquals(base, new TargetEvaluation(49.40, VisibilityStatus.RESOLVABLE, false, 77.49));
        assertNotEquals(base, new TargetEvaluation(49.40, VisibilityStatus.RESOLVABLE, true, 60.0));

        String text = base.toString();
        assertTrue(text.contains("49.4"));
        assertTrue(text.contains("RESOLVABLE"));
        assertTrue(text.contains("77.49"));
    }

    @Test
    void observationTargetEqualsHashCodeAndToString() {
        TargetEvaluation eval = new TargetEvaluation(
                63.23, VisibilityStatus.RESOLVABLE, false, 78.10);
        ObservationTarget base = sampleAndromeda().withEvaluation(eval);
        ObservationTarget same = sampleAndromeda().withEvaluation(eval);

        assertEquals(base, base);
        assertEquals(base, same);
        assertEquals(base.hashCode(), same.hashCode());
        assertNotEquals(base, null);
        assertNotEquals(base, "target");

        assertNotEquals(base, new ObservationTarget(
                "M32", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0)
                .withEvaluation(eval));
        assertNotEquals(base, new ObservationTarget(
                "M31", "Other", "Galaxy", 0.7122, 41.27, 3.44, 10680.0)
                .withEvaluation(eval));
        assertNotEquals(base, new ObservationTarget(
                "M31", "Andromeda Galaxy", "Nebula", 0.7122, 41.27, 3.44, 10680.0)
                .withEvaluation(eval));
        assertNotEquals(base, new ObservationTarget(
                "M31", "Andromeda Galaxy", "Galaxy", 1.0, 41.27, 3.44, 10680.0)
                .withEvaluation(eval));
        assertNotEquals(base, new ObservationTarget(
                "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 40.0, 3.44, 10680.0)
                .withEvaluation(eval));
        assertNotEquals(base, new ObservationTarget(
                "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 4.0, 10680.0)
                .withEvaluation(eval));
        assertNotEquals(base, new ObservationTarget(
                "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 5000.0)
                .withEvaluation(eval));
        assertNotEquals(base, sampleAndromeda());

        String text = base.toString();
        assertTrue(text.contains("M31"));
        assertTrue(text.contains("Andromeda Galaxy"));
        assertTrue(text.contains("78.1"));
    }
}
