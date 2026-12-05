package entity;

import java.util.Objects;

/**
 * Immutable evaluation snapshot for a single {@link ObservationTarget} in a planned session.
 *
 * <p>Captures the target's computed altitude above the horizon, optical visibility status,
 * eyepiece field-of-view fit, and normalized viewing quality score ({@code [0, 100]}).
 */
public final class TargetEvaluation {

    /** Minimum valid celestial altitude angle, in degrees. */
    public static final double MIN_ALTITUDE_DEG = -90.0;

    /** Maximum valid celestial altitude angle (zenith), in degrees. */
    public static final double MAX_ALTITUDE_DEG = 90.0;

    /** Minimum viewing quality score. */
    public static final double MIN_VIEWING_SCORE = 0.0;

    /** Maximum viewing quality score. */
    public static final double MAX_VIEWING_SCORE = 100.0;

    private final double altitudeDeg;
    private final VisibilityStatus visibilityStatus;
    private final boolean fitsInFov;
    private final double viewingScore;

    /**
     * Constructs a validated {@code TargetEvaluation}.
     *
     * @param altitudeDeg computed altitude angle in degrees {@code [-90, 90]}
     * @param visibilityStatus non-null optical visibility classification
     * @param fitsInFov {@code true} if the target's angular diameter fits inside the true FOV
     * @param viewingScore normalized viewing quality score in {@code [0, 100]}
     * @throws IllegalArgumentException if any value is null, non-finite, or out of range
     */
    public TargetEvaluation(double altitudeDeg,
                            VisibilityStatus visibilityStatus,
                            boolean fitsInFov,
                            double viewingScore) {
        if (!Double.isFinite(altitudeDeg)
                || altitudeDeg < MIN_ALTITUDE_DEG
                || altitudeDeg > MAX_ALTITUDE_DEG) {
            throw new IllegalArgumentException(
                    "Altitude must be between " + MIN_ALTITUDE_DEG + " and "
                            + MAX_ALTITUDE_DEG + " degrees, got: " + altitudeDeg);
        }
        if (visibilityStatus == null) {
            throw new IllegalArgumentException("Visibility status must not be null.");
        }
        if (!Double.isFinite(viewingScore)
                || viewingScore < MIN_VIEWING_SCORE
                || viewingScore > MAX_VIEWING_SCORE) {
            throw new IllegalArgumentException(
                    "Viewing score must be between " + MIN_VIEWING_SCORE + " and "
                            + MAX_VIEWING_SCORE + ", got: " + viewingScore);
        }

        this.altitudeDeg = altitudeDeg;
        this.visibilityStatus = visibilityStatus;
        this.fitsInFov = fitsInFov;
        this.viewingScore = viewingScore;
    }

    /**
     * Returns the computed target altitude angle in degrees.
     *
     * @return altitude angle in degrees
     */
    public double getAltitudeDeg() {
        return altitudeDeg;
    }

    /**
     * Returns the optical visibility classification.
     *
     * @return visibility status
     */
    public VisibilityStatus getVisibilityStatus() {
        return visibilityStatus;
    }

    /**
     * Returns whether the target fits completely inside the eyepiece true field of view.
     *
     * @return {@code true} if the target fits inside the true FOV
     */
    public boolean isFitsInFov() {
        return fitsInFov;
    }

    /**
     * Returns the normalized viewing quality score in {@code [0, 100]}.
     *
     * @return viewing quality score
     */
    public double getViewingScore() {
        return viewingScore;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TargetEvaluation)) {
            return false;
        }
        TargetEvaluation that = (TargetEvaluation) other;
        return Double.compare(that.altitudeDeg, altitudeDeg) == 0
                && fitsInFov == that.fitsInFov
                && Double.compare(that.viewingScore, viewingScore) == 0
                && visibilityStatus == that.visibilityStatus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(altitudeDeg, visibilityStatus, fitsInFov, viewingScore);
    }

    @Override
    public String toString() {
        return "TargetEvaluation{"
                + "altitudeDeg=" + altitudeDeg
                + ", visibilityStatus=" + visibilityStatus
                + ", fitsInFov=" + fitsInFov
                + ", viewingScore=" + viewingScore
                + '}';
    }
}
