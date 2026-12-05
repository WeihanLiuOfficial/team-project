package entity;

/**
 * Optical visibility classification for a celestial target given a telescope profile.
 */
public enum VisibilityStatus {

    /** Comfortably above both brightness and angular resolution limits. */
    RESOLVABLE("Resolvable"),

    /** Detectable above Rayleigh limit, but within 1.5 magnitudes of the limiting magnitude. */
    FAINT("Faint"),

    /** Fainter than the telescope's limiting magnitude or smaller than its Rayleigh limit. */
    OUT_OF_REACH("Out of Reach");

    /** Magnitude headroom threshold separating {@code FAINT} from {@code RESOLVABLE} targets. */
    public static final double FAINT_MARGIN_MAGNITUDE = 1.5;

    private static final double MIN_POSITIVE_VALUE = 0.0;

    private final String displayLabel;

    VisibilityStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    /**
     * Returns the human-readable badge label for this visibility status.
     *
     * @return display label (e.g., {@code "Resolvable"}, {@code "Faint"}, {@code "Out of Reach"})
     */
    public String getDisplayLabel() {
        return displayLabel;
    }

    /**
     * Classifies whether a celestial target can be resolved by the given telescope equipment.
     *
     * @param apparentMagnitude apparent visual magnitude of the target (finite)
     * @param angularSizeArcsec angular diameter of the target in arcseconds (positive finite)
     * @param equipment observer's telescope equipment profile (non-null)
     * @return the resulting {@code VisibilityStatus}
     * @throws IllegalArgumentException if any argument is null, non-finite, or non-positive
     */
    public static VisibilityStatus classify(double apparentMagnitude,
                                            double angularSizeArcsec,
                                            TelescopeEquipment equipment) {
        if (equipment == null) {
            throw new IllegalArgumentException("Telescope equipment must not be null.");
        }
        if (!Double.isFinite(apparentMagnitude)) {
            throw new IllegalArgumentException(
                    "Apparent magnitude must be finite, got: " + apparentMagnitude);
        }
        if (!Double.isFinite(angularSizeArcsec) || angularSizeArcsec <= MIN_POSITIVE_VALUE) {
            throw new IllegalArgumentException(
                    "Angular size must be a positive finite number, got: " + angularSizeArcsec);
        }

        double limitingMagnitude = equipment.getLimitingMagnitude();
        double rayleighLimitArcsec = equipment.getRayleighLimitArcsec();

        if (apparentMagnitude > limitingMagnitude || angularSizeArcsec < rayleighLimitArcsec) {
            return OUT_OF_REACH;
        }
        if (limitingMagnitude - apparentMagnitude < FAINT_MARGIN_MAGNITUDE) {
            return FAINT;
        }
        return RESOLVABLE;
    }
}
