package use_case.add_reminder;

import java.util.List;

/** Presents reminder snapshots, errors, and newly due notifications. */
public interface AddReminderOutputBoundary {
    /** Presents saved observations and the result or error message for an action. */
    void present(List<ReminderOutputData> reminders, String message, boolean error);

    /** Announces the observations whose reminders are due. */
    void notifyDue(List<ReminderOutputData> reminders);
}
