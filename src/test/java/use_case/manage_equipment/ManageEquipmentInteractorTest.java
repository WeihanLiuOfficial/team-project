package use_case.manage_equipment;

import entity.TelescopeEquipment;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManageEquipmentInteractorTest {

    @Test
    void savesNewAndUpdatedProfilesSortedByName() {
        FakeEquipmentDao dao = new FakeEquipmentDao();
        RecordingPresenter presenter = new RecordingPresenter();
        ManageEquipmentInteractor interactor = new ManageEquipmentInteractor(dao, presenter);

        interactor.save(new ManageEquipmentInputData("Zeta Scope", 200.0, 1200.0, 25.0));
        assertNotNull(presenter.outputData);
        assertNull(presenter.errorMessage);
        TelescopeEquipment created = presenter.outputData.getSelectedEquipment().get();
        assertFalse(created.getId().isBlank());
        assertEquals(TelescopeEquipment.DEFAULT_EYEPIECE_AFOV_DEG, created.getEyepieceAfovDeg());

        interactor.save(new ManageEquipmentInputData("   ", "Alpha Scope", 100.0, 1000.0, 25.0, 68.0));
        assertEquals(2, presenter.outputData.getProfiles().size());
        assertEquals("Alpha Scope", presenter.outputData.getProfiles().get(0).getName());
        assertEquals("Zeta Scope", presenter.outputData.getProfiles().get(1).getName());

        interactor.save(new ManageEquipmentInputData(
                created.getId(), "Zeta Upgraded", 250.0, 1250.0, 25.0, 60.0));
        assertEquals(2, presenter.outputData.getProfiles().size());
        assertEquals("Zeta Upgraded",
                presenter.outputData.getSelectedEquipment().get().getName());
        assertTrue(presenter.outputData.getMessage().contains("Zeta Upgraded"));
    }

    @Test
    void rejectsNullAndInvalidEquipmentInputsWithoutWriting() {
        FakeEquipmentDao dao = new FakeEquipmentDao();
        RecordingPresenter presenter = new RecordingPresenter();
        ManageEquipmentInteractor interactor = new ManageEquipmentInteractor(dao, presenter);

        interactor.save(null);
        assertNotNull(presenter.errorMessage);
        assertNull(presenter.outputData);

        interactor.save(new ManageEquipmentInputData("Bad Scope", -10.0, 1000.0, 25.0));
        assertNotNull(presenter.errorMessage);
        assertTrue(dao.storage.isEmpty());
    }

    @Test
    void loadsEmptyAndPopulatedEquipmentLists() {
        FakeEquipmentDao dao = new FakeEquipmentDao();
        RecordingPresenter presenter = new RecordingPresenter();
        ManageEquipmentInteractor interactor = new ManageEquipmentInteractor(dao, presenter);

        interactor.loadAll();
        assertTrue(presenter.outputData.getProfiles().isEmpty());
        assertTrue(presenter.outputData.getSelectedEquipment().isEmpty());
        assertTrue(presenter.outputData.getMessage().contains("Add a telescope profile"));

        TelescopeEquipment scope = new TelescopeEquipment("eq-1", "Dobsonian", 200.0, 1200.0, 25.0);
        dao.storage.put(scope.getId(), scope);

        interactor.loadAll();
        assertEquals(List.of(scope), presenter.outputData.getProfiles());
        assertEquals(Optional.of(scope), presenter.outputData.getSelectedEquipment());
    }

    @Test
    void deletesExistingProfileAndHandlesMissingOrBlankIds() {
        FakeEquipmentDao dao = new FakeEquipmentDao();
        TelescopeEquipment first = new TelescopeEquipment("eq-1", "Alpha", 100.0, 1000.0, 25.0);
        TelescopeEquipment second = new TelescopeEquipment("eq-2", "Beta", 200.0, 1200.0, 25.0);
        dao.storage.put(first.getId(), first);
        dao.storage.put(second.getId(), second);

        RecordingPresenter presenter = new RecordingPresenter();
        ManageEquipmentInteractor interactor = new ManageEquipmentInteractor(dao, presenter);

        interactor.delete(null);
        assertNotNull(presenter.errorMessage);

        interactor.delete("   ");
        assertNotNull(presenter.errorMessage);

        interactor.delete("missing-id");
        assertTrue(presenter.errorMessage.contains("not found"));

        interactor.delete(" eq-1 ");
        assertNull(presenter.errorMessage);
        assertEquals(List.of(second), presenter.outputData.getProfiles());
        assertEquals(Optional.of(second), presenter.outputData.getSelectedEquipment());

        interactor.delete("eq-2");
        assertTrue(presenter.outputData.getProfiles().isEmpty());
        assertTrue(presenter.outputData.getSelectedEquipment().isEmpty());
    }

    @Test
    void reportsStorageFailuresGracefully() {
        FakeEquipmentDao failingDao = new FakeEquipmentDao();
        failingDao.failWithCause = true;
        RecordingPresenter presenter = new RecordingPresenter();
        ManageEquipmentInteractor interactor = new ManageEquipmentInteractor(failingDao, presenter);

        interactor.save(new ManageEquipmentInputData("Scope", 100.0, 1000.0, 25.0));
        assertTrue(presenter.errorMessage.contains("Could not save"));

        failingDao.failWithCause = false;
        failingDao.failWithMessageOnly = true;
        interactor.loadAll();
        assertTrue(presenter.errorMessage.contains("Could not read"));

        interactor.delete("eq-1");
        assertTrue(presenter.errorMessage.contains("Could not delete"));
    }

    private static final class FakeEquipmentDao implements EquipmentDataAccessInterface {

        private final Map<String, TelescopeEquipment> storage = new LinkedHashMap<>();
        private boolean failWithMessageOnly;
        private boolean failWithCause;

        @Override
        public List<TelescopeEquipment> findAll() throws EquipmentStorageException {
            checkFailure();
            return new ArrayList<>(storage.values());
        }

        @Override
        public Optional<TelescopeEquipment> findById(String equipmentId)
                throws EquipmentStorageException {
            checkFailure();
            return Optional.ofNullable(storage.get(equipmentId));
        }

        @Override
        public void save(TelescopeEquipment equipment) throws EquipmentStorageException {
            checkFailure();
            storage.put(equipment.getId(), equipment);
        }

        @Override
        public boolean deleteById(String equipmentId) throws EquipmentStorageException {
            checkFailure();
            return storage.remove(equipmentId) != null;
        }

        private void checkFailure() throws EquipmentStorageException {
            if (failWithCause) {
                throw new EquipmentStorageException("Disk error", new RuntimeException("IO"));
            }
            if (failWithMessageOnly) {
                throw new EquipmentStorageException("Corrupted file");
            }
        }
    }

    private static final class RecordingPresenter implements ManageEquipmentOutputBoundary {

        private ManageEquipmentOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(ManageEquipmentOutputData outputData) {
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
