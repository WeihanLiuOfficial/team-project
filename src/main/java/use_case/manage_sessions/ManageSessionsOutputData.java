package use_case.manage_sessions;

import entity.ObservationSession;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable output snapshot produced by the saved-session management use case.
 */
public final class ManageSessionsOutputData {

    private final List<ObservationSession> sessions;
    private final ObservationSession selectedSession;
    private final String message;

    /**
     * Constructs a {@code ManageSessionsOutputData} snapshot.
     *
     * @param sessions non-null ordered list of saved observation sessions
     * @param selectedSession currently selected session, or {@code null} if none
     * @param message non-null status message for the user
     */
    public ManageSessionsOutputData(List<ObservationSession> sessions,
                                    ObservationSession selectedSession,
                                    String message) {
        this.sessions = List.copyOf(Objects.requireNonNull(sessions, "Sessions must not be null."));
        this.selectedSession = selectedSession;
        this.message = Objects.requireNonNull(message, "Message must not be null.");
    }

    /**
     * Returns an unmodifiable list of saved observation sessions.
     *
     * @return saved sessions list
     */
    public List<ObservationSession> getSessions() {
        return sessions;
    }

    /**
     * Returns the currently selected observation session, if any.
     *
     * @return optional selected session
     */
    public Optional<ObservationSession> getSelectedSession() {
        return Optional.ofNullable(selectedSession);
    }

    /**
     * Returns the user-facing status message.
     *
     * @return status message
     */
    public String getMessage() {
        return message;
    }
}
