package io.github.dylanl4556.flightrouter.cli;

import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.util.Formats;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;
import java.util.List;

@Command(
        name = "airports",
        mixinStandardHelpOptions = true,
        description = "Look up airports in the database.",
        subcommands = {AirportsCommand.Search.class, AirportsCommand.Show.class})
final class AirportsCommand implements Runnable {

    @Spec
    CommandSpec spec;

    @Override
    public void run() {
        spec.commandLine().usage(Cli.out(spec));
    }

    @Command(name = "search", mixinStandardHelpOptions = true,
            description = "Search by ICAO/IATA code, name, or city. Exact code matches are listed first.")
    static final class Search implements Runnable {

        @Spec
        CommandSpec spec;

        @Parameters(paramLabel = "<text>", description = "Text to look for, e.g. ATL, heathrow, \"san jose\".")
        String query;

        @Option(names = {"-n", "--limit"}, defaultValue = "20", description = "Most results to show (default: ${DEFAULT-VALUE}).")
        int limit;

        @Override
        public void run() {
            List<Airport> results = Cli.of(spec).database().airports().search(query, Math.max(1, limit));
            PrintWriter out = Cli.out(spec);
            if (results.isEmpty()) {
                out.println("No airports match '" + query + "'.");
                return;
            }
            String format = "%-4s  %-3s  %-44s  %-28s  %s%n";
            out.printf(format, "ICAO", "IATA", "Name", "Location", "Fuel");
            for (Airport airport : results) {
                out.printf(format, airport.icao(), airport.iata(), truncate(airport.name(), 44),
                        truncate(airport.location(), 28), Formats.fuels(airport));
            }
        }
    }

    @Command(name = "show", mixinStandardHelpOptions = true, description = "Show every stored detail of one airport.")
    static final class Show implements Runnable {

        @Spec
        CommandSpec spec;

        @Parameters(paramLabel = "<code>", description = "ICAO or IATA code.")
        String code;

        @Override
        public void run() {
            Airport airport = Cli.of(spec).airport(code, spec);
            PrintWriter out = Cli.out(spec);
            out.printf("ICAO        %s%n", airport.icao());
            out.printf("IATA        %s%n", airport.iata().isEmpty() ? "-" : airport.iata());
            out.printf("Name        %s%n", airport.name());
            out.printf("Location    %s%n", airport.location());
            out.printf("Position    %s%n", Formats.coordinates(airport.latitude(), airport.longitude()));
            out.printf("Elevation   %s%n", orDash(Formats.elevation(airport.elevationFt())));
            out.printf("Frequency   %s%n", orDash(Formats.frequency(airport.frequencyMhz())));
            out.printf("Fuel        %s%n", Formats.fuels(airport));
        }
    }

    private static String orDash(String value) {
        return value.isEmpty() ? "-" : value;
    }

    static String truncate(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 3) + "...";
    }
}
