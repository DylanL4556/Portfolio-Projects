package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.data.DataException;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.FuelType;
import io.github.dylanl4556.flightrouter.util.Formats;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.EnumSet;
import java.util.Locale;

final class AirportDialog extends JDialog {

    private final AppData data;
    private final Airport original;
    private final Form form = new Form();

    private final JTextField icao = new JTextField();
    private final JTextField iata = new JTextField();
    private final JTextField name = new JTextField();
    private final JTextField city = new JTextField();
    private final JTextField country = new JTextField();
    private final JTextField latitude = new JTextField();
    private final JTextField longitude = new JTextField();
    private final JTextField elevation = new JTextField();
    private final JTextField frequency = new JTextField();
    private final JCheckBox avgas = new JCheckBox(FuelType.AVGAS_100LL.label() + " (piston aircraft)");
    private final JCheckBox jetA = new JCheckBox(FuelType.JET_A.label() + " (turboprops and jets)");

    private boolean saved;

    private AirportDialog(Window owner, AppData data, Airport original) {
        super(owner, original == null ? "Add airport" : "Edit " + original.icao(), ModalityType.APPLICATION_MODAL);
        this.data = data;
        this.original = original;

        form.section("Identification");
        form.add("ICAO code", icao);
        form.hint("4 letters or digits, e.g. KAGS");
        form.add("IATA code", iata);
        form.hint("Optional, 3 letters, e.g. AGS");
        form.add("Name", name);
        form.add("City", city);
        form.add("Country", country);
        form.hint("Optional 2-letter ISO code, e.g. US");

        form.section("Position");
        form.add("Latitude", latitude);
        form.hint("Decimal degrees, south is negative (-90 to 90)");
        form.add("Longitude", longitude);
        form.hint("Decimal degrees, west is negative (-180 to 180)");
        form.add("Elevation (ft)", elevation);
        form.add("Frequency (MHz)", frequency);
        form.hint("Tower or CTAF, e.g. 118.700");

        form.section("Fuel sold");
        JPanel fuels = new JPanel(new MigLayout("insets 0, wrap 1"));
        fuels.add(avgas);
        fuels.add(jetA);
        form.add("", fuels);

        if (original != null) {
            fill(original);
        }

        JButton cancel = new JButton("Cancel");
        JButton save = Widgets.primary(original == null ? "Add airport" : "Save changes");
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

    static boolean show(Window owner, AppData data, Airport original) {
        AirportDialog dialog = new AirportDialog(owner, data, original);
        dialog.setVisible(true);
        return dialog.saved;
    }

    private void fill(Airport airport) {
        icao.setText(airport.icao());
        iata.setText(airport.iata());
        name.setText(airport.name());
        city.setText(airport.city());
        country.setText(airport.country());
        latitude.setText(String.format(Locale.US, "%.6f", airport.latitude()));
        longitude.setText(String.format(Locale.US, "%.6f", airport.longitude()));
        elevation.setText(airport.elevationFt() == null ? "" : airport.elevationFt().toString());
        frequency.setText(Formats.frequency(airport.frequencyMhz()));
        avgas.setSelected(airport.sells(FuelType.AVGAS_100LL));
        jetA.setSelected(airport.sells(FuelType.JET_A));
    }

    private void save() {
        form.clearErrors();
        String code = icao.getText().trim().toUpperCase(Locale.ROOT);
        if (!Airport.ICAO_PATTERN.matcher(code).matches()) {
            form.error(icao, "Must be exactly 4 letters or digits");
        }
        String iataCode = iata.getText().trim().toUpperCase(Locale.ROOT);
        if (!iataCode.isEmpty() && !Airport.IATA_PATTERN.matcher(iataCode).matches()) {
            form.error(iata, "Must be exactly 3 letters or digits, or left blank");
        }
        String airportName = form.text(name, "Name", 1, Airport.MAX_NAME_LENGTH);
        String countryCode = country.getText().trim();
        if (!countryCode.isEmpty() && !countryCode.matches("[A-Za-z]{2}")) {
            form.error(country, "Use a 2-letter country code, or leave blank");
        }
        Double lat = form.number(latitude, "Latitude", true, -90, 90);
        Double lon = form.number(longitude, "Longitude", true, -180, 180);
        Double elevationFt = form.number(elevation, "Elevation", false, -1500, 30000);
        Double mhz = form.number(frequency, "Frequency", false, 0.001, 999.999);
        if (form.hasErrors()) {
            pack();
            return;
        }

        EnumSet<FuelType> fuelTypes = EnumSet.noneOf(FuelType.class);
        if (avgas.isSelected()) {
            fuelTypes.add(FuelType.AVGAS_100LL);
        }
        if (jetA.isSelected()) {
            fuelTypes.add(FuelType.JET_A);
        }
        Airport airport = new Airport(code, iataCode, airportName, city.getText(), countryCode, lat, lon,
                elevationFt == null ? null : (int) Math.round(elevationFt), mhz, fuelTypes);

        try {
            data.saveAirport(original == null ? null : original.icao(), airport);
            saved = true;
            dispose();
        } catch (DataException.Duplicate e) {
            form.error(icao, "Another airport already uses " + code);
            pack();
        } catch (DataException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Could not save airport", JOptionPane.ERROR_MESSAGE);
        }
    }
}
