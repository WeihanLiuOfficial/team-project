package app;

import data_access.CachingPassDataAccessObject;
import data_access.HttpPhotoImageLoader;
import data_access.JsonJournalDataAccess;
import data_access.JsonReminderDataAccessObject;
import data_access.MarsPhotoDataAccess;
import data_access.N2yoPassDataAccessObject;
import interface_adapter.add_reminder.ReminderController;
import interface_adapter.add_reminder.ReminderPresenter;
import interface_adapter.add_reminder.ReminderViewModel;
import interface_adapter.mars_journal.JournalController;
import interface_adapter.mars_journal.JournalPresenter;
import interface_adapter.mars_journal.JournalViewModel;
import interface_adapter.predict_passes.PassSelection;
import interface_adapter.predict_passes.PredictPassesController;
import interface_adapter.predict_passes.PredictPassesPresenter;
import interface_adapter.predict_passes.PredictPassesViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import use_case.add_reminder.AddReminderInteractor;
import use_case.mars_journal.LoadJournalInteractor;
import use_case.mars_journal.SaveAnnotationInteractor;
import use_case.mars_journal.SearchPhotosInteractor;
import use_case.predict_passes.PredictPassesDataAccessInterface;
import use_case.predict_passes.PredictPassesInteractor;
import view.MarsJournalView;
import view.ReminderView;
import view.SatelliteTrackerView;
import view.SessionPlannerView;

/**
 * Unified composition root combining all four AstroPlan feature slices into one Swing application:
 * NEO Hazard Monitor (Member 1), Mars Research Journal (Member 2), Observation Session Planner
 * (Member 3), and Satellite Pass Tracker (Member 4).
 */
public final class AstroPlanAppBuilder {

    /** Tab title for Member 1's NEO Hazard Monitor. */
    public static final String HAZARD_TAB_TITLE = "NEO Hazard Monitor";
    /** Tab title for Member 2's Mars Research Journal. */
    public static final String JOURNAL_TAB_TITLE = "Mars Research Journal";
    /** Tab title for Member 3's Observation Session Planner. */
    public static final String SESSION_TAB_TITLE = "Session Planner";
    /** Tab title for Member 4's Satellite Pass Tracker. */
    public static final String SATELLITE_TAB_TITLE = "Satellite Tracker";

    private static final int FRAME_WIDTH = 1260;
    private static final int FRAME_HEIGHT = 800;
    private static final int MIN_WIDTH = 1020;
    private static final int MIN_HEIGHT = 660;
    private static final Duration N2YO_CACHE_TTL = Duration.ofMinutes(5);
    private static final int KEY_FIELD_COLUMNS = 28;
    private static final Color CARD_BORDER_COLOR = new Color(205, 212, 220);
    private static final Color ERROR_TEXT_COLOR = new Color(183, 28, 28);

    private AstroPlanAppBuilder() {
        // Static composition root.
    }

    /**
     * Builds the unified four-tab {@link Workspace} without wrapping it in a top-level frame.
     * Tabs whose API keys ({@code nasaApiKey} or {@code n2yoApiKey}) are blank render an inline
     * setup card so the remaining tabs work immediately and keys can be connected at runtime.
     *
     * @param config non-null paths, optional API keys, clock, and display time zone
     * @return wired unified {@link Workspace}
     */
    public static Workspace buildWorkspace(Config config) {
        Objects.requireNonNull(config, "AstroPlan configuration is required.");
        return new Workspace(config);
    }

    /**
     * Builds the unified AstroPlan {@link JFrame} hosting all four feature tabs with full window
     * open, unsaved-edits close confirmation, and listener/timer disposal hooks.
     *
     * @param config non-null paths, optional API keys, clock, and display time zone
     * @return configured {@link JFrame} (caller invokes {@code setVisible(true)})
     */
    public static JFrame buildFrame(Config config) {
        final Workspace workspace = buildWorkspace(config);
        JFrame frame = new JFrame("AstroPlan");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setContentPane(workspace.getRootTabs());
        frame.setSize(FRAME_WIDTH, FRAME_HEIGHT);
        frame.setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                workspace.startBackgroundTasks();
            }

