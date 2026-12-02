package use_case.export_checklist;

/**
 * Input boundary for exporting a planned observation checklist to disk.
 */
public interface ExportChecklistInputBoundary {

    /**
     * Validates, formats, and writes a session checklist to the requested destination.
     *
     * @param inputData checklist export request
     */
    void execute(ExportChecklistInputData inputData);
}
