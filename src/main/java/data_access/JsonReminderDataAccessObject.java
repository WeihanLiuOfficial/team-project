package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.ObservationReminder;
import use_case.add_reminder.ReminderDataAccessInterface;
import use_case.add_reminder.ReminderStorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Versioned JSON storage. Reconstructs validated entities rather than bypassing constructors. */
public final class JsonReminderDataAccessObject implements ReminderDataAccessInterface {
    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /** Creates reminder storage using the absolute path of the supplied JSON file. */
    public JsonReminderDataAccessObject(Path file) {
        this.file = file.toAbsolutePath();
    }

    @Override
    public synchronized List<ObservationReminder> load() throws ReminderStorageException {
        try {
            String json;
            try {
                json = Files.readString(file, StandardCharsets.UTF_8);
            } catch (NoSuchFileException exception) {
                return List.of();
            }
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (number(root, "version").intValueExact() != 1) {
                throw new IllegalArgumentException("Unsupported reminder file version.");
            }
            JsonArray array = root.getAsJsonArray("reminders");
            if (array == null) {
                throw new IllegalArgumentException("Missing reminders array.");
            }
            List<ObservationReminder> result = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            for (JsonElement element : array) {
                JsonObject item = element.getAsJsonObject();
                ObservationReminder reminder = new ObservationReminder(
                        text(item, "id"), number(item, "satelliteId").intValueExact(),
                        text(item, "satelliteName"), number(item, "startTime").longValueExact(),
                        number(item, "endTime").longValueExact(),
                        number(item, "latitude").doubleValue(),
                        number(item, "longitude").doubleValue(),
                        number(item, "altitudeMeters").doubleValue(),
                        number(item, "leadMinutes").intValueExact(), bool(item, "notified"));
                if (!ids.add(reminder.getId())) {
                    throw new IllegalArgumentException("Duplicate reminder ID.");
                }
                result.add(reminder);
            }
            return List.copyOf(result);
        } catch (IOException | RuntimeException exception) {
            throw new ReminderStorageException("Cannot read reminder file.", exception);
        }
    }

    @Override
    public synchronized void save(List<ObservationReminder> reminders)
            throws ReminderStorageException {
        Path temporary = null;
        try {
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonArray array = new JsonArray();
            for (ObservationReminder reminder : reminders) {
                JsonObject item = new JsonObject();
                item.addProperty("id", reminder.getId());
                item.addProperty("satelliteId", reminder.getSatelliteId());
                item.addProperty("satelliteName", reminder.getSatelliteName());
                item.addProperty("startTime", reminder.getStartTime());
                item.addProperty("endTime", reminder.getEndTime());
                item.addProperty("latitude", reminder.getLatitude());
                item.addProperty("longitude", reminder.getLongitude());
                item.addProperty("altitudeMeters", reminder.getAltitudeMeters());
                item.addProperty("leadMinutes", reminder.getLeadMinutes());
                item.addProperty("notified", reminder.isNotified());
                array.add(item);
            }
            root.add("reminders", array);
            Files.createDirectories(file.getParent());
            temporary = Files.createTempFile(file.getParent(), ".reminders-", ".tmp");
            Files.writeString(temporary, gson.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException exception) {
            throw new ReminderStorageException("Cannot save reminder file.", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // Best-effort cleanup; never remove the last saved reminder file.
                }
            }
        }
    }

    private java.math.BigDecimal number(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Invalid numeric field: " + field);
        }
        return value.getAsBigDecimal();
    }

    private String text(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Invalid text field: " + field);
        }
        return value.getAsString();
    }

    private boolean bool(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Invalid boolean field: " + field);
        }
        return value.getAsBoolean();
    }
}
