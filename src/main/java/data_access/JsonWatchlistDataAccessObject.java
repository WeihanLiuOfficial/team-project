package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.CelestialHazard;
import entity.WatchlistEntry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import use_case.watchlist.WatchlistDataAccessInterface;
import use_case.watchlist.WatchlistStorageException;

/**
 * Stores the watchlist in a versioned JSON file.
 *
 * <p>Each entry keeps the measured values of the close approach; KHI and threat level are
 * computed again from them when the file is read. Entities are rebuilt through their
 * constructors, so an invalid file is rejected rather than loaded. Saving writes a temporary
 * file first and then replaces the old one, so a failed save never damages the stored list.
 */
public final class JsonWatchlistDataAccessObject implements WatchlistDataAccessInterface {

    private static final int FILE_VERSION = 1;

    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Creates a watchlist stored in the given JSON file. The file and its folders are
     * created on the first save.
     *
     * @param file where the watchlist is stored
     */
    public JsonWatchlistDataAccessObject(Path file) {
        this.file = file.toAbsolutePath();
    }

    @Override
    public synchronized List<WatchlistEntry> loadAll() throws WatchlistStorageException {
        String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException exception) {
            return List.of();
        } catch (IOException exception) {
            throw new WatchlistStorageException("Cannot read the watchlist file.", exception);
        }
        try {
            return parse(json);
        } catch (RuntimeException exception) {
            // Gson, date parsing and entity validation all report bad data as runtime errors.
            throw new WatchlistStorageException("The watchlist file is corrupted.", exception);
        }
    }

    @Override
    public synchronized void saveAll(List<WatchlistEntry> entries)
            throws WatchlistStorageException {
        JsonArray array = new JsonArray();
        for (WatchlistEntry entry : entries) {
            array.add(toJson(entry));
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", FILE_VERSION);
        root.add("entries", array);

        Path temporary = null;
        try {
            Files.createDirectories(file.getParent());
            temporary = Files.createTempFile(file.getParent(), ".watchlist-", ".tmp");
            Files.writeString(temporary, gson.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new WatchlistStorageException("Cannot save the watchlist file.", exception);
        } finally {
            deleteQuietly(temporary);
        }
    }

    private static List<WatchlistEntry> parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (number(root, "version") != FILE_VERSION) {
            throw new IllegalArgumentException("Unsupported watchlist file version.");
        }
        JsonElement array = root.get("entries");
        if (array == null || !array.isJsonArray()) {
            throw new IllegalArgumentException("Missing entries list.");
        }
        List<WatchlistEntry> entries = new ArrayList<>();
        for (JsonElement element : array.getAsJsonArray()) {
            entries.add(fromJson(element.getAsJsonObject()));
        }
        return List.copyOf(entries);
    }

    private static JsonObject toJson(WatchlistEntry entry) {
        CelestialHazard hazard = entry.getHazard();
        JsonObject item = new JsonObject();
        item.addProperty("id", hazard.getId());
        item.addProperty("name", hazard.getName());
        item.addProperty("approachDate", hazard.getApproachDate().toString());
        item.addProperty("diameterMeters", hazard.getDiameterMeters());
        item.addProperty("velocityKmPerSecond", hazard.getVelocityKmPerSecond());
        item.addProperty("missDistanceLunar", hazard.getMissDistanceLunar());
        item.addProperty("potentiallyHazardous", hazard.isPotentiallyHazardous());
        item.addProperty("savedOn", entry.getSavedOn().toString());
        return item;
    }

    /** The stored diameter is already the average, so it is used as both minimum and maximum. */
    private static WatchlistEntry fromJson(JsonObject item) {
        double diameter = number(item, "diameterMeters");
        CelestialHazard hazard = new CelestialHazard(
                text(item, "id"),
                text(item, "name"),
                LocalDate.parse(text(item, "approachDate")),
                diameter,
                diameter,
                number(item, "velocityKmPerSecond"),
                number(item, "missDistanceLunar"),
                flag(item, "potentiallyHazardous"));
        return new WatchlistEntry(hazard, LocalDate.parse(text(item, "savedOn")));
    }

    private static String text(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Missing or invalid text field: " + field);
        }
        return value.getAsString();
    }

    private static double number(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Missing or invalid number field: " + field);
        }
        return value.getAsDouble();
    }

    private static boolean flag(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Missing or invalid flag field: " + field);
        }
        return value.getAsBoolean();
    }

    private static void deleteQuietly(Path temporary) {
        if (temporary == null) {
            return;
        }
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
            // Best-effort cleanup of the temporary file; the saved watchlist is not affected.
        }
    }
}
