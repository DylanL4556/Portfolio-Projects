package io.github.dylanl4556.flightrouter.routing;

import io.github.dylanl4556.flightrouter.geo.GeoMath;
import io.github.dylanl4556.flightrouter.model.Airport;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

// binary search to the latitude band (radius / 60 deg), then exact haversine.
// no longitude filter, so date line and poles stay correct
final class LatitudeIndex {

    private final List<Airport> airports;
    private final int[] byLatitude;
    private final double[] sortedLatitudes;

    LatitudeIndex(List<Airport> airports) {
        this.airports = airports;
        this.byLatitude = IntStream.range(0, airports.size())
                .boxed()
                .sorted(Comparator.comparingDouble(i -> airports.get(i).latitude()))
                .mapToInt(Integer::intValue)
                .toArray();
        this.sortedLatitudes = Arrays.stream(byLatitude).mapToDouble(i -> airports.get(i).latitude()).toArray();
    }

    long forEachWithin(int center, double radiusNm, IntConsumer visitor) {
        Airport from = airports.get(center);
        double band = radiusNm / GeoMath.NM_PER_DEGREE_LAT;
        int start = lowerBound(from.latitude() - band);
        long measured = 0;

        for (int k = start; k < byLatitude.length && sortedLatitudes[k] <= from.latitude() + band; k++) {
            int candidate = byLatitude[k];
            if (candidate == center) {
                continue;
            }
            Airport to = airports.get(candidate);
            measured++;
            if (GeoMath.distanceNm(from.latitude(), from.longitude(), to.latitude(), to.longitude()) <= radiusNm) {
                visitor.accept(candidate);
            }
        }
        return measured;
    }

    private int lowerBound(double latitude) {
        int lo = 0;
        int hi = sortedLatitudes.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (sortedLatitudes[mid] < latitude) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }
}
