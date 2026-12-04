package entity;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable domain entity representing a catalogued deep-sky observation target
 * (for example, a Messier object) with optional session evaluation results.
 */
public final class ObservationTarget {

    /** Minimum valid Right Ascension in hours (inclusive). */
    public static final double MIN_RIGHT_ASCENSION_HOURS = 0.0;

    /** Upper bound for Right Ascension in hours (exclusive). */
    public static final double MAX_RIGHT_ASCENSION_HOURS = 24.0;

    /** Minimum valid Declination in degrees (inclusive). */
    public static final double MIN_DECLINATION_DEG = -90.0;

    /** Maximum valid Declination in degrees (inclusive). */
    public static final double MAX_DECLINATION_DEG = 90.0;

    /** Conversion factor from Right Ascension hours to degrees. */
    public static final double DEGREES_PER_HOUR = 15.0;

    private static final double MIN_POSITIVE_VALUE = 0.0;

    private final String targetId;
    private final String name;
    private final String objectType;
    private final double rightAscensionHours;
    private final double declinationDeg;
    private final double apparentMagnitude;
    private final double angularSizeArcsec;
    private final TargetEvaluation evaluation;

    /**
     * Constructs an unevaluated {@code ObservationTarget} from catalog metadata.
     *
     * @param targetId non-blank catalog identifier (e.g., {@code "M31"})
     * @param name non-blank common name (e.g., {@code "Andromeda Galaxy"})
     * @param objectType non-blank astronomical object type (e.g., {@code "Galaxy"})
     * @param rightAscensionHours J2000 Right Ascension in hours {@code [0, 24)}
     * @param declinationDeg J2000 Declination in degrees {@code [-90, 90]}
     * @param apparentMagnitude apparent visual magnitude (finite; may be negative for bright objects)
     * @param angularSizeArcsec apparent angular diameter in arcseconds (positive finite)
     * @throws IllegalArgumentException if any field is blank, non-finite, or out of range
     */
    public ObservationTarget(String targetId,
                             String name,
                             String objectType,
                             double rightAscensionHours,
                             double declinationDeg,
                             double apparentMagnitude,
                             double angularSizeArcsec) {
        this(targetId, name, objectType, rightAscensionHours, declinationDeg,
                apparentMagnitude, angularSizeArcsec, null);
    }

    private ObservationTarget(String targetId,
                              String name,
                              String objectType,
                              double rightAscensionHours,
                              double declinationDeg,
                              double apparentMagnitude,
                              double angularSizeArcsec,
                              TargetEvaluation evaluation) {
        requireNonBlank(targetId, "Target ID");
        requireNonBlank(name, "Target name");
        requireNonBlank(objectType, "Object type");
        if (!Double.isFinite(rightAscensionHours)
                || rightAscensionHours < MIN_RIGHT_ASCENSION_HOURS
                || rightAscensionHours >= MAX_RIGHT_ASCENSION_HOURS) {
            throw new IllegalArgumentException(
                    "Right Ascension must be in [0, 24) hours, got: " + rightAscensionHours);
        }
        if (!Double.isFinite(declinationDeg)
                || declinationDeg < MIN_DECLINATION_DEG
                || declinationDeg > MAX_DECLINATION_DEG) {
            throw new IllegalArgumentException(
                    "Declination must be between -90 and 90 degrees, got: " + declinationDeg);
        }
        if (!Double.isFinite(apparentMagnitude)) {
            throw new IllegalArgumentException(
                    "Apparent magnitude must be finite, got: " + apparentMagnitude);
        }
        if (!Double.isFinite(angularSizeArcsec) || angularSizeArcsec <= MIN_POSITIVE_VALUE) {
            throw new IllegalArgumentException(
                    "Angular size must be a positive finite number, got: " + angularSizeArcsec);
        }

        this.targetId = targetId.trim();
        this.name = name.trim();
        this.objectType = objectType.trim();
        this.rightAscensionHours = rightAscensionHours;
        this.declinationDeg = declinationDeg;
        this.apparentMagnitude = apparentMagnitude;
        this.angularSizeArcsec = angularSizeArcsec;
        this.evaluation = evaluation;
    }

