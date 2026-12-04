package use_case.manage_sessions;

import entity.ObservationSession;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Use case interactor for saving, loading, selecting, and deleting {@link ObservationSession}s.
 */
public final class ManageSessionsInteractor implements ManageSessionsInputBoundary {

    private static final Comparator<ObservationSession> NEWEST_FIRST =
            Comparator.comparing(ObservationSession::getObservationTime).reversed()
                    .thenComparing(ObservationSession::getSessionId);

    private final SessionDataAccessInterface dataAccess;
    private final ManageSessionsOutputBoundary presenter;

    /**
     * Constructs a {@code ManageSessionsInteractor} with injected persistence and output ports.
     *
     * @param dataAccess non-null session persistence port
     * @param presenter non-null session output boundary
     */
    public ManageSessionsInteractor(SessionDataAccessInterface dataAccess,
                                    ManageSessionsOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "Session data access is required.");
        this.presenter = Objects.requireNonNull(presenter, "Session presenter is required.");
    }

    @Override
    public void save(ObservationSession session) {
        if (session == null) {
            presenter.prepareFailView("Generate an observation plan before saving.");
            return;
        }

        try {
            dataAccess.save(session);
            List<ObservationSession> sortedSessions = loadSortedSessions();
            presenter.prepareSuccessView(new ManageSessionsOutputData(
                    sortedSessions,
                    session,
                    "Observation session saved."));
        } catch (SessionStorageException exception) {
            presenter.prepareFailView("Could not save observation session.");
        }
    }

    @Override
    public void loadAll() {
        try {
            List<ObservationSession> sortedSessions = loadSortedSessions();
            if (sortedSessions.isEmpty()) {
                presenter.prepareSuccessView(new ManageSessionsOutputData(
                        sortedSessions,
                        null,
                        "No saved observation sessions yet."));
                return;
            }
            presenter.prepareSuccessView(new ManageSessionsOutputData(
                    sortedSessions,
                    sortedSessions.get(0),
                    "Loaded " + sortedSessions.size() + " saved session(s)."));
        } catch (SessionStorageException exception) {
            presenter.prepareFailView("Could not read saved sessions.");
        }
    }

    @Override
    public void select(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            presenter.prepareFailView("Select a saved observation session.");
            return;
        }

        try {
            Optional<ObservationSession> found = dataAccess.findById(sessionId.trim());
            if (found.isEmpty()) {
                presenter.prepareFailView("Selected observation session was not found.");
                return;
            }
            List<ObservationSession> sortedSessions = loadSortedSessions();
            presenter.prepareSuccessView(new ManageSessionsOutputData(
                    sortedSessions,
                    found.get(),
                    "Loaded session " + found.get().getSessionId() + "."));
        } catch (SessionStorageException exception) {
            presenter.prepareFailView("Could not read saved sessions.");
        }
    }

    @Override
    public void delete(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            presenter.prepareFailView("Select a saved observation session to delete.");
            return;
        }

        try {
            boolean removed = dataAccess.deleteById(sessionId.trim());
            if (!removed) {
                presenter.prepareFailView("Observation session was not found.");
                return;
            }
            List<ObservationSession> remaining = loadSortedSessions();
            ObservationSession nextSelected = remaining.isEmpty() ? null : remaining.get(0);
            presenter.prepareSuccessView(new ManageSessionsOutputData(
                    remaining,
                    nextSelected,
                    "Observation session deleted."));
        } catch (SessionStorageException exception) {
            presenter.prepareFailView("Could not delete observation session.");
        }
    }

    private List<ObservationSession> loadSortedSessions() throws SessionStorageException {
        List<ObservationSession> sorted = new ArrayList<>(dataAccess.findAll());
        sorted.sort(NEWEST_FIRST);
        return sorted;
    }
}
