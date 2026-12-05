package view;

import interface_adapter.session_planner.SessionPlannerController;
import interface_adapter.session_planner.SessionPlannerViewModel;
import interface_adapter.session_planner.SessionPlannerViewModel.EquipmentOption;
import interface_adapter.session_planner.SessionPlannerViewModel.SessionSummaryItem;
import interface_adapter.session_planner.SessionPlannerViewModel.State;
import interface_adapter.session_planner.SessionPlannerViewModel.TargetRow;
import use_case.export_checklist.ChecklistFormat;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Swing view for Member 3's Observation Session Planner and Equipment Matcher.
 *
 * <p>Strictly observes {@link SessionPlannerViewModel} and dispatches user actions through
 * {@link SessionPlannerController} without touching interactors, gateways, or DAOs directly.
 */
public final class SessionPlannerView extends JPanel implements PropertyChangeListener {

    private static final String[] TABLE_COLUMNS = {
            "Target", "Name", "Type", "Altitude", "Mag", "Size", "Status", "FOV Fit", "Score"
    };
    private static final int STATUS_COLUMN_INDEX = 6;
    private static final int BORDER_PADDING = 10;
    private static final int SMALL_GAP = 6;
    private static final int GAUGE_COLS = 4;
    private static final int SPLIT_DIVIDER_LOCATION = 760;

    private static final Color LIVE_BANNER_BG = new Color(232, 244, 253);
    private static final Color LIVE_BANNER_FG = new Color(13, 71, 161);
    private static final Color FALLBACK_BANNER_BG = new Color(255, 243, 205);
    private static final Color FALLBACK_BANNER_FG = new Color(133, 77, 14);
    private static final Color STATUS_ERROR_FG = new Color(183, 28, 28);
    private static final Color STATUS_OK_FG = new Color(46, 125, 50);

    private static final Color BADGE_RESOLVABLE_BG = new Color(220, 245, 224);
    private static final Color BADGE_FAINT_BG = new Color(255, 243, 205);
    private static final Color BADGE_OUT_BG = new Color(248, 215, 218);

    private final SessionPlannerController controller;
    private final SessionPlannerViewModel viewModel;

    private final DefaultComboBoxModel<EquipmentOption> equipmentComboModel =
            new DefaultComboBoxModel<>();
    private final JComboBox<EquipmentOption> equipmentCombo = new JComboBox<>(equipmentComboModel);
    private final JButton addEquipmentButton = new JButton("Add");
    private final JButton editEquipmentButton = new JButton("Edit");
    private final JButton deleteEquipmentButton = new JButton("Delete");

    private final JLabel rayleighValueLabel = new JLabel("-");
    private final JLabel limitingMagValueLabel = new JLabel("-");
    private final JLabel magnificationValueLabel = new JLabel("-");
    private final JLabel trueFovValueLabel = new JLabel("-");

    private final JTextField latitudeField = new JTextField("43.65", 7);
    private final JTextField longitudeField = new JTextField("-79.38", 7);
    private final JTextField observationTimeField = new JTextField("", 17);
    private final JTextField minAltitudeField = new JTextField("15.0", 5);
    private final JButton generatePlanButton = new JButton("Generate Plan");

    private final JLabel skyBannerLabel = new JLabel(" ");

    private final DefaultTableModel checklistTableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable checklistTable = new JTable(checklistTableModel);

    private final DefaultListModel<SessionSummaryItem> savedSessionsModel =
            new DefaultListModel<>();
    private final JList<SessionSummaryItem> savedSessionsList = new JList<>(savedSessionsModel);
    private final JButton saveSessionButton = new JButton("Save Session");
    private final JButton loadSessionButton = new JButton("Load");
    private final JButton deleteSessionButton = new JButton("Delete");

    private final JButton exportCsvButton = new JButton("Export CSV");
    private final JButton exportMarkdownButton = new JButton("Export Markdown");
    private final JLabel statusLabel = new JLabel("Ready.");

    private boolean updatingCombo;
    private long lastRenderedSelectionVersion = -1L;
    private SwingWorker<Void, Void> activePlanWorker;

