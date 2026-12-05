package data_access;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.manage_sessions.SessionStorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionDataAccessObjectTest {

    private static final TelescopeEquipment DOBSONIAN =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0, 52.0);

    private static final ObservationTarget M31_EVALUATED = new ObservationTarget(
            "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0)
            .withEvaluation(new TargetEvaluation(63.23, VisibilityStatus.RESOLVABLE, false, 78.10));

    private static final ObservationTarget M57_UNEVALUATED = new ObservationTarget(
            "M57", "Ring Nebula", "Planetary Nebula", 18.8931, 33.03, 8.80, 86.0);

    private static final ObservationSession SESSION_ONE = new ObservationSession(
            "sess-1",
            Instant.parse("2026-10-15T02:00:00Z"),
            43.65,
            -79.38,
            DOBSONIAN,
            "Clear skies (cloud 1/9, seeing 1/8, transparency 1/8)",
            false,
            List.of(M31_EVALUATED, M57_UNEVALUATED),
            List.of("rem-iss-1", "rem-hst-2"));

    private static final ObservationSession SESSION_TWO = new ObservationSession(
            "sess-2",
            Instant.parse("2026-10-16T03:00:00Z"),
            43.65,
            -79.38,
            DOBSONIAN,
            "Weather service unavailable - showing optical-only plan.",
            true,
            List.of());

    @Test
    void inMemoryDaoSupportsCrudSafely() {
        InMemorySessionDataAccessObject dao = new InMemorySessionDataAccessObject();

        assertTrue(dao.findAll().isEmpty());
        assertTrue(dao.findById(null).isEmpty());
        assertFalse(dao.deleteById(null));

        dao.save(SESSION_ONE);
        dao.save(SESSION_TWO);
        assertEquals(List.of(SESSION_ONE, SESSION_TWO), dao.findAll());
        assertEquals(Optional.of(SESSION_ONE), dao.findById("sess-1"));

        assertTrue(dao.deleteById("sess-1"));
        assertFalse(dao.deleteById("sess-1"));
        assertEquals(List.of(SESSION_TWO), dao.findAll());
    }

    @Test
    void jsonDaoRoundTripsFullSessionsIncludingEvaluationsAndLinkedReminders(
            @TempDir Path tempDir) throws SessionStorageException {
        Path file = tempDir.resolve("nested").resolve("sessions.json");
        JsonSessionDataAccessObject dao = new JsonSessionDataAccessObject(file);

        assertTrue(dao.findAll().isEmpty());
        assertTrue(dao.findById(null).isEmpty());
        assertFalse(dao.deleteById(null));

        dao.save(SESSION_ONE);
        dao.save(SESSION_TWO);

        JsonSessionDataAccessObject reloaded = new JsonSessionDataAccessObject(file);
        assertEquals(List.of(SESSION_ONE, SESSION_TWO), reloaded.findAll());
        assertEquals(Optional.of(SESSION_ONE), reloaded.findById("sess-1"));

        ObservationSession linkedUpdate = SESSION_TWO.withLinkedReminderId("rem-9");
        reloaded.save(linkedUpdate);
        assertEquals(Optional.of(linkedUpdate), reloaded.findById("sess-2"));

        assertTrue(reloaded.deleteById("sess-1"));
        assertFalse(reloaded.deleteById("sess-1"));
        assertEquals(List.of(linkedUpdate), reloaded.findAll());
    }

    @Test
    void jsonDaoRejectsCorruptedWrongVersionAndInvalidEntries(@TempDir Path tempDir)
            throws IOException {
        Path badVersion = tempDir.resolve("bad_version.json");
        Files.writeString(badVersion, "{\"version\":99,\"sessions\":[]}", StandardCharsets.UTF_8);
        assertThrows(SessionStorageException.class,
                () -> new JsonSessionDataAccessObject(badVersion).findAll());

        Path corrupted = tempDir.resolve("corrupted.json");
        Files.writeString(corrupted, "not json at all", StandardCharsets.UTF_8);
        assertThrows(SessionStorageException.class,
                () -> new JsonSessionDataAccessObject(corrupted).findAll());

        Path missingArray = tempDir.resolve("missing_array.json");
        Files.writeString(missingArray, "{\"version\":1}", StandardCharsets.UTF_8);
        assertThrows(SessionStorageException.class,
                () -> new JsonSessionDataAccessObject(missingArray).findAll());
    }
}
