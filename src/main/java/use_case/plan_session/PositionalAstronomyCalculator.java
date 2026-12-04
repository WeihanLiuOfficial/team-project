package use_case.plan_session;

import entity.ObservationSession;
import entity.ObservationTarget;

import java.time.Instant;

/**
 * Pure positional astronomy calculator computing Local Sidereal Time, Hour Angle,
 * and altitude above the horizon for equatorial J2000 celestial coordinates.
 */
public final class PositionalAstronomyCalculator {

    private static final double SECONDS_PER_DAY = 86400.0;
    private static final double UNIX_EPOCH_JULIAN_DATE = 2440587.5;
    private static final double J2000_EPOCH_JULIAN_DATE = 2451545.0;
    private static final double GMST_OFFSET_DEG = 280.46061837;
    private static final double GMST_DEG_PER_DAY = 360.98564736629;
    private static final double FULL_CIRCLE_DEG = 360.0;
    private static final double ZERO_DEG = 0.0;
    private static final double MIN_SINE = -1.0;
    private static final double MAX_SINE = 1.0;

    /**
     * Creates a stateless positional astronomy calculator.
     */
    public PositionalAstronomyCalculator() {
        // Stateless calculator.
    }

    /**
     * Converts a UTC {@link Instant} into its continuous Julian Date.
     *
     * @param observationTime non-null UTC timestamp
     * @return Julian Date corresponding to {@code observationTime}
     * @throws IllegalArgumentException if {@code observationTime} is null
     */
    public double computeJulianDate(Instant observationTime) {
        if (observationTime == null) {
            throw new IllegalArgumentException("Observation time must not be null.");
        }
        return observationTime.getEpochSecond() / SECONDS_PER_DAY + UNIX_EPOCH_JULIAN_DATE;
    }

    /**
     * Computes Greenwich Mean Sidereal Time (GMST) in degrees normalized to {@code [0, 360)}.
     *
     * @param observationTime non-null UTC timestamp
     * @return GMST in degrees {@code [0, 360)}
     * @throws IllegalArgumentException if {@code observationTime} is null
     */
    public double computeGmstDeg(Instant observationTime) {
        double daysSinceJ2000 = computeJulianDate(observationTime) - J2000_EPOCH_JULIAN_DATE;
        return normalizeDegrees(GMST_OFFSET_DEG + GMST_DEG_PER_DAY * daysSinceJ2000);
    }

    /**
     * Computes Local Sidereal Time (LST) in degrees normalized to {@code [0, 360)}.
     *
     * @param observationTime non-null UTC timestamp
     * @param observerLongitude observer longitude in degrees {@code [-180, 180]} (east positive)
     * @return LST in degrees {@code [0, 360)}
     * @throws IllegalArgumentException if timestamp is null or longitude is out of range
     */
    public double computeLstDeg(Instant observationTime, double observerLongitude) {
        validateCoordinate(observerLongitude, ObservationSession.MIN_LONGITUDE_DEG,
                ObservationSession.MAX_LONGITUDE_DEG, "Longitude");
        return normalizeDegrees(computeGmstDeg(observationTime) + observerLongitude);
    }

    /**
     * Computes the altitude angle of a celestial target above the observer's horizon.
     *
     * @param target non-null observation target with J2000 Right Ascension and Declination
     * @param observerLatitude observer latitude in degrees {@code [-90, 90]}
     * @param observerLongitude observer longitude in degrees {@code [-180, 180]}
     * @param observationTime non-null UTC observation timestamp
     * @return altitude angle in degrees {@code [-90, 90]}
     * @throws IllegalArgumentException if any argument is null, non-finite, or out of range
     */
    public double computeAltitudeDeg(ObservationTarget target,
                                     double observerLatitude,
                                     double observerLongitude,
                                     Instant observationTime) {
        if (target == null) {
            throw new IllegalArgumentException("Observation target must not be null.");
        }
        validateCoordinate(observerLatitude, ObservationSession.MIN_LATITUDE_DEG,
                ObservationSession.MAX_LATITUDE_DEG, "Latitude");

        double lstDeg = computeLstDeg(observationTime, observerLongitude);
        double hourAngleRad = Math.toRadians(lstDeg - target.getRightAscensionDeg());
        double latitudeRad = Math.toRadians(observerLatitude);
        double declinationRad = Math.toRadians(target.getDeclinationDeg());

        double sinAltitude = Math.sin(latitudeRad) * Math.sin(declinationRad)
                + Math.cos(latitudeRad) * Math.cos(declinationRad) * Math.cos(hourAngleRad);
        double clampedSin = Math.max(MIN_SINE, Math.min(MAX_SINE, sinAltitude));
        return Math.toDegrees(Math.asin(clampedSin));
    }

    private static double normalizeDegrees(double angleDeg) {
        double normalized = angleDeg % FULL_CIRCLE_DEG;
        if (normalized < ZERO_DEG) {
            normalized += FULL_CIRCLE_DEG;
        }
        return normalized;
    }

    private static void validateCoordinate(double value, double min, double max, String fieldName) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " must be between " + min + " and " + max
                            + " degrees, got: " + value);
        }
    }
}
