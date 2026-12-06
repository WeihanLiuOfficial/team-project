package interface_adapter.predict_passes;

/** Unformatted selection metadata paired with a displayed prediction row. */
public final class PassSelection {
    public final int satelliteId;
    public final String satelliteName;
    public final long startTime;
    public final long endTime;
    public final double maxElevation;
    public final double latitude;
    public final double longitude;
    public final double altitudeMeters;

    /** Captures a predicted pass and its observer location for saving a reminder. */
    public PassSelection(int satelliteId, String satelliteName, long startTime, long endTime,
                         double maxElevation, double latitude, double longitude,
                         double altitudeMeters) {
        this.satelliteId = satelliteId;
        this.satelliteName = satelliteName;
        this.startTime = startTime;
        this.endTime = endTime;
        this.maxElevation = maxElevation;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitudeMeters = altitudeMeters;
    }
}
