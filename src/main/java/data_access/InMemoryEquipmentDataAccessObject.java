package data_access;

import entity.TelescopeEquipment;
import use_case.manage_equipment.EquipmentDataAccessInterface;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Lightweight in-memory {@link EquipmentDataAccessInterface} implementation
 * for offline testing and ephemeral sessions.
 */
public final class InMemoryEquipmentDataAccessObject implements EquipmentDataAccessInterface {

    private final Map<String, TelescopeEquipment> profiles = new LinkedHashMap<>();

    @Override
    public synchronized List<TelescopeEquipment> findAll() {
        return List.copyOf(profiles.values());
    }

    @Override
    public synchronized Optional<TelescopeEquipment> findById(String equipmentId) {
        if (equipmentId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(profiles.get(equipmentId));
    }

    @Override
    public synchronized void save(TelescopeEquipment equipment) {
        Objects.requireNonNull(equipment, "Telescope equipment must not be null.");
        profiles.put(equipment.getId(), equipment);
    }

    @Override
    public synchronized boolean deleteById(String equipmentId) {
        if (equipmentId == null) {
            return false;
        }
        return profiles.remove(equipmentId) != null;
    }
}
