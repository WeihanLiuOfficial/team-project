package view;

import app.SessionPlannerAppBuilder;
import data_access.FileChecklistWriter;
import data_access.InMemoryEquipmentDataAccessObject;
import data_access.InMemorySessionDataAccessObject;
import data_access.MessierCatalogCsvGateway;
import interface_adapter.session_planner.SessionPlannerController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.export_checklist.ChecklistFormat;
import use_case.plan_session.PlanSessionInteractor;
import use_case.plan_session.SkyConditions;
import use_case.plan_session.WeatherGatewayException;
import use_case.plan_session.WeatherGatewayInterface;

import javax.swing.SwingUtilities;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionPlannerViewTest {

    private static final Instant SPEC_TIME = Instant.parse("2026-10-15T02:00:00Z");

    @Test
    void runsEndToEndPlanningFallbackPersistenceAndExportHeadlessly(@TempDir Path tempDir)
            throws Exception {
        AtomicBoolean simulateWeatherFailure = new AtomicBoolean(false);
        WeatherGatewayInterface toggleWeather = (lat, lon, time) -> {
            if (simulateWeatherFailure.get()) {
                throw new WeatherGatewayException("Simulated 7Timer outage");
            }
            return new SkyConditions(1, 1, 1);
        };

        AtomicReference<SessionPlannerView> viewRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            SessionPlannerView panel = SessionPlannerAppBuilder.buildPanel(
                    new InMemoryEquipmentDataAccessObject(),
                    new InMemorySessionDataAccessObject(),
                    new MessierCatalogCsvGateway(),
                    toggleWeather,
                    new FileChecklistWriter(),
                    Clock.fixed(SPEC_TIME, ZoneOffset.UTC),
                    ZoneOffset.UTC);
            viewRef.set(panel);
        });

        SessionPlannerView view = viewRef.get();
        SessionPlannerController controller = view.getController();

        SwingUtilities.invokeAndWait(() -> {
            assertFalse(view.isExportEnabled());

            controller.saveEquipment(null, "200mm Dobsonian", "200", "1200", "25", "52");
            assertEquals("0.69\"", view.getRayleighGaugeText());
            assertEquals("14.21 mag", view.getLimitingMagGaugeText());

            String equipmentId = view.getViewModel().getState().getSelectedEquipment().getId();
            controller.generatePlan(equipmentId, "43.65", "-79.38", "2026-10-15T02:00:00Z", "15.0");

            assertTrue(view.getChecklistRowCount() > 5);
            assertTrue(view.isExportEnabled());
            assertTrue(view.getSkyBannerText().startsWith("Clear skies"));
            assertFalse(view.getViewModel().getState().isOfflineFallback());

            controller.saveSession(view.getViewModel().getState().getCurrentSession());
            assertEquals(1, view.getSavedSessionsCount());

            simulateWeatherFailure.set(true);
            controller.generatePlan(equipmentId, "43.65", "-79.38", "2026-10-15T02:00:00Z", "15.0");
            assertEquals(PlanSessionInteractor.OFFLINE_FALLBACK_BANNER, view.getSkyBannerText());
            assertTrue(view.getViewModel().getState().isOfflineFallback());
            assertTrue(view.getChecklistRowCount() > 5);

            Path csvOut = tempDir.resolve("checklist.csv");
            Path mdOut = tempDir.resolve("checklist.md");
            controller.exportChecklist(
                    view.getViewModel().getState().getCurrentSession(),
                    ChecklistFormat.CSV,
                    csvOut.toString());
            controller.exportChecklist(
                    view.getViewModel().getState().getCurrentSession(),
                    ChecklistFormat.MARKDOWN,
                    mdOut.toString());

            view.disposeView();
        });

        String csvContent = Files.readString(tempDir.resolve("checklist.csv"),
                StandardCharsets.UTF_8);
        String mdContent = Files.readString(tempDir.resolve("checklist.md"),
                StandardCharsets.UTF_8);
        assertTrue(csvContent.contains("M31,Andromeda Galaxy"));
        assertTrue(mdContent.contains("# Observation Session Checklist"));
        assertTrue(mdContent.contains("200mm Dobsonian"));
    }

    @Test
    void preservesSwitchedEquipmentProfileAcrossPlanErrorsAndSessionReloads() throws Exception {
        AtomicReference<SessionPlannerView> viewRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            SessionPlannerView panel = SessionPlannerAppBuilder.buildPanel(
                    new InMemoryEquipmentDataAccessObject(),
                    new InMemorySessionDataAccessObject(),
                    new MessierCatalogCsvGateway(),
                    (lat, lon, time) -> new SkyConditions(1, 1, 1),
                    new FileChecklistWriter(),
                    Clock.fixed(SPEC_TIME, ZoneOffset.UTC),
                    ZoneOffset.UTC);
            viewRef.set(panel);
        });

        SessionPlannerView view = viewRef.get();
        SessionPlannerController controller = view.getController();

        SwingUtilities.invokeAndWait(() -> {
            controller.saveEquipment(null, "50mm Refractor", "50", "600", "25", "52");
            String refractorId = view.getSelectedEquipmentId();
            controller.saveEquipment(null, "200mm Dobsonian", "200", "1200", "25", "52");
            String dobId = view.getSelectedEquipmentId();
            assertEquals("0.69\"", view.getRayleighGaugeText());

            controller.generatePlan(dobId, "43.65", "-79.38", "2026-10-15T02:00:00Z", "15.0");
            String dobSessionId =
                    view.getViewModel().getState().getCurrentSession().getSessionId();
            controller.saveSession(view.getViewModel().getState().getCurrentSession());

            // Switch dropdown manually to 50mm Refractor and ensure errors do not snap it back
            view.selectEquipmentById(refractorId);
            assertEquals(refractorId, view.getSelectedEquipmentId());
            assertEquals("2.76\"", view.getRayleighGaugeText());
            assertEquals("11.19 mag", view.getLimitingMagGaugeText());

            controller.generatePlan(
                    refractorId, "999", "-79.38", "2026-10-15T02:00:00Z", "15.0");
            assertEquals(refractorId, view.getSelectedEquipmentId());
            assertEquals("2.76\"", view.getRayleighGaugeText());

            // Generating a valid plan with 50mm Refractor keeps 50mm selected and gauges synced
            controller.generatePlan(
                    refractorId, "43.65", "-79.38", "2026-10-15T02:00:00Z", "15.0");
            assertEquals(refractorId, view.getSelectedEquipmentId());
            assertEquals("2.76\"", view.getRayleighGaugeText());
            assertEquals("11.19 mag", view.getLimitingMagGaugeText());

            // Loading the saved 200mm session switches dropdown and gauges back to 200mm Dobsonian
            controller.selectSavedSession(dobSessionId);
            assertEquals(dobId, view.getSelectedEquipmentId());
            assertEquals("0.69\"", view.getRayleighGaugeText());
            assertEquals("14.21 mag", view.getLimitingMagGaugeText());

            // Editing the active profile refreshes optical gauges immediately with new values
            controller.saveEquipment(dobId, "250mm Dobsonian", "250", "1250", "25", "52");
            assertEquals(dobId, view.getSelectedEquipmentId());
            assertEquals("0.55\"", view.getRayleighGaugeText());
            assertEquals("14.69 mag", view.getLimitingMagGaugeText());

            // Prefilling observer location and time updates fields and status bar cleanly
            view.prefillObserverAndTime(43.6512, -79.3832, SPEC_TIME, "ISS pass");
            assertEquals("43.6512", view.getLatitudeInput());
            assertEquals("-79.3832", view.getLongitudeInput());
            assertEquals("2026-10-15T02:00:00Z", view.getObservationTimeInput());
            assertTrue(view.getStatusText().contains("ISS pass"));

            view.disposeView();
        });
    }
}
