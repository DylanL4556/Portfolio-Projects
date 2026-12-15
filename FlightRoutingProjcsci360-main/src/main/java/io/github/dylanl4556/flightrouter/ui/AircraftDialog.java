package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.data.DataException;
import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.EngineType;
import io.github.dylanl4556.flightrouter.routing.RouteRequest;
import io.github.dylanl4556.flightrouter.util.Formats;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.Locale;

final class AircraftDialog extends JDialog {

    private final AppData data;
    private final Aircraft original;
    private final Form form = new Form();

    private final JTextField make = new JTextField();
    private final JTextField model = new JTextField();
    private final JComboBox<EngineType> engine = new JComboBox<>(EngineType.values());
    private final JTextField capacity = new JTextField();
    private final JTextField burn = new JTextField();
    private final JTextField speed = new JTextField();
    private final JLabel preview = Widgets.muted(" ");

    private boolean saved;

    private AircraftDialog(Window owner, AppData data, Aircraft original) {
        super(owner, original == null ? "Add aircraft" : "Edit " + original.displayName(), ModalityType.APPLICATION_MODAL);
        this.data = data;
        this.original = original;

        form.section("Aircraft");
        form.add("Make", make);
        form.hint("Manufacturer, e.g. Cessna");
        form.add("Model", model);
        form.hint("e.g. 172S Skyhawk");
        form.add("Engine", engine);
        form.hint("Pistons burn 100LL; turboprops and jets burn Jet A");

        form.section("Cruise performance");
        form.add("Usable fuel (L)", capacity);
        form.add("Fuel burn (L/h)", burn);
        form.add("Cruise speed (kt)", speed);
        form.hint("True airspeed");
        form.add("", preview);

        if (original != null) {
            make.setText(original.make());
            model.setText(original.model());
            engine.setSelectedItem(original.engine());
            capacity.setText(plain(original.fuelCapacityL()));
            burn.setText(plain(original.fuelBurnLph()));
            speed.setText(plain(original.cruiseSpeedKt()));
        }

        DocumentListener refresh = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        };
        capacity.getDocument().addDocumentListener(refresh);
        burn.getDocument().addDocumentListener(refresh);
        speed.getDocument().addDocumentListener(refresh);
        updatePreview();

        JButton cancel = new JButton("Cancel");
        JButton save = Widgets.primary(original == null ? "Add aircraft" : "Save changes");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> save());
        JPanel buttons = new JPanel(new MigLayout("insets 12 24 20 24", "push[][]"));
        buttons.add(cancel);
        buttons.add(save);

        setLayout(new BorderLayout());
        add(form.panel(), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    static boolean show(Window owner, AppData data, Aircraft original) {
        AircraftDialog dialog = new AircraftDialog(owner, data, original);
        dialog.setVisible(true);
        return dialog.saved;
    }

    private void updatePreview() {
        try {
            double c = Double.parseDouble(capacity.getText().trim());
            double b = Double.parseDouble(burn.getText().trim());
            double s = Double.parseDouble(speed.getText().trim());
            if (c > 0 && b > 0 && s > 0) {
                double endurance = c / b;
                double range = Math.max(0, (endurance - RouteRequest.DEFAULT_RESERVE_MINUTES / 60) * s);
                preview.setText("Endurance %s  ·  max leg %s with a 30 min reserve".formatted(
                        Formats.duration(endurance), Formats.nm(range)));
                return;
            }
        } catch (NumberFormatException ignored) {
            // incomplete input, blank preview
        }
        preview.setText(" ");
    }

    private void save() {
        form.clearErrors();
        String makeText = form.text(make, "Make", 1, Aircraft.MAX_TEXT_LENGTH);
        String modelText = form.text(model, "Model", 1, Aircraft.MAX_TEXT_LENGTH);
        Double capacityL = form.number(capacity, "Usable fuel", true, 1, 500_000);
        Double burnLph = form.number(burn, "Fuel burn", true, 1, 50_000);
        Double speedKt = form.number(speed, "Cruise speed", true, 30, 999);
        if (form.hasErrors()) {
            pack();
            return;
        }

        Aircraft aircraft = new Aircraft(original == null ? 0 : original.id(), makeText, modelText,
                (EngineType) engine.getSelectedItem(), capacityL, burnLph, speedKt);
        try {
            data.saveAircraft(aircraft);
            saved = true;
            dispose();
        } catch (DataException.Duplicate e) {
            form.error(model, aircraft.displayName() + " already exists");
            pack();
        } catch (DataException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Could not save aircraft", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.US, "%s", value);
    }
}
