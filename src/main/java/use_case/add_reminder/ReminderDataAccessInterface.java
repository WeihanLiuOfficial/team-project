package use_case.add_reminder;

import entity.ObservationReminder;
import java.util.List;

/** Persistence port owned by the reminder use case. */
public interface ReminderDataAccessInterface {
    List<ObservationReminder> load() throws ReminderStorageException;

    void save(List<ObservationReminder> reminders) throws ReminderStorageException;
}
