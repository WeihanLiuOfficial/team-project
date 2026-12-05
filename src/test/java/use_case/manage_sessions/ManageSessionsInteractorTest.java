package use_case.manage_sessions;

import entity.ObservationSession;
import entity.TelescopeEquipment;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManageSessionsInteractorTest {

    private static final TelescopeEquipment SCOPE =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0);

    private static ObservationSession buildSession(String sessionId, String isoTime) {
        return new ObservationSession(
                sessionId,
                Instant.parse(isoTime),
                43.65,
                -79.38,
                SCOPE,
                "Clear skies",
                false,
                List.of());
    }

    @Test
    void savesAndSortsSessionsNewestFirst() {
        FakeSessionDao dao = new FakeSessionDao();
        RecordingPresenter presenter = new RecordingPresenter();
        ManageSessionsInteractor interactor = new ManageSessionsInteractor(dao, presenter);

        ObservationSession older = buildSession("sess-1", "2026-10-14T02:00:00Z");
        ObservationSession newer = buildSession("sess-2", "2026-10-15T02:00:00Z");

        interactor.save(older);
        assertNull(presenter.errorMessage);
        assertEquals(Optional.of(older), presenter.outputData.getSelectedSession());
        assertEquals("Observation session saved.", presenter.outputData.getMessage());

        interactor.save(newer);
        assertEquals(List.of(newer, older), presenter.outputData.getSessions());
        assertEquals(Optional.of(newer), presenter.outputData.getSelectedSession());
    }

    @Test
    void rejectsNullSessionOnSave() {
        FakeSessionDao dao = new FakeSessionDao();
        RecordingPresenter presenter = new RecordingPresenter();
        ManageSessionsInteractor interactor = new ManageSessionsInteractor(dao, presenter);

        interactor.save(null);
        assertNotNull(presenter.errorMessage);
        assertNull(presenter.outputData);
        assertTrue(dao.storage.isEmpty());
    }

    @Test
    void loadsEmptyAndPopulatedSessions() {
        FakeSessionDao dao = new FakeSessionDao();
        RecordingPresenter presenter = new RecordingPresenter();
        ManageSessionsInteractor interactor = new ManageSessionsInteractor(dao, presenter);

        interactor.loadAll();
        assertTrue(presenter.outputData.getSessions().isEmpty());
        assertTrue(presenter.outputData.getSelectedSession().isEmpty());
        assertTrue(presenter.outputData.getMessage().contains("No saved observation sessions"));

        ObservationSession session = buildSession("sess-1", "2026-10-15T02:00:00Z");
        dao.storage.put(session.getSessionId(), session);

        interactor.loadAll();
        assertEquals(List.of(session), presenter.outputData.getSessions());
        assertEquals(Optional.of(session), presenter.outputData.getSelectedSession());
    }

    @Test
    void selectsExistingSessionAndRejectsBlankOrMissingId() {
        FakeSessionDao dao = new FakeSessionDao();
        ObservationSession first = buildSession("sess-1", "2026-10-14T02:00:00Z");
        ObservationSession second = buildSession("sess-2", "2026-10-15T02:00:00Z");
        dao.storage.put(first.getSessionId(), first);
        dao.storage.put(second.getSessionId(), second);

        RecordingPresenter presenter = new RecordingPresenter();
        ManageSessionsInteractor interactor = new ManageSessionsInteractor(dao, presenter);

        interactor.select(null);
        assertNotNull(presenter.errorMessage);

        interactor.select("   ");
        assertNotNull(presenter.errorMessage);

        interactor.select("unknown");
        assertTrue(presenter.errorMessage.contains("not found"));

        interactor.select(" sess-1 ");
        assertNull(presenter.errorMessage);
        assertEquals(Optional.of(first), presenter.outputData.getSelectedSession());
        assertEquals(List.of(second, first), presenter.outputData.getSessions());
    }

    @Test
    void deletesExistingSessionAndHandlesBlankOrMissingId() {
        FakeSessionDao dao = new FakeSessionDao();
        ObservationSession first = buildSession("sess-1", "2026-10-14T02:00:00Z");
        ObservationSession second = buildSession("sess-2", "2026-10-15T02:00:00Z");
        dao.storage.put(first.getSessionId(), first);
        dao.storage.put(second.getSessionId(), second);

        RecordingPresenter presenter = new RecordingPresenter();
        ManageSessionsInteractor interactor = new ManageSessionsInteractor(dao, presenter);

        interactor.delete(null);
        assertNotNull(presenter.errorMessage);

        interactor.delete("  ");
        assertNotNull(presenter.errorMessage);

        interactor.delete("unknown");
        assertTrue(presenter.errorMessage.contains("not found"));

        interactor.delete(" sess-2 ");
        assertNull(presenter.errorMessage);
        assertEquals(List.of(first), presenter.outputData.getSessions());
        assertEquals(Optional.of(first), presenter.outputData.getSelectedSession());

        interactor.delete("sess-1");
        assertTrue(presenter.outputData.getSessions().isEmpty());
        assertTrue(presenter.outputData.getSelectedSession().isEmpty());
    }

    @Test
    void reportsStorageFailuresGracefully() {
        FakeSessionDao failingDao = new FakeSessionDao();
        failingDao.failWithCause = true;
        RecordingPresenter presenter = new RecordingPresenter();
        ManageSessionsInteractor interactor = new ManageSessionsInteractor(failingDao, presenter);

        interactor.save(buildSession("sess-1", "2026-10-15T02:00:00Z"));
        assertTrue(presenter.errorMessage.contains("Could not save"));

        failingDao.failWithCause = false;
        failingDao.failWithMessageOnly = true;
        interactor.loadAll();
        assertTrue(presenter.errorMessage.contains("Could not read"));

        interactor.select("sess-1");
        assertTrue(presenter.errorMessage.contains("Could not read"));

        interactor.delete("sess-1");
        assertTrue(presenter.errorMessage.contains("Could not delete"));
    }

    private static final class FakeSessionDao implements SessionDataAccessInterface {

        private final Map<String, ObservationSession> storage = new LinkedHashMap<>();
        private boolean failWithMessageOnly;
        private boolean failWithCause;

        @Override
        public List<ObservationSession> findAll() throws SessionStorageException {
            checkFailure();
            return new ArrayList<>(storage.values());
        }

        @Override
        public Optional<ObservationSession> findById(String sessionId)
                throws SessionStorageException {
            checkFailure();
            return Optional.ofNullable(storage.get(sessionId));
        }

        @Override
        public void save(ObservationSession session) throws SessionStorageException {
            checkFailure();
            storage.put(session.getSessionId(), session);
        }

        @Override
        public boolean deleteById(String sessionId) throws SessionStorageException {
            checkFailure();
            return storage.remove(sessionId) != null;
        }

        private void checkFailure() throws SessionStorageException {
            if (failWithCause) {
                throw new SessionStorageException("Write failed", new RuntimeException("IO"));
            }
            if (failWithMessageOnly) {
                throw new SessionStorageException("Corrupted sessions file");
            }
        }
    }

    private static final class RecordingPresenter implements ManageSessionsOutputBoundary {

        private ManageSessionsOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(ManageSessionsOutputData outputData) {
            this.outputData = outputData;
            this.errorMessage = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
            this.outputData = null;
        }
    }
}
