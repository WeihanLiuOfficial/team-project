package interface_adapter.scan_hazards;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

/**
 * Holds what the hazard monitor screen shows. The view listens for the "state" property.
 *
 * <p>Listeners are notified on the thread that changes the state, which is the background
 * scan thread; a Swing listener must move its work to the event dispatch thread.
 */
public final class ScanHazardsViewModel {

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private volatile State state = new State(List.of(),
            "Choose a date window (up to 7 days) and select Scan.", false);

    public State getState() {
        return state;
    }

    /**
     * Replaces the displayed results.
     *
     * @param rows the asteroids to show, in display order
     * @param message the summary shown under the table
     */
    public void setResults(List<HazardRow> rows, String message) {
        update(new State(rows, message, false));
    }

    /**
     * Shows a message and keeps the displayed results.
     *
     * @param message the message shown under the table
     * @param error {@code true} if the message reports a problem
     */
    public void setMessage(String message, boolean error) {
        update(new State(state.getRows(), message, error));
    }

    /**
     * Registers a listener that is told whenever the state changes.
     *
     * @param listener the listener to add
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Removes a listener added with {@link #addPropertyChangeListener}.
     *
     * @param listener the listener to remove
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    private void update(State nextState) {
        State previousState = state;
        state = nextState;
        support.firePropertyChange("state", previousState, nextState);
    }

    /**
     * One complete, immutable snapshot of the screen.
     */
    public static final class State {
        private final List<HazardRow> rows;
        private final String message;
        private final boolean error;

        private State(List<HazardRow> rows, String message, boolean error) {
            this.rows = List.copyOf(rows);
            this.message = Objects.requireNonNull(message);
            this.error = error;
        }

        public List<HazardRow> getRows() {
            return rows;
        }

        public String getMessage() {
            return message;
        }

        public boolean isError() {
            return error;
        }
    }
}
