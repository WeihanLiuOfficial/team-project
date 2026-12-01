package entity;

import java.util.Objects;

/**
 * Immutable domain entity representing a user's telescope and eyepiece setup.
 *
 * <p>Validates physical optical dimensions and computes core observing limits:
 * Rayleigh resolving limit, limiting stellar magnitude, magnification, and true
 * field of view.
 */
public final class TelescopeEquipment {

    /** Default eyepiece apparent field of view (standard Plossl), in degrees. */
    public static final double DEFAULT_EYEPIECE_AFOV_DEG = 52.0;

    /** Maximum valid eyepiece apparent field of view, in degrees. */
    public static final double MAX_EYEPIECE_AFOV_DEG = 120.0;

    /** Rayleigh resolving constant for visual light (~550 nm), in arcseconds * mm. */
    public static final double RAYLEIGH_CONSTANT_ARCSEC_MM = 138.0;

    /** Baseline offset in the empirical limiting stellar magnitude formula. */
    public static final double LIMITING_MAGNITUDE_OFFSET = 2.7;

    /** Logarithmic scale factor in the empirical limiting stellar magnitude formula. */
    public static final double LIMITING_MAGNITUDE_SCALE = 5.0;

    private static final double MIN_POSITIVE_VALUE = 0.0;
    private static final double ARCSECONDS_PER_DEGREE = 3600.0;

    private final String id;
    private final String name;
    private final double apertureMm;
    private final double focalLengthMm;
    private final double eyepieceFocalLengthMm;
    private final double eyepieceAfovDeg;

    /**
     * Constructs a validated {@code TelescopeEquipment} profile with a custom eyepiece AFOV.
     *
     * @param id non-blank unique profile identifier
     * @param name non-blank human-readable equipment name
     * @param apertureMm telescope objective/mirror diameter in millimetres (positive)
     * @param focalLengthMm telescope focal length in millimetres (positive)
     * @param eyepieceFocalLengthMm eyepiece focal length in millimetres (positive)
     * @param eyepieceAfovDeg eyepiece apparent field of view in degrees {@code (0, 120]}
     * @throws IllegalArgumentException if any field is blank, non-finite, or out of range
     */
    public TelescopeEquipment(String id,
                              String name,
                              double apertureMm,
                              double focalLengthMm,
                              double eyepieceFocalLengthMm,
                              double eyepieceAfovDeg) {
        requireNonBlank(id, "Equipment ID");
        requireNonBlank(name, "Equipment name");
        requirePositive(apertureMm, "Aperture");
        requirePositive(focalLengthMm, "Telescope focal length");
        requirePositive(eyepieceFocalLengthMm, "Eyepiece focal length");
        if (!Double.isFinite(eyepieceAfovDeg)
                || eyepieceAfovDeg <= MIN_POSITIVE_VALUE
                || eyepieceAfovDeg > MAX_EYEPIECE_AFOV_DEG) {
            throw new IllegalArgumentException(
                    "Eyepiece AFOV must be between 0 (exclusive) and "
                            + MAX_EYEPIECE_AFOV_DEG + " degrees, got: " + eyepieceAfovDeg);
        }

        this.id = id.trim();
        this.name = name.trim();
        this.apertureMm = apertureMm;
        this.focalLengthMm = focalLengthMm;
        this.eyepieceFocalLengthMm = eyepieceFocalLengthMm;
        this.eyepieceAfovDeg = eyepieceAfovDeg;
    }

    /**
     * Constructs a validated {@code TelescopeEquipment} profile using the default
     * {@value #DEFAULT_EYEPIECE_AFOV_DEG}-degree eyepiece apparent field of view.
     *
     * @param id non-blank unique profile identifier
     * @param name non-blank human-readable equipment name
     * @param apertureMm telescope objective/mirror diameter in millimetres (positive)
     * @param focalLengthMm telescope focal length in millimetres (positive)
     * @param eyepieceFocalLengthMm eyepiece focal length in millimetres (positive)
     * @throws IllegalArgumentException if any field is blank, non-finite, or non-positive
     */
    public TelescopeEquipment(String id,
                              String name,
                              double apertureMm,
                              double focalLengthMm,
                              double eyepieceFocalLengthMm) {
        this(id, name, apertureMm, focalLengthMm, eyepieceFocalLengthMm,
                DEFAULT_EYEPIECE_AFOV_DEG);
    }

