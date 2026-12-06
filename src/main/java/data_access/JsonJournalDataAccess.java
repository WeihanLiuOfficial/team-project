package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;

import entity.JournalEntry;
import entity.MissionObservation;
import entity.ResearchAnnotation;

import use_case.mars_journal.JournalDataAccess;
import use_case.mars_journal.JournalException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON persistence that validates loaded records and replaces files only after a complete write.
 */
public final class JsonJournalDataAccess implements JournalDataAccess {
    private final Path file;
    private final Gson gson =
            new GsonBuilder().setStrictness(Strictness.STRICT).setPrettyPrinting().create();

    /** Creates a journal store at the supplied path, resolved to an absolute location. */
    public JsonJournalDataAccess(Path file) {
        this.file = file.toAbsolutePath();
    }

    @Override
    public synchronized List<JournalEntry> load() throws JournalException {
        if (Files.notExists(file)) {
            return List.of();
        }
        try {
            JsonObject root = gson.fromJson(Files.readString(file), JsonObject.class);
            if (requireInteger(root.get("version")) != 1) {
                throw new IllegalArgumentException("Unsupported journal version.");
            }
            Map<String, JournalEntry> entries = new LinkedHashMap<>();
            for (JsonElement value : root.getAsJsonArray("entries")) {
                JsonObject row = value.getAsJsonObject();
                String id = requireString(row.get("photoId"));
                MissionObservation photo =
                        new MissionObservation(
                                id,
                                requireInteger(row.get("sol")),
                                requireString(row.get("camera")),
                                Instant.parse(requireString(row.get("dateTaken"))),
                                requireString(row.get("imageUrl")));
                List<String> tags = new ArrayList<>();
                for (JsonElement tag : row.getAsJsonArray("tags")) {
                    tags.add(requireString(tag));
                }
                ResearchAnnotation annotation =
                        new ResearchAnnotation(id, requireString(row.get("notes")), tags);
                if (entries.putIfAbsent(photo.getPhotoId(), new JournalEntry(photo, annotation))
                        != null) {
                    throw new IllegalArgumentException("Duplicate photo ID.");
                }
            }
            return List.copyOf(entries.values());
        } catch (IOException | RuntimeException exception) {
            throw new JournalException(
                    "Cannot read the journal at " + file + ". Existing data has not been changed.",
                    exception);
        }
    }

    private static String requireString(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected a JSON string.");
        }
        return value.getAsString();
    }

    private static int requireInteger(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected a JSON integer.");
        }
        return value.getAsBigDecimal().intValueExact();
    }

    @Override
    public synchronized void save(JournalEntry entry) throws JournalException {
        Map<String, JournalEntry> entries = new LinkedHashMap<>();
        for (JournalEntry saved : load()) {
            entries.put(saved.getPhoto().getPhotoId(), saved);
        }
        entries.put(entry.getPhoto().getPhotoId(), entry);
        JsonArray rows = new JsonArray();
        for (JournalEntry saved : entries.values()) {
            MissionObservation photo = saved.getPhoto();
            JsonObject row = new JsonObject();
            row.addProperty("photoId", photo.getPhotoId());
            row.addProperty("sol", photo.getSol());
            row.addProperty("camera", photo.getCamera());
            row.addProperty("dateTaken", photo.getDateTaken().toString());
            row.addProperty("imageUrl", photo.getImageUrl());
            row.addProperty("notes", saved.getAnnotation().getNotes());
            row.add("tags", gson.toJsonTree(saved.getAnnotation().getTags()));
            rows.add(row);
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("entries", rows);
        Path temporary = null;
        try {
            Files.createDirectories(file.getParent());
            temporary = Files.createTempFile(file.getParent(), "journal-", ".tmp");
            Files.writeString(temporary, gson.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(
                        temporary,
                        file,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new JournalException(
                    "Unable to save the journal. Check folder permissions.", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    /* The saved file is independent of temp cleanup. */
                }
            }
        }
    }
}
