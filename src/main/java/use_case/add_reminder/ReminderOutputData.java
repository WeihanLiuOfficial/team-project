package use_case.add_reminder;

import entity.ObservationReminder;

/** Immutable reminder output independent of Swing and persistence formats. */
public final class ReminderOutputData {
    public final String id;
    public final String satelliteName;
    public final long startTime;
    public final long reminderTime;
    public final double latitude;
    public final double longitude;
    public final String status;

    /** Copies reminder details and derives its status at the supplied UTC epoch second. */
    public ReminderOutputData(ObservationReminder reminder, long now) {
        id = reminder.getId();
        satelliteName = reminder.getSatelliteName();
        startTime = reminder.getStartTime();
        reminderTime = reminder.getReminderTime();
        latitude = reminder.getLatitude();
        longitude = reminder.getLongitude();
        status = reminder.isNotified() ? "Notified"
                : now >= startTime ? "Expired"
                : reminder.isDue(now) ? "Due" : "Scheduled";
    }
}
