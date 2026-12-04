package app;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;

/**
 * Standalone launcher for Member 3's Observation Session Planner.
 * Unified team integration can embed {@link SessionPlannerAppBuilder#buildPanel} directly.
 */
public final class SessionPlannerApplication {

    private SessionPlannerApplication() {
        // Standalone entry point.
    }

    /**
     * Launches the Observation Session Planner window on the Swing Event Dispatch Thread.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path dataDir = Path.of(System.getProperty("user.home"), ".astroplan");
            Path equipmentFile = dataDir.resolve("equipment.json");
            Path sessionsFile = dataDir.resolve("sessions.json");
            SessionPlannerAppBuilder.buildFrame(
                    equipmentFile,
                    sessionsFile,
                    Clock.systemUTC(),
                    ZoneId.systemDefault()).setVisible(true);
        });
    }
}
