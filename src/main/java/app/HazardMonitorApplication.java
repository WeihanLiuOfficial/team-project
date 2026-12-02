package app;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import view.HazardMonitorView;

/**
 * Standalone launcher for the NEO hazard monitor, until the team's main window exists.
 * Reads the NASA API key from the {@code NASA_API_KEY} environment variable.
 */
public final class HazardMonitorApplication {

    private HazardMonitorApplication() {
    }

    public static void main(String[] args) {
        String apiKey = System.getenv("NASA_API_KEY");
        SwingUtilities.invokeLater(() -> {
            if (apiKey == null || apiKey.isBlank()) {
                JOptionPane.showMessageDialog(null,
                        "Set NASA_API_KEY in this application's environment.",
                        "Missing API key", JOptionPane.ERROR_MESSAGE);
                return;
            }
            HazardMonitorView view = HazardMonitorAppBuilder.buildView(apiKey, LocalDate.now());

            JFrame frame = new JFrame("NEO Hazard Monitor");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setContentPane(view);
            frame.setSize(1200, 720);
            frame.setMinimumSize(new Dimension(950, 600));
            frame.setLocationRelativeTo(null);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent event) {
                    view.disposeView();
                }
            });
            frame.setVisible(true);
        });
    }
}
