package data_access;

import entity.ObservationReminder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.add_reminder.ReminderStorageException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class JsonReminderDataAccessObjectTest {
    @TempDir Path folder;

    private ObservationReminder reminder(boolean notified) {
        return new ObservationReminder("saved-id", 25544, "ISS", 2000, 2300,
                43.65, -79.38, 100, 5, notified);
    }

    @Test
    void missingFileIsEmptyAndNestedDirectoryIsCreatedOnSave() throws Exception {
        Path file = folder.resolve("nested/reminders.json");
        JsonReminderDataAccessObject dao = new JsonReminderDataAccessObject(file);
        assertTrue(dao.load().isEmpty());
        dao.save(List.of(reminder(true)));
        ObservationReminder loaded = new JsonReminderDataAccessObject(file).load().get(0);
        assertEquals("saved-id", loaded.getId());
        assertEquals(100, loaded.getAltitudeMeters());
        assertEquals(2300, loaded.getEndTime());
        assertEquals(5, loaded.getLeadMinutes());
        assertTrue(loaded.isNotified());
        dao.save(List.of());
        assertTrue(dao.load().isEmpty());
        try (java.util.stream.Stream<Path> children = Files.list(file.getParent())) {
            assertEquals(1, children.count());
        }
    }

    @Test
    void missingRequiredBooleanIsNotDefaultedToFalse() throws Exception {
        Path file = folder.resolve("reminders.json");
        JsonReminderDataAccessObject dao = new JsonReminderDataAccessObject(file);
        dao.save(List.of(reminder(true)));
        // Parse and remove the property independently of pretty-print indentation.
        com.google.gson.JsonObject root = com.google.gson.JsonParser
                .parseString(Files.readString(file)).getAsJsonObject();
        root.getAsJsonArray("reminders").get(0).getAsJsonObject().remove("notified");
        Files.writeString(file, root.toString());
        assertThrows(ReminderStorageException.class, dao::load);
    }

    @Test
    void invalidEntityAndUnknownSchemaAreRejected() throws Exception {
        Path file = folder.resolve("reminders.json");
        JsonReminderDataAccessObject dao = new JsonReminderDataAccessObject(file);
        dao.save(List.of(reminder(false)));
        String original = Files.readString(file);
        Files.writeString(file, original.replace("43.65", "100.0"));
        assertThrows(ReminderStorageException.class, dao::load);
        Files.writeString(file, original.replace("\"version\": 1", "\"version\": 99"));
        assertThrows(ReminderStorageException.class, dao::load);
    }

    @Test
    void duplicateIdsAreRejected() throws Exception {
        Path file = folder.resolve("reminders.json");
        JsonReminderDataAccessObject dao = new JsonReminderDataAccessObject(file);
        dao.save(List.of(reminder(false), reminder(false)));
        assertThrows(ReminderStorageException.class, dao::load);
    }

    @Test
    void pathThatIsADirectoryFailsInsteadOfPretendingToBeEmpty() throws Exception {
        assertThrows(ReminderStorageException.class,
                () -> new JsonReminderDataAccessObject(folder).load());
        assertThrows(ReminderStorageException.class,
                () -> new JsonReminderDataAccessObject(folder).save(List.of(reminder(false))));
        assertTrue(Files.isDirectory(folder));
    }
}
