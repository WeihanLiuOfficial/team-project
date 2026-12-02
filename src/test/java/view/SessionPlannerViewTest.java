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
}
