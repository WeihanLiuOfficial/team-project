package entity;

import java.time.LocalDate;

/**
 * Immutable domain entity representing one close approach of a near-Earth asteroid.
 *
 * <p>It holds the measured values reported by NASA and applies the hazard business rules:
 * the Kinetic Hazard Index (KHI) and the resulting {@link ThreatLevel}.
 *
 * <p>KHI compares the asteroid with a reference object that sits exactly on NASA's definition
 * of a Potentially Hazardous Asteroid (140 m wide, 20 km/s, passing at 19.5 lunar distances):
 * <pre>
 * KHI = 3 * log10(d / 140) + 2 * log10(v / 20) - log10(D / 19.5)
 * </pre>
 * where {@code d} is the diameter in metres, {@code v} the velocity in km/s and {@code D}
 * the miss distance in lunar distances. KHI 0 means as dangerous as the reference, +1 ten
 * times more and -1 ten times less.
 */
public final class CelestialHazard {

    /** Diameter of the PHA reference object, in metres. */
    public static final double REFERENCE_DIAMETER_METERS = 140.0;

    /** Velocity of the PHA reference object, in km/s. */
    public static final double REFERENCE_VELOCITY_KM_PER_SECOND = 20.0;

    /** Miss distance of the PHA reference object (0.05 AU), in lunar distances. */
    public static final double REFERENCE_MISS_DISTANCE_LUNAR = 19.5;

    /** Kilometres in one lunar distance. */
    public static final double KILOMETERS_PER_LUNAR_DISTANCE = 384_400.0;

    /** Exponent of the diameter term: mass grows with the cube of the diameter. */
    private static final int DIAMETER_EXPONENT = 3;

    /** Exponent of the velocity term: kinetic energy grows with the square of the velocity. */
    private static final int VELOCITY_EXPONENT = 2;

    private final String id;
    private final String name;
    private final LocalDate approachDate;
    private final double diameterMeters;
    private final double velocityKmPerSecond;
    private final double missDistanceLunar;
    private final boolean potentiallyHazardous;

    /**
     * Constructs a validated {@code CelestialHazard}.
     *
     * @param id non-blank NASA reference ID of the asteroid
     * @param name non-blank name of the asteroid
     * @param approachDate date of the close approach (not null)
     * @param minDiameterMeters NASA's estimated minimum diameter in metres (positive)
     * @param maxDiameterMeters NASA's estimated maximum diameter in metres (at least the minimum)
     * @param velocityKmPerSecond relative velocity at close approach in km/s (positive)
     * @param missDistanceLunar miss distance in lunar distances (positive)
     * @param potentiallyHazardous {@code true} if NASA flags the asteroid as potentially hazardous
     * @throws IllegalArgumentException if any value is missing, not finite or out of range
     */
    public CelestialHazard(String id,
                           String name,
                           LocalDate approachDate,
                           double minDiameterMeters,
                           double maxDiameterMeters,
                           double velocityKmPerSecond,
                           double missDistanceLunar,
                           boolean potentiallyHazardous) {
        requireText(id, "ID");
        requireText(name, "Name");
        if (approachDate == null) {
            throw new IllegalArgumentException("Approach date must not be null.");
        }
        requirePositive(minDiameterMeters, "Minimum diameter");
        requirePositive(maxDiameterMeters, "Maximum diameter");
        if (maxDiameterMeters < minDiameterMeters) {
            throw new IllegalArgumentException("Maximum diameter (" + maxDiameterMeters
                    + ") must not be smaller than minimum diameter (" + minDiameterMeters + ").");
        }
        requirePositive(velocityKmPerSecond, "Velocity");
        requirePositive(missDistanceLunar, "Miss distance");

        this.id = id.trim();
        this.name = name.trim();
        this.approachDate = approachDate;
        this.diameterMeters = (minDiameterMeters + maxDiameterMeters) / 2;
        this.velocityKmPerSecond = velocityKmPerSecond;
        this.missDistanceLunar = missDistanceLunar;
        this.potentiallyHazardous = potentiallyHazardous;
    }

    /**
     * Computes the Kinetic Hazard Index of this close approach.
     *
     * @return the KHI; 0 means as dangerous as the PHA reference object
     */
    public double computeKhi() {
        double sizeTerm = DIAMETER_EXPONENT
                * Math.log10(diameterMeters / REFERENCE_DIAMETER_METERS);
        double speedTerm = VELOCITY_EXPONENT
                * Math.log10(velocityKmPerSecond / REFERENCE_VELOCITY_KM_PER_SECOND);
        double distanceTerm = Math.log10(missDistanceLunar / REFERENCE_MISS_DISTANCE_LUNAR);
        return sizeTerm + speedTerm - distanceTerm;
    }

    /**
     * Returns the threat level of this close approach.
     *
     * <p>The level comes from the KHI. An asteroid that NASA flags as potentially hazardous is
     * never NORMAL; it is raised to at least WATCH.
     *
     * @return the threat level
     */
    public ThreatLevel getThreatLevel() {
        ThreatLevel level = ThreatLevel.fromKhi(computeKhi());
        if (potentiallyHazardous && level == ThreatLevel.NORMAL) {
            return ThreatLevel.WATCH;
        }
        return level;
    }

    /**
     * Returns the NASA reference ID.
     *
     * @return the NASA reference ID
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the asteroid's name.
     *
     * @return the trimmed name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the date of the close approach.
     *
     * @return the approach date
     */
    public LocalDate getApproachDate() {
        return approachDate;
    }

    /**
     * Returns the diameter: the average of NASA's estimated minimum and maximum diameter.
     *
     * @return the diameter in metres
     */
    public double getDiameterMeters() {
        return diameterMeters;
    }

    /**
     * Returns the relative velocity at close approach.
     *
     * @return the velocity in km/s
     */
    public double getVelocityKmPerSecond() {
        return velocityKmPerSecond;
    }

    /**
     * Returns the miss distance in lunar distances.
     *
     * @return the miss distance in lunar distances
     */
    public double getMissDistanceLunar() {
        return missDistanceLunar;
    }

    /**
     * Returns the miss distance in kilometres.
     *
     * @return the miss distance in kilometres
     */
    public double getMissDistanceKilometers() {
        return missDistanceLunar * KILOMETERS_PER_LUNAR_DISTANCE;
    }

    /**
     * Returns whether NASA flags this asteroid as potentially hazardous.
     *
     * @return {@code true} if NASA flags it as potentially hazardous
     */
    public boolean isPotentiallyHazardous() {
        return potentiallyHazardous;
    }

    private static void requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be null or blank.");
        }
    }

    private static void requirePositive(double value, String field) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(
                    field + " must be a positive finite number, got: " + value);
        }
    }
}
