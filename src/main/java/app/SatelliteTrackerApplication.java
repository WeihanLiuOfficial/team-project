package app;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;

/** Standalone launcher. Team integration can reuse the app builder and feature panels. */
public final class SatelliteTrackerApplication {
    private SatelliteTrackerApplication() {}

    /** Launches the satellite window after checking for the N2YO_API_KEY environment variable. */
    public static void main(String[] args) {
        String apiKey = System.getenv("N2YO_API_KEY");
        SwingUtilities.invokeLater(() -> {
            if (apiKey == null || apiKey.isBlank()) {
                JOptionPane.showMessageDialog(null,
                        "Set N2YO_API_KEY in this application's run configuration.",
                        "Missing API key", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Path file = Path.of(System.getProperty("user.home"),
                    ".satellite-tracker", "reminders.json");
            SatelliteTrackerAppBuilder.build(apiKey, file, Clock.systemUTC(),
                    ZoneId.systemDefault()).setVisible(true);
        });
    }
}
