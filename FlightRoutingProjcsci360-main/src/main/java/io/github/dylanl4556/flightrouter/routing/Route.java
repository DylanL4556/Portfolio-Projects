package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.model.Airport;

import java.util.ArrayList;
import java.util.List;

public record Route(List<Leg> legs) {

    public Route {
        if (legs.isEmpty()) {
            throw new IllegalArgumentException("A route needs at least one leg");
        }
        legs = List.copyOf(legs);
    }

    public List<Airport> airports() {
        List<Airport> airports = new ArrayList<>(legs.size() + 1);
        airports.add(legs.getFirst().from());
        legs.forEach(leg -> airports.add(leg.to()));
        return airports;
    }

    public Airport origin() {
        return legs.getFirst().from();
    }

    public Airport destination() {
        return legs.getLast().to();
    }

    public int fuelStops() {
        return legs.size() - 1;
    }

    public double totalDistanceNm() {
        return legs.stream().mapToDouble(Leg::distanceNm).sum();
    }

    public double totalHours() {
        return legs.stream().mapToDouble(Leg::hours).sum();
    }

    public double totalFuelL() {
        return legs.stream().mapToDouble(Leg::fuelL).sum();
    }

    public double longestLegNm() {
        return legs.stream().mapToDouble(Leg::distanceNm).max().orElse(0);
    }
}
