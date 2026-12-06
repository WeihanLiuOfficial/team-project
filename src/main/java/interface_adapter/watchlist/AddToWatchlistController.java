package interface_adapter.watchlist;

import interface_adapter.scan_hazards.HazardRow;
import java.util.Objects;
import use_case.watchlist.AddToWatchlistInputBoundary;
import use_case.watchlist.AddToWatchlistInputData;

/**
 * Turns "Add to Watchlist" on the selected scan result into a request.
 */
public final class AddToWatchlistController {

    private final AddToWatchlistInputBoundary useCase;

    /**
     * Creates the controller.
     *
     * @param useCase the add-to-watchlist use case
     */
    public AddToWatchlistController(AddToWatchlistInputBoundary useCase) {
        this.useCase = Objects.requireNonNull(useCase);
    }

    /**
     * Saves the asteroid in the selected row.
     *
     * @param selectedRow the selected scan result, or {@code null} if nothing is selected
     */
    public void execute(HazardRow selectedRow) {
        useCase.execute(new AddToWatchlistInputData(
                selectedRow == null ? null : selectedRow.getHazard()));
    }
}
