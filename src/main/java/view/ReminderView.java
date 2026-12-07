package view;

import interface_adapter.add_reminder.ReminderController;
import interface_adapter.add_reminder.ReminderViewModel;
import interface_adapter.predict_passes.PassSelection;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

/** Saved sessions and desktop alerts; file access runs outside the Swing event thread. */
public final class ReminderView extends JPanel {
    private static final long serialVersionUID = 1L;
    private final ReminderController controller;
    private final ReminderViewModel viewModel;
    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{
            "Satellite", "Pass start", "Reminder time", "Latitude, longitude", "Status"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JButton deleteButton = new JButton("Delete selected");
    private final JButton refreshButton = new JButton("Reload / check reminders");
    private final JLabel status = new JLabel();
    private final Timer timer;
    private final PropertyChangeListener listener;
    private List<ReminderViewModel.Row> displayedRows = List.of();
    private SwingWorker<Void, Void> worker;
    private boolean busy;
    private boolean disposed;

    /** Builds the saved-session controls and registers display and notification listeners. */
    public ReminderView(ReminderController controller, ReminderViewModel viewModel,
                        String storagePath, String zoneName) {
        this.controller = controller;
        this.viewModel = viewModel;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 6));
        heading.add(new JLabel("My observing session | Display time zone: " + zoneName));
        heading.add(new JLabel("Alerts are checked every 15 seconds while this app is open. "
                + "Passes that already started are not alerted."));
        JLabel storage = new JLabel("Saved locally: " + storagePath);
        storage.setToolTipText(storagePath);
        heading.add(storage);
        add(heading, BorderLayout.NORTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {150, 235, 235, 190, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(deleteButton);
        actions.add(refreshButton);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(actions, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
        deleteButton.addActionListener(event -> deleteSelected());
        refreshButton.addActionListener(event -> runTask(controller::checkDue));
        table.getSelectionModel().addListSelectionListener(event -> updateButtons());
        listener = event -> SwingUtilities.invokeLater(() -> {
            if (disposed) {
                return;
            }
            if ("due".equals(event.getPropertyName())) {
                JOptionPane.showMessageDialog(this, event.getNewValue(),
                        "Upcoming satellite observation", JOptionPane.INFORMATION_MESSAGE);
            } else {
                renderState();
            }
        });
        viewModel.addListener(listener);
        timer = new Timer(15000, event -> runTask(controller::checkDue));
        renderState();
    }

    /** Called once the containing window is displayed. */
    public void startMonitoring() {
        if (!disposed && !timer.isRunning()) {
            runTask(controller::checkDue);
            timer.start();
        }
    }

    /** Returns true when the user confirmed saving this prediction. */
    public boolean addSelection(PassSelection selection) {
        if (busy || disposed) {
            if (!disposed) {
                JOptionPane.showMessageDialog(this, "Please wait for the current session action.");
            }
            return false;
        }
        boolean resumeMonitoring = timer.isRunning();
        timer.stop();
        try {
            JSpinner minutes = new JSpinner(new SpinnerNumberModel(5, 1, 120, 1));
            JPanel prompt = new JPanel(new GridLayout(0, 1, 0, 8));
            prompt.add(new JLabel("Remind me this many minutes before "
                    + selection.satelliteName + " starts:"));
            prompt.add(minutes);
            if (JOptionPane.showConfirmDialog(this, prompt, "Add to My Session",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
                return false;
            }
            try {
                minutes.commitEdit();
            } catch (java.text.ParseException exception) {
                JOptionPane.showMessageDialog(this, "Enter a whole number from 1 to 120.");
                return false;
            }
            double value = ((Number) minutes.getValue()).doubleValue();
            if (!Double.isFinite(value) || value != Math.rint(value) || value < 1 || value > 120) {
                JOptionPane.showMessageDialog(this, "Enter a whole number from 1 to 120.");
                return false;
            }
            runTask(() -> controller.add(selection, (int) value));
            return true;
        } finally {
            if (resumeMonitoring && !disposed) {
                timer.start();
            }
        }
    }

    private void deleteSelected() {
        int selected = table.getSelectedRow();
        if (busy || selected < 0 || selected >= displayedRows.size()) {
            return;
        }
        String id = displayedRows.get(selected).id;
        boolean resumeMonitoring = timer.isRunning();
        timer.stop();
        try {
            if (JOptionPane.showConfirmDialog(this, "Delete this saved observation?",
                    "Delete observation", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                runTask(() -> controller.delete(id));
            }
        } finally {
            if (resumeMonitoring && !disposed) {
                timer.start();
            }
        }
    }

    private void runTask(Runnable action) {
        if (busy || disposed) {
            return;
        }
        busy = true;
        updateButtons();
        worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                if (disposed) {
                    return;
                }
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException | CancellationException exception) {
                    viewModel.update(viewModel.getState().rows,
                            "The session action could not be completed. Please try again.", true);
                } finally {
                    busy = false;
                    worker = null;
                    updateButtons();
                }
            }
        };
        worker.execute();
    }

    private void renderState() {
        int selected = table.getSelectedRow();
        String selectedId = selected >= 0 && selected < displayedRows.size()
                ? displayedRows.get(selected).id : null;
        ReminderViewModel.State state = viewModel.getState();
        displayedRows = state.rows;
        tableModel.setRowCount(0);
        for (int i = 0; i < displayedRows.size(); i++) {
            ReminderViewModel.Row row = displayedRows.get(i);
            tableModel.addRow(row.cells.toArray(new Object[0]));
            if (row.id.equals(selectedId)) {
                table.setRowSelectionInterval(i, i);
            }
        }
        status.setText(state.message);
        status.setToolTipText(state.message);
        status.setForeground(state.error ? new Color(170, 30, 30) : Color.DARK_GRAY);
        updateButtons();
    }

    private void updateButtons() {
        deleteButton.setEnabled(!busy && table.getSelectedRow() >= 0);
        refreshButton.setEnabled(!busy);
    }

    /** Stops monitoring, detaches listeners, and cancels the active UI worker. */
    public void disposeView() {
        disposed = true;
        timer.stop();
        viewModel.removeListener(listener);
        if (worker != null) {
            worker.cancel(false);
        }
    }
}
