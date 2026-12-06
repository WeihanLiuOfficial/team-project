package use_case.add_reminder;

/** Raw prediction values and original observer location, never formatted table text. */
public final class AddReminderInputData {
    public final int satelliteId;
    public final String satelliteName;
    public final long startTime;
    public final long endTime;
    public final double latitude;
    public final double longitude;
    public final double altitudeMeters;
    public final int leadMinutes;

    /** Carries the selected pass, observer location, and requested lead time into the use case. */
    public AddReminderInputData(int satelliteId, String satelliteName, long startTime,
                               long endTime, double latitude, double longitude,
                               double altitudeMeters, int leadMinutes) {
        this.satelliteId = satelliteId;
        this.satelliteName = satelliteName;
        this.startTime = startTime;
        this.endTime = endTime;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitudeMeters = altitudeMeters;
        this.leadMinutes = leadMinutes;
    }
}
