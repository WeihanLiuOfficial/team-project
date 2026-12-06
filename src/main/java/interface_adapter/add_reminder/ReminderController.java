package interface_adapter.add_reminder;

import interface_adapter.predict_passes.PassSelection;
import use_case.add_reminder.AddReminderInputBoundary;
import use_case.add_reminder.AddReminderInputData;

/** Converts a prediction selection to the reminder use case's input. */
public final class ReminderController {
    private final AddReminderInputBoundary useCase;

    public ReminderController(AddReminderInputBoundary useCase) {
        this.useCase = useCase;
    }

    public void add(PassSelection pass, int leadMinutes) {
        useCase.add(pass == null ? null : new AddReminderInputData(pass.satelliteId,
                pass.satelliteName, pass.startTime, pass.endTime, pass.latitude,
                pass.longitude, pass.altitudeMeters, leadMinutes));
    }

    public void load() {
        useCase.load();
    }

    public void delete(String id) {
        useCase.delete(id);
    }

    public void checkDue() {
        useCase.checkDue();
    }
}
