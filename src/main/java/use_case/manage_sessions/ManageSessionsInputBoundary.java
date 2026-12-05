package use_case.manage_sessions;

import entity.ObservationSession;

/**
 * Input boundary for saving, loading, selecting, and deleting {@link ObservationSession}s.
 */
public interface ManageSessionsInputBoundary {

    /**
     * Persists a planned observation session.
     *
     * @param session session snapshot to save
     */
    void save(ObservationSession session);

    /**
     * Loads all saved observation sessions ordered newest first.
     */
    void loadAll();

    /**
     * Loads and selects a specific saved session by identifier.
     *
     * @param sessionId identifier of the session to select
     */
    void select(String sessionId);

    /**
     * Deletes a saved session by identifier.
     *
     * @param sessionId identifier of the session to delete
     */
    void delete(String sessionId);
}
