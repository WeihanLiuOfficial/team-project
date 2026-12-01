package use_case.manage_sessions;

import entity.ObservationSession;

import java.util.List;
import java.util.Optional;

/**
 * Segregated persistence port for storing and retrieving planned {@link ObservationSession}s.
 */
public interface SessionDataAccessInterface {

    /**
     * Loads all saved observation sessions.
     *
     * @return non-null list of saved sessions (empty if none exist)
     * @throws SessionStorageException if sessions cannot be read
     */
    List<ObservationSession> findAll() throws SessionStorageException;

    /**
     * Finds a single observation session by its unique identifier.
     *
     * @param sessionId non-blank session identifier
     * @return an {@code Optional} containing the matching session if present
     * @throws SessionStorageException if storage cannot be read
     */
    Optional<ObservationSession> findById(String sessionId) throws SessionStorageException;

    /**
     * Saves a new observation session or replaces an existing session with the same ID.
     *
     * @param session non-null validated observation session
     * @throws SessionStorageException if the session cannot be persisted
     */
    void save(ObservationSession session) throws SessionStorageException;

    /**
     * Deletes an observation session by identifier.
     *
     * @param sessionId non-blank session identifier
     * @return {@code true} if a matching session was removed; {@code false} if not found
     * @throws SessionStorageException if storage cannot be updated
     */
    boolean deleteById(String sessionId) throws SessionStorageException;
}