    /**
     * Constructs and initializes the {@code SessionPlannerView}.
     *
     * @param controller non-null session planner controller
     * @param viewModel non-null session planner view model
     */
    public SessionPlannerView(SessionPlannerController controller,
                              SessionPlannerViewModel viewModel) {
        this.controller = Objects.requireNonNull(controller, "Controller is required.");
        this.viewModel = Objects.requireNonNull(viewModel, "ViewModel is required.");

        setLayout(new BorderLayout(BORDER_PADDING, BORDER_PADDING));
        setBorder(BorderFactory.createEmptyBorder(
                BORDER_PADDING, BORDER_PADDING, BORDER_PADDING, BORDER_PADDING));

        add(buildHeaderSection(), BorderLayout.NORTH);
        add(buildMainSplitPane(), BorderLayout.CENTER);
        add(buildFooterBar(), BorderLayout.SOUTH);

        wireActions();
        this.viewModel.addPropertyChangeListener(this);
        renderState(this.viewModel.getState());
        this.controller.loadInitialData();
    }

    /**
     * Detaches listeners and cancels any running background planning worker.
     */
    public void disposeView() {
        viewModel.removePropertyChangeListener(this);
        if (activePlanWorker != null && !activePlanWorker.isDone()) {
            activePlanWorker.cancel(true);
        }
    }

    /**
     * Prefills the observer coordinate and UTC timestamp inputs (for example, from a selected
     * satellite pass in the unified application) without triggering a network request automatically.
     *
     * @param latitude observer latitude in degrees
     * @param longitude observer longitude in degrees
     * @param observationTime UTC observation timestamp (ignored if {@code null})
     * @param sourceLabel optional human-readable source label shown in the status bar
     */
    public void prefillObserverAndTime(double latitude,
                                       double longitude,
                                       Instant observationTime,
                                       String sourceLabel) {
        Runnable apply = () -> {
            latitudeField.setText(String.format(Locale.ROOT, "%.4f", latitude));
            longitudeField.setText(String.format(Locale.ROOT, "%.4f", longitude));
            if (observationTime != null) {
                observationTimeField.setText(observationTime.toString());
            }
            String origin = (sourceLabel == null || sourceLabel.isBlank())
                    ? "another tab"
                    : sourceLabel.trim();
            statusLabel.setForeground(STATUS_OK_FG);
            statusLabel.setText("Prefilled observer location and time from " + origin
                    + " - click Generate Plan.");
        };
        if (SwingUtilities.isEventDispatchThread()) {
            apply.run();
        } else {
            SwingUtilities.invokeLater(apply);
        }
    }

    /**
     * Returns the current text in the latitude input field.
     *
     * @return latitude field text
     */
    public String getLatitudeInput() {
        return latitudeField.getText();
    }

    /**
     * Returns the current text in the longitude input field.
     *
     * @return longitude field text
     */
    public String getLongitudeInput() {
        return longitudeField.getText();
    }

    /**
     * Returns the current text in the observation time input field.
     *
     * @return observation time field text
     */
    public String getObservationTimeInput() {
        return observationTimeField.getText();
    }

    /**
     * Returns the current footer status message text.
     *
     * @return status label text
     */
    public String getStatusText() {
        return statusLabel.getText();
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (!SessionPlannerViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
            return;
        }
        State nextState = (State) event.getNewValue();
        if (SwingUtilities.isEventDispatchThread()) {
            renderState(nextState);
        } else {
            SwingUtilities.invokeLater(() -> renderState(nextState));
        }
    }

