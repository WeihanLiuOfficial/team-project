package view;

import interface_adapter.scan_hazards.HazardRow;
import interface_adapter.scan_hazards.ScanHazardsController;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Hazard monitor screen (UC1): scan a date window and inspect asteroids by threat level.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class HazardMonitorView extends JPanel {
    private static final long serialVersionUID = 1L;

    /** Default window length offered to the user, in days (the NASA maximum). */
    private static final int DEFAULT_WINDOW_DAYS = 7;

    /** Row colours per threat level (UC1 step 8). */
    private static final Map<String, Color> LEVEL_COLORS = Map.of(
            "CRITICAL", new Color(255, 205, 205),
            "WARNING", new Color(255, 225, 190),
            "WATCH", new Color(255, 245, 190),
            "NORMAL", new Color(225, 242, 225));

    private static final Color ERROR_COLOR = new Color(170, 30, 30);
    private static final String NO_SELECTION = "Select an asteroid to see its details.";

    private final transient ScanHazardsController controller;
    private final ScanHazardsViewModel viewModel;

    private final JTextField startField = new JTextField();
    private final JTextField endField = new JTextField();
    private final JTextField minDiameterField = new JTextField();
    private final JTextField maxDiameterField = new JTextField();
    private final JTextField[] fields = {startField, endField, minDiameterField, maxDiameterField};
    private final JButton scanButton = new JButton("Scan");
    private final JLabel statusLabel = new JLabel();
    private final JTextArea detailArea = new JTextArea(NO_SELECTION);

    private final DefaultTableModel tableModel = new DefaultTableModel(new String[] {
        "Name", "Approach date", "Diameter (m)", "Velocity (km/s)",
        "Miss distance (LD)", "KHI", "Threat level"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private final transient PropertyChangeListener stateListener = event -> refreshOnEdt();
    private transient SwingWorker<Void, Void> worker;
    private List<HazardRow> displayedRows = List.of();
    private boolean disposed;

    /**
     * Creates the screen.
     *
     * @param controller runs a scan
     * @param viewModel the data to display
     * @param today the first day of the default date window
     */
    public HazardMonitorView(ScanHazardsController controller, ScanHazardsViewModel viewModel,
                             LocalDate today) {
        this.controller = controller;
        this.viewModel = viewModel;
        startField.setText(today.toString());
        endField.setText(today.plusDays(DEFAULT_WINDOW_DAYS).toString());

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(createHeader(), BorderLayout.NORTH);
        add(createResults(), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        scanButton.addActionListener(event -> startScan());
        for (JTextField field : fields) {
            field.addActionListener(event -> startScan());
        }
        table.getSelectionModel().addListSelectionListener(event -> showSelectedDetails());
        viewModel.addPropertyChangeListener(stateListener);
        renderState();
    }

    private JPanel createHeader() {
        JLabel title = new JLabel("NEO Hazard Monitor");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        JLabel description = new JLabel("Close approaches from NASA NeoWs, ranked by"
                + " Kinetic Hazard Index (0 = as dangerous as NASA's hazardous-asteroid"
                + " reference)");

        String[] labels = {"Start date (YYYY-MM-DD)", "End date (YYYY-MM-DD)",
            "Min. diameter (m, optional)", "Max. diameter (m, optional)"};
        JPanel inputs = new JPanel(new GridLayout(1, fields.length, 10, 0));
        for (int index = 0; index < fields.length; index++) {
            JLabel label = new JLabel(labels[index]);
            label.setLabelFor(fields[index]);
            JPanel input = new JPanel(new BorderLayout(0, 5));
            input.add(label, BorderLayout.NORTH);
            input.add(fields[index], BorderLayout.CENTER);
            inputs.add(input);
        }
        JPanel controls = new JPanel(new BorderLayout(12, 0));
        controls.add(inputs, BorderLayout.CENTER);
        controls.add(scanButton, BorderLayout.EAST);

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 6));
        header.add(title);
        header.add(description);
        header.add(controls);
        return header;
    }

    private JSplitPane createResults() {
        table.setFillsViewportHeight(true);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new ThreatLevelRenderer());
        int[] widths = {190, 100, 90, 100, 120, 60, 90};
        for (int index = 0; index < widths.length; index++) {
            table.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
        }

        detailArea.setEditable(false);
        detailArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        detailArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane details = new JScrollPane(detailArea);
        details.setBorder(BorderFactory.createTitledBorder("Details"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(table), details);
        split.setResizeWeight(0.7);
        return split;
    }

    private void startScan() {
        if (worker != null || disposed) {
            return;
        }
        // Read the fields on the event dispatch thread, before going to the background.
        String start = startField.getText();
        String end = endField.getText();
        String minDiameter = minDiameterField.getText();
        String maxDiameter = maxDiameterField.getText();

        setBusy(true);
        viewModel.setMessage("Scanning NASA close approaches...", false);
        worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(start, end, minDiameter, maxDiameter);
                return null;
            }

            @Override
            protected void done() {
                finishScan(this);
            }
        };
        worker.execute();
    }

    private void finishScan(SwingWorker<Void, Void> finished) {
        worker = null;
        if (disposed) {
            return;
        }
        setBusy(false);
        try {
            finished.get();
        }
        catch (CancellationException exception) {
            viewModel.setMessage("The scan was cancelled.", false);
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            viewModel.setMessage("The scan was interrupted.", true);
        }
        catch (ExecutionException exception) {
            viewModel.setMessage("An unexpected error occurred while scanning.", true);
        }
    }

    private void setBusy(boolean busy) {
        scanButton.setEnabled(!busy);
        scanButton.setText(busy ? "Scanning..." : "Scan");
        for (JTextField field : fields) {
            field.setEnabled(!busy);
        }
    }

    private void refreshOnEdt() {
        if (SwingUtilities.isEventDispatchThread()) {
            renderState();
        }
        else {
            SwingUtilities.invokeLater(this::renderState);
        }
    }

    private void renderState() {
        if (disposed) {
            return;
        }
        ScanHazardsViewModel.State state = viewModel.getState();
        if (!state.getRows().equals(displayedRows)) {
            displayedRows = state.getRows();
            tableModel.setRowCount(0);
            for (HazardRow row : displayedRows) {
                tableModel.addRow(new Object[] {row.getName(), row.getApproachDate(),
                    row.getDiameterMeters(), row.getVelocityKmPerSecond(),
                    row.getMissDistanceLunar(), row.getKhi(), row.getThreatLevel()});
            }
            showSelectedDetails();
        }
        statusLabel.setText(state.getMessage());
        statusLabel.setForeground(state.isError() ? ERROR_COLOR : Color.DARK_GRAY);
    }

    /** UC1 step 9: the detail card for the selected asteroid. */
    private void showSelectedDetails() {
        int index = table.getSelectedRow();
        if (index < 0 || index >= displayedRows.size()) {
            detailArea.setText(NO_SELECTION);
            return;
        }
        HazardRow row = displayedRows.get(index);
        detailArea.setText(String.join("\n",
                row.getName(),
                "",
                "NASA ID:            " + row.getId(),
                "Approach date:      " + row.getApproachDate(),
                "Est. diameter:      " + row.getDiameterMeters() + " m",
                "Relative velocity:  " + row.getVelocityKmPerSecond() + " km/s",
                "Miss distance:      " + row.getMissDistanceKilometers() + " km",
                "                    " + row.getMissDistanceLunar() + " lunar distances",
                "NASA hazardous:     " + row.getNasaHazardous(),
                "KHI:                " + row.getKhi(),
                "Threat level:       " + row.getThreatLevel()));
        detailArea.setCaretPosition(0);
    }

    /**
     * Releases the view model listener and cancels a running scan when the screen closes.
     */
    public void disposeView() {
        disposed = true;
        viewModel.removePropertyChangeListener(stateListener);
        if (worker != null) {
            worker.cancel(true);
        }
    }

    /** Colours each row by its threat level; the selected row keeps the selection colour. */
    private final class ThreatLevelRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component cell = super.getTableCellRendererComponent(source, value, isSelected,
                    hasFocus, row, column);
            if (!isSelected) {
                Color color = row < displayedRows.size()
                        ? LEVEL_COLORS.get(displayedRows.get(row).getThreatLevel()) : null;
                cell.setBackground(color == null ? source.getBackground() : color);
            }
            return cell;
        }
    }
}
