package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CelestialHazard;
import entity.ThreatLevel;
import interface_adapter.scan_hazards.ScanHazardsController;
import interface_adapter.scan_hazards.ScanHazardsPresenter;
import interface_adapter.scan_hazards.ScanHazardsViewModel;
import interface_adapter.watchlist.AddToWatchlistController;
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
import use_case.scan_hazards.ScanHazardsInputBoundary;
import use_case.scan_hazards.ScanHazardsInputData;
import use_case.scan_hazards.ScanHazardsOutputData;
import use_case.watchlist.AddToWatchlistInputData;

class HazardMonitorViewTest {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    static final CelestialHazard CRITICAL = new CelestialHazard("1", "Big One",
            TODAY, 842, 842, 10.2, 21.05, true);
    static final CelestialHazard NORMAL = new CelestialHazard("2", "Pebble",
            TODAY, 18, 18, 19, 1, false);

    @Test
    void showsRowsColoursThemAndShowsDetailsOfSelection() throws Exception {
        onEdt(screen -> {
            screen.presenter.prepareSuccessView(output(CRITICAL, NORMAL));
            JTable table = find(screen.view, JTable.class).get(0);
            JTextArea details = find(screen.view, JTextArea.class).get(0);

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
        });
    }

    @Test
    void failureKeepsResultsAndShowsErrorInRed() throws Exception {
        onEdt(screen -> {
            screen.presenter.prepareSuccessView(output(CRITICAL));
            JTable table = find(screen.view, JTable.class).get(0);
            table.setRowSelectionInterval(0, 0);

            screen.presenter.prepareFailView("Could not reach NASA. Please try again.");

            JLabel status = status(screen.view);
            assertEquals(1, table.getRowCount());
            assertEquals(0, table.getSelectedRow());
            assertEquals("Could not reach NASA. Please try again.", status.getText());
            assertEquals(new Color(170, 30, 30), status.getForeground());
        });
    }

    @Test
    void addButtonNeedsSelectionAndSendsSelectedRow() throws Exception {
        onEdt(screen -> {
            assertFalse(button(screen.view, "Add to Watchlist").isEnabled());
            screen.presenter.prepareSuccessView(output(CRITICAL, NORMAL));
            JTable table = find(screen.view, JTable.class).get(0);
            JButton add = button(screen.view, "Add to Watchlist");

            assertFalse(add.isEnabled());
            table.setRowSelectionInterval(1, 1);
            assertTrue(add.isEnabled());

            add.doClick();

            assertEquals(1, screen.added.size());
            assertSame(NORMAL, screen.added.get(0).getHazard());
        });
    }

    @Test
    void scanSendsFieldTextToControllerInBackground() throws Exception {
        CountDownLatch called = new CountDownLatch(1);
        AtomicReference<ScanHazardsInputData> received = new AtomicReference<>();
        AtomicReference<Boolean> ranOnEdt = new AtomicReference<>();
        AtomicReference<Screen> screenRef = new AtomicReference<>();
        AtomicReference<JButton> scanRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            Screen screen = new Screen(input -> {
                ranOnEdt.set(SwingUtilities.isEventDispatchThread());
                received.set(input);
                called.countDown();
            });
            screenRef.set(screen);
            find(screen.view, JTextField.class).get(2).setText("100");
            JButton scan = button(screen.view, "Scan");
            scanRef.set(scan);
            scan.doClick();
            assertFalse(scan.isEnabled());
            assertFalse(button(screen.view, "Add to Watchlist").isEnabled());
        });

        assertTrue(called.await(5, TimeUnit.SECONDS));
        assertFalse(ranOnEdt.get());
        assertEquals(TODAY, received.get().getStartDate());
        assertEquals(TODAY.plusDays(7), received.get().getEndDate());
        assertEquals(100.0, received.get().getMinDiameterMeters());
        waitUntilEnabled(scanRef.get());
        SwingUtilities.invokeAndWait(() -> screenRef.get().view.disposeView());
    }

    @Test
    void unexpectedErrorDuringScanIsReported() throws Exception {
        AtomicReference<Screen> screenRef = new AtomicReference<>();
        AtomicReference<JButton> scanRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            Screen screen = new Screen(input -> {
                throw new IllegalStateException("Simulated bug");
            });
            screenRef.set(screen);
            scanRef.set(button(screen.view, "Scan"));
            scanRef.get().doClick();
        });

        waitUntilEnabled(scanRef.get());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("An unexpected error occurred while scanning.",
                    status(screenRef.get().view).getText());
            screenRef.get().view.disposeView();
        });
    }

    // ---- Helpers ----

    /** A scan screen wired to a fake scan use case and a recording add controller. */
    private static final class Screen {
        final ScanHazardsViewModel model = new ScanHazardsViewModel();
        final ScanHazardsPresenter presenter = new ScanHazardsPresenter(model);
        final List<AddToWatchlistInputData> added = new ArrayList<>();
        final HazardMonitorView view;

        Screen(ScanHazardsInputBoundary scanUseCase) {
            view = new HazardMonitorView(new ScanHazardsController(scanUseCase, presenter),
                    new AddToWatchlistController(added::add), model, TODAY);
        }
    }

    private interface ScreenCheck {
        void run(Screen screen);
    }

    private static void onEdt(ScreenCheck check) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Screen screen = new Screen(input -> { });
            try {
                check.run(screen);
            }
            finally {
                screen.view.disposeView();
            }
        });
    }

    static ScanHazardsOutputData output(CelestialHazard... hazards) {
        Map<ThreatLevel, Integer> counts = new EnumMap<>(ThreatLevel.class);
        for (CelestialHazard hazard : hazards) {
            counts.merge(hazard.getThreatLevel(), 1, Integer::sum);
        }
        return new ScanHazardsOutputData(List.of(hazards), counts, 0);
    }

    static Color cellColour(JTable table, int row) {
        return table.prepareRenderer(table.getCellRenderer(row, 0), row, 0).getBackground();
    }

    static JLabel status(Container view) {
        return find(view, JLabel.class).stream()
                .filter(label -> "status".equals(label.getName()))
                .findFirst().orElseThrow();
    }

    static JButton button(Container view, String text) {
        return find(view, JButton.class).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst().orElseThrow();
    }

    private static void waitUntilEnabled(JButton button) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        AtomicReference<Boolean> enabled = new AtomicReference<>(false);
        while (!enabled.get() && System.nanoTime() < deadline) {
            Thread.sleep(10);
            SwingUtilities.invokeAndWait(() -> enabled.set(button.isEnabled()));
        }
        assertTrue(enabled.get(), "Scan button was not re-enabled.");
    }

    static <T> List<T> find(Container parent, Class<T> type) {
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
