package use_case.export_checklist;

/**
 * Segregated persistence port for writing formatted checklist text to a destination path.
 */
public interface ChecklistFileWriterInterface {

    /**
     * Writes UTF-8 checklist content to the given destination path.
     *
     * @param destinationPath non-blank target file path string
     * @param content formatted checklist text
     * @throws ChecklistExportException if the destination file cannot be written
     */
    void writeText(String destinationPath, String content) throws ChecklistExportException;
}
