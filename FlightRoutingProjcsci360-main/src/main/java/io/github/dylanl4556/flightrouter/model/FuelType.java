package io.github.dylanl4556.flightrouter.model;

public enum FuelType {
    AVGAS_100LL("100LL"),
    JET_A("Jet A");

    private final String label;

    FuelType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
