package data_access;

import entity.ObservationSession;
import use_case.manage_sessions.SessionDataAccessInterface;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Lightweight in-memory {@link SessionDataAccessInterface} implementation
 * for offline testing and ephemeral sessions.
 */
public final class InMemorySessionDataAccessObject implements SessionDataAccessInterface {

    private final Map<String, ObservationSession> sessions = new LinkedHashMap<>();

    @Override
    public synchronized List<ObservationSession> findAll() {
        return List.copyOf(sessions.values());
    }

    @Override
    public synchronized Optional<ObservationSession> findById(String sessionId) {
        if (sessionId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(sessions.get(sessionId));
    }

    @Override
    public synchronized void save(ObservationSession session) {
        Objects.requireNonNull(session, "Observation session must not be null.");
        sessions.put(session.getSessionId(), session);
    }

    @Override
    public synchronized boolean deleteById(String sessionId) {
        if (sessionId == null) {
            return false;
        }
        return sessions.remove(sessionId) != null;
    }
}
