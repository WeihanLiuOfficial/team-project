package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;
import use_case.manage_sessions.SessionDataAccessInterface;
import use_case.manage_sessions.SessionStorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Versioned JSON file persistence for {@link ObservationSession} records using Gson.
 *
 * <p>Reconstructs validated domain entities through constructors on read and writes updates
 * atomically via a temporary sibling file.
 */
public final class JsonSessionDataAccessObject implements SessionDataAccessInterface {

    private static final int SCHEMA_VERSION = 1;

    private final Path filePath;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Constructs a {@code JsonSessionDataAccessObject} backed by the given JSON file path.
     *
     * @param filePath non-null target JSON file path
     */
    public JsonSessionDataAccessObject(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "Session file path is required.")
                .toAbsolutePath();
    }

    @Override
    public synchronized List<ObservationSession> findAll() throws SessionStorageException {
        return List.copyOf(readSessionMap().values());
    }

    @Override
    public synchronized Optional<ObservationSession> findById(String sessionId)
            throws SessionStorageException {
        if (sessionId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(readSessionMap().get(sessionId));
    }

    @Override
    public synchronized void save(ObservationSession session) throws SessionStorageException {
        Objects.requireNonNull(session, "Observation session must not be null.");
        Map<String, ObservationSession> current = readSessionMap();
        current.put(session.getSessionId(), session);
        writeSessions(new ArrayList<>(current.values()));
    }

    @Override
    public synchronized boolean deleteById(String sessionId) throws SessionStorageException {
        if (sessionId == null) {
            return false;
        }
        Map<String, ObservationSession> current = readSessionMap();
        if (current.remove(sessionId) == null) {
            return false;
        }
        writeSessions(new ArrayList<>(current.values()));
        return true;
    }

    private Map<String, ObservationSession> readSessionMap() throws SessionStorageException {
        String content;
        try {
            content = Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (NoSuchFileException exception) {
            return new LinkedHashMap<>();
        } catch (IOException exception) {
            throw new SessionStorageException("Failed to read sessions file.", exception);
        }

        try {
            JsonElement parsed = JsonParser.parseString(content);
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("Sessions file root must be a JSON object.");
            }
            JsonObject root = parsed.getAsJsonObject();
            if (JsonEquipmentDataAccessObject.requireNumber(root, "version")
                    .intValueExact() != SCHEMA_VERSION) {
                throw new IllegalArgumentException("Unsupported sessions file version.");
            }
            JsonElement arrayElement = root.get("sessions");
            if (arrayElement == null || !arrayElement.isJsonArray()) {
                throw new IllegalArgumentException("Missing sessions array.");
            }

            Map<String, ObservationSession> result = new LinkedHashMap<>();
            Set<String> seenIds = new HashSet<>();
            for (JsonElement element : arrayElement.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException("Session entry must be a JSON object.");
                }
                ObservationSession session = sessionFromJson(element.getAsJsonObject());
                if (!seenIds.add(session.getSessionId())) {
                    throw new IllegalArgumentException(
                            "Duplicate session ID in storage: " + session.getSessionId());
                }
                result.put(session.getSessionId(), session);
            }
            return result;
        } catch (JsonParseException | IllegalStateException
                 | IllegalArgumentException | ArithmeticException exception) {
            throw new SessionStorageException("Corrupted sessions JSON file.", exception);
        }
    }

    private void writeSessions(List<ObservationSession> sessions) throws SessionStorageException {
        JsonObject root = new JsonObject();
        root.addProperty("version", SCHEMA_VERSION);
        JsonArray array = new JsonArray();
        for (ObservationSession session : sessions) {
            array.add(sessionToJson(session));
        }
        root.add("sessions", array);

        writeAtomically(gson.toJson(root) + System.lineSeparator());
    }

    private void writeAtomically(String payload) throws SessionStorageException {
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = Files.createTempFile(
                    parent != null ? parent : Path.of("."), "sessions-", ".tmp");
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
            throw new SessionStorageException("Failed to save sessions file.", exception);
        }
    }

    private static JsonObject sessionToJson(ObservationSession session) {
        JsonObject item = new JsonObject();
        item.addProperty("sessionId", session.getSessionId());
        item.addProperty("observationTimeEpochSecond",
                session.getObservationTime().getEpochSecond());
        item.addProperty("observerLatitude", session.getObserverLatitude());
        item.addProperty("observerLongitude", session.getObserverLongitude());
        item.add("equipment", JsonEquipmentDataAccessObject.toJsonObject(session.getEquipment()));
        item.addProperty("weatherSummary", session.getWeatherSummary());
        item.addProperty("offlineFallback", session.isOfflineFallback());

        JsonArray targetArray = new JsonArray();
        for (ObservationTarget target : session.getPlannedTargets()) {
            targetArray.add(targetToJson(target));
        }
        item.add("plannedTargets", targetArray);

        JsonArray reminderArray = new JsonArray();
        for (String reminderId : session.getLinkedReminderIds()) {
            reminderArray.add(reminderId);
        }
        item.add("linkedReminderIds", reminderArray);
        return item;
    }

    private static ObservationSession sessionFromJson(JsonObject item) {
        final String sessionId = JsonEquipmentDataAccessObject.requireString(item, "sessionId");
        final long epochSecond = JsonEquipmentDataAccessObject
                .requireNumber(item, "observationTimeEpochSecond").longValueExact();
        final double latitude = JsonEquipmentDataAccessObject
                .requireNumber(item, "observerLatitude").doubleValue();
        final double longitude = JsonEquipmentDataAccessObject
                .requireNumber(item, "observerLongitude").doubleValue();

        JsonElement equipmentElement = item.get("equipment");
        if (equipmentElement == null || !equipmentElement.isJsonObject()) {
            throw new IllegalArgumentException("Missing or invalid equipment object.");
        }
        final TelescopeEquipment equipment =
                JsonEquipmentDataAccessObject.fromJsonObject(equipmentElement.getAsJsonObject());

        final String weatherSummary =
                JsonEquipmentDataAccessObject.requireString(item, "weatherSummary");
        final boolean offlineFallback = requireBoolean(item, "offlineFallback");

        JsonElement targetsElement = item.get("plannedTargets");
        if (targetsElement == null || !targetsElement.isJsonArray()) {
            throw new IllegalArgumentException("Missing or invalid plannedTargets array.");
        }
        List<ObservationTarget> targets = new ArrayList<>();
        for (JsonElement targetElement : targetsElement.getAsJsonArray()) {
            if (!targetElement.isJsonObject()) {
                throw new IllegalArgumentException("Planned target must be a JSON object.");
            }
            targets.add(targetFromJson(targetElement.getAsJsonObject()));
        }

        List<String> reminderIds = new ArrayList<>();
        JsonElement remindersElement = item.get("linkedReminderIds");
        if (remindersElement != null) {
            if (!remindersElement.isJsonArray()) {
                throw new IllegalArgumentException("linkedReminderIds must be a JSON array.");
            }
            for (JsonElement reminderElement : remindersElement.getAsJsonArray()) {
                if (!reminderElement.isJsonPrimitive()
                        || !reminderElement.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("Linked reminder ID must be a string.");
                }
                reminderIds.add(reminderElement.getAsString());
            }
        }

        return new ObservationSession(
                sessionId,
                Instant.ofEpochSecond(epochSecond),
                latitude,
                longitude,
                equipment,
                weatherSummary,
                offlineFallback,
                targets,
                reminderIds);
    }

    private static JsonObject targetToJson(ObservationTarget target) {
        JsonObject item = new JsonObject();
        item.addProperty("targetId", target.getTargetId());
        item.addProperty("name", target.getName());
        item.addProperty("objectType", target.getObjectType());
        item.addProperty("rightAscensionHours", target.getRightAscensionHours());
        item.addProperty("declinationDeg", target.getDeclinationDeg());
        item.addProperty("apparentMagnitude", target.getApparentMagnitude());
        item.addProperty("angularSizeArcsec", target.getAngularSizeArcsec());
        if (target.getEvaluation().isPresent()) {
            TargetEvaluation evaluation = target.getEvaluation().get();
            JsonObject evalJson = new JsonObject();
            evalJson.addProperty("altitudeDeg", evaluation.getAltitudeDeg());
            evalJson.addProperty("visibilityStatus", evaluation.getVisibilityStatus().name());
            evalJson.addProperty("fitsInFov", evaluation.isFitsInFov());
            evalJson.addProperty("viewingScore", evaluation.getViewingScore());
            item.add("evaluation", evalJson);
        }
        return item;
    }

    private static ObservationTarget targetFromJson(JsonObject item) {
        ObservationTarget target = new ObservationTarget(
                JsonEquipmentDataAccessObject.requireString(item, "targetId"),
                JsonEquipmentDataAccessObject.requireString(item, "name"),
                JsonEquipmentDataAccessObject.requireString(item, "objectType"),
                JsonEquipmentDataAccessObject.requireNumber(item, "rightAscensionHours")
                        .doubleValue(),
                JsonEquipmentDataAccessObject.requireNumber(item, "declinationDeg").doubleValue(),
                JsonEquipmentDataAccessObject.requireNumber(item, "apparentMagnitude")
                        .doubleValue(),
                JsonEquipmentDataAccessObject.requireNumber(item, "angularSizeArcsec")
                        .doubleValue());

        JsonElement evalElement = item.get("evaluation");
        if (evalElement != null && !evalElement.isJsonNull()) {
            if (!evalElement.isJsonObject()) {
                throw new IllegalArgumentException("Target evaluation must be a JSON object.");
            }
            JsonObject evalObj = evalElement.getAsJsonObject();
            TargetEvaluation evaluation = new TargetEvaluation(
                    JsonEquipmentDataAccessObject.requireNumber(evalObj, "altitudeDeg")
                            .doubleValue(),
                    VisibilityStatus.valueOf(
                            JsonEquipmentDataAccessObject.requireString(
                                    evalObj, "visibilityStatus")),
                    requireBoolean(evalObj, "fitsInFov"),
                    JsonEquipmentDataAccessObject.requireNumber(evalObj, "viewingScore")
                            .doubleValue());
            target = target.withEvaluation(evaluation);
        }
        return target;
    }

    private static boolean requireBoolean(JsonObject object, String fieldName) {
        JsonElement value = object.get(fieldName);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Missing or invalid boolean field: " + fieldName);
        }
        return value.getAsBoolean();
    }
}
