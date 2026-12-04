package interface_adapter.session_planner;

import entity.ObservationSession;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Observable ViewModel holding immutable UI state snapshots for the Session Planner screen.
 */
public final class SessionPlannerViewModel {

    /** Property name fired whenever the screen {@link State} changes. */
    public static final String STATE_PROPERTY = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private volatile State state = new State(
            List.of(),
            null,
            0L,
            null,
            List.of(),
            List.of(),
            "Select a telescope profile and click Generate Plan.",
            false,
            "Ready.",
            false);

    /**
     * Returns the latest immutable UI state snapshot.
     *
     * @return current screen state
     */
    public State getState() {
        return state;
    }

    /**
     * Updates the equipment options and selected profile while preserving the rest of the state.
     *
     * @param equipmentOptions non-null list of formatted equipment options
     * @param selectedEquipment selected equipment option, or {@code null} if none
     * @param statusMessage status confirmation message
     */
    public synchronized void updateEquipment(List<EquipmentOption> equipmentOptions,
                                             EquipmentOption selectedEquipment,
                                             String statusMessage) {
        State previous = state;
        state = new State(
                equipmentOptions,
                selectedEquipment,
                previous.selectionVersion + 1L,
                previous.currentSession,
                previous.targetRows,
                previous.savedSessions,
                previous.skyBanner,
                previous.offlineFallback,
                statusMessage,
                false);
        support.firePropertyChange(STATE_PROPERTY, previous, state);
    }

    /**
     * Updates the displayed observation session, active equipment selection, ranked target rows,
     * and weather/fallback banner.
     *
     * @param selectedEquipment equipment profile used for the plan, or {@code null} to keep current
     * @param session generated or loaded observation session
     * @param targetRows formatted table rows for the session checklist
     * @param skyBanner weather summary or offline-fallback banner text
     * @param offlineFallback {@code true} if optical-only fallback mode is active
     * @param statusMessage status bar message
     */
    public synchronized void updatePlannedSession(EquipmentOption selectedEquipment,
                                                  ObservationSession session,
                                                  List<TargetRow> targetRows,
                                                  String skyBanner,
                                                  boolean offlineFallback,
                                                  String statusMessage) {
        State previous = state;
        EquipmentOption nextSelected = selectedEquipment != null
                ? selectedEquipment
                : previous.selectedEquipment;
        long nextSelectionVersion = selectedEquipment != null
                ? previous.selectionVersion + 1L
                : previous.selectionVersion;
        state = new State(
                previous.equipmentOptions,
                nextSelected,
                nextSelectionVersion,
                session,
                targetRows,
                previous.savedSessions,
                skyBanner,
                offlineFallback,
                statusMessage,
                false);
        support.firePropertyChange(STATE_PROPERTY, previous, state);
    }

    /**
     * Updates the saved-sessions sidebar list and optionally displays a loaded session.
     *
     * @param savedSessions formatted saved session list items
     * @param loadedSession newly loaded session to display, or {@code null} to keep current view
     * @param loadedEquipment equipment used by {@code loadedSession}, or {@code null}
     * @param loadedRows formatted rows for {@code loadedSession}, or {@code null}
     * @param skyBanner sky banner for {@code loadedSession}, or {@code null}
     * @param offlineFallback fallback flag for {@code loadedSession}
     * @param statusMessage status confirmation message
     */
    public synchronized void updateSavedSessions(List<SessionSummaryItem> savedSessions,
                                                 ObservationSession loadedSession,
                                                 EquipmentOption loadedEquipment,
                                                 List<TargetRow> loadedRows,
                                                 String skyBanner,
                                                 boolean offlineFallback,
                                                 String statusMessage) {
        State previous = state;
        boolean syncLoadedEquipment = loadedSession != null
                && loadedEquipment != null
                && previous.equipmentOptions.contains(loadedEquipment);
        EquipmentOption nextSelected = syncLoadedEquipment
                ? loadedEquipment
                : previous.selectedEquipment;
        long nextSelectionVersion = syncLoadedEquipment
                ? previous.selectionVersion + 1L
                : previous.selectionVersion;
        ObservationSession nextSession = loadedSession != null
                ? loadedSession
                : previous.currentSession;
        List<TargetRow> nextRows = loadedRows != null ? loadedRows : previous.targetRows;
        String nextBanner = skyBanner != null ? skyBanner : previous.skyBanner;
        boolean nextFallback = loadedSession != null ? offlineFallback : previous.offlineFallback;

        state = new State(
                previous.equipmentOptions,
                nextSelected,
                nextSelectionVersion,
                nextSession,
                nextRows,
                savedSessions,
                nextBanner,
                nextFallback,
                statusMessage,
                false);
        support.firePropertyChange(STATE_PROPERTY, previous, state);
    }

