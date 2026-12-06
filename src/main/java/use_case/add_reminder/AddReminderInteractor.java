package use_case.add_reminder;

import entity.ObservationReminder;
import java.time.Clock;
import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Validates saves and persists notification state before announcing due reminders. */
public final class AddReminderInteractor implements AddReminderInputBoundary {
    private final ReminderDataAccessInterface dataAccess;
    private final AddReminderOutputBoundary presenter;
    private final Clock clock;

    /** Connects reminder storage, presentation, and the clock used to determine due times. */
    public AddReminderInteractor(ReminderDataAccessInterface dataAccess,
                                 AddReminderOutputBoundary presenter, Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public synchronized void add(AddReminderInputData input) {
        try {
            List<ObservationReminder> reminders = new ArrayList<>(dataAccess.load());
            if (input == null) {
                show(reminders, "Select a predicted pass first.", true);
                return;
            }
            ObservationReminder reminder;
            try {
                reminder = new ObservationReminder(UUID.randomUUID().toString(),
                        input.satelliteId, input.satelliteName, input.startTime, input.endTime,
                        input.latitude, input.longitude, input.altitudeMeters,
                        input.leadMinutes, false);
            } catch (IllegalArgumentException | DateTimeException exception) {
                show(reminders, "Invalid reminder details. Choose a lead time of 1 to 120 minutes.",
                        true);
                return;
            }
            if (reminder.getStartTime() <= clock.instant().getEpochSecond()) {
                show(reminders, "This pass has already started. Search for an upcoming pass.", true);
                return;
            }
            if (reminders.stream().anyMatch(item -> item.isSameObservation(reminder))) {
                show(reminders, "This pass is already saved for this location.", true);
                return;
            }
            reminders.add(reminder);
            dataAccess.save(reminders);
            show(reminders, "Observation saved. Keep the application open to receive its reminder.",
                    false);
        } catch (ReminderStorageException exception) {
            storageFailure();
        }
    }

    @Override
    public synchronized void load() {
        try {
            show(dataAccess.load(), "Saved observations loaded.", false);
        } catch (ReminderStorageException exception) {
            storageFailure();
        }
    }

    @Override
    public synchronized void delete(String id) {
        try {
            List<ObservationReminder> reminders = new ArrayList<>(dataAccess.load());
            if (id == null || !reminders.removeIf(item -> item.getId().equals(id))) {
                show(reminders, "Select a saved observation to delete.", true);
                return;
            }
            dataAccess.save(reminders);
            show(reminders, "Observation deleted.", false);
        } catch (ReminderStorageException exception) {
            storageFailure();
        }
    }

    @Override
    public synchronized void checkDue() {
        try {
            List<ObservationReminder> reminders = new ArrayList<>(dataAccess.load());
            List<ObservationReminder> due = new ArrayList<>();
            long now = clock.instant().getEpochSecond();
            for (int i = 0; i < reminders.size(); i++) {
                ObservationReminder reminder = reminders.get(i);
                if (reminder.isDue(now)) {
                    ObservationReminder notified = reminder.markNotified();
                    reminders.set(i, notified);
                    due.add(notified);
                }
            }
            if (!due.isEmpty()) {
                // A failed write must not trigger an alert that would repeat after restart.
                dataAccess.save(reminders);
            }
            show(reminders, "Reminders are checked while this application is open.", false);
            if (!due.isEmpty()) {
                presenter.notifyDue(toOutput(due));
            }
        } catch (ReminderStorageException exception) {
            storageFailure();
        }
    }

    private List<ReminderOutputData> toOutput(List<ObservationReminder> reminders) {
        long now = clock.instant().getEpochSecond();
        return reminders.stream().sorted(Comparator.comparingLong(ObservationReminder::getStartTime))
                .map(item -> new ReminderOutputData(item, now)).collect(Collectors.toList());
    }

    private void show(List<ObservationReminder> reminders, String message, boolean error) {
        presenter.present(toOutput(reminders), message, error);
    }

    private void storageFailure() {
        presenter.present(List.of(),
                "Cannot read or save reminders. Check the local file and folder permissions. "
                        + "If the file is damaged, restore a backup before saving again.", true);
    }
}
