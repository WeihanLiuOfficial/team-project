package use_case.add_reminder;

/** Save an observation and manage its reminder lifecycle. */
public interface AddReminderInputBoundary {
    /** Validates and saves a selected pass with its requested notification lead time. */
    void add(AddReminderInputData input);

    /** Loads saved observations for display. */
    void load();

    /** Deletes the saved observation with the supplied ID. */
    void delete(String id);

    /** Persists notification state and announces reminders that are currently due. */
    void checkDue();
}
