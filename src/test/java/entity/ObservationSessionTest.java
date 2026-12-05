package entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObservationSessionTest {

    private static final Instant SESSION_TIME = Instant.parse("2026-10-15T02:00:00Z");

    private static final TelescopeEquipment DOBSONIAN =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0);

    private static final ObservationTarget M31_EVALUATED = new ObservationTarget(
            "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0)
            .withEvaluation(new TargetEvaluation(63.23, VisibilityStatus.RESOLVABLE, false, 78.10));

    private static final ObservationTarget M57_EVALUATED = new ObservationTarget(
            "M57", "Ring Nebula", "Planetary Nebula", 18.8931, 33.03, 8.80, 86.0)
            .withEvaluation(new TargetEvaluation(49.40, VisibilityStatus.RESOLVABLE, true, 77.49));

    @Test
    void storesTrimmedFieldsAndCopiesTargetListDefensively() {
        List<ObservationTarget> mutableTargets = new ArrayList<>();
        mutableTargets.add(M31_EVALUATED);

        ObservationSession session = new ObservationSession(
                " sess-1 ",
                SESSION_TIME,
                43.65,
                -79.38,
                DOBSONIAN,
                " Clear skies (cloud 1/9, seeing 1/8, transparency 1/8) ",
                false,
                mutableTargets);

        mutableTargets.add(M57_EVALUATED);

        assertEquals("sess-1", session.getSessionId());
        assertEquals(SESSION_TIME, session.getObservationTime());
        assertEquals(43.65, session.getObserverLatitude());
        assertEquals(-79.38, session.getObserverLongitude());
        assertEquals(DOBSONIAN, session.getEquipment());
        assertEquals("Clear skies (cloud 1/9, seeing 1/8, transparency 1/8)",
                session.getWeatherSummary());
        assertFalse(session.isOfflineFallback());
        assertEquals(List.of(M31_EVALUATED), session.getPlannedTargets());
        assertTrue(session.getLinkedReminderIds().isEmpty());
        assertThrows(UnsupportedOperationException.class,
                () -> session.getPlannedTargets().add(M57_EVALUATED));
    }

    @Test
    void sanitizesAndDeduplicatesLinkedReminderIdsAndSupportsLinking() {
        List<String> mutableReminders = new ArrayList<>(List.of(" rem-1 ", "rem-2", "rem-1"));
        ObservationSession session = new ObservationSession(
                "sess-2",
                SESSION_TIME,
                -90.0,
                180.0,
                DOBSONIAN,
                "Offline optical-only mode",
                true,
                List.of(),
                mutableReminders);

        mutableReminders.add("rem-3");

        assertTrue(session.isOfflineFallback());
        assertEquals(List.of("rem-1", "rem-2"), session.getLinkedReminderIds());
        assertThrows(UnsupportedOperationException.class,
                () -> session.getLinkedReminderIds().add("rem-9"));

        assertSame(session, session.withLinkedReminderId(" rem-1 "));

        ObservationSession updated = session.withLinkedReminderId(" rem-3 ");
        assertEquals(List.of("rem-1", "rem-2"), session.getLinkedReminderIds());
        assertEquals(List.of("rem-1", "rem-2", "rem-3"), updated.getLinkedReminderIds());
    }

    @Test
    void acceptsBoundaryCoordinates() {
        ObservationSession session = new ObservationSession(
                "sess-bounds", SESSION_TIME, 90.0, -180.0, DOBSONIAN, "Clear", false, List.of());

        assertEquals(90.0, session.getObserverLatitude());
        assertEquals(-180.0, session.getObserverLongitude());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsBlankSessionId(String invalidId) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession(invalidId, SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, List.of()));
    }

    @Test
    void rejectsNullObservationTime() {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", null, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, List.of()));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-90.1, 90.1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidLatitude(double invalidLat) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, invalidLat, -79.38,
                        DOBSONIAN, "Clear", false, List.of()));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-180.1, 180.1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void rejectsInvalidLongitude(double invalidLon) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, invalidLon,
                        DOBSONIAN, "Clear", false, List.of()));
    }

    @Test
    void rejectsNullEquipment() {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        null, "Clear", false, List.of()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n"})
    void rejectsBlankWeatherSummary(String invalidSummary) {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, invalidSummary, false, List.of()));
    }

    @Test
    void rejectsNullPlannedTargetsOrNullElement() {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, null));

        List<ObservationTarget> withNull = Arrays.asList(M31_EVALUATED, null);
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, withNull));
    }

    @Test
    void rejectsNullOrBlankLinkedReminderIds() {
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, List.of(), null));

        List<String> withNull = Arrays.asList("rem-1", null);
        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, List.of(), withNull));

        assertThrows(IllegalArgumentException.class, () ->
                new ObservationSession("sess-1", SESSION_TIME, 43.65, -79.38,
                        DOBSONIAN, "Clear", false, List.of(), List.of("   ")));

        ObservationSession valid = new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", false, List.of());
        assertThrows(IllegalArgumentException.class, () -> valid.withLinkedReminderId(null));
        assertThrows(IllegalArgumentException.class, () -> valid.withLinkedReminderId("  "));
    }

    @Test
    void equalsHashCodeAndToStringReflectAllFields() {
        ObservationSession base = new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1"));
        ObservationSession same = new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1"));

        assertEquals(base, base);
        assertEquals(base, same);
        assertEquals(base.hashCode(), same.hashCode());
        assertNotEquals(base, null);
        assertNotEquals(base, "session");

        TelescopeEquipment otherScope =
                new TelescopeEquipment("eq-50", "50mm", 50.0, 600.0, 25.0);

        assertNotEquals(base, new ObservationSession(
                "sess-2", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME.plusSeconds(60), 43.65, -79.38, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 40.0, -79.38, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -80.0, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, otherScope, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Cloudy", false,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", true,
                List.of(M31_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", false,
                List.of(M57_EVALUATED), List.of("rem-1")));
        assertNotEquals(base, new ObservationSession(
                "sess-1", SESSION_TIME, 43.65, -79.38, DOBSONIAN, "Clear", false,
                List.of(M31_EVALUATED), List.of("rem-2")));

        String text = base.toString();
        assertTrue(text.contains("sess-1"));
        assertTrue(text.contains("Clear"));
        assertTrue(text.contains("rem-1"));
    }
}
