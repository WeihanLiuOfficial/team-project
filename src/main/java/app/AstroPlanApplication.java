package app;

import javax.swing.SwingUtilities;

/**
 * Unified desktop launcher for AstroPlan combining all four team feature slices in one window.
 */
public final class AstroPlanApplication {

    private AstroPlanApplication() {
        // Unified desktop entry point.
    }

    /**
     * Launches the unified AstroPlan window on the Swing Event Dispatch Thread.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> AstroPlanAppBuilder.buildFrame(
                AstroPlanAppBuilder.Config.defaultsFromEnvironment()).setVisible(true));
    }
}
