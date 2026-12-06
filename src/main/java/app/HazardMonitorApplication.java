package app;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.time.Clock;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/**
 * Standalone launcher for the NEO hazard monitor, until the team's main window exists.
 * Reads the NASA API key from the {@code NASA_API_KEY} environment variable and stores the
 * watchlist in {@code ~/.astroplan/watchlist.json}.
 */
public final class HazardMonitorApplication {

    private HazardMonitorApplication() {
    }

    /**
     * Starts the application. The NASA API key is read from the
     * {@code NASA_API_KEY} environment variable.
     *
     * @param args ignored
     */
    public static void main(String[] args) {
        String apiKey = System.getenv("NASA_API_KEY");
        SwingUtilities.invokeLater(() -> {
            if (apiKey == null || apiKey.isBlank()) {
                JOptionPane.showMessageDialog(null,
                        "Set NASA_API_KEY in this application's environment.",
                        "Missing API key", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Path watchlistFile = Path.of(System.getProperty("user.home"),
                    ".astroplan", "watchlist.json");
            JTabbedPane tabs = HazardMonitorAppBuilder.buildTabs(
                    apiKey, watchlistFile, Clock.systemDefaultZone());

            JFrame frame = new JFrame("NEO Hazard Monitor");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setContentPane(tabs);
            frame.setSize(1200, 720);
            frame.setMinimumSize(new Dimension(950, 600));
            frame.setLocationRelativeTo(null);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent event) {
                    HazardMonitorAppBuilder.dispose(tabs);
                }
            });
            frame.setVisible(true);
        });
    }
}
