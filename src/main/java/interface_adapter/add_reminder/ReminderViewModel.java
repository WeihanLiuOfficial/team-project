package interface_adapter.add_reminder;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/** Immutable saved-session display snapshots plus separate notification events. */
public final class ReminderViewModel {
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private volatile State state = new State(List.of(), "Loading saved observations...", false);

    public State getState() {
        return state;
    }

    public void update(List<Row> rows, String message, boolean error) {
        State previous = state;
        state = new State(rows, message, error);
        support.firePropertyChange("state", previous, state);
    }

    public void notifyDue(String message) {
        support.firePropertyChange("due", null, message);
    }

    public void addListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public void removeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    public static final class Row {
        public final String id;
        public final List<String> cells;

        public Row(String id, List<String> cells) {
            this.id = id;
            this.cells = List.copyOf(cells);
        }
    }

    public static final class State {
        public final List<Row> rows;
        public final String message;
        public final boolean error;

        private State(List<Row> rows, String message, boolean error) {
            this.rows = List.copyOf(rows);
            this.message = message;
            this.error = error;
        }
    }
}