    /**
     * Updates the status bar with a non-error confirmation message (for example, checklist export).
     *
     * @param statusMessage confirmation message
     */
    public synchronized void updateStatus(String statusMessage) {
        State previous = state;
        state = new State(
                previous.equipmentOptions,
                previous.selectedEquipment,
                previous.selectionVersion,
                previous.currentSession,
                previous.targetRows,
                previous.savedSessions,
                previous.skyBanner,
                previous.offlineFallback,
                statusMessage,
                false);
        support.firePropertyChange(STATE_PROPERTY, previous, state);
    }

    /**
     * Updates the status message with an error flag while preserving previously loaded data.
     *
     * @param errorMessage human-readable error description
     */
    public synchronized void updateError(String errorMessage) {
        State previous = state;
        state = new State(
                previous.equipmentOptions,
                previous.selectedEquipment,
                previous.selectionVersion,
                previous.currentSession,
                previous.targetRows,
                previous.savedSessions,
                previous.skyBanner,
                previous.offlineFallback,
                errorMessage,
                true);
        support.firePropertyChange(STATE_PROPERTY, previous, state);
    }

    /**
     * Registers a listener notified whenever {@link #STATE_PROPERTY} changes.
     *
     * @param listener listener to add
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Unregisters a previously added listener.
     *
     * @param listener listener to remove
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    /**
     * Immutable display model for a single telescope profile and its preformatted optical gauges.
     */
    public static final class EquipmentOption {

        private final String id;
        private final String name;
        private final double apertureMm;
        private final double focalLengthMm;
        private final double eyepieceFocalLengthMm;
        private final double eyepieceAfovDeg;
        private final String rayleighText;
        private final String limitingMagText;
        private final String magnificationText;
        private final String trueFovText;

        /**
         * Constructs an {@code EquipmentOption} display item.
         *
         * @param id equipment profile identifier
         * @param name equipment display name
         * @param apertureMm aperture in mm
         * @param focalLengthMm telescope focal length in mm
         * @param eyepieceFocalLengthMm eyepiece focal length in mm
         * @param eyepieceAfovDeg eyepiece AFOV in degrees
         * @param rayleighText formatted Rayleigh resolving limit
         * @param limitingMagText formatted limiting stellar magnitude
         * @param magnificationText formatted optical magnification
         * @param trueFovText formatted true field of view
         */
        public EquipmentOption(String id,
                               String name,
                               double apertureMm,
                               double focalLengthMm,
                               double eyepieceFocalLengthMm,
                               double eyepieceAfovDeg,
                               String rayleighText,
                               String limitingMagText,
                               String magnificationText,
                               String trueFovText) {
            this.id = Objects.requireNonNull(id);
            this.name = Objects.requireNonNull(name);
            this.apertureMm = apertureMm;
            this.focalLengthMm = focalLengthMm;
            this.eyepieceFocalLengthMm = eyepieceFocalLengthMm;
            this.eyepieceAfovDeg = eyepieceAfovDeg;
            this.rayleighText = Objects.requireNonNull(rayleighText);
            this.limitingMagText = Objects.requireNonNull(limitingMagText);
            this.magnificationText = Objects.requireNonNull(magnificationText);
            this.trueFovText = Objects.requireNonNull(trueFovText);
        }

        /**
         * Returns the equipment ID.
         *
         * @return equipment ID
         */
        public String getId() {
            return id;
        }

        /**
         * Returns the equipment name.
         *
         * @return equipment name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns aperture in mm.
         *
         * @return aperture in mm
         */
        public double getApertureMm() {
            return apertureMm;
        }

