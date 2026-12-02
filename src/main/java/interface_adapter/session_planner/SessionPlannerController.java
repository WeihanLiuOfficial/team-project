package interface_adapter.session_planner;

import entity.ObservationSession;
import entity.TelescopeEquipment;
import use_case.export_checklist.ChecklistFormat;
import use_case.export_checklist.ExportChecklistInputBoundary;
import use_case.export_checklist.ExportChecklistInputData;
import use_case.manage_equipment.ManageEquipmentInputBoundary;
import use_case.manage_equipment.ManageEquipmentInputData;
import use_case.manage_sessions.ManageSessionsInputBoundary;
import use_case.plan_session.PlanSessionInputBoundary;
import use_case.plan_session.PlanSessionInputData;
import use_case.plan_session.PlanSessionOutputBoundary;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

/**
 * Controller converting raw UI actions and text inputs into Member 3 use case calls.
 */
public final class SessionPlannerController {

    private static final DateTimeFormatter LOCAL_TIME_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT);

    private final ManageEquipmentInputBoundary equipmentUseCase;
    private final PlanSessionInputBoundary planSessionUseCase;
    private final ManageSessionsInputBoundary manageSessionsUseCase;
    private final ExportChecklistInputBoundary exportChecklistUseCase;
    private final PlanSessionOutputBoundary errorPresenter;
    private final Clock clock;
    private final ZoneId displayZone;

    /**
     * Constructs a {@code SessionPlannerController} with injected use case boundaries.
     *
     * @param equipmentUseCase equipment management input boundary
     * @param planSessionUseCase session planning input boundary
     * @param manageSessionsUseCase saved session management input boundary
     * @param exportChecklistUseCase checklist export input boundary
     * @param errorPresenter output boundary for input-parsing error messages
     * @param clock clock providing default observation timestamp when input is blank
     * @param displayZone time zone used when parsing local {@code yyyy-MM-dd HH:mm} timestamps
     */
    public SessionPlannerController(ManageEquipmentInputBoundary equipmentUseCase,
                                    PlanSessionInputBoundary planSessionUseCase,
                                    ManageSessionsInputBoundary manageSessionsUseCase,
                                    ExportChecklistInputBoundary exportChecklistUseCase,
                                    PlanSessionOutputBoundary errorPresenter,
                                    Clock clock,
                                    ZoneId displayZone) {
        this.equipmentUseCase = Objects.requireNonNull(equipmentUseCase);
        this.planSessionUseCase = Objects.requireNonNull(planSessionUseCase);
        this.manageSessionsUseCase = Objects.requireNonNull(manageSessionsUseCase);
        this.exportChecklistUseCase = Objects.requireNonNull(exportChecklistUseCase);
        this.errorPresenter = Objects.requireNonNull(errorPresenter);
        this.clock = Objects.requireNonNull(clock);
        this.displayZone = Objects.requireNonNull(displayZone);
    }

    /**
     * Loads saved equipment profiles and saved sessions when the screen opens.
     */
    public void loadInitialData() {
        equipmentUseCase.loadAll();
        manageSessionsUseCase.loadAll();
    }

    /**
     * Parses equipment form fields and invokes the save-equipment use case.
     *
     * @param existingId optional existing ID for updates (blank creates a new profile)
     * @param nameText equipment name text
     * @param apertureText aperture in mm text
     * @param focalLengthText telescope focal length in mm text
     * @param eyepieceText eyepiece focal length in mm text
     * @param afovText optional eyepiece AFOV in degrees text (blank defaults to 52.0)
     */
    public void saveEquipment(String existingId,
                              String nameText,
                              String apertureText,
                              String focalLengthText,
                              String eyepieceText,
                              String afovText) {
        if (isBlank(apertureText) || isBlank(focalLengthText) || isBlank(eyepieceText)) {
            errorPresenter.prepareFailView(
                    "Enter numeric values for aperture, focal length, and eyepiece focal length.");
            return;
        }
        try {
            double apertureMm = Double.parseDouble(apertureText.trim());
            double focalLengthMm = Double.parseDouble(focalLengthText.trim());
            double eyepieceMm = Double.parseDouble(eyepieceText.trim());
            double afovDeg = isBlank(afovText)
                    ? TelescopeEquipment.DEFAULT_EYEPIECE_AFOV_DEG
                    : Double.parseDouble(afovText.trim());

            equipmentUseCase.save(new ManageEquipmentInputData(
                    existingId, nameText, apertureMm, focalLengthMm, eyepieceMm, afovDeg));
        } catch (NumberFormatException exception) {
            errorPresenter.prepareFailView(
                    "Optical dimensions must be valid numbers (aperture, focal lengths, AFOV).");
        }
    }

    /**
     * Deletes the equipment profile with the given identifier.
     *
     * @param equipmentId profile ID to delete
     */
    public void deleteEquipment(String equipmentId) {
        equipmentUseCase.delete(equipmentId);
    }

    /**
     * Parses observer inputs and invokes the session planning use case.
     * Callers should execute this off the Swing EDT because it may query 7Timer! ASTRO.
     *
     * @param equipmentId selected equipment profile ID
     * @param latitudeText latitude text in degrees
     * @param longitudeText longitude text in degrees
     * @param observationTimeText optional UTC ISO-8601 or {@code yyyy-MM-dd HH:mm} local time
     * @param minAltitudeText optional minimum altitude cutoff in degrees (blank defaults to 15.0)
     */
    public void generatePlan(String equipmentId,
                             String latitudeText,
                             String longitudeText,
                             String observationTimeText,
                             String minAltitudeText) {
        if (isBlank(latitudeText) || isBlank(longitudeText)) {
            errorPresenter.prepareFailView("Please enter observer latitude and longitude.");
            return;
        }

        double latitude;
        double longitude;
        double minAltitudeDeg;
        try {
            latitude = Double.parseDouble(latitudeText.trim());
            longitude = Double.parseDouble(longitudeText.trim());
            minAltitudeDeg = isBlank(minAltitudeText)
                    ? PlanSessionInputData.DEFAULT_MIN_ALTITUDE_DEG
                    : Double.parseDouble(minAltitudeText.trim());
        } catch (NumberFormatException exception) {
            errorPresenter.prepareFailView(
                    "Enter numeric values for latitude, longitude, and minimum altitude.");
            return;
        }

        Instant observationTime;
        try {
            observationTime = parseObservationTime(observationTimeText);
        } catch (DateTimeParseException exception) {
            errorPresenter.prepareFailView(
                    "Enter time as UTC ISO-8601 (e.g., 2026-10-15T02:00:00Z) "
                            + "or yyyy-MM-dd HH:mm, or leave blank for now.");
            return;
        }

        planSessionUseCase.execute(new PlanSessionInputData(
                equipmentId, latitude, longitude, observationTime, minAltitudeDeg));
    }

    /**
     * Saves the currently displayed observation session.
     *
     * @param session observation session to persist
     */
    public void saveSession(ObservationSession session) {
        manageSessionsUseCase.save(session);
    }

    /**
     * Loads a previously saved session into the checklist table.
     *
     * @param sessionId identifier of the session to load
     */
    public void selectSavedSession(String sessionId) {
        manageSessionsUseCase.select(sessionId);
    }

    /**
     * Deletes a previously saved session.
     *
     * @param sessionId identifier of the session to delete
     */
    public void deleteSavedSession(String sessionId) {
        manageSessionsUseCase.delete(sessionId);
    }

    /**
     * Exports the current observation session checklist to CSV or Markdown.
     *
     * @param session observation session to export
     * @param format desired export format
     * @param destinationPath target file path
     */
    public void exportChecklist(ObservationSession session,
                                ChecklistFormat format,
                                String destinationPath) {
        exportChecklistUseCase.execute(
                new ExportChecklistInputData(session, format, destinationPath));
    }

    private Instant parseObservationTime(String text) {
        if (isBlank(text)) {
            return clock.instant();
        }
        String trimmed = text.trim();
        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException firstFailure) {
            LocalDateTime localDateTime = LocalDateTime.parse(trimmed, LOCAL_TIME_FORMAT);
            return localDateTime.atZone(displayZone).toInstant();
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
