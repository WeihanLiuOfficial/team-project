package use_case.manage_equipment;

import entity.TelescopeEquipment;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable output snapshot produced by the equipment management use case.
 */
public final class ManageEquipmentOutputData {

    private final List<TelescopeEquipment> profiles;
    private final TelescopeEquipment selectedEquipment;
    private final String message;

    /**
     * Constructs a {@code ManageEquipmentOutputData} snapshot.
     *
     * @param profiles non-null ordered list of saved equipment profiles
     * @param selectedEquipment currently selected equipment profile, or {@code null} if none
     * @param message non-null status message for the user
     */
    public ManageEquipmentOutputData(List<TelescopeEquipment> profiles,
                                     TelescopeEquipment selectedEquipment,
                                     String message) {
        this.profiles = List.copyOf(Objects.requireNonNull(profiles, "Profiles must not be null."));
        this.selectedEquipment = selectedEquipment;
        this.message = Objects.requireNonNull(message, "Message must not be null.");
    }

    /**
     * Returns an unmodifiable list of saved equipment profiles.
     *
     * @return saved equipment profiles
     */
    public List<TelescopeEquipment> getProfiles() {
        return profiles;
    }

    /**
     * Returns the currently selected equipment profile, if any.
     *
     * @return optional selected equipment
     */
    public Optional<TelescopeEquipment> getSelectedEquipment() {
        return Optional.ofNullable(selectedEquipment);
    }

    /**
     * Returns the user-facing status message.
     *
     * @return status message
     */
    public String getMessage() {
        return message;
    }
}