        /**
         * Returns telescope focal length in mm.
         *
         * @return focal length in mm
         */
        public double getFocalLengthMm() {
            return focalLengthMm;
        }

        /**
         * Returns eyepiece focal length in mm.
         *
         * @return eyepiece focal length in mm
         */
        public double getEyepieceFocalLengthMm() {
            return eyepieceFocalLengthMm;
        }

        /**
         * Returns eyepiece AFOV in degrees.
         *
         * @return eyepiece AFOV
         */
        public double getEyepieceAfovDeg() {
            return eyepieceAfovDeg;
        }

        /**
         * Returns the formatted Rayleigh limit string.
         *
         * @return formatted Rayleigh limit
         */
        public String getRayleighText() {
            return rayleighText;
        }

        /**
         * Returns the formatted limiting magnitude string.
         *
         * @return formatted limiting magnitude
         */
        public String getLimitingMagText() {
            return limitingMagText;
        }

        /**
         * Returns the formatted magnification string.
         *
         * @return formatted magnification
         */
        public String getMagnificationText() {
            return magnificationText;
        }

        /**
         * Returns the formatted true FOV string.
         *
         * @return formatted true FOV
         */
        public String getTrueFovText() {
            return trueFovText;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof EquipmentOption)) {
                return false;
            }
            EquipmentOption that = (EquipmentOption) other;
            return Objects.equals(id, that.id);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id);
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%s (%.0f mm, f/%.0f mm)",
                    name, apertureMm, focalLengthMm);
        }
    }

    /**
     * Immutable display model for one ranked row in the session checklist table.
     */
    public static final class TargetRow {

        private final String targetId;
        private final String name;
        private final String objectType;
        private final String altitudeText;
        private final String magnitudeText;
        private final String angularSizeText;
        private final String statusLabel;
        private final String fitsFovText;
        private final String scoreText;

        /**
         * Constructs a formatted {@code TargetRow}.
         *
         * @param targetId catalog ID
         * @param name target name
         * @param objectType astronomical type
         * @param altitudeText formatted altitude
         * @param magnitudeText formatted visual magnitude
         * @param angularSizeText formatted angular size
         * @param statusLabel visibility badge label
         * @param fitsFovText FOV fit text ({@code "Yes"} / {@code "No"})
         * @param scoreText formatted viewing score
         */
        public TargetRow(String targetId,
                         String name,
                         String objectType,
                         String altitudeText,
                         String magnitudeText,
                         String angularSizeText,
                         String statusLabel,
                         String fitsFovText,
                         String scoreText) {
            this.targetId = targetId;
            this.name = name;
            this.objectType = objectType;
            this.altitudeText = altitudeText;
            this.magnitudeText = magnitudeText;
            this.angularSizeText = angularSizeText;
            this.statusLabel = statusLabel;
            this.fitsFovText = fitsFovText;
            this.scoreText = scoreText;
        }

        /**
         * Returns the table cells in display column order.
         *
         * @return immutable list of 9 display cells
         */
        public List<String> toCells() {
            return List.of(
                    targetId,
                    name,
                    objectType,
                    altitudeText,
                    magnitudeText,
                    angularSizeText,
                    statusLabel,
                    fitsFovText,
                    scoreText);
        }

        /**
         * Returns the catalog target ID.
         *
         * @return target ID
         */
        public String getTargetId() {
            return targetId;
        }

        /**
         * Returns the visibility status badge label.
         *
         * @return visibility status label
         */
        public String getStatusLabel() {
            return statusLabel;
        }

        /**
         * Returns the formatted viewing score string.
         *
         * @return viewing score string
         */
        public String getScoreText() {
            return scoreText;
        }
    }

    /**
     * Immutable display item for a saved observation session in the sidebar list.
     */
    public static final class SessionSummaryItem {

        private final String sessionId;
        private final String displayLabel;
        private final boolean offlineFallback;

        /**
         * Constructs a {@code SessionSummaryItem}.
         *
         * @param sessionId unique session ID
         * @param displayLabel formatted list label
         * @param offlineFallback whether the saved session used offline fallback mode
         */
        public SessionSummaryItem(String sessionId,
                                  String displayLabel,
                                  boolean offlineFallback) {
            this.sessionId = Objects.requireNonNull(sessionId);
            this.displayLabel = Objects.requireNonNull(displayLabel);
            this.offlineFallback = offlineFallback;
        }

        /**
         * Returns the session ID.
         *
         * @return session ID
         */
        public String getSessionId() {
            return sessionId;
        }

        /**
         * Returns the formatted label.
         *
         * @return display label
         */
        public String getDisplayLabel() {
            return displayLabel;
        }

        /**
         * Returns whether this saved session used offline fallback mode.
         *
         * @return {@code true} if offline fallback was used
         */
        public boolean isOfflineFallback() {
            return offlineFallback;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof SessionSummaryItem)) {
                return false;
            }
            SessionSummaryItem that = (SessionSummaryItem) other;
            return Objects.equals(sessionId, that.sessionId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(sessionId);
        }

        @Override
        public String toString() {
            return displayLabel;
        }
    }

    /**
     * Immutable complete snapshot of the Session Planner screen state.
     */
    public static final class State {

        private final List<EquipmentOption> equipmentOptions;
        private final EquipmentOption selectedEquipment;
        private final long selectionVersion;
        private final ObservationSession currentSession;
        private final List<TargetRow> targetRows;
        private final List<SessionSummaryItem> savedSessions;
        private final String skyBanner;
        private final boolean offlineFallback;
        private final String statusMessage;
        private final boolean error;

        private State(List<EquipmentOption> equipmentOptions,
                      EquipmentOption selectedEquipment,
                      long selectionVersion,
                      ObservationSession currentSession,
                      List<TargetRow> targetRows,
                      List<SessionSummaryItem> savedSessions,
                      String skyBanner,
                      boolean offlineFallback,
                      String statusMessage,
                      boolean error) {
            this.equipmentOptions = List.copyOf(equipmentOptions);
            this.selectedEquipment = selectedEquipment;
            this.selectionVersion = selectionVersion;
            this.currentSession = currentSession;
            this.targetRows = List.copyOf(targetRows);
            this.savedSessions = List.copyOf(savedSessions);
            this.skyBanner = skyBanner;
            this.offlineFallback = offlineFallback;
            this.statusMessage = statusMessage;
            this.error = error;
        }

        /**
         * Returns all saved equipment options.
         *
         * @return unmodifiable list of equipment options
         */
        public List<EquipmentOption> getEquipmentOptions() {
            return equipmentOptions;
        }

        /**
         * Returns the selected equipment option, or {@code null} if none exists.
         *
         * @return selected equipment option or {@code null}
         */
        public EquipmentOption getSelectedEquipment() {
            return selectedEquipment;
        }

        /**
         * Returns a monotonically increasing version incremented whenever the model explicitly
         * sets or switches the active equipment selection.
         *
         * @return equipment selection version counter
         */
        public long getSelectionVersion() {
            return selectionVersion;
        }

        /**
         * Returns the currently displayed observation session, or {@code null} if none generated.
         *
         * @return current observation session or {@code null}
         */
        public ObservationSession getCurrentSession() {
            return currentSession;
        }

        /**
         * Returns the formatted target rows for the checklist table.
         *
         * @return unmodifiable list of target rows
         */
        public List<TargetRow> getTargetRows() {
            return targetRows;
        }

        /**
         * Returns formatted summaries of all saved sessions.
         *
         * @return unmodifiable list of saved session items
         */
        public List<SessionSummaryItem> getSavedSessions() {
            return savedSessions;
        }

        /**
         * Returns the weather summary or offline fallback banner string.
         *
         * @return sky banner text
         */
        public String getSkyBanner() {
            return skyBanner;
        }

        /**
         * Returns whether offline optical-only fallback mode is active.
         *
         * @return {@code true} if offline fallback mode is active
         */
        public boolean isOfflineFallback() {
            return offlineFallback;
        }

        /**
         * Returns the latest user-facing status or error message.
         *
         * @return status message
         */
        public String getStatusMessage() {
            return statusMessage;
        }

        /**
         * Returns whether {@link #getStatusMessage()} represents an error.
         *
         * @return {@code true} if the latest status is an error
         */
        public boolean isError() {
            return error;
        }
    }
}
