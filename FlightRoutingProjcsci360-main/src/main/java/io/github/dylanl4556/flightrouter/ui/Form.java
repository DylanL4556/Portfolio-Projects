package io.github.dylanl4556.flightrouter.ui;

import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.util.LinkedHashMap;
import java.util.Map;

final class Form {

    private final JPanel panel = new JPanel(new MigLayout("wrap 2, insets 20 24 8 24, gapy 2", "[right]14[320!, fill]"));
    private final Map<JComponent, JLabel> errors = new LinkedHashMap<>();
    private boolean failed;

    JPanel panel() {
        return panel;
    }

    <T extends JComponent> T add(String label, T field) {
        panel.add(new JLabel(label));
        panel.add(field);
        JLabel error = Widgets.error();
        error.putClientProperty(FlatClientProperties.STYLE_CLASS, "small");
        error.setVisible(false);
        panel.add(error, "skip 1, hidemode 3");
        errors.put(field, error);
        return field;
    }

    void hint(String text) {
        JLabel hint = Widgets.muted(text);
        hint.putClientProperty(FlatClientProperties.STYLE_CLASS, "small");
        panel.add(hint, "skip 1, gapbottom 4");
    }

    void section(String title) {
        JLabel label = new JLabel(title);
        label.putClientProperty(FlatClientProperties.STYLE_CLASS, "h4");
        panel.add(label, "span 2, alignx left, gaptop 12, gapbottom 4");
    }

    void clearErrors() {
        failed = false;
        errors.forEach((field, label) -> {
            field.putClientProperty(FlatClientProperties.OUTLINE, null);
            label.setVisible(false);
        });
    }

    void error(JComponent field, String message) {
        failed = true;
        field.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
        JLabel label = errors.get(field);
        if (label != null) {
            label.setText(message);
            label.setVisible(true);
        }
        panel.revalidate();
    }

    boolean hasErrors() {
        return failed;
    }

    String text(JTextField field, String name, int minLength, int maxLength) {
        String value = field.getText().trim();
        if (value.length() < minLength) {
            error(field, name + " is required");
        } else if (value.length() > maxLength) {
            error(field, name + " must be at most " + maxLength + " characters");
        }
        return value;
    }

    Double number(JTextField field, String name, boolean required, double min, double max) {
        String value = field.getText().trim().replace(",", "");
        if (value.isEmpty()) {
            if (required) {
                error(field, name + " is required");
            }
            return null;
        }
        try {
            double parsed = Double.parseDouble(value);
            if (!(parsed >= min && parsed <= max)) {
                error(field, name + " must be between " + plain(min) + " and " + plain(max));
                return null;
            }
            return parsed;
        } catch (NumberFormatException e) {
            error(field, name + " must be a number");
            return null;
        }
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
