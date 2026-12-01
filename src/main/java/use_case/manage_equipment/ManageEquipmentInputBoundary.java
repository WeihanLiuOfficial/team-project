package use_case.manage_equipment;

/**
 * Input boundary for managing saved {@link entity.TelescopeEquipment} profiles.
 */
public interface ManageEquipmentInputBoundary {

    /**
     * Validates and saves (or updates) a telescope equipment profile.
     *
     * @param inputData equipment parameters to save
     */
    void save(ManageEquipmentInputData inputData);

    /**
     * Loads all persisted equipment profiles for display.
     */
    void loadAll();

    /**
     * Deletes the equipment profile with the given identifier.
     *
     * @param equipmentId identifier of the profile to delete
     */
    void delete(String equipmentId);
}
