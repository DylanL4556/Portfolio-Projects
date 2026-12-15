package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.geo.GeoMath;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.FuelType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public final class DijkstraRouter {

    public RouteResult findRoute(RouteRequest request, Collection<Airport> airports) {
        long started = System.nanoTime();
        double maxLeg = request.maxLegNm();
        FuelType fuel = request.aircraft().fuel();
        Airport origin = request.origin();
        Airport destination = request.destination();

        if (origin.icao().equals(destination.icao())) {
            return notFound("Origin and destination are the same airport.", 0, 0, 0, maxLeg, started);
        }
        if (maxLeg <= 0) {
            return notFound("The reserve (%.0f min) is longer than the aircraft can stay airborne (%.1f h)."
                    .formatted(request.reserveMinutes(), request.aircraft().enduranceHours()), 0, 0, 0, maxLeg, started);
        }

        List<Airport> nodes = buildNodes(origin, destination, fuel, airports);
        int source = 0;
        int target = 1;
        LatitudeIndex index = new LatitudeIndex(nodes);

        int n = nodes.size();
        int[] legs = new int[n];
        double[] distance = new double[n];
        int[] previous = new int[n];
        boolean[] settled = new boolean[n];
        Arrays.fill(legs, Integer.MAX_VALUE);
        Arrays.fill(distance, Double.POSITIVE_INFINITY);
        Arrays.fill(previous, -1);

        boolean fewestStops = request.objective() == Objective.FEWEST_STOPS;
        PriorityQueue<QueueEntry> queue = new PriorityQueue<>(fewestStops ? QueueEntry.BY_LEGS_THEN_DISTANCE : QueueEntry.BY_DISTANCE);

        legs[source] = 0;
        distance[source] = 0;
        queue.add(new QueueEntry(source, 0, 0));

        int settledCount = 0;
        long[] measured = {0};

        while (!queue.isEmpty()) {
            QueueEntry entry = queue.poll();
            int u = entry.node();
            if (settled[u]) {
                // stale entry, lazy deletion
                continue;
            }
            settled[u] = true;
            settledCount++;
            if (u == target) {
                break;
            }

            measured[0] += index.forEachWithin(u, maxLeg, v -> {
                if (settled[v]) {
                    return;
                }
                Airport a = nodes.get(u);
                Airport b = nodes.get(v);
                int newLegs = legs[u] + 1;
                double newDistance = distance[u] + GeoMath.distanceNm(a.latitude(), a.longitude(), b.latitude(), b.longitude());
                if (isBetter(fewestStops, newLegs, newDistance, legs[v], distance[v])) {
                    legs[v] = newLegs;
                    distance[v] = newDistance;
                    previous[v] = u;
                    queue.add(new QueueEntry(v, newLegs, newDistance));
                }
            });
        }

        if (!settled[target]) {
            String reason = ("No route found. With a %.0f-minute reserve the %s can fly legs up to %.0f nm, "
                    + "and no chain of %s airports that close together connects %s to %s.")
                    .formatted(request.reserveMinutes(), request.aircraft().displayName(), maxLeg,
                            fuel.label(), origin.icao(), destination.icao());
            return notFound(reason, n, settledCount, measured[0], maxLeg, started);
        }

        Route route = new Route(buildLegs(nodes, previous, target, request));
        var stats = new RouteResult.SearchStats(n, settledCount, measured[0], maxLeg, System.nanoTime() - started);
        return new RouteResult.Found(route, stats);
    }

    private static List<Airport> buildNodes(Airport origin, Airport destination, FuelType fuel, Collection<Airport> airports) {
        List<Airport> nodes = new ArrayList<>(airports.size() + 2);
        // origin = 0, destination = 1, rest are fuel stops
        nodes.add(origin);
        nodes.add(destination);
        for (Airport airport : airports) {
            if (airport.sells(fuel)
                    && !airport.icao().equals(origin.icao())
                    && !airport.icao().equals(destination.icao())) {
                nodes.add(airport);
            }
        }
        return nodes;
    }

    private static boolean isBetter(boolean fewestStops, int legs, double distance, int bestLegs, double bestDistance) {
        if (fewestStops && legs != bestLegs) {
            return legs < bestLegs;
        }
        return distance < bestDistance;
    }

    private static List<Leg> buildLegs(List<Airport> nodes, int[] previous, int target, RouteRequest request) {
        List<Integer> path = new ArrayList<>();
        for (int at = target; at != -1; at = previous[at]) {
            path.add(at);
        }
        Collections.reverse(path);

        List<Leg> legs = new ArrayList<>(path.size() - 1);
        for (int i = 1; i < path.size(); i++) {
            legs.add(Leg.between(nodes.get(path.get(i - 1)), nodes.get(path.get(i)), request.aircraft()));
        }
        return legs;
    }

    private static RouteResult notFound(String reason, int candidates, int settled, long measured, double maxLeg, long started) {
        var stats = new RouteResult.SearchStats(candidates, settled, measured, maxLeg, System.nanoTime() - started);
        return new RouteResult.NotFound(reason, stats);
    }

    private record QueueEntry(int node, int legs, double distance) {

        static final Comparator<QueueEntry> BY_DISTANCE = Comparator.comparingDouble(QueueEntry::distance);

        static final Comparator<QueueEntry> BY_LEGS_THEN_DISTANCE =
                Comparator.comparingInt(QueueEntry::legs).thenComparingDouble(QueueEntry::distance);
    }
}
