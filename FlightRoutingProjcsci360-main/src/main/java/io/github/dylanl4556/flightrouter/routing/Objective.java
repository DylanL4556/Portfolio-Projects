package io.github.dylanl4556.flightrouter.routing;

public enum Objective {

    SHORTEST_DISTANCE("Shortest distance"),

    FEWEST_STOPS("Fewest stops");

    private final String label;

    Objective(String label) {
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
