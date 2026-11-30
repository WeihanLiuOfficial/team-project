package entity;

/**
 * Threat level of a near-Earth asteroid, ordered from least to most severe.
 *
 * <p>Levels are assigned from the Kinetic Hazard Index (KHI); each lower bound is inclusive:
 * CRITICAL for KHI &ge; 1, WARNING for 0 &le; KHI &lt; 1, WATCH for &minus;1 &le; KHI &lt; 0,
 * and NORMAL for KHI &lt; &minus;1.
 */
public enum ThreatLevel {
    /** More than ten times less dangerous than the PHA reference (KHI &lt; -1). */
    NORMAL,
    /** Within ten times of the PHA reference (-1 &le; KHI &lt; 0). */
    WATCH,
    /** At least as dangerous as the PHA reference (0 &le; KHI &lt; 1). */
    WARNING,
    /** At least ten times more dangerous than the PHA reference (KHI &ge; 1). */
    CRITICAL;

    /** Lowest KHI that counts as WATCH: ten times less dangerous than the PHA reference. */
    public static final double WATCH_MIN_KHI = -1.0;

    /** Lowest KHI that counts as WARNING: as dangerous as the PHA reference. */
    public static final double WARNING_MIN_KHI = 0.0;

    /** Lowest KHI that counts as CRITICAL: ten times more dangerous than the PHA reference. */
    public static final double CRITICAL_MIN_KHI = 1.0;

    /**
     * Returns the threat level for a Kinetic Hazard Index value.
     *
     * @param khi a finite Kinetic Hazard Index value
     * @return the matching threat level
     * @throws IllegalArgumentException if {@code khi} is NaN or infinite
     */
    public static ThreatLevel fromKhi(double khi) {
        if (!Double.isFinite(khi)) {
            throw new IllegalArgumentException("KHI must be a finite number, got: " + khi);
        }
        if (khi >= CRITICAL_MIN_KHI) {
            return CRITICAL;
        }
        if (khi >= WARNING_MIN_KHI) {
            return WARNING;
        }
        if (khi >= WATCH_MIN_KHI) {
            return WATCH;
        }
        return NORMAL;
    }
}
