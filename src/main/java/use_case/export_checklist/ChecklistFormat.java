package use_case.export_checklist;

/**
 * Supported file formats for exporting a planned observation checklist.
 */
public enum ChecklistFormat {

    /** Comma-separated values format suitable for spreadsheets. */
    CSV("CSV", ".csv"),

    /** Human-readable Markdown checklist format. */
    MARKDOWN("Markdown", ".md");

    private final String displayName;
    private final String fileExtension;

    ChecklistFormat(String displayName, String fileExtension) {
        this.displayName = displayName;
        this.fileExtension = fileExtension;
    }

    /**
     * Returns the human-readable format name.
     *
     * @return format display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the standard dot-prefixed file extension (for example, {@code ".csv"}).
     *
     * @return file extension
     */
    public String getFileExtension() {
        return fileExtension;
    }
}
