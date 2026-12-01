package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entity.TelescopeEquipment;
import use_case.manage_equipment.EquipmentDataAccessInterface;
import use_case.manage_equipment.EquipmentStorageException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Versioned JSON file persistence for {@link TelescopeEquipment} profiles using Gson.
 *
 * <p>Reconstructs validated domain entities through constructors on read and writes updates
 * atomically via a temporary sibling file.
 */
public final class JsonEquipmentDataAccessObject implements EquipmentDataAccessInterface {

    private static final int SCHEMA_VERSION = 1;

    private final Path filePath;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Constructs a {@code JsonEquipmentDataAccessObject} backed by the given JSON file path.
     *
     * @param filePath non-null target JSON file path
     */
    public JsonEquipmentDataAccessObject(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "Equipment file path is required.")
                .toAbsolutePath();
    }

    @Override
    public synchronized List<TelescopeEquipment> findAll() throws EquipmentStorageException {
        return List.copyOf(readProfileMap().values());
    }

    @Override
    public synchronized Optional<TelescopeEquipment> findById(String equipmentId)
            throws EquipmentStorageException {
        if (equipmentId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(readProfileMap().get(equipmentId));
    }

    @Override
    public synchronized void save(TelescopeEquipment equipment) throws EquipmentStorageException {
        Objects.requireNonNull(equipment, "Telescope equipment must not be null.");
        Map<String, TelescopeEquipment> current = readProfileMap();
        current.put(equipment.getId(), equipment);
        writeProfiles(new ArrayList<>(current.values()));
    }

    @Override
    public synchronized boolean deleteById(String equipmentId) throws EquipmentStorageException {
        if (equipmentId == null) {
            return false;
        }
        Map<String, TelescopeEquipment> current = readProfileMap();
        if (current.remove(equipmentId) == null) {
            return false;
        }
        writeProfiles(new ArrayList<>(current.values()));
        return true;
    }

    private Map<String, TelescopeEquipment> readProfileMap() throws EquipmentStorageException {
        String content;
        try {
            content = Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (NoSuchFileException exception) {
            return new LinkedHashMap<>();
        } catch (IOException exception) {
            throw new EquipmentStorageException("Failed to read equipment file.", exception);
        }

        try {
            JsonElement parsed = JsonParser.parseString(content);
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("Equipment file root must be a JSON object.");
            }
            JsonObject root = parsed.getAsJsonObject();
            if (requireNumber(root, "version").intValueExact() != SCHEMA_VERSION) {
                throw new IllegalArgumentException("Unsupported equipment file version.");
            }
            JsonElement arrayElement = root.get("equipment");
            if (arrayElement == null || !arrayElement.isJsonArray()) {
                throw new IllegalArgumentException("Missing equipment array.");
            }

            Map<String, TelescopeEquipment> result = new LinkedHashMap<>();
            Set<String> seenIds = new HashSet<>();
            for (JsonElement element : arrayElement.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException("Equipment entry must be a JSON object.");
                }
                TelescopeEquipment equipment = fromJsonObject(element.getAsJsonObject());
                if (!seenIds.add(equipment.getId())) {
                    throw new IllegalArgumentException(
                            "Duplicate equipment ID in storage: " + equipment.getId());
                }
                result.put(equipment.getId(), equipment);
            }
            return result;
        } catch (JsonParseException | IllegalStateException
                 | IllegalArgumentException | ArithmeticException exception) {
            throw new EquipmentStorageException("Corrupted equipment JSON file.", exception);
        }
    }

    private void writeProfiles(List<TelescopeEquipment> profiles) throws EquipmentStorageException {
        JsonObject root = new JsonObject();
        root.addProperty("version", SCHEMA_VERSION);
        JsonArray array = new JsonArray();
        for (TelescopeEquipment equipment : profiles) {
            array.add(toJsonObject(equipment));
        }
        root.add("equipment", array);

        writeAtomically(gson.toJson(root) + System.lineSeparator());
    }

    private void writeAtomically(String payload) throws EquipmentStorageException {
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = Files.createTempFile(
                    parent != null ? parent : Path.of("."), "equipment-", ".tmp");
            try {
                Files.writeString(tempFile, payload, StandardCharsets.UTF_8);
                try {
                    Files.move(tempFile, filePath,
                            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(tempFile);
            }
        } catch (IOException exception) {
            throw new EquipmentStorageException("Failed to save equipment file.", exception);
        }
    }

    static JsonObject toJsonObject(TelescopeEquipment equipment) {
        JsonObject item = new JsonObject();
        item.addProperty("id", equipment.getId());
        item.addProperty("name", equipment.getName());
        item.addProperty("apertureMm", equipment.getApertureMm());
        item.addProperty("focalLengthMm", equipment.getFocalLengthMm());
        item.addProperty("eyepieceFocalLengthMm", equipment.getEyepieceFocalLengthMm());
        item.addProperty("eyepieceAfovDeg", equipment.getEyepieceAfovDeg());
        return item;
    }

    static TelescopeEquipment fromJsonObject(JsonObject item) {
        return new TelescopeEquipment(
                requireString(item, "id"),
                requireString(item, "name"),
                requireNumber(item, "apertureMm").doubleValue(),
                requireNumber(item, "focalLengthMm").doubleValue(),
                requireNumber(item, "eyepieceFocalLengthMm").doubleValue(),
                requireNumber(item, "eyepieceAfovDeg").doubleValue());
    }

    static String requireString(JsonObject object, String fieldName) {
        JsonElement value = object.get(fieldName);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Missing or invalid string field: " + fieldName);
        }
        return value.getAsString();
    }

    static BigDecimal requireNumber(JsonObject object, String fieldName) {
        JsonElement value = object.get(fieldName);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Missing or invalid numeric field: " + fieldName);
        }
        return value.getAsBigDecimal();
    }
}
