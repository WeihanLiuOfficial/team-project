package use_case.plan_session;

import entity.ObservationTarget;
import entity.TelescopeEquipment;

/**
 * Strategy interface for evaluating and scoring an {@link ObservationTarget}
 * for a given telescope setup, target altitude, and optional sky conditions.
 */
public interface TargetEvaluationStrategy {

    /**
     * Evaluates a target and returns a new immutable {@link ObservationTarget}
     * carrying its computed {@link entity.TargetEvaluation}.
     *
     * @param target non-null catalog target to evaluate
     * @param equipment non-null telescope profile
     * @param altitudeDeg computed target altitude in degrees {@code [-90, 90]}
     * @param skyConditions optional sky conditions (may be {@code null} for optical-only strategies)
     * @return evaluated {@link ObservationTarget}
     * @throws IllegalArgumentException if required inputs are null or invalid
     */
    ObservationTarget evaluate(ObservationTarget target,
                               TelescopeEquipment equipment,
                               double altitudeDeg,
                               SkyConditions skyConditions);
}
