package entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable domain entity representing a planned stargazing observation session.
 *
 * <p>Captures the session timestamp, observer coordinates, selected {@link TelescopeEquipment},
 * sky/weather summary (or offline fallback note), ordered list of planned
 * {@link ObservationTarget}s, and optional linked Member 4 {@link ObservationReminder} IDs.
 */
public final class ObservationSession {

    /** Minimum valid observer latitude, in degrees. */
    public static final double MIN_LATITUDE_DEG = -90.0;

    /** Maximum valid observer latitude, in degrees. */
    public static final double MAX_LATITUDE_DEG = 90.0;

    /** Minimum valid observer longitude, in degrees. */
    public static final double MIN_LONGITUDE_DEG = -180.0;

    /** Maximum valid observer longitude, in degrees. */
    public static final double MAX_LONGITUDE_DEG = 180.0;

    private final String sessionId;
    private final Instant observationTime;
    private final double observerLatitude;
    private final double observerLongitude;
    private final TelescopeEquipment equipment;
    private final String weatherSummary;
    private final boolean offlineFallback;
    private final List<ObservationTarget> plannedTargets;
    private final List<String> linkedReminderIds;

    /**
     * Constructs a validated {@code ObservationSession} with optional linked reminder IDs.
     *
     * @param sessionId non-blank unique session identifier
     * @param observationTime non-null UTC observation timestamp
     * @param observerLatitude observer latitude in degrees {@code [-90, 90]}
     * @param observerLongitude observer longitude in degrees {@code [-180, 180]}
     * @param equipment non-null selected telescope equipment profile
     * @param weatherSummary non-blank sky condition summary or offline fallback banner text
     * @param offlineFallback {@code true} if the session was generated in optical-only fallback mode
     * @param plannedTargets non-null ordered list of planned targets (no null elements)
     * @param linkedReminderIds non-null list of linked Member 4 reminder IDs (no null/blank entries)
     * @throws IllegalArgumentException if any argument is null, blank, non-finite, or out of range
     */
    public ObservationSession(String sessionId,
                              Instant observationTime,
                              double observerLatitude,
                              double observerLongitude,
                              TelescopeEquipment equipment,
                              String weatherSummary,
                              boolean offlineFallback,
                              List<ObservationTarget> plannedTargets,
                              List<String> linkedReminderIds) {
        requireNonBlank(sessionId, "Session ID");
        if (observationTime == null) {
            throw new IllegalArgumentException("Observation time must not be null.");
        }
        validateCoordinate(observerLatitude, MIN_LATITUDE_DEG, MAX_LATITUDE_DEG, "Latitude");
        validateCoordinate(observerLongitude, MIN_LONGITUDE_DEG, MAX_LONGITUDE_DEG, "Longitude");
        if (equipment == null) {
            throw new IllegalArgumentException("Telescope equipment must not be null.");
        }
        requireNonBlank(weatherSummary, "Weather summary");
        if (plannedTargets == null) {
            throw new IllegalArgumentException("Planned targets list must not be null.");
        }
        for (ObservationTarget target : plannedTargets) {
            if (target == null) {
                throw new IllegalArgumentException("Planned targets list must not contain null.");
            }
        }
        if (linkedReminderIds == null) {
            throw new IllegalArgumentException("Linked reminder IDs list must not be null.");
        }
        Set<String> sanitizedReminders = new LinkedHashSet<>();
        for (String reminderId : linkedReminderIds) {
            requireNonBlank(reminderId, "Linked reminder ID");
            sanitizedReminders.add(reminderId.trim());
        }

        this.sessionId = sessionId.trim();
        this.observationTime = observationTime;
        this.observerLatitude = observerLatitude;
        this.observerLongitude = observerLongitude;
        this.equipment = equipment;
        this.weatherSummary = weatherSummary.trim();
        this.offlineFallback = offlineFallback;
        this.plannedTargets = List.copyOf(plannedTargets);
        this.linkedReminderIds = List.copyOf(sanitizedReminders);
    }

    /**
     * Constructs a validated {@code ObservationSession} with no linked satellite reminders.
     *
     * @param sessionId non-blank unique session identifier
     * @param observationTime non-null UTC observation timestamp
     * @param observerLatitude observer latitude in degrees {@code [-90, 90]}
     * @param observerLongitude observer longitude in degrees {@code [-180, 180]}
     * @param equipment non-null selected telescope equipment profile
     * @param weatherSummary non-blank sky condition summary or offline fallback banner text
     * @param offlineFallback {@code true} if the session was generated in optical-only fallback mode
     * @param plannedTargets non-null ordered list of planned targets (no null elements)
     * @throws IllegalArgumentException if any argument is null, blank, non-finite, or out of range
     */
    public ObservationSession(String sessionId,
                              Instant observationTime,
                              double observerLatitude,
                              double observerLongitude,
                              TelescopeEquipment equipment,
                              String weatherSummary,
                              boolean offlineFallback,
                              List<ObservationTarget> plannedTargets) {
        this(sessionId, observationTime, observerLatitude, observerLongitude, equipment,
                weatherSummary, offlineFallback, plannedTargets, List.of());
    }

