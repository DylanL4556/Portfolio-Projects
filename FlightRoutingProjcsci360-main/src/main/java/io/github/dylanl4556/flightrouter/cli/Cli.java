package io.github.dylanl4556.flightrouter.cli;

import io.github.dylanl4556.flightrouter.data.Database;
import io.github.dylanl4556.flightrouter.data.DataException;
import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.ScopeType;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

@Command(
        name = "flight-router",
        mixinStandardHelpOptions = true,
        version = "Flight Router 2.0.0",
        description = "Plans fuel-stop flight routes with Dijkstra's algorithm. Run with no arguments to open the desktop app.",
        subcommands = {
                RouteCommand.class,
                AirportsCommand.class,
                AircraftCommand.class,
                DbCommand.class,
                GuiCommand.class,
                CommandLine.HelpCommand.class
        })
public final class Cli implements Runnable {

    public static final int NO_ROUTE = 1;

    @Spec
    CommandSpec spec;

    @Option(names = "--db", paramLabel = "<file>", scope = ScopeType.INHERIT,
            description = "SQLite database to use (default: ${DEFAULT-VALUE}).")
    Path databasePath = Database.defaultPath();

    private Database database;

    public static int run(String... args) {
        return commandLine().execute(args);
    }

    public static CommandLine commandLine() {
        CommandLine commandLine = new CommandLine(new Cli());
        commandLine.setCaseInsensitiveEnumValuesAllowed(true);
        commandLine.setExecutionExceptionHandler((e, cmd, parseResult) -> {
            if (e instanceof DataException || e instanceof IllegalArgumentException) {
                cmd.getErr().println(cmd.getColorScheme().errorText("Error: " + e.getMessage()));
                return cmd.getCommandSpec().exitCodeOnExecutionException();
            }
            throw e;
        });
        return commandLine;
    }

    @Override
    public void run() {
        spec.commandLine().usage(spec.commandLine().getOut());
    }

    static Cli of(CommandSpec spec) {
        return (Cli) spec.root().userObject();
    }

    Database database() {
        if (database == null) {
            database = Database.open(databasePath);
        }
        return database;
    }

    Airport airport(String code, CommandSpec caller) {
        String trimmed = code.trim();
        var byIcao = database().airports().findByIcao(trimmed);
        if (byIcao.isPresent()) {
            return byIcao.get();
        }
        List<Airport> matches = database().airports().search(trimmed, 5);
        for (Airport airport : matches) {
            if (airport.iata().equalsIgnoreCase(trimmed)) {
                return airport;
            }
        }
        String hint = matches.isEmpty() ? "" : " Did you mean: "
                + matches.stream().map(Airport::icao).collect(Collectors.joining(", ")) + "?";
        throw new ParameterException(caller.commandLine(), "Unknown airport '" + code + "'." + hint);
    }

    Aircraft aircraft(String name, CommandSpec caller) {
        try {
            return database().aircraft().findByName(name).orElseThrow(() -> new ParameterException(
                    caller.commandLine(), "Unknown aircraft '" + name + "'. Run 'flight-router aircraft list' to see them."));
        } catch (DataException e) {
            throw new ParameterException(caller.commandLine(), e.getMessage());
        }
    }

    static PrintWriter out(CommandSpec spec) {
        return spec.commandLine().getOut();
    }
}