    private JPanel buildHeaderSection() {
        JPanel topControls = new JPanel(new BorderLayout(SMALL_GAP, SMALL_GAP));
        topControls.add(buildEquipmentPanel(), BorderLayout.NORTH);
        topControls.add(buildOpticalGaugePanel(), BorderLayout.CENTER);
        topControls.add(buildPlannerInputPanel(), BorderLayout.SOUTH);

        skyBannerLabel.setOpaque(true);
        skyBannerLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        skyBannerLabel.setFont(skyBannerLabel.getFont().deriveFont(Font.BOLD));

        JPanel header = new JPanel(new BorderLayout(SMALL_GAP, SMALL_GAP));
        header.add(topControls, BorderLayout.CENTER);
        header.add(skyBannerLabel, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildEquipmentPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, SMALL_GAP, 2));
        panel.setBorder(BorderFactory.createTitledBorder("Telescope Equipment"));
        panel.add(new JLabel("Profile:"));
        panel.add(equipmentCombo);
        panel.add(addEquipmentButton);
        panel.add(editEquipmentButton);
        panel.add(deleteEquipmentButton);
        return panel;
    }

    private JPanel buildOpticalGaugePanel() {
        JPanel panel = new JPanel(new GridLayout(1, GAUGE_COLS, BORDER_PADDING, 0));
        panel.setBorder(BorderFactory.createTitledBorder("Optical Limit Summary"));
        panel.add(buildGaugeCard("Rayleigh Limit", rayleighValueLabel));
        panel.add(buildGaugeCard("Limiting Magnitude", limitingMagValueLabel));
        panel.add(buildGaugeCard("Magnification", magnificationValueLabel));
        panel.add(buildGaugeCard("True Field of View", trueFovValueLabel));
        return panel;
    }

    private static JPanel buildGaugeCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout(2, 2));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 215, 222)),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.PLAIN, 11f));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 13f));
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildPlannerInputPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, SMALL_GAP, 2));
        panel.setBorder(BorderFactory.createTitledBorder("Observer & Schedule"));
        observationTimeField.setToolTipText(
                "Leave blank for current time, or enter UTC ISO-8601 (e.g., 2026-10-15T02:00:00Z)");
        panel.add(new JLabel("Lat:"));
        panel.add(latitudeField);
        panel.add(new JLabel("Lon:"));
        panel.add(longitudeField);
        panel.add(new JLabel("Time (optional):"));
        panel.add(observationTimeField);
        panel.add(new JLabel("Min Alt:"));
        panel.add(minAltitudeField);
        panel.add(generatePlanButton);
        return panel;
    }

    private JSplitPane buildMainSplitPane() {
        checklistTable.setFillsViewportHeight(true);
        checklistTable.setRowHeight(24);
        checklistTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        checklistTable.getColumnModel().getColumn(STATUS_COLUMN_INDEX)
                .setCellRenderer(new StatusBadgeCellRenderer());

        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Ranked Observation Checklist"));
        tablePanel.add(new JScrollPane(checklistTable), BorderLayout.CENTER);

        savedSessionsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel sessionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, SMALL_GAP, 2));
        sessionButtons.add(saveSessionButton);
        sessionButtons.add(loadSessionButton);
        sessionButtons.add(deleteSessionButton);

        JPanel sessionsPanel = new JPanel(new BorderLayout(SMALL_GAP, SMALL_GAP));
        sessionsPanel.setBorder(BorderFactory.createTitledBorder("Saved Sessions"));
        sessionsPanel.add(new JScrollPane(savedSessionsList), BorderLayout.CENTER);
        sessionsPanel.add(sessionButtons, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, tablePanel, sessionsPanel);
        splitPane.setDividerLocation(SPLIT_DIVIDER_LOCATION);
        splitPane.setResizeWeight(0.72);
        return splitPane;
    }

    private JPanel buildFooterBar() {
        JPanel footer = new JPanel(new BorderLayout(BORDER_PADDING, 0));
        JPanel exportButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, SMALL_GAP, 0));
        exportButtons.add(exportCsvButton);
        exportButtons.add(exportMarkdownButton);

        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(exportButtons, BorderLayout.EAST);
        return footer;
    }

    private void wireActions() {
        equipmentCombo.addActionListener(event -> {
            if (!updatingCombo) {
                updateOpticalGauges((EquipmentOption) equipmentCombo.getSelectedItem());
            }
        });

        addEquipmentButton.addActionListener(event ->
                EquipmentConfigDialog.showDialog(this, controller, null));

        editEquipmentButton.addActionListener(event -> {
            EquipmentOption selected = (EquipmentOption) equipmentCombo.getSelectedItem();
            if (selected != null) {
                EquipmentConfigDialog.showDialog(this, controller, selected);
            }
        });

        deleteEquipmentButton.addActionListener(event -> {
            EquipmentOption selected = (EquipmentOption) equipmentCombo.getSelectedItem();
            controller.deleteEquipment(selected != null ? selected.getId() : null);
        });

        generatePlanButton.addActionListener(event -> triggerGeneratePlanAsync());

        saveSessionButton.addActionListener(event ->
                controller.saveSession(viewModel.getState().getCurrentSession()));

        loadSessionButton.addActionListener(event -> {
            SessionSummaryItem selected = savedSessionsList.getSelectedValue();
            controller.selectSavedSession(selected != null ? selected.getSessionId() : null);
        });

        deleteSessionButton.addActionListener(event -> {
            SessionSummaryItem selected = savedSessionsList.getSelectedValue();
            controller.deleteSavedSession(selected != null ? selected.getSessionId() : null);
        });

        exportCsvButton.addActionListener(event -> chooseAndExport(ChecklistFormat.CSV));
        exportMarkdownButton.addActionListener(event -> chooseAndExport(ChecklistFormat.MARKDOWN));
    }

    private void triggerGeneratePlanAsync() {
        EquipmentOption selected = (EquipmentOption) equipmentCombo.getSelectedItem();
        final String equipmentId = selected != null ? selected.getId() : null;
        final String latText = latitudeField.getText();
        final String lonText = longitudeField.getText();
        final String timeText = observationTimeField.getText();
        final String minAltText = minAltitudeField.getText();

        generatePlanButton.setEnabled(false);
        statusLabel.setForeground(STATUS_OK_FG);
        statusLabel.setText("Generating observation plan...");

        activePlanWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                controller.generatePlan(equipmentId, latText, lonText, timeText, minAltText);
                return null;
            }

            @Override
            protected void done() {
                generatePlanButton.setEnabled(true);
            }
        };
        activePlanWorker.execute();
    }

    private void chooseAndExport(ChecklistFormat format) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export " + format.getDisplayName() + " Checklist");
        chooser.setSelectedFile(new File("observation-checklist" + format.getFileExtension()));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            String path = chooser.getSelectedFile().getAbsolutePath();
            if (!path.toLowerCase().endsWith(format.getFileExtension())) {
                path = path + format.getFileExtension();
            }
            controller.exportChecklist(viewModel.getState().getCurrentSession(), format, path);
        }
    }

    private void renderState(State state) {
        updatingCombo = true;
        try {
            EquipmentOption currentComboSelection =
                    (EquipmentOption) equipmentCombo.getSelectedItem();
            equipmentComboModel.removeAllElements();
            for (EquipmentOption option : state.getEquipmentOptions()) {
                equipmentComboModel.addElement(option);
            }
            EquipmentOption freshTarget =
                    findOptionById(state.getEquipmentOptions(), state.getSelectedEquipment());
            EquipmentOption freshCurrent =
                    findOptionById(state.getEquipmentOptions(), currentComboSelection);
            boolean selectionUpdated = state.getSelectionVersion() != lastRenderedSelectionVersion;
            if (selectionUpdated && freshTarget != null) {
                equipmentCombo.setSelectedItem(freshTarget);
            } else if (freshCurrent != null) {
                equipmentCombo.setSelectedItem(freshCurrent);
            } else if (freshTarget != null) {
                equipmentCombo.setSelectedItem(freshTarget);
            } else if (!state.getEquipmentOptions().isEmpty()) {
                equipmentCombo.setSelectedIndex(0);
            }
            lastRenderedSelectionVersion = state.getSelectionVersion();
        } finally {
            updatingCombo = false;
        }

        EquipmentOption activeEquipment = (EquipmentOption) equipmentCombo.getSelectedItem();
        updateOpticalGauges(activeEquipment);
        editEquipmentButton.setEnabled(activeEquipment != null);
        deleteEquipmentButton.setEnabled(activeEquipment != null);

        checklistTableModel.setRowCount(0);
        for (TargetRow row : state.getTargetRows()) {
            List<String> cells = row.toCells();
            checklistTableModel.addRow(cells.toArray());
        }

        savedSessionsModel.clear();
        for (SessionSummaryItem item : state.getSavedSessions()) {
            savedSessionsModel.addElement(item);
        }

        boolean hasSession = state.getCurrentSession() != null;
        boolean hasTargets = !state.getTargetRows().isEmpty();
        saveSessionButton.setEnabled(hasSession);
        exportCsvButton.setEnabled(hasSession && hasTargets);
        exportMarkdownButton.setEnabled(hasSession && hasTargets);

        skyBannerLabel.setText(state.getSkyBanner());
        if (state.isOfflineFallback()) {
            skyBannerLabel.setBackground(FALLBACK_BANNER_BG);
            skyBannerLabel.setForeground(FALLBACK_BANNER_FG);
        } else {
            skyBannerLabel.setBackground(LIVE_BANNER_BG);
            skyBannerLabel.setForeground(LIVE_BANNER_FG);
        }

        statusLabel.setText(state.getStatusMessage());
        statusLabel.setForeground(state.isError() ? STATUS_ERROR_FG : STATUS_OK_FG);
    }

    private void updateOpticalGauges(EquipmentOption option) {
        if (option == null) {
            rayleighValueLabel.setText("-");
            limitingMagValueLabel.setText("-");
            magnificationValueLabel.setText("-");
            trueFovValueLabel.setText("-");
            return;
        }
        rayleighValueLabel.setText(option.getRayleighText());
        limitingMagValueLabel.setText(option.getLimitingMagText());
        magnificationValueLabel.setText(option.getMagnificationText());
        trueFovValueLabel.setText(option.getTrueFovText());
    }

    private static EquipmentOption findOptionById(List<EquipmentOption> options,
                                                  EquipmentOption target) {
        if (target == null) {
            return null;
        }
        for (EquipmentOption option : options) {
            if (Objects.equals(option.getId(), target.getId())) {
                return option;
            }
        }
        return null;
    }

    SessionPlannerController getController() {
        return controller;
    }

    SessionPlannerViewModel getViewModel() {
        return viewModel;
    }

    void selectEquipmentById(String equipmentId) {
        for (int index = 0; index < equipmentComboModel.getSize(); index++) {
            EquipmentOption option = equipmentComboModel.getElementAt(index);
            if (option != null && Objects.equals(option.getId(), equipmentId)) {
                equipmentCombo.setSelectedIndex(index);
                return;
            }
        }
    }

    String getSelectedEquipmentId() {
        EquipmentOption selected = (EquipmentOption) equipmentCombo.getSelectedItem();
        return selected != null ? selected.getId() : null;
    }

    int getChecklistRowCount() {
        return checklistTableModel.getRowCount();
    }

    String getChecklistValueAt(int rowIndex, int columnIndex) {
        return String.valueOf(checklistTableModel.getValueAt(rowIndex, columnIndex));
    }

    String getRayleighGaugeText() {
        return rayleighValueLabel.getText();
    }

    String getLimitingMagGaugeText() {
        return limitingMagValueLabel.getText();
    }

    String getSkyBannerText() {
        return skyBannerLabel.getText();
    }

    int getSavedSessionsCount() {
        return savedSessionsModel.getSize();
    }

    boolean isExportEnabled() {
        return exportCsvButton.isEnabled() && exportMarkdownButton.isEnabled();
    }

    private static final class StatusBadgeCellRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table,
                                                       Object value,
                                                       boolean isSelected,
                                                       boolean hasFocus,
                                                       int row,
                                                       int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                String label = value != null ? value.toString() : "";
                if ("Resolvable".equals(label)) {
                    component.setBackground(BADGE_RESOLVABLE_BG);
                } else if ("Faint".equals(label)) {
                    component.setBackground(BADGE_FAINT_BG);
                } else if ("Out of Reach".equals(label)) {
                    component.setBackground(BADGE_OUT_BG);
                } else {
                    component.setBackground(table.getBackground());
                }
            }
            return component;
        }
    }
}
