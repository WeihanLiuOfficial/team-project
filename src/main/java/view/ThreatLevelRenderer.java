package view;

import java.awt.Color;
import java.awt.Component;
import java.util.Map;
import java.util.function.IntFunction;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Colours each table row by its threat level (UC1 step 8, UC3 step 3). The selected row keeps
 * the normal selection colour. Shared by the scan and watchlist screens.
 */
final class ThreatLevelRenderer extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;

    private static final Map<String, Color> LEVEL_COLORS = Map.of(
            "CRITICAL", new Color(255, 205, 205),
            "WARNING", new Color(255, 225, 190),
            "WATCH", new Color(255, 245, 190),
            "NORMAL", new Color(225, 242, 225));

    private final transient IntFunction<String> levelOfRow;

    /**
     * Creates the renderer.
     *
     * @param levelOfRow gives the threat level name of a row, or {@code null} if unknown
     */
    ThreatLevelRenderer(IntFunction<String> levelOfRow) {
        this.levelOfRow = levelOfRow;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        Component cell = super.getTableCellRendererComponent(table, value, isSelected,
                hasFocus, row, column);
        if (!isSelected) {
            String level = levelOfRow.apply(row);
            Color color = level == null ? null : LEVEL_COLORS.get(level);
            cell.setBackground(color == null ? table.getBackground() : color);
        }
        return cell;
    }
}
