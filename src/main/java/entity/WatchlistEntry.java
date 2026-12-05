package entity;

import java.time.LocalDate;

/**
 * An asteroid close approach that the user saved to the watchlist, with the day it was saved.
 */
public final class WatchlistEntry {

    private final CelestialHazard hazard;
    private final LocalDate savedOn;

    /**
     * Creates a watchlist entry.
     *
     * @param hazard the saved close approach (not null)
     * @param savedOn the day the user saved it (not null)
     * @throws IllegalArgumentException if a value is missing
     */
    public WatchlistEntry(CelestialHazard hazard, LocalDate savedOn) {
        if (hazard == null) {
            throw new IllegalArgumentException("Hazard must not be null.");
        }
        if (savedOn == null) {
            throw new IllegalArgumentException("Saved date must not be null.");
        }
        this.hazard = hazard;
        this.savedOn = savedOn;
    }

    /**
     * Returns whether this entry is for the same close approach: the same asteroid (NASA ID)
     * on the same approach date. Such a duplicate is not saved twice (UC2 extension 2a).
     *
     * @param other the close approach to compare with
     * @return {@code true} if it is the same close approach
     */
    public boolean isFor(CelestialHazard other) {
        return other != null
                && hazard.getId().equals(other.getId())
                && hazard.getApproachDate().equals(other.getApproachDate());
    }

    public CelestialHazard getHazard() {
        return hazard;
    }

    public LocalDate getSavedOn() {
        return savedOn;
    }
}
