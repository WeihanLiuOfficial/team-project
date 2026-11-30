package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ThreatLevelTest {

    @ParameterizedTest(name = "KHI {0} -> {1}")
    @CsvSource({
        "-5.0,    NORMAL",
        "-1.0001, NORMAL",
        "-1.0,    WATCH",
        "-0.0001, WATCH",
        "0.0,     WARNING",
        "0.9999,  WARNING",
        "1.0,     CRITICAL",
        "5.0,     CRITICAL"
    })
    void fromKhiUsesInclusiveLowerBounds(double khi, ThreatLevel expected) {
        assertEquals(expected, ThreatLevel.fromKhi(khi));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void fromKhiRejectsNonFiniteValues(double khi) {
        assertThrows(IllegalArgumentException.class, () -> ThreatLevel.fromKhi(khi));
    }

    @Test
    void levelsAreOrderedFromLeastToMostSevere() {
        assertEquals(0, ThreatLevel.NORMAL.ordinal());
        assertEquals(1, ThreatLevel.WATCH.ordinal());
        assertEquals(2, ThreatLevel.WARNING.ordinal());
        assertEquals(3, ThreatLevel.CRITICAL.ordinal());
    }
}
