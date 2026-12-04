package use_case.plan_session;

import java.time.Instant;

/**
 * Segregated gateway port for fetching astronomical sky conditions
 * (such as 7Timer! ASTRO cloud cover, seeing, and transparency).
 */
public interface WeatherGatewayInterface {

    /**
     * Fetches astronomical sky conditions for the given observer coordinates and timestamp.
     *
     * @param latitude observer latitude in degrees {@code [-90, 90]}
     * @param longitude observer longitude in degrees {@code [-180, 180]}
     * @param observationTime UTC observation timestamp
     * @return validated {@link SkyConditions} snapshot
     * @throws WeatherGatewayException if the weather service fails, times out, or returns invalid data
     */
    SkyConditions fetchSkyConditions(double latitude,
                                     double longitude,
                                     Instant observationTime) throws WeatherGatewayException;
}
