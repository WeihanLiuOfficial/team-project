package data_access;

import entity.SatellitePass;
import use_case.predict_passes.PassPredictionException;
import use_case.predict_passes.PredictPassesDataAccessInterface;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Small in-memory cache; failures are never cached and expired passes are not reused. */
public final class CachingPassDataAccessObject implements PredictPassesDataAccessInterface {
    private static final int MAX_ENTRIES = 64;
    private final PredictPassesDataAccessInterface source;
    private final Clock clock;
    private final Duration lifetime;
    private final Map<List<Number>, Entry> cache = new LinkedHashMap<>(16, 0.75f, true);

    /** Wraps a prediction source with a cache whose positive lifetime uses the supplied clock. */
    public CachingPassDataAccessObject(PredictPassesDataAccessInterface source,
                                      Clock clock, Duration lifetime) {
        this.source = Objects.requireNonNull(source);
        this.clock = Objects.requireNonNull(clock);
        this.lifetime = Objects.requireNonNull(lifetime);
        if (lifetime.isNegative() || lifetime.isZero()) {
            throw new IllegalArgumentException("Cache lifetime must be positive.");
        }
    }

    @Override
    public synchronized List<SatellitePass> fetchPasses(int satelliteId, double latitude,
            double longitude, double altitudeMeters, int days) throws PassPredictionException {
        List<Number> key = List.of(satelliteId, latitude, longitude, altitudeMeters, days);
        Instant now = clock.instant();
        cache.entrySet().removeIf(item -> !now.isBefore(item.getValue().expires));
        Entry entry = cache.get(key);
        if (entry == null) {
            List<SatellitePass> passes = List.copyOf(source.fetchPasses(
                    satelliteId, latitude, longitude, altitudeMeters, days));
            entry = new Entry(passes, clock.instant().plus(lifetime));
            if (cache.size() >= MAX_ENTRIES) {
                cache.remove(cache.keySet().iterator().next());
            }
            cache.put(key, entry);
        }
        long currentTime = clock.instant().getEpochSecond();
        return entry.passes.stream().filter(pass -> pass.getStartTime() > currentTime)
                .collect(Collectors.toUnmodifiableList());
    }

    private static final class Entry {
        private final List<SatellitePass> passes;
        private final Instant expires;

        private Entry(List<SatellitePass> passes, Instant expires) {
            this.passes = passes;
            this.expires = expires;
        }
    }
}
