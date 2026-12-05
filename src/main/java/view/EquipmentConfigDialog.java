package view;

import interface_adapter.session_planner.SessionPlannerController;
import interface_adapter.session_planner.SessionPlannerViewModel.EquipmentOption;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.GridLayout;

/**
 * Modal Swing dialog helper for adding or editing a telescope equipment profile.
 * Delegates all validation and persistence strictly through {@link SessionPlannerController}.
 */
public final class EquipmentConfigDialog {

    private static final int FIELD_COLUMNS = 14;
    private static final int GRID_ROWS = 5;
    private static final int GRID_COLS = 2;
    private static final int GRID_GAP = 6;

    private EquipmentConfigDialog() {
        // Utility dialog helper.
    }

    /**
     * Opens a modal equipment configuration dialog and submits entered fields to the controller.
     *
     * @param parent parent Swing component for dialog positioning
     * @param controller controller handling equipment creation/update
     * @param existing existing profile to edit, or {@code null} to add a new profile
     */
    public static void showDialog(Component parent,
                                  SessionPlannerController controller,
                                  EquipmentOption existing) {
        JTextField nameField = new JTextField(
                existing != null ? existing.getName() : "", FIELD_COLUMNS);
        JTextField apertureField = new JTextField(
                existing != null ? String.valueOf(existing.getApertureMm()) : "200", FIELD_COLUMNS);
        JTextField focalLengthField = new JTextField(
                existing != null ? String.valueOf(existing.getFocalLengthMm()) : "1200",
                FIELD_COLUMNS);
        JTextField eyepieceField = new JTextField(
                existing != null ? String.valueOf(existing.getEyepieceFocalLengthMm()) : "25",
                FIELD_COLUMNS);
        JTextField afovField = new JTextField(
                existing != null ? String.valueOf(existing.getEyepieceAfovDeg()) : "52",
                FIELD_COLUMNS);

        JPanel formPanel = new JPanel(new GridLayout(GRID_ROWS, GRID_COLS, GRID_GAP, GRID_GAP));
        formPanel.add(new JLabel("Profile Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Aperture (mm):"));
        formPanel.add(apertureField);
        formPanel.add(new JLabel("Telescope Focal Length (mm):"));
        formPanel.add(focalLengthField);
        formPanel.add(new JLabel("Eyepiece Focal Length (mm):"));
        formPanel.add(eyepieceField);
        formPanel.add(new JLabel("Eyepiece AFOV (deg, default 52):"));
        formPanel.add(afovField);

        String title = existing != null ? "Edit Telescope Profile" : "Add Telescope Profile";
        int choice = JOptionPane.showConfirmDialog(
                parent,
                formPanel,
                title,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice == JOptionPane.OK_OPTION) {
            controller.saveEquipment(
                    existing != null ? existing.getId() : null,
                    nameField.getText(),
                    apertureField.getText(),
                    focalLengthField.getText(),
                    eyepieceField.getText(),
                    afovField.getText());
        }
    }
}
