package view;

import interface_adapter.scan_hazards.HazardRow;
import interface_adapter.watchlist.ViewWatchlistController;
import interface_adapter.watchlist.WatchlistRow;
import interface_adapter.watchlist.WatchlistViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.beans.PropertyChangeListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Watchlist screen (UC3): the saved asteroids, soonest approach first, coloured by threat level.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class WatchlistView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {
        "Name", "Approach date", "Diameter (m)", "Miss distance (LD)", "KHI", "Threat level",
        "Saved on",
    };

    private final transient ViewWatchlistController controller;
    private final WatchlistViewModel viewModel;

    private final JLabel statusLabel = new JLabel();
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private final transient PropertyChangeListener stateListener = event -> refreshOnEdt();
    private List<WatchlistRow> displayedRows = List.of();
    private boolean disposed;

    /**
     * Creates the screen. Call {@link #refresh()} to load the watchlist.
     *
     * @param controller loads the watchlist
     * @param viewModel the data to display
     */
    public WatchlistView(ViewWatchlistController controller, WatchlistViewModel viewModel) {
        this.controller = controller;
        this.viewModel = viewModel;
        statusLabel.setName("status");

        JLabel title = new JLabel("Watchlist");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 6));
        header.add(title);
        header.add(new JLabel("Asteroids you saved from a scan, soonest approach first."
                + " Saved on this computer and kept after a restart."));

        table.setFillsViewportHeight(true);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new ThreatLevelRenderer(row ->
                row < displayedRows.size()
                        ? displayedRows.get(row).getHazard().getThreatLevel() : null));
        int[] widths = {220, 110, 100, 130, 70, 100, 100};
        for (int index = 0; index < widths.length; index++) {
            table.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
        }

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(header, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        viewModel.addPropertyChangeListener(stateListener);
        renderState();
    }

    /**
     * Loads the watchlist again (UC3). Reading a small local file is quick, so this runs on
     * the event dispatch thread.
     */
    public void refresh() {
        if (!disposed) {
            controller.execute();
        }
    }

    private void refreshOnEdt() {
        if (SwingUtilities.isEventDispatchThread()) {
            renderState();
        } else {
            SwingUtilities.invokeLater(this::renderState);
        }
    }

    private void renderState() {
        if (disposed) {
            return;
        }
        WatchlistViewModel.State state = viewModel.getState();
        displayedRows = state.getRows();
        tableModel.setRowCount(0);
        for (WatchlistRow row : displayedRows) {
            HazardRow hazard = row.getHazard();
            Object[] values = {
                hazard.getName(), hazard.getApproachDate(), hazard.getDiameterMeters(),
                hazard.getMissDistanceLunar(), hazard.getKhi(), hazard.getThreatLevel(),
                row.getSavedOn(),
            };
            tableModel.addRow(values);
        }
        statusLabel.setText(state.getMessage());
        statusLabel.setForeground(
                state.isError() ? HazardMonitorView.ERROR_COLOR : Color.DARK_GRAY);
    }

    /**
     * Releases the view model listener when the screen closes.
     */
    public void disposeView() {
        disposed = true;
        viewModel.removePropertyChangeListener(stateListener);
    }
}
