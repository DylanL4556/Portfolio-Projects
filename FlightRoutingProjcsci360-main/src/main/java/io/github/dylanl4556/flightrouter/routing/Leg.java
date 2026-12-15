package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.geo.GeoMath;

public record Leg(Airport from, Airport to, double distanceNm, double courseDeg, double hours, double fuelL) {

    static Leg between(Airport from, Airport to, Aircraft aircraft) {
        double distance = GeoMath.distanceNm(from.latitude(), from.longitude(), to.latitude(), to.longitude());
        double course = GeoMath.initialCourse(from.latitude(), from.longitude(), to.latitude(), to.longitude());
        double hours = distance / aircraft.cruiseSpeedKt();
        return new Leg(from, to, distance, course, hours, hours * aircraft.fuelBurnLph());
    }
}
