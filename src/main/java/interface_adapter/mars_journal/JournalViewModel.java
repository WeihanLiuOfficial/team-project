package interface_adapter.mars_journal;

import entity.JournalEntry;
import entity.MissionObservation;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Map;

/** Publishes immutable snapshots; views decide which UI thread renders each snapshot. */
public final class JournalViewModel {
    /** Identifies the operation that produced a view-state snapshot. */
    public enum Kind {
        SEARCH,
        LOADED,
        SAVED,
        ERROR
    }

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile State state =
            new State(
                    List.of(),
                    Map.of(),
                    0,
                    false,
                    false,
                    "Search Curiosity photos or open your saved journal.",
                    Kind.SEARCH);

    public State getState() {
        return state;
    }

    /** Publishes the next snapshot and notifies registered listeners. */
    public void update(State next) {
        State previous = state;
        state = next;
        changes.firePropertyChange("state", previous, next);
    }

    /** Registers a listener for state changes. */
    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    /** Removes a previously registered state listener. */
    public void removeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    /** Immutable display state with defensive copies of photo and journal collections. */
    public static final class State {
        private final List<MissionObservation> photos;
        private final Map<String, JournalEntry> entries;
        private final int page;
        private final boolean more;
        private final boolean journal;
        private final String message;
        private final Kind kind;

        /** Creates a snapshot of the displayed results, navigation state, message and operation kind. */
        public State(
                List<MissionObservation> photos,
                Map<String, JournalEntry> entries,
                int page,
                boolean more,
                boolean journal,
                String message,
                Kind kind) {
            this.photos = List.copyOf(photos);
            this.entries = Map.copyOf(entries);
            this.page = page;
            this.more = more;
            this.journal = journal;
            this.message = message;
            this.kind = kind;
        }

        public List<MissionObservation> getPhotos() {
            return photos;
        }

        public Map<String, JournalEntry> getEntries() {
            return entries;
        }

        public int getPage() {
            return page;
        }

        /** Returns whether another search-results page is available. */
        public boolean hasMore() {
            return more;
        }

        public boolean isJournal() {
            return journal;
        }

        public boolean isError() {
            return kind == Kind.ERROR;
        }

        public String getMessage() {
            return message;
        }

        public Kind getKind() {
            return kind;
        }
    }
}
