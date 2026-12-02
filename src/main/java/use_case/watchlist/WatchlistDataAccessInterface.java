package use_case.watchlist;

import entity.WatchlistEntry;
import java.util.List;

/**
 * Stores the watchlist so that it survives an application restart.
 */
public interface WatchlistDataAccessInterface {

    /**
     * Loads every saved entry.
     *
     * @return the saved entries; empty if nothing has been saved yet
     * @throws WatchlistStorageException if the stored data cannot be read
     */
    List<WatchlistEntry> loadAll() throws WatchlistStorageException;

    /**
     * Replaces the stored watchlist. If saving fails, the previously stored data is unchanged.
     *
     * @param entries every entry to keep
     * @throws WatchlistStorageException if the data cannot be written
     */
    void saveAll(List<WatchlistEntry> entries) throws WatchlistStorageException;
}
