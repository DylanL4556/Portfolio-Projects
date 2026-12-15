package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.Color;
import java.util.function.IntPredicate;

final class Widgets {

    private Widgets() {
    }

    static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.putClientProperty(FlatClientProperties.STYLE_CLASS, "h2");
        return label;
    }

    static JLabel muted(String text) {
        return new ThemedLabel(text, "Label.disabledForeground");
    }

    static JLabel error() {
        return new ThemedLabel("", "Component.error.focusedBorderColor");
    }

    static JButton primary(String text) {
        JButton button = new JButton(text);
        button.putClientProperty(FlatClientProperties.STYLE,
                "background: $Button.default.background; foreground: #FFFFFF; default.foreground: #FFFFFF;"
                        + "hoverBackground: $Button.default.hoverBackground; pressedBackground: $Button.default.pressedBackground;"
                        + "borderWidth: 0; focusWidth: 0; font: bold");
        return button;
    }

    static JButton flat(String text, String tooltip) {
        JButton button = new JButton(text);
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        button.setToolTipText(tooltip);
        button.setFocusable(false);
        return button;
    }

    static void alignNumbers(JTable table, IntPredicate numeric) {
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        TableColumnModel columns = table.getColumnModel();
        for (int i = 0; i < columns.getColumnCount(); i++) {
            if (numeric.test(columns.getColumn(i).getModelIndex())) {
                columns.getColumn(i).setCellRenderer(right);
            }
        }
    }

    private static final class ThemedLabel extends JLabel {
        private final String colorKey;

        ThemedLabel(String text, String colorKey) {
            super(text);
            this.colorKey = colorKey;
            applyColor();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            if (colorKey != null) {
                applyColor();
            }
        }

        private void applyColor() {
            Color color = UIManager.getColor(colorKey);
            if (color != null) {
                setForeground(color);
            }
        }
    }
}
