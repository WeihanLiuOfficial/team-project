package interface_adapter.session_planner;

import entity.ObservationSession;
import entity.TelescopeEquipment;
import org.junit.jupiter.api.Test;
import use_case.export_checklist.ChecklistFormat;
import use_case.export_checklist.ExportChecklistInputBoundary;
import use_case.export_checklist.ExportChecklistInputData;
import use_case.manage_equipment.ManageEquipmentInputBoundary;
import use_case.manage_equipment.ManageEquipmentInputData;
import use_case.manage_sessions.ManageSessionsInputBoundary;
import use_case.plan_session.PlanSessionInputBoundary;
import use_case.plan_session.PlanSessionInputData;
import use_case.plan_session.PlanSessionOutputBoundary;
import use_case.plan_session.PlanSessionOutputData;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionPlannerControllerTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-10-15T02:00:00Z");

    @Test
    void parsesEquipmentAndPlanInputsWithDefaults() {
        AtomicReference<ManageEquipmentInputData> capturedEquipment = new AtomicReference<>();
        AtomicReference<PlanSessionInputData> capturedPlan = new AtomicReference<>();
        AtomicReference<String> capturedError = new AtomicReference<>();

        SessionPlannerController controller = buildController(
                capturedEquipment, capturedPlan, new AtomicReference<>(),
                new AtomicReference<>(), capturedError);

        controller.saveEquipment(null, "Dobsonian", "200", "1200", "25", "");
        assertNull(capturedError.get());
        assertEquals(200.0, capturedEquipment.get().getApertureMm());
        assertEquals(TelescopeEquipment.DEFAULT_EYEPIECE_AFOV_DEG,
                capturedEquipment.get().getEyepieceAfovDeg());

        controller.generatePlan("eq-200", "43.65", "-79.38", "", "");
        assertNull(capturedError.get());
        assertEquals(43.65, capturedPlan.get().getLatitude());
        assertEquals(-79.38, capturedPlan.get().getLongitude());
        assertEquals(FIXED_NOW, capturedPlan.get().getObservationTime());
        assertEquals(PlanSessionInputData.DEFAULT_MIN_ALTITUDE_DEG,
                capturedPlan.get().getMinAltitudeDeg());

        controller.generatePlan("eq-200", "43.65", "-79.38", "2026-10-15 03:30", "20");
        assertEquals(Instant.parse("2026-10-15T03:30:00Z"),
                capturedPlan.get().getObservationTime());
        assertEquals(20.0, capturedPlan.get().getMinAltitudeDeg());
    }

    @Test
    void routesBlankAndMalformedInputsToErrorPresenter() {
        AtomicReference<ManageEquipmentInputData> capturedEquipment = new AtomicReference<>();
        AtomicReference<PlanSessionInputData> capturedPlan = new AtomicReference<>();
        AtomicReference<String> capturedError = new AtomicReference<>();

        SessionPlannerController controller = buildController(
                capturedEquipment, capturedPlan, new AtomicReference<>(),
                new AtomicReference<>(), capturedError);

        controller.saveEquipment(null, "Dob", "", "1200", "25", "52");
        assertNotNull(capturedError.get());
        assertNull(capturedEquipment.get());

        capturedError.set(null);
        controller.saveEquipment(null, "Dob", "abc", "1200", "25", "52");
        assertNotNull(capturedError.get());

        capturedError.set(null);
        controller.generatePlan("eq-1", "", "-79.38", "", "15");
        assertNotNull(capturedError.get());
        assertNull(capturedPlan.get());

        capturedError.set(null);
        controller.generatePlan("eq-1", "north", "-79.38", "", "15");
        assertNotNull(capturedError.get());

        capturedError.set(null);
        controller.generatePlan("eq-1", "43.65", "-79.38", "not-a-timestamp", "15");
        assertNotNull(capturedError.get());
        assertTrue(capturedError.get().contains("ISO-8601"));
    }

    @Test
    void delegatesSessionAndExportActionsCleanly() {
        AtomicReference<String> lastSessionAction = new AtomicReference<>();
        AtomicReference<ExportChecklistInputData> capturedExport = new AtomicReference<>();
        SessionPlannerController controller = buildController(
                new AtomicReference<>(), new AtomicReference<>(),
                lastSessionAction, capturedExport, new AtomicReference<>());

        TelescopeEquipment scope = new TelescopeEquipment("eq-1", "Dob", 200.0, 1200.0, 25.0);
        ObservationSession session = new ObservationSession(
                "sess-1", FIXED_NOW, 43.65, -79.38, scope, "Clear", false, List.of());

        controller.loadInitialData();
        controller.deleteEquipment("eq-1");
        controller.saveSession(session);
        assertEquals("save:sess-1", lastSessionAction.get());

        controller.selectSavedSession("sess-1");
        assertEquals("select:sess-1", lastSessionAction.get());

        controller.deleteSavedSession("sess-1");
        assertEquals("delete:sess-1", lastSessionAction.get());

        controller.exportChecklist(session, ChecklistFormat.MARKDOWN, "plan.md");
        assertEquals(ChecklistFormat.MARKDOWN, capturedExport.get().getFormat());
        assertEquals("plan.md", capturedExport.get().getDestinationPath());
    }

    private static SessionPlannerController buildController(
            AtomicReference<ManageEquipmentInputData> capturedEquipment,
            AtomicReference<PlanSessionInputData> capturedPlan,
            AtomicReference<String> lastSessionAction,
            AtomicReference<ExportChecklistInputData> capturedExport,
            AtomicReference<String> capturedError) {
        ManageEquipmentInputBoundary equipmentUseCase = new ManageEquipmentInputBoundary() {
            @Override
            public void save(ManageEquipmentInputData inputData) {
                capturedEquipment.set(inputData);
            }

            @Override
            public void loadAll() {
                // No-op stub.
            }

            @Override
            public void delete(String equipmentId) {
                // No-op stub.
            }
        };

        PlanSessionInputBoundary planUseCase = capturedPlan::set;

        ManageSessionsInputBoundary sessionsUseCase = new ManageSessionsInputBoundary() {
            @Override
            public void save(ObservationSession session) {
                lastSessionAction.set("save:" + session.getSessionId());
            }

            @Override
            public void loadAll() {
                lastSessionAction.set("loadAll");
            }

            @Override
            public void select(String sessionId) {
                lastSessionAction.set("select:" + sessionId);
            }

            @Override
            public void delete(String sessionId) {
                lastSessionAction.set("delete:" + sessionId);
            }
        };

        ExportChecklistInputBoundary exportUseCase = capturedExport::set;

        PlanSessionOutputBoundary errorPresenter = new PlanSessionOutputBoundary() {
            @Override
            public void prepareSuccessView(PlanSessionOutputData outputData) {
                // Unused in controller tests.
            }

            @Override
            public void prepareFailView(String errorMessage) {
                capturedError.set(errorMessage);
            }
        };

        return new SessionPlannerController(
                equipmentUseCase,
                planUseCase,
                sessionsUseCase,
                exportUseCase,
                errorPresenter,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                ZoneOffset.UTC);
    }
}