            @Override
            public void windowClosing(WindowEvent event) {
                if (workspace.confirmClose()) {
                    frame.dispose();
                }
            }

            @Override
            public void windowClosed(WindowEvent event) {
                workspace.dispose();
            }
        });
        return frame;
    }

    private static MarsJournalView buildMarsJournalView(Path journalFile) {
        JournalViewModel model = new JournalViewModel();
        JournalPresenter presenter = new JournalPresenter(model);
        JsonJournalDataAccess storage = new JsonJournalDataAccess(journalFile);
        JournalController controller = new JournalController(
                new SearchPhotosInteractor(new MarsPhotoDataAccess(), presenter),
                new SaveAnnotationInteractor(storage, presenter),
                new LoadJournalInteractor(storage, presenter),
                presenter);
        return new MarsJournalView(controller, model, new HttpPhotoImageLoader());
    }

    private static JPanel buildApiKeySetupPanel(String title,
                                                String envVarName,
                                                String description,
                                                Consumer<String> onConnect) {
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));

        final JLabel descLabel = new JLabel(
                "<html><div style='width:460px'>" + description + "</div></html>");

        final JPasswordField keyField = new JPasswordField(KEY_FIELD_COLUMNS);
        final char defaultEcho = keyField.getEchoChar();
        final JCheckBox showKeyCheck = new JCheckBox("Show key");
        showKeyCheck.addActionListener(event ->
                keyField.setEchoChar(showKeyCheck.isSelected() ? (char) 0 : defaultEcho));

        final JLabel errorLabel = new JLabel(" ");
        errorLabel.setForeground(ERROR_TEXT_COLOR);

        Runnable submitAction = () -> {
            String entered = new String(keyField.getPassword()).trim();
            if (entered.isEmpty()) {
                errorLabel.setText("Enter a non-empty " + envVarName + " to connect.");
                return;
            }
            errorLabel.setText(" ");
            onConnect.accept(entered);
        };

        JButton connectButton = new JButton("Connect");
        connectButton.addActionListener(event -> submitAction.run());
        keyField.addActionListener(event -> submitAction.run());

        JPanel inputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        inputRow.add(new JLabel(envVarName + ":"));
        inputRow.add(keyField);
        inputRow.add(connectButton);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER_COLOR),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(4, 4, 8, 4);

        gbc.gridy = 0;
        card.add(titleLabel, gbc);
        gbc.gridy = 1;
        card.add(descLabel, gbc);
        gbc.gridy = 2;
        card.add(inputRow, gbc);
        gbc.gridy = 3;
        card.add(showKeyCheck, gbc);
        gbc.gridy = 4;
        card.add(errorLabel, gbc);

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.add(card);
        return wrapper;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    static Map<String, String> loadDotEnv(Path dotEnvFile) {
        if (dotEnvFile == null || !Files.isRegularFile(dotEnvFile)) {
            return Map.of();
        }
        try {
            Map<String, String> values = new HashMap<>();
            for (String rawLine : Files.readAllLines(dotEnvFile, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring("export ".length()).trim();
                }
                int separatorIndex = line.indexOf('=');
                if (separatorIndex <= 0) {
                    continue;
                }
                String key = line.substring(0, separatorIndex).trim();
                String value = stripSurroundingQuotes(line.substring(separatorIndex + 1).trim());
                if (!key.isEmpty() && !value.isEmpty()) {
                    values.put(key, value);
                }
            }
            return values;
        } catch (IOException exception) {
            return Map.of();
        }
    }

    static String resolveApiKey(String envValue,
                                Map<String, String> dotEnvValues,
                                String keyName) {
        if (hasText(envValue)) {
            return envValue.trim();
        }
        String fileValue = dotEnvValues != null ? dotEnvValues.get(keyName) : null;
        return hasText(fileValue) ? fileValue.trim() : null;
    }

    private static String stripSurroundingQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1).trim();
            }
        }
        return value;
    }

    /**
     * Immutable configuration for wiring the unified AstroPlan workspace.
     */
    public static final class Config {

        private final String nasaApiKey;
        private final String n2yoApiKey;
        private final Path watchlistFile;
        private final Path journalFile;
        private final Path equipmentFile;
        private final Path sessionsFile;
        private final Path reminderFile;
        private final Clock clock;
        private final ZoneId displayZone;

        /**
         * Constructs a unified AstroPlan {@code Config}.
         *
         * @param nasaApiKey optional NASA NeoWs API key (blank shows inline connect panel)
         * @param n2yoApiKey optional N2YO API key (blank shows inline connect panel)
         * @param watchlistFile JSON path for Member 1's asteroid watchlist
         * @param journalFile JSON path for Member 2's Mars research journal
         * @param equipmentFile JSON path for Member 3's telescope profiles
         * @param sessionsFile JSON path for Member 3's saved observation sessions
         * @param reminderFile JSON path for Member 4's satellite reminders
         * @param clock shared clock for timestamps and caching
         * @param displayZone local time zone for UI display formatting
         */
        public Config(String nasaApiKey,
                      String n2yoApiKey,
                      Path watchlistFile,
                      Path journalFile,
                      Path equipmentFile,
                      Path sessionsFile,
                      Path reminderFile,
                      Clock clock,
                      ZoneId displayZone) {
            this.nasaApiKey = nasaApiKey;
            this.n2yoApiKey = n2yoApiKey;
            this.watchlistFile = Objects.requireNonNull(watchlistFile, "Watchlist file required.");
            this.journalFile = Objects.requireNonNull(journalFile, "Journal file required.");
            this.equipmentFile = Objects.requireNonNull(equipmentFile, "Equipment file required.");
            this.sessionsFile = Objects.requireNonNull(sessionsFile, "Sessions file required.");
            this.reminderFile = Objects.requireNonNull(reminderFile, "Reminder file required.");
            this.clock = Objects.requireNonNull(clock, "Clock is required.");
            this.displayZone = Objects.requireNonNull(displayZone, "Display zone is required.");
        }

        /**
         * Builds the default production configuration reading {@code NASA_API_KEY} and
         * {@code N2YO_API_KEY} from environment variables first, falling back to a local
         * {@code .env} file if present, and storing data under the user's home directory.
         *
         * @return default production {@link Config}
         */
        public static Config defaultsFromEnvironment() {
            Map<String, String> dotEnv = loadDotEnv(Path.of(".env"));
            String userHome = System.getProperty("user.home");
            Path astroPlanDir = Path.of(userHome, ".astroplan");
            Path satelliteDir = Path.of(userHome, ".satellite-tracker");
            return new Config(
                    resolveApiKey(System.getenv("NASA_API_KEY"), dotEnv, "NASA_API_KEY"),
                    resolveApiKey(System.getenv("N2YO_API_KEY"), dotEnv, "N2YO_API_KEY"),
                    astroPlanDir.resolve("watchlist.json"),
                    astroPlanDir.resolve("research-journal.json"),
                    astroPlanDir.resolve("equipment.json"),
                    astroPlanDir.resolve("sessions.json"),
                    satelliteDir.resolve("reminders.json"),
                    Clock.systemUTC(),
                    ZoneId.systemDefault());
        }
    }

    /**
     * Live unified four-tab workspace owning feature panels, inline API-key activation, and
     * coordinated startup/shutdown lifecycle hooks.
     */
    public static final class Workspace {

        private final Config config;
        private final JTabbedPane rootTabs = new JTabbedPane();
        private final JPanel hazardTabContainer = new JPanel(new BorderLayout());
        private final MarsJournalView marsJournalView;
        private final SessionPlannerView sessionPlannerView;
        private final JPanel satelliteTabContainer = new JPanel(new BorderLayout());

        private JTabbedPane hazardTabs;
        private SatelliteTrackerView satelliteTrackerView;
        private ReminderView reminderView;
        private boolean backgroundStarted;
        private boolean reminderMonitoringStarted;

        private Workspace(Config config) {
            this.config = config;
            this.marsJournalView = buildMarsJournalView(config.journalFile);
            this.sessionPlannerView = SessionPlannerAppBuilder.buildPanel(
                    config.equipmentFile,
                    config.sessionsFile,
                    config.clock,
                    config.displayZone);

            initializeHazardTab();
            initializeSatelliteTab();

            rootTabs.addTab(HAZARD_TAB_TITLE, hazardTabContainer);
            rootTabs.addTab(JOURNAL_TAB_TITLE, marsJournalView);
            rootTabs.addTab(SESSION_TAB_TITLE, sessionPlannerView);
            rootTabs.addTab(SATELLITE_TAB_TITLE, satelliteTabContainer);
        }

        /**
         * Returns the root 4-tab {@link JTabbedPane}.
         *
         * @return unified root tab pane
         */
        public JTabbedPane getRootTabs() {
            return rootTabs;
        }

        /**
         * Returns Member 2's embedded Mars Research Journal panel.
         *
         * @return Mars journal view
         */
        public MarsJournalView getMarsJournalView() {
            return marsJournalView;
        }

        /**
         * Returns Member 3's embedded Observation Session Planner panel.
         *
         * @return session planner view
         */
        public SessionPlannerView getSessionPlannerView() {
            return sessionPlannerView;
        }

        /**
         * Returns whether Member 1's NEO Hazard Monitor tab is connected with a NASA API key.
         *
         * @return {@code true} if connected
         */
        public boolean isHazardMonitorConnected() {
            return hazardTabs != null;
        }

        /**
         * Returns whether Member 4's Satellite Tracker tab is connected with an N2YO API key.
         *
         * @return {@code true} if connected
         */
        public boolean isSatelliteTrackerConnected() {
            return satelliteTrackerView != null && reminderView != null;
        }

        /**
         * Starts background loading and alert monitoring once the unified window opens.
         */
        public void startBackgroundTasks() {
            if (backgroundStarted) {
                return;
            }
            backgroundStarted = true;
            marsJournalView.loadJournal();
            startReminderMonitoringIfReady();
        }

        /**
         * Prompts the user before closing if the Mars Research Journal has unsaved edits.
         *
         * @return {@code true} if the window may close
         */
        public boolean confirmClose() {
            return marsJournalView.confirmDiscard();
        }

        /**
         * Disposes every active feature panel, cancelling background workers and timers.
         */
        public void dispose() {
            if (hazardTabs != null) {
                HazardMonitorAppBuilder.dispose(hazardTabs);
            }
            marsJournalView.disposeView();
            sessionPlannerView.disposeView();
            if (satelliteTrackerView != null) {
                satelliteTrackerView.disposeView();
            }
            if (reminderView != null) {
                reminderView.disposeView();
            }
        }

        boolean connectNasaApiKey(String apiKey) {
            if (!hasText(apiKey)) {
                return false;
            }
            if (hazardTabs != null) {
                HazardMonitorAppBuilder.dispose(hazardTabs);
            }
            Clock localClock = config.clock.withZone(config.displayZone);
            hazardTabs = HazardMonitorAppBuilder.buildTabs(
                    apiKey.trim(), config.watchlistFile, localClock);
            hazardTabContainer.removeAll();
            hazardTabContainer.add(hazardTabs, BorderLayout.CENTER);
            hazardTabContainer.revalidate();
            hazardTabContainer.repaint();
            return true;
        }

        boolean connectN2yoApiKey(String apiKey) {
            if (!hasText(apiKey)) {
                return false;
            }
            if (satelliteTrackerView != null) {
                satelliteTrackerView.disposeView();
            }
            if (reminderView != null) {
                reminderView.disposeView();
                reminderMonitoringStarted = false;
            }

            PredictPassesDataAccessInterface predictions = new CachingPassDataAccessObject(
                    new N2yoPassDataAccessObject(apiKey.trim()),
                    config.clock,
                    N2YO_CACHE_TTL);
            PredictPassesViewModel predictionModel = new PredictPassesViewModel();
            PredictPassesPresenter predictionPresenter =
                    new PredictPassesPresenter(predictionModel, config.displayZone);
            PredictPassesController predictionController = new PredictPassesController(
                    new PredictPassesInteractor(predictions, predictionPresenter),
                    predictionPresenter);

            ReminderViewModel reminderModel = new ReminderViewModel();
            ReminderPresenter reminderPresenter =
                    new ReminderPresenter(reminderModel, config.displayZone);
            ReminderController reminderController = new ReminderController(
                    new AddReminderInteractor(
                            new JsonReminderDataAccessObject(config.reminderFile),
                            reminderPresenter,
                            config.clock));
            final ReminderView builtReminderView = new ReminderView(
                    reminderController,
                    reminderModel,
                    config.reminderFile.toAbsolutePath().toString(),
                    config.displayZone.getId());

            final JTabbedPane satelliteTabs = new JTabbedPane();
            SatelliteTrackerView builtTrackerView = new SatelliteTrackerView(
                    predictionController,
                    predictionModel,
                    config.displayZone,
                    selection -> {
                        if (builtReminderView.addSelection(selection)) {
                            satelliteTabs.setSelectedComponent(builtReminderView);
                            prefillSessionFromPass(selection);
                        }
                    });
            satelliteTabs.addTab("Find passes", builtTrackerView);
            satelliteTabs.addTab("My Session", builtReminderView);

            this.satelliteTrackerView = builtTrackerView;
            this.reminderView = builtReminderView;
            satelliteTabContainer.removeAll();
            satelliteTabContainer.add(satelliteTabs, BorderLayout.CENTER);
            satelliteTabContainer.revalidate();
            satelliteTabContainer.repaint();

            if (backgroundStarted) {
                startReminderMonitoringIfReady();
            }
            return true;
        }

        void prefillSessionFromPass(PassSelection selection) {
            if (selection == null) {
                return;
            }
            sessionPlannerView.prefillObserverAndTime(
                    selection.latitude,
                    selection.longitude,
                    Instant.ofEpochSecond(selection.startTime),
                    selection.satelliteName + " pass");
        }

        private void initializeHazardTab() {
            if (hasText(config.nasaApiKey)) {
                connectNasaApiKey(config.nasaApiKey);
                return;
            }
            JPanel setupPanel = buildApiKeySetupPanel(
                    "NEO Hazard Monitor - NASA API Key Required",
                    "NASA_API_KEY",
                    "Set the NASA_API_KEY environment variable to unlock this tab automatically, "
                            + "or paste a key below to connect now. All other AstroPlan tabs are "
                            + "already ready to use.",
                    this::connectNasaApiKey);
            hazardTabContainer.add(setupPanel, BorderLayout.CENTER);
        }

        private void initializeSatelliteTab() {
            if (hasText(config.n2yoApiKey)) {
                connectN2yoApiKey(config.n2yoApiKey);
                return;
            }
            JPanel setupPanel = buildApiKeySetupPanel(
                    "Satellite Tracker - N2YO API Key Required",
                    "N2YO_API_KEY",
                    "Set the N2YO_API_KEY environment variable to unlock this tab automatically, "
                            + "or paste a key below to connect now. All other AstroPlan tabs are "
                            + "already ready to use.",
                    this::connectN2yoApiKey);
            satelliteTabContainer.add(setupPanel, BorderLayout.CENTER);
        }

        private void startReminderMonitoringIfReady() {
            if (reminderView != null && !reminderMonitoringStarted) {
                reminderMonitoringStarted = true;
                reminderView.startMonitoring();
            }
        }
    }
}
