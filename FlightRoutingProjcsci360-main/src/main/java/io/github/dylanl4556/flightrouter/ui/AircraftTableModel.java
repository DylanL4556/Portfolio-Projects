package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.routing.RouteRequest;

import javax.swing.table.AbstractTableModel;
import java.util.List;

final class AircraftTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Make", "Model", "Engine", "Fuel", "Capacity (L)", "Burn (L/h)", "Cruise (kt)", "Endurance (h)", "Max leg (nm)"};

    private List<Aircraft> aircraft = List.of();

    void setAircraft(List<Aircraft> aircraft) {
        this.aircraft = aircraft;
        fireTableDataChanged();
    }

    Aircraft aircraftAt(int row) {
        return aircraft.get(row);
    }

    @Override
    public int getRowCount() {
        return aircraft.size();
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
        return column >= 4 ? Double.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        Aircraft a = aircraft.get(row);
        return switch (column) {
            case 0 -> a.make();
            case 1 -> a.model();
            case 2 -> a.engine().label();
            case 3 -> a.fuel().label();
            case 4 -> a.fuelCapacityL();
            case 5 -> a.fuelBurnLph();
            case 6 -> a.cruiseSpeedKt();
            case 7 -> a.enduranceHours();
            case 8 -> a.maxLegNm(RouteRequest.DEFAULT_RESERVE_MINUTES);
            default -> "";
        };
    }
}
