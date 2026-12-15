package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.geo.GeoMath;
import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.EngineType;
import io.github.dylanl4556.flightrouter.model.FuelType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DijkstraRouterTest {

    private final DijkstraRouter router = new DijkstraRouter();

    private static Airport airport(String icao, double lat, double lon) {
        return airport(icao, lat, lon, true);
    }

    private static Airport airport(String icao, double lat, double lon, boolean sellsJetA) {
        EnumSet<FuelType> fuels = sellsJetA ? EnumSet.of(FuelType.JET_A) : EnumSet.noneOf(FuelType.class);
        return new Airport(icao, "", icao + " Field", "", "", lat, lon, null, null, fuels);
    }

    private static Aircraft jetWithRange(double rangeNm) {
        return new Aircraft(1, "Test", "Jet", EngineType.JET, rangeNm / 100 * 10, 10, 100);
    }

    private RouteResult route(List<Airport> airports, Airport from, Airport to, double rangeNm, Objective objective) {
        return router.findRoute(new RouteRequest(from, to, jetWithRange(rangeNm), objective, 0), airports);
    }

    private static List<String> codes(Route route) {
        return route.airports().stream().map(Airport::icao).toList();
    }

    @Nested
    class BasicRoutes {

        @Test
        void fliesDirectWhenTheDestinationIsInRange() {
            Airport a = airport("AAAA", 0, 0);
            Airport b = airport("BBBB", 0, 3);
            RouteResult result = route(List.of(a, b), a, b, 500, Objective.SHORTEST_DISTANCE);

            Route route = assertInstanceOf(RouteResult.Found.class, result).route();
            assertEquals(List.of("AAAA", "BBBB"), codes(route));
            assertEquals(0, route.fuelStops());
            assertEquals(GeoMath.distanceNm(0, 0, 0, 3), route.totalDistanceNm(), 1e-9);
        }

        @Test
        void chainsFuelStopsWhenTheTripIsLongerThanTheRange() {
            List<Airport> line = new ArrayList<>();
            for (int i = 0; i <= 10; i++) {
                line.add(airport("A%03d".formatted(i), 0, i * 4));
            }
            RouteResult result = route(line, line.getFirst(), line.getLast(), 250, Objective.SHORTEST_DISTANCE);

            Route route = assertInstanceOf(RouteResult.Found.class, result).route();
            assertEquals(10, route.legs().size());
            route.legs().forEach(leg -> assertTrue(leg.distanceNm() <= 250));
        }

        @Test
        void legTotalsUseTheAircraftPerformance() {
            Airport a = airport("AAAA", 0, 0);
            Airport b = airport("BBBB", 0, 5);
            Aircraft aircraft = new Aircraft(1, "Test", "Jet", EngineType.JET, 1000, 50, 200);
            RouteResult result = router.findRoute(
                    new RouteRequest(a, b, aircraft, Objective.SHORTEST_DISTANCE, 30), List.of(a, b));

            Leg leg = assertInstanceOf(RouteResult.Found.class, result).route().legs().getFirst();
            double nm = GeoMath.distanceNm(0, 0, 0, 5);
            assertEquals(nm / 200, leg.hours(), 1e-9);
            assertEquals(nm / 200 * 50, leg.fuelL(), 1e-9);
            assertEquals(90, leg.courseDeg(), 1e-9);
        }

        @Test
        void crossesTheAntimeridian() {
            Airport west = airport("WEST", 0, 179);
            Airport east = airport("EAST", 0, -179);
            RouteResult result = route(List.of(west, east), west, east, 150, Objective.SHORTEST_DISTANCE);
            assertEquals(1, assertInstanceOf(RouteResult.Found.class, result).route().legs().size());
        }
    }

    @Nested
    class Optimality {

        @Test
        // greedy (v1) walks into AAAA, a dead end on the direct line
        void detoursAroundADeadEndOnTheDirectLine() {
            Airport origin = airport("ORIG", 0, 0);
            Airport deadEnd = airport("AAAA", 0, 4.5);
            Airport destination = airport("DEST", 0, 14);
            List<Airport> airports = List.of(origin, deadEnd, destination,
                    airport("BBBB", 4.5, -1.5),
                    airport("CCCC", 8, 1),
                    airport("EEEE", 8, 5.5),
                    airport("FFFF", 6, 9.5),
                    airport("GGGG", 3, 12.5));

            RouteResult result = route(airports, origin, destination, 300, Objective.SHORTEST_DISTANCE);

            Route route = assertInstanceOf(RouteResult.Found.class, result).route();
            assertEquals(List.of("ORIG", "BBBB", "CCCC", "EEEE", "FFFF", "GGGG", "DEST"), codes(route));
        }

        @Test
        void prefersTheShorterOfTwoValidRoutes() {
            Airport origin = airport("ORIG", 0, 0);
            Airport destination = airport("DEST", 0, 8);
            List<Airport> airports = List.of(origin, destination,
                    airport("NEAR", 0.5, 4),
                    airport("WIDE", 2.5, 4));
            RouteResult result = route(airports, origin, destination, 300, Objective.SHORTEST_DISTANCE);

            assertEquals(List.of("ORIG", "NEAR", "DEST"),
                    codes(assertInstanceOf(RouteResult.Found.class, result).route()));
        }

        @Test
        void fewestStopsCanTradeDistanceForFewerLandings() {
            Airport origin = airport("ORIG", 0, 0);
            Airport destination = airport("DEST", 0, 8);
            List<Airport> airports = List.of(origin, destination,
                    airport("HOP1", 0, 2.6),
                    airport("HOP2", 0, 5.3),
                    airport("MID1", 1.9, 4));
            double range = GeoMath.distanceNm(0, 0, 0, 4.6);

            Route shortest = assertInstanceOf(RouteResult.Found.class,
                    route(airports, origin, destination, range, Objective.SHORTEST_DISTANCE)).route();
            Route fewest = assertInstanceOf(RouteResult.Found.class,
                    route(airports, origin, destination, range, Objective.FEWEST_STOPS)).route();

            assertEquals(List.of("ORIG", "HOP1", "HOP2", "DEST"), codes(shortest));
            assertEquals(List.of("ORIG", "MID1", "DEST"), codes(fewest));
            assertTrue(fewest.totalDistanceNm() > shortest.totalDistanceNm());
        }

        @RepeatedTest(150)
        void matchesBruteForceOnRandomGraphs(RepetitionInfo repetition) {
            Random random = new Random(repetition.getCurrentRepetition());
            List<Airport> airports = new ArrayList<>();
            for (int i = 0; i < 35; i++) {
                airports.add(airport("R%03d".formatted(i), random.nextDouble() * 20 - 10,
                        random.nextDouble() * 30 - 15, random.nextDouble() < 0.8));
            }
            Airport origin = airports.get(0);
            Airport destination = airports.get(1);
            double range = 200 + random.nextDouble() * 300;

            for (Objective objective : Objective.values()) {
                RouteResult result = route(airports, origin, destination, range, objective);
                double[] expected = BruteForce.best(airports, 0, 1, range, objective);

                if (expected == null) {
                    assertInstanceOf(RouteResult.NotFound.class, result, objective + " found a route that doesn't exist");
                } else {
                    Route route = assertInstanceOf(RouteResult.Found.class, result, objective + " missed a route").route();
                    if (objective == Objective.FEWEST_STOPS) {
                        assertEquals((int) expected[0], route.legs().size(), "legs");
                    }
                    assertEquals(expected[1], route.totalDistanceNm(), 1e-6, objective + " distance");
                    route.legs().forEach(leg -> assertTrue(leg.distanceNm() <= range + 1e-9));
                    route.airports().subList(1, route.airports().size() - 1)
                            .forEach(stop -> assertTrue(stop.sells(FuelType.JET_A), stop.icao() + " has no fuel"));
                }
            }
        }
    }

    @Nested
    class Fuel {

        @Test
        void neverStopsWhereTheFuelIsNotSold() {
            Airport origin = airport("ORIG", 0, 0);
            Airport destination = airport("DEST", 0, 8);
            Airport noFuel = airport("NOFU", 0, 4, false);
            Airport fuel = airport("FUEL", 2, 4, true);
            RouteResult result = route(List.of(origin, destination, noFuel, fuel), origin, destination, 300,
                    Objective.SHORTEST_DISTANCE);

            assertEquals(List.of("ORIG", "FUEL", "DEST"),
                    codes(assertInstanceOf(RouteResult.Found.class, result).route()));
        }

        @Test
        void originAndDestinationDoNotNeedFuel() {
            Airport origin = airport("ORIG", 0, 0, false);
            Airport destination = airport("DEST", 0, 3, false);
            RouteResult result = route(List.of(origin, destination), origin, destination, 300, Objective.SHORTEST_DISTANCE);
            assertInstanceOf(RouteResult.Found.class, result);
        }

        @Test
        void pistonAircraftOnlyUseAvgasAirports() {
            Airport origin = airport("ORIG", 0, 0);
            Airport destination = airport("DEST", 0, 8);
            Airport jetOnly = airport("JETA", 0, 4);
            Aircraft piston = new Aircraft(1, "Test", "Piston", EngineType.PISTON, 30, 10, 100);

            RouteResult result = router.findRoute(
                    new RouteRequest(origin, destination, piston, Objective.SHORTEST_DISTANCE, 0),
                    List.of(origin, destination, jetOnly));
            assertInstanceOf(RouteResult.NotFound.class, result);
        }
    }

    @Nested
    class NoRoute {

        @Test
        void explainsWhenNothingConnects() {
            Airport a = airport("AAAA", 0, 0);
            Airport b = airport("BBBB", 0, 20);
            RouteResult result = route(List.of(a, b), a, b, 300, Objective.SHORTEST_DISTANCE);

            String reason = assertInstanceOf(RouteResult.NotFound.class, result).reason();
            assertTrue(reason.contains("300 nm"), reason);
        }

        @Test
        void rejectsSameOriginAndDestination() {
            Airport a = airport("AAAA", 0, 0);
            assertInstanceOf(RouteResult.NotFound.class, route(List.of(a), a, a, 300, Objective.SHORTEST_DISTANCE));
        }

        @Test
        void rejectsAReserveLongerThanTheEndurance() {
            Airport a = airport("AAAA", 0, 0);
            Airport b = airport("BBBB", 0, 1);
            Aircraft aircraft = new Aircraft(1, "Test", "Jet", EngineType.JET, 10, 10, 100);
            RouteResult result = router.findRoute(
                    new RouteRequest(a, b, aircraft, Objective.SHORTEST_DISTANCE, 90), List.of(a, b));

            String reason = assertInstanceOf(RouteResult.NotFound.class, result).reason();
            assertTrue(reason.contains("reserve"), reason);
            assertFalse(result.stats().maxLegNm() > 0);
        }
    }

    private static final class BruteForce {

        static double[] best(List<Airport> airports, int from, int to, double range, Objective objective) {
            int n = airports.size();
            double[] current = new double[n];
            Arrays.fill(current, Double.POSITIVE_INFINITY);
            current[from] = 0;
            double bestDistance = Double.POSITIVE_INFINITY;
            int bestLegs = -1;

            for (int legs = 1; legs < n; legs++) {
                double[] next = new double[n];
                Arrays.fill(next, Double.POSITIVE_INFINITY);
                for (int u = 0; u < n; u++) {
                    boolean canDepart = u == from || (u != to && airports.get(u).sells(FuelType.JET_A));
                    if (current[u] == Double.POSITIVE_INFINITY || !canDepart) {
                        continue;
                    }
                    for (int v = 0; v < n; v++) {
                        if (v == u || v == from) {
                            continue;
                        }
                        Airport a = airports.get(u);
                        Airport b = airports.get(v);
                        double d = GeoMath.distanceNm(a.latitude(), a.longitude(), b.latitude(), b.longitude());
                        if (d <= range) {
                            next[v] = Math.min(next[v], current[u] + d);
                        }
                    }
                }
                if (next[to] < Double.POSITIVE_INFINITY) {
                    if (objective == Objective.FEWEST_STOPS && bestLegs < 0) {
                        return new double[]{legs, next[to]};
                    }
                    if (next[to] < bestDistance - 1e-9) {
                        bestDistance = next[to];
                        bestLegs = legs;
                    }
                }
                current = next;
            }
            return bestLegs < 0 ? null : new double[]{bestLegs, bestDistance};
        }
    }
}