    /**
     * Returns the equipment profile identifier.
     *
     * @return the trimmed equipment ID
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the human-readable equipment profile name.
     *
     * @return the trimmed equipment name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the telescope aperture diameter in millimetres.
     *
     * @return aperture in millimetres
     */
    public double getApertureMm() {
        return apertureMm;
    }

    /**
     * Returns the telescope focal length in millimetres.
     *
     * @return telescope focal length in millimetres
     */
    public double getFocalLengthMm() {
        return focalLengthMm;
    }

    /**
     * Returns the eyepiece focal length in millimetres.
     *
     * @return eyepiece focal length in millimetres
     */
    public double getEyepieceFocalLengthMm() {
        return eyepieceFocalLengthMm;
    }

    /**
     * Returns the eyepiece apparent field of view in degrees.
     *
     * @return eyepiece apparent field of view in degrees
     */
    public double getEyepieceAfovDeg() {
        return eyepieceAfovDeg;
    }

    /**
     * Computes the Rayleigh angular resolving limit in arcseconds: {@code 138.0 / apertureMm}.
     *
     * @return the Rayleigh resolving limit in arcseconds
     */
    public double getRayleighLimitArcsec() {
        return RAYLEIGH_CONSTANT_ARCSEC_MM / apertureMm;
    }

    /**
     * Computes the approximate limiting stellar visual magnitude:
     * {@code 2.7 + 5.0 * log10(apertureMm)}.
     *
     * @return the limiting visual magnitude
     */
    public double getLimitingMagnitude() {
        return LIMITING_MAGNITUDE_OFFSET
                + LIMITING_MAGNITUDE_SCALE * Math.log10(apertureMm);
    }

    /**
     * Computes optical magnification: {@code focalLengthMm / eyepieceFocalLengthMm}.
     *
     * @return optical magnification factor
     */
    public double getMagnification() {
        return focalLengthMm / eyepieceFocalLengthMm;
    }

    /**
     * Computes the true field of view through the eyepiece in degrees:
     * {@code eyepieceAfovDeg / magnification}.
     *
     * @return true field of view in degrees
     */
    public double getTrueFieldOfViewDeg() {
        return eyepieceAfovDeg / getMagnification();
    }

    /**
     * Computes the true field of view through the eyepiece in arcseconds.
     *
     * @return true field of view in arcseconds
     */
    public double getTrueFieldOfViewArcsec() {
        return getTrueFieldOfViewDeg() * ARCSECONDS_PER_DEGREE;
    }

    private static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
    }

    private static void requirePositive(double value, String fieldName) {
        if (!Double.isFinite(value) || value <= MIN_POSITIVE_VALUE) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive finite number, got: " + value);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TelescopeEquipment)) {
            return false;
        }
        TelescopeEquipment that = (TelescopeEquipment) other;
        return Double.compare(that.apertureMm, apertureMm) == 0
                && Double.compare(that.focalLengthMm, focalLengthMm) == 0
                && Double.compare(that.eyepieceFocalLengthMm, eyepieceFocalLengthMm) == 0
                && Double.compare(that.eyepieceAfovDeg, eyepieceAfovDeg) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                name,
                apertureMm,
                focalLengthMm,
                eyepieceFocalLengthMm,
                eyepieceAfovDeg);
    }

    @Override
    public String toString() {
        return "TelescopeEquipment{"
                + "id='" + id + '\''
                + ", name='" + name + '\''
                + ", apertureMm=" + apertureMm
                + ", focalLengthMm=" + focalLengthMm
                + ", eyepieceFocalLengthMm=" + eyepieceFocalLengthMm
                + ", eyepieceAfovDeg=" + eyepieceAfovDeg
                + '}';
    }
}
