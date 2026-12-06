package use_case.add_reminder;

/** Save an observation and manage its reminder lifecycle. */
public interface AddReminderInputBoundary {
    void add(AddReminderInputData input);

    void load();

    void delete(String id);

    void checkDue();
}
