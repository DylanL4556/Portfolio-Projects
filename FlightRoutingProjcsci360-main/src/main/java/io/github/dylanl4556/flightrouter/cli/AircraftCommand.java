package io.github.dylanl4556.flightrouter.cli;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.routing.RouteRequest;
import io.github.dylanl4556.flightrouter.util.Formats;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;

@Command(
        name = "aircraft",
        mixinStandardHelpOptions = true,
        description = "Work with aircraft profiles.",
        subcommands = AircraftCommand.ListAll.class)
final class AircraftCommand implements Runnable {

    @Spec
    CommandSpec spec;

    @Override
    public void run() {
        spec.commandLine().usage(Cli.out(spec));
    }

    @Command(name = "list", mixinStandardHelpOptions = true,
            description = "List every aircraft with its performance and maximum leg (30 min reserve).")
    static final class ListAll implements Runnable {

        @Spec
        CommandSpec spec;

        @Override
        public void run() {
            PrintWriter out = Cli.out(spec);
            String format = "%-32s  %-9s  %-5s  %9s  %9s  %7s  %9s%n";
            out.printf(format, "Aircraft", "Engine", "Fuel", "Capacity", "Burn/h", "Cruise", "Max leg");
            for (Aircraft aircraft : Cli.of(spec).database().aircraft().findAll()) {
                out.printf(format,
                        AirportsCommand.truncate(aircraft.displayName(), 32),
                        aircraft.engine().label(),
                        aircraft.fuel().label(),
                        Formats.liters(aircraft.fuelCapacityL()),
                        Formats.liters(aircraft.fuelBurnLph()),
                        Formats.number(aircraft.cruiseSpeedKt(), 0) + " kt",
                        Formats.nm(aircraft.maxLegNm(RouteRequest.DEFAULT_RESERVE_MINUTES)));
            }
        }
    }
}
