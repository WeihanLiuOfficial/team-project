package entity;

import java.time.Instant;
import java.util.Objects;

/** Immutable saved observation; timestamps are UTC epoch seconds. */
public final class ObservationReminder {
    private final String id;
    private final int satelliteId;
    private final String satelliteName;
    private final long startTime;
    private final long endTime;
    private final double latitude;
    private final double longitude;
    private final double altitudeMeters;
    private final int leadMinutes;
    private final boolean notified;

    /** Creates a saved observation after validating its identity, location, times, and lead time. */
    public ObservationReminder(String id, int satelliteId, String satelliteName,
                               long startTime, long endTime, double latitude,
                               double longitude, double altitudeMeters,
                               int leadMinutes, boolean notified) {
        if (id == null || id.isBlank() || satelliteId <= 0
                || satelliteName == null || satelliteName.isBlank()) {
            throw new IllegalArgumentException("A reminder needs an ID and satellite details.");
        }
        if (startTime < 0 || endTime < startTime) {
            throw new IllegalArgumentException("Invalid observation times.");
        }
        Instant.ofEpochSecond(startTime);
        Instant.ofEpochSecond(endTime);
        if (!Double.isFinite(latitude) || Math.abs(latitude) > 90
                || !Double.isFinite(longitude) || Math.abs(longitude) > 180
                || !Double.isFinite(altitudeMeters)) {
            throw new IllegalArgumentException("Invalid observation location.");
        }
        if (leadMinutes < 1 || leadMinutes > 120) {
            throw new IllegalArgumentException("Choose a reminder between 1 and 120 minutes before.");
        }
        this.id = id;
        this.satelliteId = satelliteId;
        this.satelliteName = satelliteName.strip();
        this.startTime = startTime;
        this.endTime = endTime;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitudeMeters = altitudeMeters;
        this.leadMinutes = leadMinutes;
        this.notified = notified;
    }

    public String getId() {
        return id;
    }

    public int getSatelliteId() {
        return satelliteId;
    }

    public String getSatelliteName() {
        return satelliteName;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getAltitudeMeters() {
        return altitudeMeters;
    }

    public int getLeadMinutes() {
        return leadMinutes;
    }

    public boolean isNotified() {
        return notified;
    }

    public long getReminderTime() {
        return startTime - leadMinutes * 60L;
    }

    /** Checks whether an unnotified reminder is due before the pass starts, using UTC epoch seconds. */
    public boolean isDue(long now) {
        return !notified && now >= getReminderTime() && now < startTime;
    }

    /** Same pass at the same observer location, regardless of notification lead time. */
    public boolean isSameObservation(ObservationReminder other) {
        Objects.requireNonNull(other);
        return satelliteId == other.satelliteId && startTime == other.startTime
                && latitude == other.latitude && longitude == other.longitude
                && altitudeMeters == other.altitudeMeters;
    }

    /** Returns a copy of this observation with its notification flag set. */
    public ObservationReminder markNotified() {
        return new ObservationReminder(id, satelliteId, satelliteName, startTime, endTime,
                latitude, longitude, altitudeMeters, leadMinutes, true);
    }
}
