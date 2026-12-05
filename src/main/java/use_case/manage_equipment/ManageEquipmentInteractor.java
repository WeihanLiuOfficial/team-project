package use_case.manage_equipment;

import entity.TelescopeEquipment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Use case interactor for saving, loading, and deleting {@link TelescopeEquipment} profiles.
 */
public final class ManageEquipmentInteractor implements ManageEquipmentInputBoundary {

    private static final Comparator<TelescopeEquipment> PROFILE_ORDER =
            Comparator.comparing(TelescopeEquipment::getName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(TelescopeEquipment::getId);

    private final EquipmentDataAccessInterface dataAccess;
    private final ManageEquipmentOutputBoundary presenter;

    /**
     * Constructs a {@code ManageEquipmentInteractor} with injected persistence and output ports.
     *
     * @param dataAccess non-null equipment persistence port
     * @param presenter non-null equipment output boundary
     */
    public ManageEquipmentInteractor(EquipmentDataAccessInterface dataAccess,
                                     ManageEquipmentOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "Equipment data access is required.");
        this.presenter = Objects.requireNonNull(presenter, "Equipment presenter is required.");
    }

    @Override
    public void save(ManageEquipmentInputData inputData) {
        if (inputData == null) {
            presenter.prepareFailView("Please provide telescope equipment details.");
            return;
        }

        String resolvedId = (inputData.getId() == null || inputData.getId().trim().isEmpty())
                ? UUID.randomUUID().toString()
                : inputData.getId().trim();

        TelescopeEquipment equipment;
        try {
            equipment = new TelescopeEquipment(
                    resolvedId,
                    inputData.getName(),
                    inputData.getApertureMm(),
                    inputData.getFocalLengthMm(),
                    inputData.getEyepieceFocalLengthMm(),
                    inputData.getEyepieceAfovDeg());
        } catch (IllegalArgumentException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        }

        try {
            dataAccess.save(equipment);
            List<TelescopeEquipment> sortedProfiles = loadSortedProfiles();
            presenter.prepareSuccessView(new ManageEquipmentOutputData(
                    sortedProfiles,
                    equipment,
                    "Saved equipment profile: " + equipment.getName()));
        } catch (EquipmentStorageException exception) {
            presenter.prepareFailView("Could not save equipment profile.");
        }
    }

    @Override
    public void loadAll() {
        try {
            List<TelescopeEquipment> sortedProfiles = loadSortedProfiles();
            if (sortedProfiles.isEmpty()) {
                presenter.prepareSuccessView(new ManageEquipmentOutputData(
                        sortedProfiles,
                        null,
                        "Add a telescope profile to start planning."));
                return;
            }
            presenter.prepareSuccessView(new ManageEquipmentOutputData(
                    sortedProfiles,
                    sortedProfiles.get(0),
                    "Loaded " + sortedProfiles.size() + " equipment profile(s)."));
        } catch (EquipmentStorageException exception) {
            presenter.prepareFailView("Could not read saved equipment profiles.");
        }
    }

    @Override
    public void delete(String equipmentId) {
        if (equipmentId == null || equipmentId.trim().isEmpty()) {
            presenter.prepareFailView("Select an equipment profile to delete.");
            return;
        }

        try {
            boolean removed = dataAccess.deleteById(equipmentId.trim());
            if (!removed) {
                presenter.prepareFailView("Equipment profile was not found.");
                return;
            }
            List<TelescopeEquipment> remaining = loadSortedProfiles();
            TelescopeEquipment nextSelected = remaining.isEmpty() ? null : remaining.get(0);
            presenter.prepareSuccessView(new ManageEquipmentOutputData(
                    remaining,
                    nextSelected,
                    "Equipment profile deleted."));
        } catch (EquipmentStorageException exception) {
            presenter.prepareFailView("Could not delete equipment profile.");
        }
    }

    private List<TelescopeEquipment> loadSortedProfiles() throws EquipmentStorageException {
        List<TelescopeEquipment> sorted = new ArrayList<>(dataAccess.findAll());
        sorted.sort(PROFILE_ORDER);
        return sorted;
    }
}
