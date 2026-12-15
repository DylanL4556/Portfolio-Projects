package io.github.dylanl4556.flightrouter;

import io.github.dylanl4556.flightrouter.cli.Cli;
import io.github.dylanl4556.flightrouter.data.Database;
import io.github.dylanl4556.flightrouter.ui.DesktopApp;

public final class App {

    private App() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            DesktopApp.launch(Database.defaultPath());
            return;
        }
        int exitCode = Cli.run(args);
        // exit on 0 would close the gui window
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
