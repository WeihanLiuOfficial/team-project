package use_case.manage_equipment;

/**
 * Checked exception raised when telescope equipment profiles cannot be read or saved.
 */
public class EquipmentStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs an {@code EquipmentStorageException} with a descriptive message.
     *
     * @param message detail message describing the storage error
     */
    public EquipmentStorageException(String message) {
        super(message);
    }

    /**
     * Constructs an {@code EquipmentStorageException} with a message and underlying cause.
     *
     * @param message detail message describing the storage error
     * @param cause underlying exception that caused the failure
     */
    public EquipmentStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
