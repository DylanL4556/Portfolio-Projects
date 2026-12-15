package io.github.dylanl4556.flightrouter.cli;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CliTest {

    @TempDir
    static Path folder;

    private static String db;

    private String out;
    private String err;

    @BeforeAll
    static void createDatabase() {
        db = folder.resolve("cli.db").toString();
    }

    private int run(String... args) {
        CommandLine cli = Cli.commandLine();
        StringWriter outText = new StringWriter();
        StringWriter errText = new StringWriter();
        cli.setOut(new PrintWriter(outText));
        cli.setErr(new PrintWriter(errText));
        String[] withDb = new String[args.length + 2];
        System.arraycopy(args, 0, withDb, 0, args.length);
        withDb[args.length] = "--db";
        withDb[args.length + 1] = db;
        int code = cli.execute(withDb);
        out = outText.toString();
        err = errText.toString();
        return code;
    }

    @Test
    void plansARouteWithIcaoCodes() {
        assertEquals(0, run("route", "--from", "KAGS", "--to", "KSEA", "--aircraft", "172S"));
        assertTrue(out.contains("KAGS"), out);
        assertTrue(out.contains("KSEA"), out);
        assertTrue(out.contains("fuel stops"), out);
    }

    @Test
    void acceptsIataCodesAndTheFewestStopsGoal() {
        assertEquals(0, run("route", "-f", "ATL", "-t", "LHR", "-a", "777", "-o", "stops"));
        assertTrue(out.contains("0 fuel stops"), out);
    }

    @Test
    void reportsWhenNoRouteExists() {
        assertEquals(Cli.NO_ROUTE, run("route", "-f", "KSFO", "-t", "PHNL", "-a", "172S"));
        assertTrue(out.contains("No route found"), out);
    }

    @Test
    void rejectsUnknownAirportsWithSuggestions() {
        assertEquals(2, run("route", "-f", "ZZZZ", "-t", "KSEA", "-a", "172S"));
        assertTrue(err.contains("Unknown airport 'ZZZZ'"), err);
    }

    @Test
    void rejectsAmbiguousAircraft() {
        assertEquals(2, run("route", "-f", "KAGS", "-t", "KSEA", "-a", "Boeing"));
        assertTrue(err.contains("Boeing"), err);
    }

    @Test
    void rejectsBadObjective() {
        assertEquals(2, run("route", "-f", "KAGS", "-t", "KSEA", "-a", "172S", "-o", "fastest"));
    }

    @Test
    void searchesAndShowsAirports() {
        assertEquals(0, run("airports", "search", "heathrow"));
        assertTrue(out.contains("EGLL"), out);
        assertEquals(0, run("airports", "show", "KATL"));
        assertTrue(out.contains("Hartsfield"), out);
    }

    @Test
    void listsAircraft() {
        assertEquals(0, run("aircraft", "list"));
        assertTrue(out.contains("Cessna 172S Skyhawk"), out);
    }

    @Test
    void resetNeedsConfirmation() {
        assertEquals(0, run("db", "reset"));
        assertTrue(out.contains("--yes"), out);
    }
}
