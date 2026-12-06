package entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class ObservationReminderTest {
    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 121})
    void invalidLeadTimeIsRejected(int minutes) {
        assertThrows(IllegalArgumentException.class, () -> new ObservationReminder(
                "id", 25544, "ISS", 2000, 2300, 0, 0, 0, minutes, false));
    }

    @ParameterizedTest
    @MethodSource("invalidIdentityFields")
    void rejectsMissingIdentityAndSatelliteDetails(String id, int satelliteId, String name) {
        assertThrows(IllegalArgumentException.class, () -> new ObservationReminder(
                id, satelliteId, name, 2000, 2300, 0, 0, 0, 5, false));
    }

    private static Stream<Arguments>
            invalidIdentityFields() {
        return Stream.of(
                Arguments.of(null, 25544, "ISS"),
                Arguments.of("   ", 25544, "ISS"),
                Arguments.of("id", 0, "ISS"),
                Arguments.of("id", -1, "ISS"),
                Arguments.of("id", 25544, null),
                Arguments.of("id", 25544, "   "));
    }

    @Test
    void invalidCoordinatesAndTimesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ObservationReminder(
                "id", 25544, "ISS", 2000, 2300, Double.NaN, 0, 0, 5, false));
        assertThrows(IllegalArgumentException.class, () -> new ObservationReminder(
                "id", 25544, "ISS", 2000, 1999, 0, 0, 0, 5, false));
    }

    @Test
    void dueWindowIsInclusiveAtReminderButExclusiveAtPassStart() {
        ObservationReminder reminder = new ObservationReminder(
                "id", 25544, "ISS", 2000, 2300, 0, 0, 0, 5, false);
        assertFalse(reminder.isDue(1699));
        assertTrue(reminder.isDue(1700));
        assertFalse(reminder.isDue(2000));
        assertFalse(reminder.markNotified().isDue(1800));
        assertFalse(reminder.isNotified());
    }
}
