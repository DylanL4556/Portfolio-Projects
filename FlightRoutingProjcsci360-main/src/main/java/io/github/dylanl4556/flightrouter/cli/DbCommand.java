package io.github.dylanl4556.flightrouter.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;

@Command(
        name = "db",
        mixinStandardHelpOptions = true,
        description = "Manage the database file.",
        subcommands = {DbCommand.Info.class, DbCommand.Reset.class})
final class DbCommand implements Runnable {

    @Spec
    CommandSpec spec;

    @Override
    public void run() {
        spec.commandLine().usage(Cli.out(spec));
    }

    @Command(name = "info", mixinStandardHelpOptions = true, description = "Show where the database is and what it holds.")
    static final class Info implements Runnable {

        @Spec
        CommandSpec spec;

        @Override
        public void run() {
            Cli cli = Cli.of(spec);
            PrintWriter out = Cli.out(spec);
            out.printf("File      %s%n", cli.databasePath.toAbsolutePath());
            out.printf("Airports  %,d%n", cli.database().airports().count());
            out.printf("Aircraft  %,d%n", cli.database().aircraft().count());
        }
    }

    @Command(name = "reset", mixinStandardHelpOptions = true,
            description = "Delete every airport and aircraft, including your own, and reload the bundled sample data.")
    static final class Reset implements Runnable {

        @Spec
        CommandSpec spec;

        @Option(names = "--yes", description = "Confirm the reset. Without it nothing is changed.")
        boolean confirmed;

        @Override
        public void run() {
            PrintWriter out = Cli.out(spec);
            Cli cli = Cli.of(spec);
            if (!confirmed) {
                out.println("This replaces everything in " + cli.databasePath.toAbsolutePath() + " with the sample data.");
                out.println("Run again with --yes to go ahead.");
                return;
            }
            cli.database().resetToSampleData();
            out.printf("Reset complete: %,d airports, %,d aircraft.%n",
                    cli.database().airports().count(), cli.database().aircraft().count());
        }
    }
}
