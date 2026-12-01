package use_case.manage_equipment;

import entity.TelescopeEquipment;

import java.util.List;
import java.util.Optional;

/**
 * Segregated persistence port for storing and retrieving {@link TelescopeEquipment} profiles.
 */
public interface EquipmentDataAccessInterface {

    /**
     * Loads all saved telescope equipment profiles.
     *
     * @return non-null list of saved equipment profiles (empty if none exist)
     * @throws EquipmentStorageException if profiles cannot be read
     */
    List<TelescopeEquipment> findAll() throws EquipmentStorageException;

    /**
     * Finds a single equipment profile by its unique identifier.
     *
     * @param equipmentId non-blank equipment identifier
     * @return an {@code Optional} containing the matching profile if present
     * @throws EquipmentStorageException if storage cannot be read
     */
    Optional<TelescopeEquipment> findById(String equipmentId) throws EquipmentStorageException;

    /**
     * Saves a new equipment profile or updates an existing profile with the same ID.
     *
     * @param equipment non-null validated equipment profile
     * @throws EquipmentStorageException if the profile cannot be persisted
     */
    void save(TelescopeEquipment equipment) throws EquipmentStorageException;

    /**
     * Deletes an equipment profile by identifier.
     *
     * @param equipmentId non-blank equipment identifier
     * @return {@code true} if a matching profile was removed; {@code false} if not found
     * @throws EquipmentStorageException if storage cannot be updated
     */
    boolean deleteById(String equipmentId) throws EquipmentStorageException;
}
