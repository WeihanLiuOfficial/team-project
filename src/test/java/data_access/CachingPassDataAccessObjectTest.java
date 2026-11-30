package data_access;

import entity.SatellitePass;
import org.junit.jupiter.api.Test;
import support.MutableClock;
import use_case.predict_passes.PassPredictionException;
import java.time.Duration;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CachingPassDataAccessObjectTest {
    private final MutableClock clock = new MutableClock(1000);

    private SatellitePass pass(long start) {
        return new SatellitePass(25544, "ISS", start, start + 300, 300,
                45, 90, 180, 270, false);
    }

    @Test
    void identicalQueryHitsCacheUntilExactExpiry() throws Exception {
        int[] requests = {0};
        CachingPassDataAccessObject cache = new CachingPassDataAccessObject(
                (id, lat, lon, alt, days) -> { requests[0]++; return List.of(pass(2000)); },
                clock, Duration.ofMinutes(5));
        cache.fetchPasses(25544, 43, -79, 100, 3);
        clock.now = clock.now.plusSeconds(299);
        cache.fetchPasses(25544, 43, -79, 100, 3);
        assertEquals(1, requests[0]);
        clock.now = clock.now.plusSeconds(1);
        cache.fetchPasses(25544, 43, -79, 100, 3);
        assertEquals(2, requests[0]);
    }

    @Test
    void everyProviderParameterDistinguishesCacheEntries() throws Exception {
        int[] requests = {0};
        CachingPassDataAccessObject cache = new CachingPassDataAccessObject(
                (id, lat, lon, alt, days) -> { requests[0]++; return List.of(); },
                clock, Duration.ofMinutes(5));
        cache.fetchPasses(25544, 43, -79, 100, 3);
        cache.fetchPasses(20580, 43, -79, 100, 3);
        cache.fetchPasses(25544, 44, -79, 100, 3);
        cache.fetchPasses(25544, 43, -80, 100, 3);
        cache.fetchPasses(25544, 43, -79, 200, 3);
        cache.fetchPasses(25544, 43, -79, 100, 7);
        cache.fetchPasses(25544, 43, -79, 100, 3);
        assertEquals(6, requests[0]);
    }

    @Test
    void failedRequestCanBeRetriedImmediately() throws Exception {
        int[] requests = {0};
        CachingPassDataAccessObject cache = new CachingPassDataAccessObject(
                (id, lat, lon, alt, days) -> {
                    if (++requests[0] == 1) { throw new PassPredictionException("failure"); }
                    return List.of();
                }, clock, Duration.ofMinutes(5));
        assertThrows(PassPredictionException.class,
                () -> cache.fetchPasses(25544, 0, 0, 0, 3));
        assertTrue(cache.fetchPasses(25544, 0, 0, 0, 3).isEmpty());
        assertEquals(2, requests[0]);
    }

    @Test
    void startedPassesAreRemovedEvenBeforeCacheExpires() throws Exception {
        CachingPassDataAccessObject cache = new CachingPassDataAccessObject(
                (id, lat, lon, alt, days) -> List.of(pass(1050), pass(2000)),
                clock, Duration.ofMinutes(5));
        assertEquals(2, cache.fetchPasses(25544, 0, 0, 0, 3).size());
        clock.now = clock.now.plusSeconds(50);
        List<SatellitePass> result = cache.fetchPasses(25544, 0, 0, 0, 3);
        assertEquals(1, result.size());
        assertEquals(2000, result.get(0).getStartTime());
        assertThrows(UnsupportedOperationException.class, result::clear);
    }
}
