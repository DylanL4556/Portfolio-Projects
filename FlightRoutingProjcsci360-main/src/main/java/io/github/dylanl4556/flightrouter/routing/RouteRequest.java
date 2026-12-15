package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;

import java.util.Objects;

public record RouteRequest(
        Airport origin,
        Airport destination,
        Aircraft aircraft,
        Objective objective,
        double reserveMinutes) {

    // FAA day VFR minimum, 14 CFR 91.151
    public static final double DEFAULT_RESERVE_MINUTES = 30;

    public RouteRequest {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(aircraft, "aircraft");
        Objects.requireNonNull(objective, "objective");
        if (!(reserveMinutes >= 0) || Double.isInfinite(reserveMinutes)) {
            throw new IllegalArgumentException("Reserve must be zero or more minutes");
        }
    }

    public double maxLegNm() {
        return aircraft.maxLegNm(reserveMinutes);
    }
}
