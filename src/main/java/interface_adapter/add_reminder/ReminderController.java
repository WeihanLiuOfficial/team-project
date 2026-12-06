package interface_adapter.add_reminder;

import interface_adapter.predict_passes.PassSelection;
import use_case.add_reminder.AddReminderInputBoundary;
import use_case.add_reminder.AddReminderInputData;

/** Converts a prediction selection to the reminder use case's input. */
public final class ReminderController {
    private final AddReminderInputBoundary useCase;

    /** Connects user actions to the reminder use case. */
    public ReminderController(AddReminderInputBoundary useCase) {
        this.useCase = useCase;
    }

    /** Submits the selected pass and notification lead time for validation and saving. */
    public void add(PassSelection pass, int leadMinutes) {
        useCase.add(pass == null ? null : new AddReminderInputData(pass.satelliteId,
                pass.satelliteName, pass.startTime, pass.endTime, pass.latitude,
                pass.longitude, pass.altitudeMeters, leadMinutes));
    }

    /** Requests the saved observations for display. */
    public void load() {
        useCase.load();
    }

    /** Requests deletion of the saved observation with the supplied ID. */
    public void delete(String id) {
        useCase.delete(id);
    }

    /** Requests a check for reminders whose notification time has arrived. */
    public void checkDue() {
        useCase.checkDue();
    }
}
