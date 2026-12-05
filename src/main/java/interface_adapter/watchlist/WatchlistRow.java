package interface_adapter.watchlist;

import interface_adapter.scan_hazards.HazardRow;

/**
 * One saved asteroid as the watchlist screen shows it.
 */
public final class WatchlistRow {
    private final HazardRow hazard;
    private final String savedOn;

    /**
     * Creates a display row.
     *
     * @param hazard the formatted asteroid, shown the same way as in the scan results
     * @param savedOn the day it was saved, as YYYY-MM-DD
     */
    public WatchlistRow(HazardRow hazard, String savedOn) {
        this.hazard = hazard;
        this.savedOn = savedOn;
    }

    public HazardRow getHazard() {
        return hazard;
    }

    public String getSavedOn() {
        return savedOn;
    }
}
