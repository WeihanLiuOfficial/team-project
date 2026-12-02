package interface_adapter.session_planner;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import interface_adapter.session_planner.SessionPlannerViewModel.EquipmentOption;
import interface_adapter.session_planner.SessionPlannerViewModel.SessionSummaryItem;
import interface_adapter.session_planner.SessionPlannerViewModel.TargetRow;
import use_case.export_checklist.ExportChecklistOutputBoundary;
import use_case.export_checklist.ExportChecklistOutputData;
import use_case.manage_equipment.ManageEquipmentOutputBoundary;
import use_case.manage_equipment.ManageEquipmentOutputData;
import use_case.manage_sessions.ManageSessionsOutputBoundary;
import use_case.manage_sessions.ManageSessionsOutputData;
import use_case.plan_session.PlanSessionOutputBoundary;
import use_case.plan_session.PlanSessionOutputData;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Presenter formatting Member 3 use case outputs into immutable {@link SessionPlannerViewModel}
 * state updates without touching Swing components.
 */
public final class SessionPlannerPresenter implements
        ManageEquipmentOutputBoundary,
        PlanSessionOutputBoundary,
        ManageSessionsOutputBoundary,
        ExportChecklistOutputBoundary {

    private static final double ARCMINUTES_PER_DEGREE = 60.0;
    private static final String NOT_AVAILABLE = "N/A";

    private final SessionPlannerViewModel viewModel;
    private final DateTimeFormatter sessionTimeFormatter;

    /**
     * Constructs a {@code SessionPlannerPresenter}.
     *
     * @param viewModel non-null session planner view model
     * @param displayZone non-null time zone used for formatting session timestamps
     */
    public SessionPlannerPresenter(SessionPlannerViewModel viewModel, ZoneId displayZone) {
        this.viewModel = Objects.requireNonNull(viewModel, "ViewModel is required.");
        this.sessionTimeFormatter = DateTimeFormatter
                .ofPattern("uuuu-MM-dd HH:mm XXX", Locale.ROOT)
                .withZone(Objects.requireNonNull(displayZone, "Display time zone is required."));
    }

    @Override
    public void prepareSuccessView(ManageEquipmentOutputData outputData) {
        List<EquipmentOption> options = new ArrayList<>();
        for (TelescopeEquipment profile : outputData.getProfiles()) {
            options.add(toEquipmentOption(profile));
        }
        EquipmentOption selected = outputData.getSelectedEquipment()
                .map(SessionPlannerPresenter::toEquipmentOption)
                .orElse(null);
        viewModel.updateEquipment(options, selected, outputData.getMessage());
    }

    @Override
    public void prepareSuccessView(PlanSessionOutputData outputData) {
        ObservationSession session = outputData.getSession();
        EquipmentOption plannedEquipment = toEquipmentOption(session.getEquipment());
        List<TargetRow> rows = toTargetRows(session.getPlannedTargets());
        String statusMessage = "Generated plan with " + rows.size() + " target(s) using "
                + session.getEquipment().getName() + ".";
        viewModel.updatePlannedSession(
                plannedEquipment,
                session,
                rows,
                outputData.getStatusBanner(),
                outputData.isWeatherFallbackUsed(),
                statusMessage);
    }

    @Override
    public void prepareSuccessView(ManageSessionsOutputData outputData) {
        List<SessionSummaryItem> items = new ArrayList<>();
        for (ObservationSession session : outputData.getSessions()) {
            items.add(toSessionSummary(session));
        }

        ObservationSession loaded = outputData.getSelectedSession().orElse(null);
        EquipmentOption loadedEquipment = loaded != null
                ? toEquipmentOption(loaded.getEquipment())
                : null;
        List<TargetRow> loadedRows = loaded != null
                ? toTargetRows(loaded.getPlannedTargets())
                : null;
        String skyBanner = loaded != null ? loaded.getWeatherSummary() : null;
        boolean fallback = loaded != null && loaded.isOfflineFallback();

        viewModel.updateSavedSessions(
                items,
                loaded,
                loadedEquipment,
                loadedRows,
                skyBanner,
                fallback,
                outputData.getMessage());
    }

    @Override
    public void prepareSuccessView(ExportChecklistOutputData outputData) {
        viewModel.updateStatus(outputData.getMessage());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.updateError(errorMessage);
    }

    private static EquipmentOption toEquipmentOption(TelescopeEquipment equipment) {
        double tfovDeg = equipment.getTrueFieldOfViewDeg();
        double tfovArcmin = tfovDeg * ARCMINUTES_PER_DEGREE;
        return new EquipmentOption(
                equipment.getId(),
                equipment.getName(),
                equipment.getApertureMm(),
                equipment.getFocalLengthMm(),
                equipment.getEyepieceFocalLengthMm(),
                equipment.getEyepieceAfovDeg(),
                String.format(Locale.ROOT, "%.2f\"", equipment.getRayleighLimitArcsec()),
                String.format(Locale.ROOT, "%.2f mag", equipment.getLimitingMagnitude()),
                String.format(Locale.ROOT, "%.1fx", equipment.getMagnification()),
                String.format(Locale.ROOT, "%.2f deg (%.1f')", tfovDeg, tfovArcmin));
    }

    private static List<TargetRow> toTargetRows(List<ObservationTarget> targets) {
        List<TargetRow> rows = new ArrayList<>();
        for (ObservationTarget target : targets) {
            String altitudeText = NOT_AVAILABLE;
            String statusLabel = NOT_AVAILABLE;
            String fitsText = NOT_AVAILABLE;
            String scoreText = NOT_AVAILABLE;

            if (target.getEvaluation().isPresent()) {
                TargetEvaluation eval = target.getEvaluation().get();
                altitudeText = String.format(Locale.ROOT, "%.1f deg", eval.getAltitudeDeg());
                statusLabel = eval.getVisibilityStatus().getDisplayLabel();
                fitsText = eval.isFitsInFov() ? "Yes" : "No";
                scoreText = String.format(Locale.ROOT, "%.1f", eval.getViewingScore());
            }

            rows.add(new TargetRow(
                    target.getTargetId(),
                    target.getName(),
                    target.getObjectType(),
                    altitudeText,
                    String.format(Locale.ROOT, "%.2f", target.getApparentMagnitude()),
                    String.format(Locale.ROOT, "%.0f\"", target.getAngularSizeArcsec()),
                    statusLabel,
                    fitsText,
                    scoreText));
        }
        return rows;
    }

    private SessionSummaryItem toSessionSummary(ObservationSession session) {
        String formattedTime = sessionTimeFormatter.format(session.getObservationTime());
        String modeTag = session.isOfflineFallback() ? " [Offline]" : "";
        String label = String.format(
                Locale.ROOT, "%s | %s (%d targets)%s",
                formattedTime,
                session.getEquipment().getName(),
                session.getPlannedTargets().size(),
                modeTag);
        return new SessionSummaryItem(session.getSessionId(), label, session.isOfflineFallback());
    }
}
