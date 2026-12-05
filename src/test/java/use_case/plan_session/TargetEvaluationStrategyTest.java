package use_case.plan_session;

import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetEvaluationStrategyTest {

    private static final double SCORE_TOLERANCE = 0.05;

    private static final TelescopeEquipment SCOPE_200 =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0);

    private static final TelescopeEquipment SCOPE_50 =
            new TelescopeEquipment("eq-50", "50mm Refractor", 50.0, 600.0, 25.0);

    private static final SkyConditions CLEAR_SKY = new SkyConditions(1, 1, 1);
    private static final SkyConditions PARTLY_CLOUDY = new SkyConditions(5, 4, 4);
    private static final SkyConditions OVERCAST_SKY = new SkyConditions(9, 8, 8);

    private final OpticalOnlyStrategy opticalStrategy = new OpticalOnlyStrategy();
    private final WeatherAugmentedStrategy weatherStrategy = new WeatherAugmentedStrategy();

    @Test
    void skyConditionsComputesQualitiesSummariesAndEquality() {
        assertEquals(1, CLEAR_SKY.getCloudCover());
        assertEquals(1, CLEAR_SKY.getSeeing());
        assertEquals(1, CLEAR_SKY.getTransparency());
        assertEquals(1.0, CLEAR_SKY.getCloudQuality(), 1e-9);
        assertEquals(1.0, CLEAR_SKY.getSeeingQuality(), 1e-9);
        assertEquals(1.0, CLEAR_SKY.getTransparencyQuality(), 1e-9);
        assertTrue(CLEAR_SKY.getSummary().startsWith("Clear skies"));
        assertTrue(PARTLY_CLOUDY.getSummary().startsWith("Partly cloudy"));
        assertTrue(OVERCAST_SKY.getSummary().startsWith("Mostly cloudy"));
        assertEquals(0.0, OVERCAST_SKY.getCloudQuality(), 1e-9);
        assertEquals(0.0, OVERCAST_SKY.getSeeingQuality(), 1e-9);
        assertEquals(0.0, OVERCAST_SKY.getTransparencyQuality(), 1e-9);

        SkyConditions sameClear = new SkyConditions(1, 1, 1);
        assertEquals(CLEAR_SKY, CLEAR_SKY);
        assertEquals(CLEAR_SKY, sameClear);
        assertEquals(CLEAR_SKY.hashCode(), sameClear.hashCode());
        assertNotEquals(CLEAR_SKY, null);
        assertNotEquals(CLEAR_SKY, "sky");
        assertNotEquals(CLEAR_SKY, new SkyConditions(2, 1, 1));
        assertNotEquals(CLEAR_SKY, new SkyConditions(1, 2, 1));
        assertNotEquals(CLEAR_SKY, new SkyConditions(1, 1, 2));
        assertTrue(CLEAR_SKY.toString().contains("cloudCover=1"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 10, -1})
    void skyConditionsRejectsInvalidCloudCover(int invalidCloud) {
        assertThrows(IllegalArgumentException.class, () -> new SkyConditions(invalidCloud, 1, 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9, -2})
    void skyConditionsRejectsInvalidSeeingAndTransparency(int invalidIndex) {
        assertThrows(IllegalArgumentException.class, () -> new SkyConditions(1, invalidIndex, 1));
        assertThrows(IllegalArgumentException.class, () -> new SkyConditions(1, 1, invalidIndex));
    }

    @ParameterizedTest(name = "{0} (200mm) -> opt {5}")
    @CsvSource({
            "M31, 3.44,  10680.0, 63.23, false, 78.10",
            "M57, 8.80,     86.0, 49.40, true,  77.49",
            "M13, 5.80,   1200.0, 28.22, true,  72.54",
            "M76, 10.10,   162.0, 55.26, true,  70.35"
    })
    void opticalAndClearWeatherStrategiesMatch200mmSpecExamples(String targetId,
                                                                double magnitude,
                                                                double angularSize,
                                                                double altitudeDeg,
                                                                boolean expectedFitsFov,
                                                                double expectedScore) {
        ObservationTarget target = new ObservationTarget(
                targetId, targetId, "Deep Sky", 1.0, 40.0, magnitude, angularSize);

        TargetEvaluation opticalEval = opticalStrategy
                .evaluate(target, SCOPE_200, altitudeDeg, null)
                .getEvaluation().get();
        TargetEvaluation clearWeatherEval = weatherStrategy
                .evaluate(target, SCOPE_200, altitudeDeg, CLEAR_SKY)
                .getEvaluation().get();

        assertEquals(VisibilityStatus.RESOLVABLE, opticalEval.getVisibilityStatus());
        assertEquals(expectedFitsFov, opticalEval.isFitsInFov());
        assertEquals(expectedScore, opticalEval.getViewingScore(), SCORE_TOLERANCE);
        assertEquals(expectedScore, clearWeatherEval.getViewingScore(), SCORE_TOLERANCE);
    }

    @Test
    void weatherAugmentedStrategyScalesScoresForPartlyCloudyAndOvercast() {
        ObservationTarget m31 = new ObservationTarget(
                "M31", "Andromeda", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);
        TargetEvaluation partlyEval = weatherStrategy
                .evaluate(m31, SCOPE_200, 63.23, PARTLY_CLOUDY)
                .getEvaluation().get();
        assertEquals(50.91, partlyEval.getViewingScore(), SCORE_TOLERANCE);

        ObservationTarget m76 = new ObservationTarget(
                "M76", "Little Dumbbell", "Nebula", 1.7053, 51.57, 10.10, 162.0);
        TargetEvaluation optical50 = opticalStrategy
                .evaluate(m76, SCOPE_50, 55.26, null)
                .getEvaluation().get();
        TargetEvaluation overcast50 = weatherStrategy
                .evaluate(m76, SCOPE_50, 55.26, OVERCAST_SKY)
                .getEvaluation().get();

        assertEquals(VisibilityStatus.FAINT, optical50.getVisibilityStatus());
        assertEquals(47.77, optical50.getViewingScore(), SCORE_TOLERANCE);
        assertEquals(11.94, overcast50.getViewingScore(), SCORE_TOLERANCE);
    }

    @Test
    void outOfReachTargetsScoreZeroInBothStrategies() {
        ObservationTarget tooFaint = new ObservationTarget(
                "FAINT", "Faint Galaxy", "Galaxy", 0.7122, 41.27, 12.00, 120.0);
        ObservationTarget subRayleigh = new ObservationTarget(
                "TINY", "Sub-Rayleigh", "Nebula", 0.7122, 41.27, 8.00, 2.0);

        TargetEvaluation faintOpt = opticalStrategy
                .evaluate(tooFaint, SCOPE_50, 63.23, null).getEvaluation().get();
        TargetEvaluation faintWx = weatherStrategy
                .evaluate(tooFaint, SCOPE_50, 63.23, CLEAR_SKY).getEvaluation().get();
        TargetEvaluation tinyOpt = opticalStrategy
                .evaluate(subRayleigh, SCOPE_50, 63.23, null).getEvaluation().get();

        assertEquals(VisibilityStatus.OUT_OF_REACH, faintOpt.getVisibilityStatus());
        assertEquals(0.0, faintOpt.getViewingScore(), 1e-9);
        assertEquals(0.0, faintWx.getViewingScore(), 1e-9);
        assertEquals(VisibilityStatus.OUT_OF_REACH, tinyOpt.getVisibilityStatus());
        assertEquals(0.0, tinyOpt.getViewingScore(), 1e-9);
        assertFalse(opticalStrategy.evaluate(
                new ObservationTarget("BIG", "Wide", "Nebula", 1.0, 10.0, 4.0, 9000.0),
                SCOPE_50, -10.0, null).getEvaluation().get().isFitsInFov());
    }

    @Test
    void strategiesRejectInvalidInputs() {
        ObservationTarget target = new ObservationTarget(
                "M31", "Andromeda", "Galaxy", 0.7122, 41.27, 3.44, 10680.0);

        assertThrows(IllegalArgumentException.class,
                () -> opticalStrategy.evaluate(null, SCOPE_200, 45.0, null));
        assertThrows(IllegalArgumentException.class,
                () -> opticalStrategy.evaluate(target, null, 45.0, null));
        assertThrows(IllegalArgumentException.class,
                () -> opticalStrategy.evaluate(target, SCOPE_200, 91.0, null));
        assertThrows(IllegalArgumentException.class,
                () -> opticalStrategy.evaluate(target, SCOPE_200, -91.0, null));
        assertThrows(IllegalArgumentException.class,
                () -> opticalStrategy.evaluate(target, SCOPE_200, Double.NaN, null));

        assertThrows(IllegalArgumentException.class, () -> new WeatherAugmentedStrategy(null));
        assertThrows(IllegalArgumentException.class,
                () -> weatherStrategy.evaluate(target, SCOPE_200, 45.0, null));
    }
}
