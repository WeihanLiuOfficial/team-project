package use_case.plan_session;

import java.time.Instant;

/**
 * Immutable input request for generating a ranked observation session schedule.
 */
public final class PlanSessionInputData {

    /** Default minimum target altitude cutoff above the horizon, in degrees. */
    public static final double DEFAULT_MIN_ALTITUDE_DEG = 15.0;

    private final String equipmentId;
    private final double latitude;
    private final double longitude;
    private final Instant observationTime;
    private final double minAltitudeDeg;

    /**
     * Constructs a {@code PlanSessionInputData} request with a custom altitude cutoff.
     *
     * @param equipmentId identifier of the selected telescope profile
     * @param latitude observer latitude in degrees {@code [-90, 90]}
     * @param longitude observer longitude in degrees {@code [-180, 180]}
     * @param observationTime UTC observation timestamp
     * @param minAltitudeDeg minimum altitude above the horizon in degrees {@code [0, 90]}
     */
    public PlanSessionInputData(String equipmentId,
                                double latitude,
                                double longitude,
                                Instant observationTime,
                                double minAltitudeDeg) {
        this.equipmentId = equipmentId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.observationTime = observationTime;
        this.minAltitudeDeg = minAltitudeDeg;
    }

    /**
     * Constructs a {@code PlanSessionInputData} request using the default
     * {@value #DEFAULT_MIN_ALTITUDE_DEG}-degree minimum altitude cutoff.
     *
     * @param equipmentId identifier of the selected telescope profile
     * @param latitude observer latitude in degrees {@code [-90, 90]}
     * @param longitude observer longitude in degrees {@code [-180, 180]}
     * @param observationTime UTC observation timestamp
     */
    public PlanSessionInputData(String equipmentId,
                                double latitude,
                                double longitude,
                                Instant observationTime) {
        this(equipmentId, latitude, longitude, observationTime, DEFAULT_MIN_ALTITUDE_DEG);
    }

    /**
     * Returns the selected telescope equipment profile ID.
     *
     * @return equipment profile ID
     */
    public String getEquipmentId() {
        return equipmentId;
    }

    /**
     * Returns the observer latitude in degrees.
     *
     * @return observer latitude
     */
    public double getLatitude() {
        return latitude;
    }

    /**
     * Returns the observer longitude in degrees.
     *
     * @return observer longitude
     */
    public double getLongitude() {
        return longitude;
    }

    /**
     * Returns the UTC observation timestamp.
     *
     * @return observation timestamp
     */
    public Instant getObservationTime() {
        return observationTime;
    }

    /**
     * Returns the minimum target altitude cutoff in degrees.
     *
     * @return minimum altitude cutoff
     */
    public double getMinAltitudeDeg() {
        return minAltitudeDeg;
    }
}
