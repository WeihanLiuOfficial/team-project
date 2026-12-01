package data_access;

import entity.TelescopeEquipment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.manage_equipment.EquipmentStorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentDataAccessObjectTest {

    private static final TelescopeEquipment DOBSONIAN =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0, 52.0);
    private static final TelescopeEquipment REFRACTOR =
            new TelescopeEquipment("eq-100", "100mm Refractor", 100.0, 1000.0, 25.0, 68.0);

    @Test
    void inMemoryDaoSupportsCrudSafely() {
        InMemoryEquipmentDataAccessObject dao = new InMemoryEquipmentDataAccessObject();

        assertTrue(dao.findAll().isEmpty());
        assertTrue(dao.findById(null).isEmpty());
        assertFalse(dao.deleteById(null));

        dao.save(DOBSONIAN);
        dao.save(REFRACTOR);
        assertEquals(List.of(DOBSONIAN, REFRACTOR), dao.findAll());
        assertEquals(Optional.of(DOBSONIAN), dao.findById("eq-200"));

        assertTrue(dao.deleteById("eq-200"));
        assertFalse(dao.deleteById("eq-200"));
        assertEquals(List.of(REFRACTOR), dao.findAll());
    }

    @Test
    void jsonDaoPersistsReloadsUpdatesAndDeletesProfiles(@TempDir Path tempDir)
            throws EquipmentStorageException {
        Path file = tempDir.resolve("nested").resolve("equipment.json");
        JsonEquipmentDataAccessObject dao = new JsonEquipmentDataAccessObject(file);

        assertTrue(dao.findAll().isEmpty());
        assertTrue(dao.findById(null).isEmpty());
        assertFalse(dao.deleteById(null));

        dao.save(DOBSONIAN);
        dao.save(REFRACTOR);

        JsonEquipmentDataAccessObject reloaded = new JsonEquipmentDataAccessObject(file);
        assertEquals(List.of(DOBSONIAN, REFRACTOR), reloaded.findAll());
        assertEquals(Optional.of(REFRACTOR), reloaded.findById("eq-100"));

        TelescopeEquipment updatedDob =
                new TelescopeEquipment("eq-200", "Upgraded Dob", 250.0, 1250.0, 20.0, 60.0);
        reloaded.save(updatedDob);
        assertEquals(Optional.of(updatedDob), reloaded.findById("eq-200"));

        assertTrue(reloaded.deleteById("eq-100"));
        assertFalse(reloaded.deleteById("eq-100"));
        assertEquals(List.of(updatedDob), reloaded.findAll());
    }

    @Test
    void jsonDaoRejectsCorruptedWrongVersionAndDuplicateIds(@TempDir Path tempDir)
            throws IOException {
        Path badVersion = tempDir.resolve("bad_version.json");
        Files.writeString(badVersion, "{\"version\":2,\"equipment\":[]}", StandardCharsets.UTF_8);
        assertThrows(EquipmentStorageException.class,
                () -> new JsonEquipmentDataAccessObject(badVersion).findAll());

        Path badJson = tempDir.resolve("corrupted.json");
        Files.writeString(badJson, "{not-valid-json", StandardCharsets.UTF_8);
        assertThrows(EquipmentStorageException.class,
                () -> new JsonEquipmentDataAccessObject(badJson).findAll());

        Path duplicateIds = tempDir.resolve("dup.json");
        String dupJson = "{\"version\":1,\"equipment\":["
                + "{\"id\":\"eq-1\",\"name\":\"A\",\"apertureMm\":100,"
                + "\"focalLengthMm\":1000,\"eyepieceFocalLengthMm\":25,\"eyepieceAfovDeg\":52},"
                + "{\"id\":\"eq-1\",\"name\":\"B\",\"apertureMm\":200,"
                + "\"focalLengthMm\":1200,\"eyepieceFocalLengthMm\":25,\"eyepieceAfovDeg\":52}"
                + "]}";
        Files.writeString(duplicateIds, dupJson, StandardCharsets.UTF_8);
        assertThrows(EquipmentStorageException.class,
                () -> new JsonEquipmentDataAccessObject(duplicateIds).findAll());

        Path invalidValue = tempDir.resolve("bad_value.json");
        String badAperture = "{\"version\":1,\"equipment\":["
                + "{\"id\":\"eq-1\",\"name\":\"A\",\"apertureMm\":-5,"
                + "\"focalLengthMm\":1000,\"eyepieceFocalLengthMm\":25,\"eyepieceAfovDeg\":52}"
                + "]}";
        Files.writeString(invalidValue, badAperture, StandardCharsets.UTF_8);
        assertThrows(EquipmentStorageException.class,
                () -> new JsonEquipmentDataAccessObject(invalidValue).findAll());
    }
}
