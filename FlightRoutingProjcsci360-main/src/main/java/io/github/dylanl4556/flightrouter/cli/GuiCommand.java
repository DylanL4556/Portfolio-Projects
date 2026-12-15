package io.github.dylanl4556.flightrouter.cli;

import io.github.dylanl4556.flightrouter.ui.DesktopApp;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

@Command(name = "gui", mixinStandardHelpOptions = true,
        description = "Open the desktop app (the same as running with no arguments, but honours --db).")
final class GuiCommand implements Runnable {

    @Spec
    CommandSpec spec;

    @Override
    public void run() {
        DesktopApp.launch(Cli.of(spec).databasePath);
    }
}
