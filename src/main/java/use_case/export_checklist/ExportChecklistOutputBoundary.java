package use_case.export_checklist;

/**
 * Output boundary receiving outcomes from the checklist export use case.
 */
public interface ExportChecklistOutputBoundary {

    /**
     * Presents a successful checklist export confirmation.
     *
     * @param outputData non-null export confirmation details
     */
    void prepareSuccessView(ExportChecklistOutputData outputData);

    /**
     * Presents an export validation or I/O failure message.
     *
     * @param errorMessage human-readable error message
     */
    void prepareFailView(String errorMessage);
}
