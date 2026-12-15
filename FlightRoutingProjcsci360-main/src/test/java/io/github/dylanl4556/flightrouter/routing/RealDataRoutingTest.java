package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.data.Database;
import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealDataRoutingTest {

    @TempDir
    static Path folder;

    private static Database database;
    private static List<Airport> airports;
    private final DijkstraRouter router = new DijkstraRouter();

    @BeforeAll
    static void load() {
        database = Database.open(folder.resolve("real.db"));
        airports = database.airports().findAll();
    }

    private static Airport airport(String icao) {
        return database.airports().findByIcao(icao).orElseThrow();
    }

    private static Aircraft aircraft(String name) {
        return database.aircraft().findByName(name).orElseThrow();
    }

    @Test
    void skyhawkCrossesTheCountryInLegsItCanFly() {
        RouteRequest request = new RouteRequest(airport("KAGS"), airport("KSEA"), aircraft("172S"),
                Objective.SHORTEST_DISTANCE, RouteRequest.DEFAULT_RESERVE_MINUTES);
        Route route = assertInstanceOf(RouteResult.Found.class, router.findRoute(request, airports)).route();

        assertEquals("KAGS", route.origin().icao());
        assertEquals("KSEA", route.destination().icao());
        assertTrue(route.fuelStops() >= 3, "a 2,000 nm trip needs several stops in a 172");
        route.legs().forEach(leg -> assertTrue(leg.distanceNm() <= request.maxLegNm() + 1e-9));
    }

    @Test
    void longHaulJetFliesAtlantaToLondonNonStop() {
        RouteRequest request = new RouteRequest(airport("KATL"), airport("EGLL"), aircraft("777"),
                Objective.SHORTEST_DISTANCE, RouteRequest.DEFAULT_RESERVE_MINUTES);
        Route route = assertInstanceOf(RouteResult.Found.class, router.findRoute(request, airports)).route();
        assertEquals(0, route.fuelStops());
    }

    @Test
    void skyhawkCrossesTheAtlanticTheWayFerryPilotsDo() {
        RouteRequest request = new RouteRequest(airport("KJFK"), airport("EGLL"), aircraft("172S"),
                Objective.SHORTEST_DISTANCE, RouteRequest.DEFAULT_RESERVE_MINUTES);
        Route route = assertInstanceOf(RouteResult.Found.class, router.findRoute(request, airports)).route();
        var countries = route.airports().stream().map(Airport::country).toList();
        assertTrue(countries.contains("GL") && countries.contains("IS"), "expected stops in Greenland and Iceland: " + route.airports());
    }

    @Test
    void skyhawkCannotReachHawaii() {
        RouteRequest request = new RouteRequest(airport("KSFO"), airport("PHNL"), aircraft("172S"),
                Objective.SHORTEST_DISTANCE, RouteRequest.DEFAULT_RESERVE_MINUTES);
        assertInstanceOf(RouteResult.NotFound.class, router.findRoute(request, airports));
    }

    @Test
    void routeDistanceIsNeverShorterThanTheDirectDistance() {
        Airport from = airport("KJFK");
        Airport to = airport("KLAX");
        RouteRequest request = new RouteRequest(from, to, aircraft("SR22"), Objective.SHORTEST_DISTANCE, 45);
        Route route = assertInstanceOf(RouteResult.Found.class, router.findRoute(request, airports)).route();

        double direct = io.github.dylanl4556.flightrouter.geo.GeoMath.distanceNm(
                from.latitude(), from.longitude(), to.latitude(), to.longitude());
        assertTrue(route.totalDistanceNm() >= direct - 1e-9);
        assertTrue(route.totalDistanceNm() < direct * 1.10, "fuel stops should cost little extra distance");
    }

    @Test
    void searchesTheFullDatasetQuickly() {
        RouteRequest request = new RouteRequest(airport("KMIA"), airport("PANC"), aircraft("Archer"),
                Objective.SHORTEST_DISTANCE, RouteRequest.DEFAULT_RESERVE_MINUTES);
        RouteResult result = router.findRoute(request, airports);
        assertInstanceOf(RouteResult.Found.class, result);
        assertTrue(result.stats().elapsedMillis() < 2_000, "took " + result.stats().elapsedMillis() + " ms");
    }
}
