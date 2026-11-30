package view;

import entity.SatellitePass;
import interface_adapter.predict_passes.PassSelection;
import interface_adapter.predict_passes.PredictPassesController;
import interface_adapter.predict_passes.PredictPassesPresenter;
import interface_adapter.predict_passes.PredictPassesViewModel;
import org.junit.jupiter.api.Test;
import use_case.predict_passes.PredictPassesOutputData;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class SatelliteTrackerViewTest {
    @Test
    void sortedSelectionSavesOriginalMetadataEvenAfterInputFieldsChange() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PredictPassesViewModel model = new PredictPassesViewModel();
            PredictPassesPresenter presenter = new PredictPassesPresenter(model, ZoneId.of("UTC"));
            AtomicReference<PassSelection> saved = new AtomicReference<>();
            SatelliteTrackerView view = new SatelliteTrackerView(
                    new PredictPassesController(input -> { }, presenter), model,
                    ZoneId.of("UTC"), saved::set);
            try {
                presenter.prepareSuccessView(new PredictPassesOutputData(List.of(
                        pass("LOW", 2000, 20), pass("HIGH", 3000, 80)), 43.65, -79.38, 100));
                List<Component> components = descendants(view);
                JTable table = (JTable) components.stream().filter(JTable.class::isInstance)
                        .findFirst().orElseThrow();
                JButton add = (JButton) components.stream().filter(JButton.class::isInstance)
                        .filter(c -> ((JButton) c).getText().equals("Add to My Session"))
                        .findFirst().orElseThrow();
                JComboBox<?> sort = (JComboBox<?>) components.stream()
                        .filter(JComboBox.class::isInstance)
                        .filter(c -> "Start time".equals(((JComboBox<?>) c).getItemAt(0)))
                        .findFirst().orElseThrow();
                assertFalse(add.isEnabled());
                assertEquals("LOW", table.getValueAt(0, 0));
                sort.setSelectedIndex(1);
                assertEquals("HIGH", table.getValueAt(0, 0));
                components.stream().filter(JTextField.class::isInstance)
                        .forEach(c -> ((JTextField) c).setText("0"));
                table.setRowSelectionInterval(0, 0);
                add.doClick();
                assertEquals("HIGH", saved.get().satelliteName);
                assertEquals(3000, saved.get().startTime);
                assertEquals(43.65, saved.get().latitude);
                assertEquals(-79.38, saved.get().longitude);
                assertEquals(100, saved.get().altitudeMeters);
                presenter.prepareFailView("No data");
                assertFalse(add.isEnabled());
                assertTrue(model.getState().getSelections().isEmpty());
            }
            finally { view.disposeView(); }
        });
    }

    private static SatellitePass pass(String name, long time, double elevation) {
        return new SatellitePass(25544, name, time, time + 300, 300,
                elevation, 90, 180, 270, false);
    }

    private static List<Component> descendants(Container parent) {
        List<Component> result = new ArrayList<>();
        for (Component component : parent.getComponents()) {
            result.add(component);
            if (component instanceof Container) { result.addAll(descendants((Container) component)); }
        }
        return result;
    }
}
