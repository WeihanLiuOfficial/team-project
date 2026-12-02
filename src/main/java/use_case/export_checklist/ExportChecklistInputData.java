package use_case.export_checklist;

import entity.ObservationSession;

/**
 * Immutable input request for exporting a planned {@link ObservationSession} checklist.
 */
public final class ExportChecklistInputData {

    private final ObservationSession session;
    private final ChecklistFormat format;
    private final String destinationPath;

    /**
     * Constructs an {@code ExportChecklistInputData} request.
     *
     * @param session observation session to export
     * @param format desired output format ({@link ChecklistFormat#CSV} or
     *     {@link ChecklistFormat#MARKDOWN})
     * @param destinationPath destination file path string
     */
    public ExportChecklistInputData(ObservationSession session,
                                    ChecklistFormat format,
                                    String destinationPath) {
        this.session = session;
        this.format = format;
        this.destinationPath = destinationPath;
    }

    /**
     * Returns the observation session to export.
     *
     * @return observation session
     */
    public ObservationSession getSession() {
        return session;
    }

    /**
     * Returns the requested checklist export format.
     *
     * @return checklist format
     */
    public ChecklistFormat getFormat() {
        return format;
    }

    /**
     * Returns the destination file path string.
     *
     * @return destination path
     */
    public String getDestinationPath() {
        return destinationPath;
    }
}
