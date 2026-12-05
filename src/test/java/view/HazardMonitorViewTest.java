package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.HazardMonitorAppBuilder;
import entity.CelestialHazard;
import entity.ThreatLevel;
import interface_adapter.scan_hazards.ScanHazardsController;
import interface_adapter.scan_hazards.ScanHazardsPresenter;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.scan_hazards.ScanHazardsInputData;
import use_case.scan_hazards.ScanHazardsOutputData;

class HazardMonitorViewTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final CelestialHazard CRITICAL = new CelestialHazard("1", "Big One",
            TODAY, 842, 842, 10.2, 21.05, true);
    private static final CelestialHazard NORMAL = new CelestialHazard("2", "Pebble",
            TODAY, 18, 18, 19, 1, false);

    @Test
    void showsRowsColoursThemAndShowsDetailsOfSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScanHazardsViewModel model = new ScanHazardsViewModel();
            ScanHazardsPresenter presenter = new ScanHazardsPresenter(model);
            HazardMonitorView view = new HazardMonitorView(
                    new ScanHazardsController(input -> { }, presenter), model, TODAY);
            try {
                presenter.prepareSuccessView(output(CRITICAL, NORMAL));
                JTable table = find(view, JTable.class).get(0);
                JTextArea details = find(view, JTextArea.class).get(0);

                assertEquals(2, table.getRowCount());
                assertEquals("Big One", table.getValueAt(0, 0));
                assertEquals("CRITICAL", table.getValueAt(0, 6));
                assertNotEquals(table.getBackground(), cellColour(table, 0));
                assertNotEquals(table.getBackground(), cellColour(table, 1));
                assertNotEquals(cellColour(table, 0), cellColour(table, 1));
                assertTrue(details.getText().startsWith("Select an asteroid"));

                table.setRowSelectionInterval(0, 0);

                assertTrue(details.getText().contains("NASA ID:            1"));
                assertTrue(details.getText().contains("Threat level:       CRITICAL"));
            }
            finally {
                view.disposeView();
            }
        });
    }

    @Test
    void failureKeepsResultsAndShowsErrorInRed() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScanHazardsViewModel model = new ScanHazardsViewModel();
            ScanHazardsPresenter presenter = new ScanHazardsPresenter(model);
            HazardMonitorView view = new HazardMonitorView(
                    new ScanHazardsController(input -> { }, presenter), model, TODAY);
            try {
                presenter.prepareSuccessView(output(CRITICAL));
                JTable table = find(view, JTable.class).get(0);
                table.setRowSelectionInterval(0, 0);

                presenter.prepareFailView("Could not reach NASA. Please try again.");

                JLabel status = statusLabel(view);
                assertEquals(1, table.getRowCount());
                assertEquals(0, table.getSelectedRow());
                assertEquals("Could not reach NASA. Please try again.", status.getText());
                assertEquals(new Color(170, 30, 30), status.getForeground());
            }
            finally {
                view.disposeView();
            }
        });
    }

    @Test
    void scanSendsFieldTextToControllerInBackground() throws Exception {
        CountDownLatch called = new CountDownLatch(1);
        AtomicReference<ScanHazardsInputData> received = new AtomicReference<>();
        AtomicReference<Boolean> ranOnEdt = new AtomicReference<>();
        AtomicReference<HazardMonitorView> viewRef = new AtomicReference<>();
        AtomicReference<JButton> scanRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            ScanHazardsViewModel model = new ScanHazardsViewModel();
            ScanHazardsPresenter presenter = new ScanHazardsPresenter(model);
            HazardMonitorView view = new HazardMonitorView(new ScanHazardsController(input -> {
                ranOnEdt.set(SwingUtilities.isEventDispatchThread());
                received.set(input);
                called.countDown();
            }, presenter), model, TODAY);
            viewRef.set(view);
            List<JTextField> fields = find(view, JTextField.class);
            fields.get(2).setText("100");
            JButton scan = find(view, JButton.class).get(0);
            scanRef.set(scan);
            scan.doClick();
            assertFalse(scan.isEnabled());
        });

        assertTrue(called.await(5, TimeUnit.SECONDS));
        assertFalse(ranOnEdt.get());
        assertEquals(TODAY, received.get().getStartDate());
        assertEquals(TODAY.plusDays(7), received.get().getEndDate());
        assertEquals(100.0, received.get().getMinDiameterMeters());
        waitUntilEnabled(scanRef.get());
        SwingUtilities.invokeAndWait(() -> viewRef.get().disposeView());
    }

    @Test
    void unexpectedErrorDuringScanIsReported() throws Exception {
        AtomicReference<HazardMonitorView> viewRef = new AtomicReference<>();
        AtomicReference<JButton> scanRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            ScanHazardsViewModel model = new ScanHazardsViewModel();
            ScanHazardsPresenter presenter = new ScanHazardsPresenter(model);
            HazardMonitorView view = new HazardMonitorView(new ScanHazardsController(input -> {
                throw new IllegalStateException("Simulated bug");
            }, presenter), model, TODAY);
            viewRef.set(view);
            scanRef.set(find(view, JButton.class).get(0));
            scanRef.get().doClick();
        });

        waitUntilEnabled(scanRef.get());
        SwingUtilities.invokeAndWait(() -> {
            JLabel status = statusLabel(viewRef.get());
            assertEquals("An unexpected error occurred while scanning.", status.getText());
            viewRef.get().disposeView();
        });
    }

    @Test
    void appBuilderWiresScreenWithoutContactingNasa() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            HazardMonitorView view = HazardMonitorAppBuilder.buildView("test-key", TODAY);
            try {
                assertEquals(TODAY.toString(), find(view, JTextField.class).get(0).getText());
            }
            finally {
                view.disposeView();
            }
        });
    }

    // ---- Helpers ----

    private static ScanHazardsOutputData output(CelestialHazard... hazards) {
        Map<ThreatLevel, Integer> counts = new EnumMap<>(ThreatLevel.class);
        for (CelestialHazard hazard : hazards) {
            counts.merge(hazard.getThreatLevel(), 1, Integer::sum);
        }
        return new ScanHazardsOutputData(List.of(hazards), counts, 0);
    }

    private static Color cellColour(JTable table, int row) {
        return table.prepareRenderer(table.getCellRenderer(row, 0), row, 0).getBackground();
    }

    private static JLabel statusLabel(HazardMonitorView view) {
        return (JLabel) view.getComponent(view.getComponentCount() - 1);
    }

    private static void waitUntilEnabled(JButton button) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        AtomicReference<Boolean> enabled = new AtomicReference<>(false);
        while (!enabled.get() && System.nanoTime() < deadline) {
            SwingUtilities.invokeAndWait(() -> enabled.set(button.isEnabled()));
        }
        assertTrue(enabled.get(), "Scan button was not re-enabled.");
    }

    private static <T> List<T> find(Container parent, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Component component : parent.getComponents()) {
            if (type.isInstance(component)) {
                result.add(type.cast(component));
            }
            if (component instanceof Container) {
                result.addAll(find((Container) component, type));
            }
        }
        return result;
    }
}
