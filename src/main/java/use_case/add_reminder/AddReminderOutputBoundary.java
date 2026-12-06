package use_case.add_reminder;

import java.util.List;

/** Presents reminder snapshots, errors, and newly due notifications. */
public interface AddReminderOutputBoundary {
    void present(List<ReminderOutputData> reminders, String message, boolean error);

    void notifyDue(List<ReminderOutputData> reminders);
}