    /**
     * Returns a new {@code ObservationSession} with the given satellite reminder ID linked
     * (or this instance unchanged if the trimmed ID is already linked).
     *
     * @param reminderId non-blank Member 4 {@link ObservationReminder} identifier
     * @return a session containing {@code reminderId} in {@link #getLinkedReminderIds()}
     * @throws IllegalArgumentException if {@code reminderId} is null or blank
     */
    public ObservationSession withLinkedReminderId(String reminderId) {
        requireNonBlank(reminderId, "Linked reminder ID");
        String trimmedId = reminderId.trim();
        if (linkedReminderIds.contains(trimmedId)) {
            return this;
        }
        List<String> updatedIds = new ArrayList<>(linkedReminderIds);
        updatedIds.add(trimmedId);
        return new ObservationSession(
                sessionId,
                observationTime,
                observerLatitude,
                observerLongitude,
                equipment,
                weatherSummary,
                offlineFallback,
                plannedTargets,
                updatedIds);
    }

    /**
     * Returns the unique session identifier.
     *
     * @return the trimmed session ID
     */
    public String getSessionId() {
        return sessionId;
    }

    /**
     * Returns the UTC timestamp for this observation session.
     *
     * @return observation timestamp
     */
    public Instant getObservationTime() {
        return observationTime;
    }

    /**
     * Returns the observer's geographic latitude in degrees.
     *
     * @return latitude in degrees {@code [-90, 90]}
     */
    public double getObserverLatitude() {
        return observerLatitude;
    }

    /**
     * Returns the observer's geographic longitude in degrees.
     *
     * @return longitude in degrees {@code [-180, 180]}
     */
    public double getObserverLongitude() {
        return observerLongitude;
    }

    /**
     * Returns the selected telescope equipment profile for this session.
     *
     * @return telescope equipment
     */
    public TelescopeEquipment getEquipment() {
        return equipment;
    }

    /**
     * Returns the weather summary or offline-mode notice associated with this session.
     *
     * @return trimmed weather summary
     */
    public String getWeatherSummary() {
        return weatherSummary;
    }

    /**
     * Returns whether this session was evaluated using optical-only fallback mode.
     *
     * @return {@code true} if 7Timer! weather data was unavailable
     */
    public boolean isOfflineFallback() {
        return offlineFallback;
    }

    /**
     * Returns an unmodifiable ordered list of planned observation targets.
     *
     * @return unmodifiable list of planned targets
     */
    public List<ObservationTarget> getPlannedTargets() {
        return plannedTargets;
    }

    /**
     * Returns an unmodifiable ordered list of linked Member 4 satellite reminder IDs.
     *
     * @return unmodifiable list of linked reminder IDs
     */
    public List<String> getLinkedReminderIds() {
        return linkedReminderIds;
    }

    private static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
    }

    private static void validateCoordinate(double value, double min, double max, String fieldName) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " must be between " + min + " and " + max
                            + " degrees, got: " + value);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ObservationSession)) {
            return false;
        }
        ObservationSession that = (ObservationSession) other;
        return Double.compare(that.observerLatitude, observerLatitude) == 0
                && Double.compare(that.observerLongitude, observerLongitude) == 0
                && offlineFallback == that.offlineFallback
                && Objects.equals(sessionId, that.sessionId)
                && Objects.equals(observationTime, that.observationTime)
                && Objects.equals(equipment, that.equipment)
                && Objects.equals(weatherSummary, that.weatherSummary)
                && Objects.equals(plannedTargets, that.plannedTargets)
                && Objects.equals(linkedReminderIds, that.linkedReminderIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                sessionId,
                observationTime,
                observerLatitude,
                observerLongitude,
                equipment,
                weatherSummary,
                offlineFallback,
                plannedTargets,
                linkedReminderIds);
    }

    @Override
    public String toString() {
        return "ObservationSession{"
                + "sessionId='" + sessionId + '\''
                + ", observationTime=" + observationTime
                + ", observerLatitude=" + observerLatitude
                + ", observerLongitude=" + observerLongitude
                + ", equipment=" + equipment
                + ", weatherSummary='" + weatherSummary + '\''
                + ", offlineFallback=" + offlineFallback
                + ", plannedTargets=" + plannedTargets
                + ", linkedReminderIds=" + linkedReminderIds
                + '}';
    }
}
