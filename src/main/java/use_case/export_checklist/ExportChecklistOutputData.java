package use_case.export_checklist;

import java.util.Objects;

/**
 * Immutable output snapshot confirming a completed checklist export.
 */
public final class ExportChecklistOutputData {

    private final String exportedPath;
    private final ChecklistFormat format;
    private final String message;

    /**
     * Constructs an {@code ExportChecklistOutputData} confirmation.
     *
     * @param exportedPath non-null written destination file path
     * @param format non-null format written
     * @param message non-null user-facing confirmation message
     */
    public ExportChecklistOutputData(String exportedPath,
                                     ChecklistFormat format,
                                     String message) {
        this.exportedPath = Objects.requireNonNull(exportedPath, "Exported path is required.");
        this.format = Objects.requireNonNull(format, "Checklist format is required.");
        this.message = Objects.requireNonNull(message, "Confirmation message is required.");
    }

    /**
     * Returns the destination path that was written.
     *
     * @return exported file path
     */
    public String getExportedPath() {
        return exportedPath;
    }

    /**
     * Returns the exported checklist format.
     *
     * @return checklist format
     */
    public ChecklistFormat getFormat() {
        return format;
    }

    /**
     * Returns the confirmation message.
     *
     * @return confirmation message
     */
    public String getMessage() {
        return message;
    }
}
