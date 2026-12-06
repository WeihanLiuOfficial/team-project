package use_case.add_reminder;

import entity.ObservationReminder;
import java.util.List;

/** Persistence port owned by the reminder use case. */
public interface ReminderDataAccessInterface {
    /** Loads saved observations, reporting unreadable or malformed storage as an exception. */
    List<ObservationReminder> load() throws ReminderStorageException;

    /** Replaces stored observations, reporting a failed write as an exception. */
    void save(List<ObservationReminder> reminders) throws ReminderStorageException;
}
