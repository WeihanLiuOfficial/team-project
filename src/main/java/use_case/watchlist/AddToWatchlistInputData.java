package use_case.watchlist;

import entity.CelestialHazard;

/**
 * The close approach the user selected in the scan results.
 */
public final class AddToWatchlistInputData {
    private final CelestialHazard hazard;

    /**
     * Creates the request.
     *
     * @param hazard the selected close approach, or {@code null} if nothing is selected
     */
    public AddToWatchlistInputData(CelestialHazard hazard) {
        this.hazard = hazard;
    }

    public CelestialHazard getHazard() {
        return hazard;
    }
}
