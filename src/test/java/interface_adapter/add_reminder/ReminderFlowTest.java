package interface_adapter.add_reminder;

import data_access.JsonReminderDataAccessObject;
import interface_adapter.predict_passes.PassSelection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import support.MutableClock;
import use_case.add_reminder.AddReminderInteractor;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ReminderFlowTest {
    @TempDir Path folder;

    @Test
    void controllerThroughPersistenceAndPresenterRetainsSelectionAndAnnouncesOnce() throws Exception {
        MutableClock clock = new MutableClock(1000);
        ReminderViewModel model = new ReminderViewModel();
        List<String> notifications = new ArrayList<>();
        model.addListener(event -> {
            if ("due".equals(event.getPropertyName())) {
                notifications.add((String) event.getNewValue());
            }
        });
        JsonReminderDataAccessObject dao = new JsonReminderDataAccessObject(folder.resolve("r.json"));
        ReminderController controller = new ReminderController(new AddReminderInteractor(dao,
                new ReminderPresenter(model, ZoneId.of("America/Toronto")), clock));
        controller.add(new PassSelection(20580, "HST", 2000, 2300, 45,
                30, -80, 100), 5);
        assertFalse(model.getState().error);
        assertEquals(20580, dao.load().get(0).getSatelliteId());
        assertEquals("HST", model.getState().rows.get(0).cells.get(0));
        assertTrue(model.getState().rows.get(0).cells.get(1).endsWith("-05:00"));
        clock.now = Instant.ofEpochSecond(1700);
        controller.checkDue();
        controller.checkDue();
        assertEquals(1, notifications.size());
        assertTrue(notifications.get(0).contains("HST"));
        assertEquals("Notified", model.getState().rows.get(0).cells.get(4));
        controller.delete(model.getState().rows.get(0).id);
        assertTrue(model.getState().rows.isEmpty());
    }
}
