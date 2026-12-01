package use_case.manage_sessions;

/**
 * Output boundary receiving outcomes from the saved-session management use case.
 */
public interface ManageSessionsOutputBoundary {

    /**
     * Presents updated saved sessions and status message.
     *
     * @param outputData non-null saved sessions snapshot
     */
    void prepareSuccessView(ManageSessionsOutputData outputData);

    /**
     * Presents a validation or storage error message.
     *
     * @param errorMessage human-readable error description
     */
    void prepareFailView(String errorMessage);
}
