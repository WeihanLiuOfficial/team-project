package use_case.plan_session;

import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;

/**
 * Pure optical and altitude evaluation strategy used when weather forecasts are
 * unavailable or bypassed (graceful offline fallback mode).
 */
public final class OpticalOnlyStrategy implements TargetEvaluationStrategy {

    private static final double MAX_ALTITUDE_POINTS = 40.0;
    private static final double MAX_MAGNITUDE_POINTS = 45.0;
    private static final double MAX_MAGNITUDE_HEADROOM = 6.0;
    private static final double FOV_FIT_POINTS = 15.0;
    private static final double FOV_OVERFLOW_POINTS = 5.0;
    private static final double ZERO_VALUE = 0.0;
    private static final double UNIT_VALUE = 1.0;

    /**
     * Creates a pure optical target evaluation strategy.
     */
    public OpticalOnlyStrategy() {
        // Stateless strategy.
    }

    @Override
    public ObservationTarget evaluate(ObservationTarget target,
                                      TelescopeEquipment equipment,
                                      double altitudeDeg,
                                      SkyConditions skyConditions) {
        TargetEvaluation snapshot = evaluateSnapshot(target, equipment, altitudeDeg);
        return target.withEvaluation(snapshot);
    }

    /**
     * Computes the optical-only {@link TargetEvaluation} snapshot for reuse by composite strategies.
     *
     * @param target non-null target to evaluate
     * @param equipment non-null telescope equipment profile
     * @param altitudeDeg computed target altitude in degrees {@code [-90, 90]}
     * @return immutable optical evaluation snapshot
     * @throws IllegalArgumentException if target/equipment is null or altitude is invalid
     */
    TargetEvaluation evaluateSnapshot(ObservationTarget target,
                                      TelescopeEquipment equipment,
                                      double altitudeDeg) {
        if (target == null) {
            throw new IllegalArgumentException("Observation target must not be null.");
        }
        if (equipment == null) {
            throw new IllegalArgumentException("Telescope equipment must not be null.");
        }
        if (!Double.isFinite(altitudeDeg)
                || altitudeDeg < TargetEvaluation.MIN_ALTITUDE_DEG
                || altitudeDeg > TargetEvaluation.MAX_ALTITUDE_DEG) {
            throw new IllegalArgumentException(
                    "Altitude must be between -90 and 90 degrees, got: " + altitudeDeg);
        }

        VisibilityStatus status = VisibilityStatus.classify(
                target.getApparentMagnitude(), target.getAngularSizeArcsec(), equipment);
        boolean fitsInFov = target.getAngularSizeArcsec() <= equipment.getTrueFieldOfViewArcsec();

        if (status == VisibilityStatus.OUT_OF_REACH) {
            return new TargetEvaluation(altitudeDeg, status, fitsInFov, ZERO_VALUE);
        }

        double clampedAltitude = Math.max(
                ZERO_VALUE, Math.min(TargetEvaluation.MAX_ALTITUDE_DEG, altitudeDeg));
        double altitudePoints = MAX_ALTITUDE_POINTS
                * (clampedAltitude / TargetEvaluation.MAX_ALTITUDE_DEG);

        double magnitudeHeadroom = equipment.getLimitingMagnitude() - target.getApparentMagnitude();
        double headroomRatio = Math.max(
                ZERO_VALUE, Math.min(UNIT_VALUE, magnitudeHeadroom / MAX_MAGNITUDE_HEADROOM));
        double magnitudePoints = MAX_MAGNITUDE_POINTS * headroomRatio;

        double fovPoints = fitsInFov ? FOV_FIT_POINTS : FOV_OVERFLOW_POINTS;
        double opticalScore = altitudePoints + magnitudePoints + fovPoints;

        return new TargetEvaluation(altitudeDeg, status, fitsInFov, opticalScore);
    }
}
