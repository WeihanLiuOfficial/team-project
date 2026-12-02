package use_case.watchlist;

import entity.CelestialHazard;
import entity.WatchlistEntry;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Saves a selected close approach to the watchlist (UC2).
 */
public final class AddToWatchlistInteractor implements AddToWatchlistInputBoundary {

    private final WatchlistDataAccessInterface dataAccess;
    private final AddToWatchlistOutputBoundary presenter;
    private final Clock clock;

    /**
     * Creates the interactor.
     *
     * @param dataAccess where the watchlist is stored
     * @param presenter receives the outcome
     * @param clock gives today's date for the "saved on" value
     */
    public AddToWatchlistInteractor(WatchlistDataAccessInterface dataAccess,
                                    AddToWatchlistOutputBoundary presenter, Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(AddToWatchlistInputData inputData) {
        if (inputData == null || inputData.getHazard() == null) {
            presenter.prepareFailView("Select an asteroid first.");
            return;
        }
        CelestialHazard hazard = inputData.getHazard();

        List<WatchlistEntry> entries;
        try {
            entries = new ArrayList<>(dataAccess.loadAll());
        }
        catch (WatchlistStorageException exception) {
            // Never write over a watchlist that could not be read (UC3 extension 2b).
            presenter.prepareFailView("Could not read the watchlist.");
            return;
        }
        for (WatchlistEntry entry : entries) {
            if (entry.isFor(hazard)) {
                presenter.prepareFailView("Already in the watchlist.");
                return;
            }
        }

        entries.add(new WatchlistEntry(hazard, LocalDate.now(clock)));
        try {
            dataAccess.saveAll(entries);
        }
        catch (WatchlistStorageException exception) {
            presenter.prepareFailView("Could not save the watchlist.");
            return;
        }
        presenter.prepareSuccessView(hazard.getName());
    }
}
