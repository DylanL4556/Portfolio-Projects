package io.github.dylanl4556.flightrouter.model;

public enum EngineType {
    PISTON("Piston", FuelType.AVGAS_100LL),
    TURBOPROP("Turboprop", FuelType.JET_A),
    JET("Jet", FuelType.JET_A);

    private final String label;
    private final FuelType fuel;

    EngineType(String label, FuelType fuel) {
        this.label = label;
        this.fuel = fuel;
    }

    public String label() {
        return label;
    }

    public FuelType fuel() {
        return fuel;
    }

    @Override
    public String toString() {
        return label;
    }
}
