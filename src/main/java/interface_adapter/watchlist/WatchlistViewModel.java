package interface_adapter.watchlist;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

/**
 * Holds what the watchlist screen shows. The view listens for the "state" property.
 */
public final class WatchlistViewModel {

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private volatile State state = new State(List.of(), "Loading your watchlist...", false);

    public State getState() {
        return state;
    }

    /**
     * Replaces what the screen shows.
     *
     * @param rows the saved asteroids, in display order
     * @param message the message shown under the table
     * @param error {@code true} if the message reports a problem
     */
    public void update(List<WatchlistRow> rows, String message, boolean error) {
        State previousState = state;
        state = new State(rows, message, error);
        support.firePropertyChange("state", previousState, state);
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

    /**
     * One complete, immutable snapshot of the screen.
     */
    public static final class State {
        private final List<WatchlistRow> rows;
        private final String message;
        private final boolean error;

        private State(List<WatchlistRow> rows, String message, boolean error) {
            this.rows = List.copyOf(rows);
            this.message = Objects.requireNonNull(message);
            this.error = error;
        }

        public List<WatchlistRow> getRows() {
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
