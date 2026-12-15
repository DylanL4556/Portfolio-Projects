package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.routing.Leg;
import io.github.dylanl4556.flightrouter.routing.Route;
import io.github.dylanl4556.flightrouter.util.Formats;

import javax.swing.table.AbstractTableModel;
import java.util.List;

final class LegTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"#", "From", "To", "Arriving at", "Distance", "Course", "Time", "Fuel", "Arrival freq."};

    private List<Leg> legs = List.of();

    void setRoute(Route route) {
        legs = route == null ? List.of() : route.legs();
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return legs.size();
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
    public Object getValueAt(int row, int column) {
        Leg leg = legs.get(row);
        return switch (column) {
            case 0 -> String.valueOf(row + 1);
            case 1 -> leg.from().icao();
            case 2 -> leg.to().icao();
            case 3 -> leg.to().name();
            case 4 -> Formats.nm(leg.distanceNm());
            case 5 -> Formats.course(leg.courseDeg()) + "°";
            case 6 -> Formats.duration(leg.hours());
            case 7 -> Formats.liters(leg.fuelL());
            case 8 -> Formats.frequency(leg.to().frequencyMhz());
            default -> "";
        };
    }

    static boolean isNumeric(int column) {
        return column == 0 || column >= 4;
    }
}
