package app;

import data_access.FileChecklistWriter;
import data_access.JsonEquipmentDataAccessObject;
import data_access.JsonSessionDataAccessObject;
import data_access.MessierCatalogCsvGateway;
import data_access.SevenTimerWeatherGateway;
import interface_adapter.session_planner.SessionPlannerController;
import interface_adapter.session_planner.SessionPlannerPresenter;
import interface_adapter.session_planner.SessionPlannerViewModel;
import use_case.export_checklist.ChecklistFileWriterInterface;
import use_case.export_checklist.ExportChecklistInputBoundary;
import use_case.export_checklist.ExportChecklistInteractor;
import use_case.manage_equipment.EquipmentDataAccessInterface;
import use_case.manage_equipment.ManageEquipmentInputBoundary;
import use_case.manage_equipment.ManageEquipmentInteractor;
import use_case.manage_sessions.ManageSessionsInputBoundary;
import use_case.manage_sessions.ManageSessionsInteractor;
import use_case.manage_sessions.SessionDataAccessInterface;
import use_case.plan_session.OpticalOnlyStrategy;
import use_case.plan_session.PlanSessionInputBoundary;
import use_case.plan_session.PlanSessionInteractor;
import use_case.plan_session.TargetCatalogGatewayInterface;
import use_case.plan_session.WeatherAugmentedStrategy;
import use_case.plan_session.WeatherGatewayInterface;
import view.SessionPlannerView;

import javax.swing.JFrame;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;

/**
 * Composition root wiring Member 3's DAOs, gateways, strategies, interactors,
 * presenter, controller, and Swing view.
 */
public final class SessionPlannerAppBuilder {

    private static final int FRAME_WIDTH = 1180;
    private static final int FRAME_HEIGHT = 760;
    private static final int MIN_WIDTH = 960;
    private static final int MIN_HEIGHT = 620;

    private SessionPlannerAppBuilder() {
        // Static builder.
    }

    /**
     * Builds a reusable {@link SessionPlannerView} panel backed by production JSON storage,
     * the bundled Messier CSV catalog, and the 7Timer! ASTRO weather gateway.
     *
     * @param equipmentFile local JSON file path for saved telescope profiles
     * @param sessionsFile local JSON file path for saved observation sessions
     * @param clock UTC clock for default observation timestamps
     * @param displayZone local time zone for formatting timestamps
     * @return wired {@link SessionPlannerView} panel ready for embedding in a tab or frame
     */
    public static SessionPlannerView buildPanel(Path equipmentFile,
                                                Path sessionsFile,
                                                Clock clock,
                                                ZoneId displayZone) {
        return buildPanel(
                new JsonEquipmentDataAccessObject(equipmentFile),
                new JsonSessionDataAccessObject(sessionsFile),
                new MessierCatalogCsvGateway(),
                new SevenTimerWeatherGateway(),
                new FileChecklistWriter(),
                clock,
                displayZone);
    }

    /**
     * Builds a {@link SessionPlannerView} panel using explicitly injected persistence and
     * gateway ports (for integration testing or custom team composition).
     *
     * @param equipmentDataAccess equipment persistence port
     * @param sessionDataAccess session persistence port
     * @param catalogGateway celestial target catalog gateway
     * @param weatherGateway astronomical weather forecast gateway
     * @param checklistWriter checklist file writer port
     * @param clock clock for default observation timestamps
     * @param displayZone time zone for timestamp display and local parsing
     * @return wired {@link SessionPlannerView} panel
     */
    public static SessionPlannerView buildPanel(EquipmentDataAccessInterface equipmentDataAccess,
                                                SessionDataAccessInterface sessionDataAccess,
                                                TargetCatalogGatewayInterface catalogGateway,
                                                WeatherGatewayInterface weatherGateway,
                                                ChecklistFileWriterInterface checklistWriter,
                                                Clock clock,
                                                ZoneId displayZone) {
        SessionPlannerViewModel viewModel = new SessionPlannerViewModel();
        SessionPlannerPresenter presenter = new SessionPlannerPresenter(viewModel, displayZone);

        ManageEquipmentInputBoundary equipmentUseCase =
                new ManageEquipmentInteractor(equipmentDataAccess, presenter);
        PlanSessionInputBoundary planSessionUseCase = new PlanSessionInteractor(
                equipmentDataAccess,
                catalogGateway,
                weatherGateway,
                new WeatherAugmentedStrategy(),
                new OpticalOnlyStrategy(),
                presenter);
        ManageSessionsInputBoundary sessionsUseCase =
                new ManageSessionsInteractor(sessionDataAccess, presenter);
        ExportChecklistInputBoundary exportUseCase =
                new ExportChecklistInteractor(checklistWriter, presenter);

        SessionPlannerController controller = new SessionPlannerController(
                equipmentUseCase,
                planSessionUseCase,
                sessionsUseCase,
                exportUseCase,
                presenter,
                clock,
                displayZone);

        return new SessionPlannerView(controller, viewModel);
    }

    /**
     * Builds a standalone {@link JFrame} hosting Member 3's {@link SessionPlannerView}.
     *
     * @param equipmentFile local JSON file path for saved telescope profiles
     * @param sessionsFile local JSON file path for saved observation sessions
     * @param clock UTC clock for default observation timestamps
     * @param displayZone local time zone for formatting timestamps
     * @return configured {@link JFrame} (caller invokes {@code setVisible(true)})
     */
    public static JFrame buildFrame(Path equipmentFile,
                                    Path sessionsFile,
                                    Clock clock,
                                    ZoneId displayZone) {
        SessionPlannerView plannerPanel =
                buildPanel(equipmentFile, sessionsFile, clock, displayZone);
        JFrame frame = new JFrame("AstroPlan - Observation Session Planner");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(plannerPanel);
        frame.setSize(FRAME_WIDTH, FRAME_HEIGHT);
        frame.setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                plannerPanel.disposeView();
            }
        });
        return frame;
    }
}
