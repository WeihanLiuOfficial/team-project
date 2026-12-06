package use_case.watchlist;

import entity.WatchlistEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Loads the watchlist and orders it by approach date, soonest first (UC3).
 */
public final class ViewWatchlistInteractor implements ViewWatchlistInputBoundary {

    private static final Comparator<WatchlistEntry> SOONEST_FIRST =
            Comparator.comparing((WatchlistEntry entry) -> entry.getHazard().getApproachDate())
                    .thenComparing(entry -> entry.getHazard().getName())
                    .thenComparing(entry -> entry.getHazard().getId());

    private final WatchlistDataAccessInterface dataAccess;
    private final ViewWatchlistOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param dataAccess where the watchlist is stored
     * @param presenter receives the result
     */
    public ViewWatchlistInteractor(WatchlistDataAccessInterface dataAccess,
                                   ViewWatchlistOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute() {
        List<WatchlistEntry> entries;
        try {
            entries = new ArrayList<>(dataAccess.loadAll());
        } catch (WatchlistStorageException exception) {
            presenter.prepareFailView("Could not read the watchlist.");
            return;
        }
        entries.sort(SOONEST_FIRST);
        presenter.prepareSuccessView(new ViewWatchlistOutputData(entries));
    }
}
