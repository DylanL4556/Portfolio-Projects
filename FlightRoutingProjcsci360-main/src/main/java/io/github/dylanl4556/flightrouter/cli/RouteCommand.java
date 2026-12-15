package io.github.dylanl4556.flightrouter.cli;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.routing.DijkstraRouter;
import io.github.dylanl4556.flightrouter.routing.Leg;
import io.github.dylanl4556.flightrouter.routing.Objective;
import io.github.dylanl4556.flightrouter.routing.Route;
import io.github.dylanl4556.flightrouter.routing.RouteRequest;
import io.github.dylanl4556.flightrouter.routing.RouteResult;
import io.github.dylanl4556.flightrouter.util.Formats;
import picocli.CommandLine.Command;
import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;
import picocli.CommandLine.TypeConversionException;

import java.io.PrintWriter;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;

@Command(
        name = "route",
        mixinStandardHelpOptions = true,
        description = "Find a route between two airports.",
        footer = {
                "",
                "Examples:",
                "  flight-router route --from KAGS --to KSEA --aircraft 172S",
                "  flight-router route --from ATL --to LHR --aircraft \"Boeing 777\"",
                "  flight-router route --from KMIA --to PANC --aircraft SR22 --optimize stops --reserve 45",
                "",
                "Exit status: 0 route found, 1 no route exists, 2 bad arguments."
        })
final class RouteCommand implements Callable<Integer> {

    @Spec
    CommandSpec spec;

    @Option(names = {"-f", "--from"}, required = true, paramLabel = "<code>",
            description = "Departure airport, ICAO (KAGS) or IATA (AGS) code.")
    String from;

    @Option(names = {"-t", "--to"}, required = true, paramLabel = "<code>",
            description = "Arrival airport, ICAO or IATA code.")
    String to;

    @Option(names = {"-a", "--aircraft"}, required = true, paramLabel = "<name>",
            description = "Aircraft make and/or model, or any part of it that matches just one (e.g. 172S, PC-12).")
    String aircraftName;

    @Option(names = {"-o", "--optimize"}, paramLabel = "<goal>", defaultValue = "distance",
            converter = ObjectiveConverter.class, completionCandidates = ObjectiveConverter.Names.class,
            description = "What to minimise: ${COMPLETION-CANDIDATES} (default: ${DEFAULT-VALUE}).")
    Objective objective;

    // matches RouteRequest.DEFAULT_RESERVE_MINUTES
    @Option(names = {"-r", "--reserve"}, paramLabel = "<minutes>", defaultValue = "30",
            description = "Fuel reserve to land with on every leg, in minutes (default: ${DEFAULT-VALUE}).")
    double reserveMinutes;

    @Override
    public Integer call() {
        if (!(reserveMinutes >= 0)) {
            throw new ParameterException(spec.commandLine(), "--reserve must be 0 or more minutes");
        }
        Cli cli = Cli.of(spec);
        Airport origin = cli.airport(from, spec);
        Airport destination = cli.airport(to, spec);
        Aircraft aircraft = cli.aircraft(aircraftName, spec);
        List<Airport> airports = cli.database().airports().findAll();

        RouteRequest request = new RouteRequest(origin, destination, aircraft, objective, reserveMinutes);
        RouteResult result = new DijkstraRouter().findRoute(request, airports);

        PrintWriter out = Cli.out(spec);
        printHeader(out, request);
        int exitCode = switch (result) {
            case RouteResult.Found found -> {
                printRoute(out, found.route());
                yield 0;
            }
            case RouteResult.NotFound notFound -> {
                out.println(notFound.reason());
                yield Cli.NO_ROUTE;
            }
        };
        printStats(out, result.stats());
        out.flush();
        return exitCode;
    }

    private static void printHeader(PrintWriter out, RouteRequest request) {
        Aircraft aircraft = request.aircraft();
        out.printf("From      %s (%s)%n", request.origin().label(), request.origin().location());
        out.printf("To        %s (%s)%n", request.destination().label(), request.destination().location());
        out.printf("Aircraft  %s, burns %s, max leg %s with a %s min reserve%n",
                aircraft.displayName(), aircraft.fuel().label(), Formats.nm(request.maxLegNm()),
                Formats.number(request.reserveMinutes(), 0));
        out.printf("Goal      %s%n%n", request.objective().label().toLowerCase(Locale.ROOT));
    }

    private static void printRoute(PrintWriter out, Route route) {
        String format = "%3s  %-4s  %-4s  %10s  %6s  %8s  %9s  %s%n";
        out.printf(format, "#", "From", "To", "Distance", "Course", "Time", "Fuel", "Arriving at");
        Iterator<Leg> legs = route.legs().iterator();
        for (int i = 1; legs.hasNext(); i++) {
            Leg leg = legs.next();
            out.printf(format, i, leg.from().icao(), leg.to().icao(), Formats.nm(leg.distanceNm()),
                    Formats.course(leg.courseDeg()), Formats.duration(leg.hours()), Formats.liters(leg.fuelL()),
                    leg.to().name());
        }
        out.println();
        out.printf("Total     %s in %s, %d fuel stop%s, %s burned%n",
                Formats.nm(route.totalDistanceNm()), Formats.duration(route.totalHours()),
                route.fuelStops(), route.fuelStops() == 1 ? "" : "s", Formats.liters(route.totalFuelL()));
    }

    private static void printStats(PrintWriter out, RouteResult.SearchStats stats) {
        out.printf("Search    %,d candidate airports, %,d settled, %,d distances measured, %.1f ms%n",
                stats.candidateAirports(), stats.airportsSettled(), stats.legsEvaluated(), stats.elapsedMillis());
    }

    static final class ObjectiveConverter implements ITypeConverter<Objective> {

        @Override
        public Objective convert(String value) {
            return switch (value.trim().toLowerCase(Locale.ROOT)) {
                case "distance" -> Objective.SHORTEST_DISTANCE;
                case "stops" -> Objective.FEWEST_STOPS;
                default -> throw new TypeConversionException("expected 'distance' or 'stops' but was '" + value + "'");
            };
        }

        static final class Names implements Iterable<String> {
            @Override
            public Iterator<String> iterator() {
                return List.of("distance", "stops").iterator();
            }
        }
    }
}
