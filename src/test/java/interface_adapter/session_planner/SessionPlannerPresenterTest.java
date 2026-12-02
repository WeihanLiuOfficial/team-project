package interface_adapter.session_planner;

import entity.ObservationSession;
import entity.ObservationTarget;
import entity.TargetEvaluation;
import entity.TelescopeEquipment;
import entity.VisibilityStatus;
import org.junit.jupiter.api.Test;
import use_case.export_checklist.ChecklistFormat;
import use_case.export_checklist.ExportChecklistOutputData;
import use_case.manage_equipment.ManageEquipmentOutputData;
import use_case.manage_sessions.ManageSessionsOutputData;
import use_case.plan_session.PlanSessionInteractor;
import use_case.plan_session.PlanSessionOutputData;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionPlannerPresenterTest {

    private static final TelescopeEquipment SCOPE_200 =
            new TelescopeEquipment("eq-200", "200mm Dobsonian", 200.0, 1200.0, 25.0, 52.0);

    private static final ObservationTarget M31 = new ObservationTarget(
            "M31", "Andromeda Galaxy", "Galaxy", 0.7122, 41.27, 3.44, 10680.0)
            .withEvaluation(new TargetEvaluation(63.23, VisibilityStatus.RESOLVABLE, false, 78.10));

    @Test
    void formatsEquipmentOpticalLimitsPlanRowsSavedSessionsExportAndErrors() {
        SessionPlannerViewModel viewModel = new SessionPlannerViewModel();
        AtomicInteger notifications = new AtomicInteger();
        viewModel.addPropertyChangeListener(event -> {
            assertEquals(SessionPlannerViewModel.STATE_PROPERTY, event.getPropertyName());
            notifications.incrementAndGet();
        });

        SessionPlannerPresenter presenter = new SessionPlannerPresenter(viewModel, ZoneOffset.UTC);

        presenter.prepareSuccessView(new ManageEquipmentOutputData(
                List.of(SCOPE_200), SCOPE_200, "Saved profile."));
        SessionPlannerViewModel.EquipmentOption selected =
                viewModel.getState().getSelectedEquipment();
        assertEquals("0.69\"", selected.getRayleighText());
        assertEquals("14.21 mag", selected.getLimitingMagText());
        assertEquals("48.0x", selected.getMagnificationText());
        assertEquals("1.08 deg (65.0')", selected.getTrueFovText());
        assertFalse(viewModel.getState().isError());

        ObservationSession session = new ObservationSession(
                "sess-1",
                Instant.parse("2026-10-15T02:00:00Z"),
                43.65,
                -79.38,
                SCOPE_200,
                PlanSessionInteractor.OFFLINE_FALLBACK_BANNER,
                true,
                List.of(M31));

        presenter.prepareSuccessView(new PlanSessionOutputData(
                session, true, PlanSessionInteractor.OFFLINE_FALLBACK_BANNER));
        assertTrue(viewModel.getState().isOfflineFallback());
        assertEquals(1, viewModel.getState().getTargetRows().size());
        assertEquals("M31", viewModel.getState().getTargetRows().get(0).getTargetId());
        assertEquals("Resolvable", viewModel.getState().getTargetRows().get(0).getStatusLabel());
        assertEquals("78.1", viewModel.getState().getTargetRows().get(0).getScoreText());

        presenter.prepareSuccessView(new ManageSessionsOutputData(
                List.of(session), session, "Observation session saved."));
        assertEquals(1, viewModel.getState().getSavedSessions().size());
        assertTrue(viewModel.getState().getSavedSessions().get(0)
                .getDisplayLabel().contains("[Offline]"));

        presenter.prepareSuccessView(new ExportChecklistOutputData(
                "plan.csv", ChecklistFormat.CSV, "Exported CSV checklist to plan.csv"));
        assertTrue(viewModel.getState().getStatusMessage().contains("plan.csv"));
        assertFalse(viewModel.getState().isError());

        presenter.prepareFailView("Latitude must be between -90 and 90 degrees.");
        assertTrue(viewModel.getState().isError());
        assertTrue(viewModel.getState().getStatusMessage().contains("Latitude"));
        assertEquals(1, viewModel.getState().getTargetRows().size());
        assertEquals(5, notifications.get());
    }
}
