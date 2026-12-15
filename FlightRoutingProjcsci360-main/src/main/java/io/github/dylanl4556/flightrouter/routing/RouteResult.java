package io.github.dylanl4556.flightrouter.routing;

public sealed interface RouteResult {

    SearchStats stats();

    record Found(Route route, SearchStats stats) implements RouteResult {
    }

    record NotFound(String reason, SearchStats stats) implements RouteResult {
    }

    record SearchStats(int candidateAirports, int airportsSettled, long legsEvaluated, double maxLegNm, long elapsedNanos) {

        public double elapsedMillis() {
            return elapsedNanos / 1_000_000.0;
        }
    }
}
