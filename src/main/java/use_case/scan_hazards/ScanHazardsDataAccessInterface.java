package use_case.scan_hazards;

import java.time.LocalDate;

/**
 * Provides the close approaches of near-Earth asteroids in a date window.
 */
public interface ScanHazardsDataAccessInterface {

    /**
     * Retrieves every close approach between the two dates, inclusive.
     *
     * <p>Implementations must report every failure as a {@link HazardScanException}, never as
     * an unchecked exception, so that the user always sees a message. A single record with
     * missing or malformed data is not a failure: it is left out and counted in the feed.
     *
     * @param startDate first day of the window
     * @param endDate last day of the window, at most 7 days after {@code startDate}
     * @return the valid close approaches and the number of records skipped as incomplete
     * @throws HazardScanException if NASA cannot be reached or rejects the request
     */
    HazardFeed fetchHazards(LocalDate startDate, LocalDate endDate) throws HazardScanException;
}
