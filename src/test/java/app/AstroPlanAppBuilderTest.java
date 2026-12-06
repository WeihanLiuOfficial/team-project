package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.predict_passes.PassSelection;
import java.awt.Component;
import java.awt.Container;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.MarsJournalView;
import view.SessionPlannerView;

class AstroPlanAppBuilderTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-10-15T02:00:00Z");

    @Test
    void buildsFourTabWorkspaceWithInlineApiKeySetupAndRuntimeConnect(@TempDir Path tempDir)
            throws Exception {
        AstroPlanAppBuilder.Config config = new AstroPlanAppBuilder.Config(
                null,
                "   ",
                tempDir.resolve("watchlist.json"),
                tempDir.resolve("journal.json"),
                tempDir.resolve("equipment.json"),
                tempDir.resolve("sessions.json"),
                tempDir.resolve("reminders.json"),
                Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC),
                ZoneOffset.UTC);

        SwingUtilities.invokeAndWait(() -> {
            AstroPlanAppBuilder.Workspace workspace = AstroPlanAppBuilder.buildWorkspace(config);
            JTabbedPane rootTabs = workspace.getRootTabs();

            assertEquals(4, rootTabs.getTabCount());
            assertEquals(AstroPlanAppBuilder.HAZARD_TAB_TITLE, rootTabs.getTitleAt(0));
            assertEquals(AstroPlanAppBuilder.JOURNAL_TAB_TITLE, rootTabs.getTitleAt(1));
            assertEquals(AstroPlanAppBuilder.SESSION_TAB_TITLE, rootTabs.getTitleAt(2));
            assertEquals(AstroPlanAppBuilder.SATELLITE_TAB_TITLE, rootTabs.getTitleAt(3));

            assertInstanceOf(MarsJournalView.class, rootTabs.getComponentAt(1));
            assertInstanceOf(SessionPlannerView.class, rootTabs.getComponentAt(2));
            assertFalse(workspace.isHazardMonitorConnected());
            assertFalse(workspace.isSatelliteTrackerConnected());

            // Submitting a blank key on Tab 1 stays disconnected.
            Container hazardContainer = (Container) rootTabs.getComponentAt(0);
            requireFirst(hazardContainer, JButton.class).doClick();
            assertFalse(workspace.isHazardMonitorConnected());

            // Entering a valid key connects Member 1's nested Scan + Watchlist tabs.
            requireFirst(hazardContainer, JPasswordField.class).setText("DEMO_KEY");
            requireFirst(hazardContainer, JButton.class).doClick();
            assertTrue(workspace.isHazardMonitorConnected());
            JTabbedPane hazardInnerTabs = requireFirst(hazardContainer, JTabbedPane.class);
            assertEquals(2, hazardInnerTabs.getTabCount());
            assertEquals("Scan", hazardInnerTabs.getTitleAt(0));
            assertEquals("Watchlist", hazardInnerTabs.getTitleAt(1));

            // Entering a valid key on Tab 4 connects Member 4's Find passes + My Session tabs.
            Container satelliteContainer = (Container) rootTabs.getComponentAt(3);
            requireFirst(satelliteContainer, JPasswordField.class).setText("TEST_N2YO_KEY");
            requireFirst(satelliteContainer, JButton.class).doClick();
            assertTrue(workspace.isSatelliteTrackerConnected());
            JTabbedPane satelliteInnerTabs = requireFirst(satelliteContainer, JTabbedPane.class);
            assertEquals(2, satelliteInnerTabs.getTabCount());
            assertEquals("Find passes", satelliteInnerTabs.getTitleAt(0));
            assertEquals("My Session", satelliteInnerTabs.getTitleAt(1));

            assertTrue(workspace.confirmClose());
            workspace.dispose();
        });
    }

    @Test
    void connectsAllTabsImmediatelyAndPrefillsSessionPlannerFromSatellitePass(
            @TempDir Path tempDir) throws Exception {
        AstroPlanAppBuilder.Config config = new AstroPlanAppBuilder.Config(
                "DEMO_KEY",
                "TEST_N2YO_KEY",
                tempDir.resolve("watchlist.json"),
                tempDir.resolve("journal.json"),
                tempDir.resolve("equipment.json"),
                tempDir.resolve("sessions.json"),
                tempDir.resolve("reminders.json"),
                Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC),
                ZoneOffset.UTC);

        SwingUtilities.invokeAndWait(() -> {
            AstroPlanAppBuilder.Workspace workspace = AstroPlanAppBuilder.buildWorkspace(config);
            assertTrue(workspace.isHazardMonitorConnected());
            assertTrue(workspace.isSatelliteTrackerConnected());

            workspace.startBackgroundTasks();
            workspace.startBackgroundTasks();

            PassSelection issPass = new PassSelection(
                    25544,
                    "ISS (ZARYA)",
                    FIXED_INSTANT.getEpochSecond(),
                    FIXED_INSTANT.plusSeconds(300).getEpochSecond(),
                    64.0,
                    43.6512,
                    -79.3832,
                    100.0);
            workspace.prefillSessionFromPass(issPass);

            SessionPlannerView sessionView = workspace.getSessionPlannerView();
            assertEquals("43.6512", sessionView.getLatitudeInput());
            assertEquals("-79.3832", sessionView.getLongitudeInput());
            assertEquals("2026-10-15T02:00:00Z", sessionView.getObservationTimeInput());
            assertTrue(sessionView.getStatusText().contains("ISS (ZARYA) pass"));

            workspace.dispose();
        });
    }

    @Test
    void loadsDotEnvFallbackAndPrioritizesEnvironmentVariables(@TempDir Path tempDir)
            throws Exception {
        assertTrue(AstroPlanAppBuilder.loadDotEnv(tempDir.resolve("missing.env")).isEmpty());

        Path dotEnvFile = tempDir.resolve(".env");
        Files.writeString(dotEnvFile,
                "# Comment line\n"
                        + "\n"
                        + "NASA_API_KEY=\"nasa-file-key\"\n"
                        + "export N2YO_API_KEY='n2yo-file-key'\n"
                        + "BLANK_KEY=\n"
                        + "MALFORMED_LINE_WITHOUT_EQUALS\n",
                StandardCharsets.UTF_8);

        Map<String, String> parsed = AstroPlanAppBuilder.loadDotEnv(dotEnvFile);
        assertEquals("nasa-file-key", parsed.get("NASA_API_KEY"));
        assertEquals("n2yo-file-key", parsed.get("N2YO_API_KEY"));
        assertFalse(parsed.containsKey("BLANK_KEY"));

        assertEquals("env-override",
                AstroPlanAppBuilder.resolveApiKey("env-override", parsed, "NASA_API_KEY"));
        assertEquals("nasa-file-key",
                AstroPlanAppBuilder.resolveApiKey("   ", parsed, "NASA_API_KEY"));
        assertEquals("n2yo-file-key",
                AstroPlanAppBuilder.resolveApiKey(null, parsed, "N2YO_API_KEY"));
        assertNull(AstroPlanAppBuilder.resolveApiKey(null, parsed, "MISSING_KEY"));
    }

    private static <T extends Component> T requireFirst(Container root, Class<T> targetType) {
        T found = findFirstOrNull(root, targetType);
        if (found == null) {
            throw new AssertionError("Component not found: " + targetType.getSimpleName());
        }
        return found;
    }

    private static <T extends Component> T findFirstOrNull(Container root, Class<T> targetType) {
        for (Component child : root.getComponents()) {
            if (targetType.isInstance(child)) {
                return targetType.cast(child);
            }
            if (child instanceof Container) {
                T nested = findFirstOrNull((Container) child, targetType);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }
}
