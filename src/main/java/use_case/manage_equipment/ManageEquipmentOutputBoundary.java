package use_case.manage_equipment;

/**
 * Output boundary receiving outcomes from the equipment management use case.
 */
public interface ManageEquipmentOutputBoundary {

    /**
     * Presents updated telescope equipment profiles and status message.
     *
     * @param outputData non-null equipment management snapshot
     */
    void prepareSuccessView(ManageEquipmentOutputData outputData);

    /**
     * Presents a validation or storage error message.
     *
     * @param errorMessage human-readable error description
     */
    void prepareFailView(String errorMessage);
}
