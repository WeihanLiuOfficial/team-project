package support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Controllable time for deterministic tests without sleeping. */
public final class MutableClock extends Clock {
    public Instant now;

    public MutableClock(long epochSecond) { now = Instant.ofEpochSecond(epochSecond); }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
    @Override public Instant instant() { return now; }
}
