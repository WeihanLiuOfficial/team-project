package use_case.add_reminder;

import data_access.JsonReminderDataAccessObject;
import entity.ObservationReminder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import support.MutableClock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AddReminderInteractorTest {
    @TempDir Path folder;
    private final MutableClock clock = new MutableClock(1000);
    private final Output output = new Output();

    private AddReminderInputData input(long start, int minutes) {
        return new AddReminderInputData(25544, "ISS", start, start + 300,
                43.65, -79.38, 100, minutes);
    }

    private AddReminderInteractor interactor() {
        return new AddReminderInteractor(
                new JsonReminderDataAccessObject(folder.resolve("reminders.json")), output, clock);
    }

    @Test
    void savedObservationSurvivesRestartWithOriginalLocationAndTime() {
        interactor().add(input(2000, 5));
        assertFalse(output.error);
        String id = output.rows.get(0).id;
        interactor().load();
        assertEquals(1, output.rows.size());
        assertEquals(id, output.rows.get(0).id);
        assertEquals(2000, output.rows.get(0).startTime);
        assertEquals(1700, output.rows.get(0).reminderTime);
        assertEquals(43.65, output.rows.get(0).latitude);
        assertEquals(-79.38, output.rows.get(0).longitude);
    }

    @Test
    void duplicateObservationIsRejectedEvenWithDifferentLeadTime() {
        AddReminderInteractor useCase = interactor();
        useCase.add(input(2000, 5));
        useCase.add(input(2000, 10));
        assertTrue(output.error);
        assertEquals(1, output.rows.size());
        assertTrue(output.message.contains("already saved"));
        interactor().load();
        assertEquals(1, output.rows.size());
    }

    @Test
    void samePassAtDifferentLocationCanBeSaved() {
        interactor().add(input(2000, 5));
        interactor().add(new AddReminderInputData(25544, "ISS", 2000, 2300,
                40, -70, 0, 5));
        assertFalse(output.error);
        assertEquals(2, output.rows.size());
    }

    @Test
    void deletesPersistAcrossRestart() {
        interactor().add(input(2000, 5));
        interactor().delete(output.rows.get(0).id);
        interactor().load();
        assertTrue(output.rows.isEmpty());
    }

    @Test
    void invalidSelectionAndPastPassDoNotWrite() throws Exception {
        interactor().add(null);
        assertTrue(output.error);
        interactor().add(input(1000, 5));
        assertTrue(output.error);
        interactor().add(input(2000, 0));
        assertTrue(output.error);
        assertFalse(Files.exists(folder.resolve("reminders.json")));
    }

    @Test
    void alertsAtDueTimeOnlyOnceAcrossPollingAndRestart() {
        interactor().add(input(2000, 5));
        clock.now = Instant.ofEpochSecond(1699);
        interactor().checkDue();
        assertEquals(0, output.alerts.size());
        clock.now = Instant.ofEpochSecond(1700);
        interactor().checkDue();
        assertEquals(1, output.alerts.size());
        assertEquals("Notified", output.rows.get(0).status);
        interactor().checkDue();
        assertEquals(1, output.alerts.size());
    }

    @Test
    void startupWithinReminderWindowAlertsButAlreadyStartedPassExpires() {
        interactor().add(input(2000, 5));
        interactor().add(input(1600, 5));
        clock.now = Instant.ofEpochSecond(1800);
        interactor().checkDue();
        assertEquals(1, output.alerts.size());
        assertEquals(2000, output.alerts.get(0).startTime);
        assertEquals("Expired", output.rows.get(0).status);
    }

    @Test
    void corruptedFileIsNotOverwrittenByAddOrDelete() throws Exception {
        Path file = folder.resolve("reminders.json");
        Files.writeString(file, "broken original contents");
        interactor().add(input(2000, 5));
        assertTrue(output.error);
        interactor().delete("anything");
        assertTrue(output.error);
        assertEquals("broken original contents", Files.readString(file));
    }

    @Test
    void failedNotificationWriteDoesNotAnnounceOrLosePendingReminder() {
        MemoryStore store = new MemoryStore();
        store.items = List.of(new ObservationReminder("a", 25544, "ISS",
                1200, 1500, 0, 0, 0, 5, false));
        store.failSave = true;
        AddReminderInteractor useCase = new AddReminderInteractor(store, output, clock);
        useCase.checkDue();
        assertTrue(output.error);
        assertTrue(output.alerts.isEmpty());
        assertFalse(store.items.get(0).isNotified());
        store.failSave = false;
        useCase.checkDue();
        assertEquals(1, output.alerts.size());
        assertTrue(store.items.get(0).isNotified());
    }

    @Test
    void failedAddReportsFailureAndDoesNotClaimSuccess() {
        MemoryStore store = new MemoryStore();
        store.failSave = true;
        new AddReminderInteractor(store, output, clock).add(input(2000, 5));
        assertTrue(output.error);
        assertTrue(store.items.isEmpty());
    }

    @Test
    void missingDeleteDoesNotRemoveExistingReminders() {
        interactor().add(input(2000, 5));
        interactor().delete("not-present");
        assertTrue(output.error);
        interactor().load();
        assertEquals(1, output.rows.size());
    }

    @Test
    void failedLoadReportsStorageErrorWithoutWritingOrAlerting() {
        ReminderDataAccessInterface store = new ReminderDataAccessInterface() {
            @Override
            public List<ObservationReminder> load() throws ReminderStorageException {
                throw new ReminderStorageException("Simulated read failure", null);
            }

            @Override
            public void save(List<ObservationReminder> reminders) {
                fail("A failed load must not overwrite stored reminders.");
            }
        };
        new AddReminderInteractor(store, output, clock).load();
        assertTrue(output.error);
        assertTrue(output.message.contains("Cannot read or save reminders"));
        assertTrue(output.rows.isEmpty());
        assertTrue(output.alerts.isEmpty());
    }

    @Test
    void failedDeleteWriteKeepsExistingReminder() {
        MemoryStore store = new MemoryStore();
        ObservationReminder saved = new ObservationReminder("saved", 25544, "ISS",
                2000, 2300, 0, 0, 0, 5, false);
        store.items = List.of(saved);
        store.failSave = true;
        new AddReminderInteractor(store, output, clock).delete("saved");
        assertTrue(output.error);
        assertEquals(List.of(saved), store.items);
        assertTrue(output.alerts.isEmpty());
    }

    private static final class MemoryStore implements ReminderDataAccessInterface {
        private List<ObservationReminder> items = List.of();
        private boolean failSave;
        @Override public List<ObservationReminder> load() { return items; }
        @Override public void save(List<ObservationReminder> reminders)
                throws ReminderStorageException {
            if (failSave) { throw new ReminderStorageException("Simulated disk error", null); }
            items = List.copyOf(reminders);
        }
    }

    private static final class Output implements AddReminderOutputBoundary {
        private List<ReminderOutputData> rows = List.of();
        private final List<ReminderOutputData> alerts = new ArrayList<>();
        private boolean error;
        private String message;
        @Override public void present(List<ReminderOutputData> reminders,
                                      String text, boolean failed) {
            rows = reminders; message = text; error = failed;
        }
        @Override public void notifyDue(List<ReminderOutputData> reminders) {
            alerts.addAll(reminders);
        }
    }
}
