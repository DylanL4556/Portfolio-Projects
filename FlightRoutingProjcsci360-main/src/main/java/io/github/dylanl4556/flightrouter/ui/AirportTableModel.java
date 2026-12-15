package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.util.Formats;

import javax.swing.table.AbstractTableModel;
import java.util.List;

final class AirportTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"ICAO", "IATA", "Name", "City", "Country", "Latitude", "Longitude", "Elevation (ft)", "Freq. (MHz)", "Fuel"};

    private List<Airport> airports = List.of();

    void setAirports(List<Airport> airports) {
        this.airports = airports;
        fireTableDataChanged();
    }

    Airport airportAt(int row) {
        return airports.get(row);
    }

    @Override
    public int getRowCount() {
        return airports.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case 5, 6 -> Double.class;
            case 7 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int row, int column) {
        Airport airport = airports.get(row);
        return switch (column) {
            case 0 -> airport.icao();
            case 1 -> airport.iata();
            case 2 -> airport.name();
            case 3 -> airport.city();
            case 4 -> airport.country();
            case 5 -> airport.latitude();
            case 6 -> airport.longitude();
            case 7 -> airport.elevationFt();
            case 8 -> Formats.frequency(airport.frequencyMhz());
            case 9 -> Formats.fuels(airport);
            default -> "";
        };
    }
}