    /**
     * Returns a new immutable {@code ObservationTarget} carrying the supplied evaluation snapshot.
     *
     * @param targetEvaluation non-null evaluation result for this target
     * @return a new {@code ObservationTarget} with the evaluation attached
     * @throws IllegalArgumentException if {@code targetEvaluation} is null
     */
    public ObservationTarget withEvaluation(TargetEvaluation targetEvaluation) {
        if (targetEvaluation == null) {
            throw new IllegalArgumentException("Target evaluation must not be null.");
        }
        return new ObservationTarget(
                targetId,
                name,
                objectType,
                rightAscensionHours,
                declinationDeg,
                apparentMagnitude,
                angularSizeArcsec,
                targetEvaluation);
    }

    /**
     * Returns the catalog identifier (e.g., {@code "M31"}).
     *
     * @return the trimmed target ID
     */
    public String getTargetId() {
        return targetId;
    }

    /**
     * Returns the common name of the target.
     *
     * @return the trimmed target name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the astronomical object type (e.g., {@code "Galaxy"}, {@code "Nebula"}).
     *
     * @return the trimmed object type
     */
    public String getObjectType() {
        return objectType;
    }

    /**
     * Returns J2000 Right Ascension in hours {@code [0, 24)}.
     *
     * @return Right Ascension in hours
     */
    public double getRightAscensionHours() {
        return rightAscensionHours;
    }

    /**
     * Returns J2000 Right Ascension converted to degrees {@code [0, 360)}.
     *
     * @return Right Ascension in degrees
     */
    public double getRightAscensionDeg() {
        return rightAscensionHours * DEGREES_PER_HOUR;
    }

    /**
     * Returns J2000 Declination in degrees {@code [-90, 90]}.
     *
     * @return Declination in degrees
     */
    public double getDeclinationDeg() {
        return declinationDeg;
    }

    /**
     * Returns the target's apparent visual magnitude.
     *
     * @return apparent visual magnitude
     */
    public double getApparentMagnitude() {
        return apparentMagnitude;
    }

    /**
     * Returns the target's apparent angular diameter in arcseconds.
     *
     * @return angular size in arcseconds
     */
    public double getAngularSizeArcsec() {
        return angularSizeArcsec;
    }

    /**
     * Returns whether this target has an attached session evaluation.
     *
     * @return {@code true} if evaluated; {@code false} otherwise
     */
    public boolean isEvaluated() {
        return evaluation != null;
    }

    /**
     * Returns the optional evaluation snapshot attached to this target.
     *
     * @return an {@code Optional} containing the evaluation if present
     */
    public Optional<TargetEvaluation> getEvaluation() {
        return Optional.ofNullable(evaluation);
    }

    private static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ObservationTarget)) {
            return false;
        }
        ObservationTarget that = (ObservationTarget) other;
        return Double.compare(that.rightAscensionHours, rightAscensionHours) == 0
                && Double.compare(that.declinationDeg, declinationDeg) == 0
                && Double.compare(that.apparentMagnitude, apparentMagnitude) == 0
                && Double.compare(that.angularSizeArcsec, angularSizeArcsec) == 0
                && Objects.equals(targetId, that.targetId)
                && Objects.equals(name, that.name)
                && Objects.equals(objectType, that.objectType)
                && Objects.equals(evaluation, that.evaluation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                targetId,
                name,
                objectType,
                rightAscensionHours,
                declinationDeg,
                apparentMagnitude,
                angularSizeArcsec,
                evaluation);
    }

    @Override
    public String toString() {
        return "ObservationTarget{"
                + "targetId='" + targetId + '\''
                + ", name='" + name + '\''
                + ", objectType='" + objectType + '\''
                + ", rightAscensionHours=" + rightAscensionHours
                + ", declinationDeg=" + declinationDeg
                + ", apparentMagnitude=" + apparentMagnitude
                + ", angularSizeArcsec=" + angularSizeArcsec
                + ", evaluation=" + evaluation
                + '}';
    }
}
