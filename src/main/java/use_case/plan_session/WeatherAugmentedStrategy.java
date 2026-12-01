package use_case.plan_session;

import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;

/**
 * Weather-augmented evaluation strategy combining optical feasibility and altitude
 * with 7Timer! ASTRO cloud cover, seeing, and transparency metrics.
 */
public final class WeatherAugmentedStrategy implements TargetEvaluationStrategy {

    private static final double CLOUD_WEIGHT = 0.50;
    private static final double SEEING_WEIGHT = 0.25;
    private static final double TRANSPARENCY_WEIGHT = 0.25;
    private static final double BASE_MULTIPLIER = 0.25;
    private static final double WEATHER_MULTIPLIER = 0.75;

    private final OpticalOnlyStrategy opticalStrategy;

    /**
     * Creates a {@code WeatherAugmentedStrategy} backed by a default {@link OpticalOnlyStrategy}.
     */
    public WeatherAugmentedStrategy() {
        this(new OpticalOnlyStrategy());
    }

    /**
     * Creates a {@code WeatherAugmentedStrategy} delegating optical scoring to the given strategy.
     *
     * @param opticalStrategy non-null base optical strategy
     * @throws IllegalArgumentException if {@code opticalStrategy} is null
     */
    public WeatherAugmentedStrategy(OpticalOnlyStrategy opticalStrategy) {
        if (opticalStrategy == null) {
            throw new IllegalArgumentException("Optical strategy must not be null.");
        }
        this.opticalStrategy = opticalStrategy;
    }

    @Override
    public ObservationTarget evaluate(ObservationTarget target,
                                      TelescopeEquipment equipment,
                                      double altitudeDeg,
                                      SkyConditions skyConditions) {
        if (skyConditions == null) {
            throw new IllegalArgumentException(
                    "Sky conditions must not be null for weather-augmented evaluation.");
        }

        TargetEvaluation baseEvaluation =
                opticalStrategy.evaluateSnapshot(target, equipment, altitudeDeg);
        double weatherFactor = CLOUD_WEIGHT * skyConditions.getCloudQuality()
                + SEEING_WEIGHT * skyConditions.getSeeingQuality()
                + TRANSPARENCY_WEIGHT * skyConditions.getTransparencyQuality();
        double adjustedScore = baseEvaluation.getViewingScore()
                * (BASE_MULTIPLIER + WEATHER_MULTIPLIER * weatherFactor);

        TargetEvaluation combined = new TargetEvaluation(
                baseEvaluation.getAltitudeDeg(),
                baseEvaluation.getVisibilityStatus(),
                baseEvaluation.isFitsInFov(),
                adjustedScore);
        return target.withEvaluation(combined);
    }
}
