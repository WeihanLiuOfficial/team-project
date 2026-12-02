package use_case.export_checklist;

/**
 * Checked exception raised when an observation checklist cannot be written to disk.
 */
public class ChecklistExportException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a {@code ChecklistExportException} with a descriptive message.
     *
     * @param message detail message describing the export error
     */
    public ChecklistExportException(String message) {
        super(message);
    }

    /**
     * Constructs a {@code ChecklistExportException} with a message and underlying cause.
     *
     * @param message detail message describing the export error
     * @param cause underlying exception that caused the failure
     */
    public ChecklistExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
