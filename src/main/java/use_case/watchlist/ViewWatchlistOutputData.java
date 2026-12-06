package use_case.watchlist;

import entity.WatchlistEntry;
import java.util.List;

/**
 * The saved watchlist, in display order.
 */
public final class ViewWatchlistOutputData {
    private final List<WatchlistEntry> entries;

    /**
     * Creates the output data.
     *
     * @param entries the saved entries, already in display order
     */
    public ViewWatchlistOutputData(List<WatchlistEntry> entries) {
        this.entries = List.copyOf(entries);
    }

    /** Returns the saved entries, soonest approach first. */
    public List<WatchlistEntry> getEntries() {
        return entries;
    }
}
