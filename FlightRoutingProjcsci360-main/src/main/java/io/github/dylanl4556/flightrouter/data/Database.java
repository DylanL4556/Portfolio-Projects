package io.github.dylanl4556.flightrouter.data;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.EngineType;
import io.github.dylanl4556.flightrouter.model.FuelType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

public final class Database {

    // stored in PRAGMA user_version. to migrate: add db/schema-vN.sql, bump this
    public static final int SCHEMA_VERSION = 1;
    public static final String DB_PATH_PROPERTY = "flightrouter.db";

    private final String url;

    private Database(Path file) {
        this.url = "jdbc:sqlite:" + file.toAbsolutePath();
    }

    public static Path defaultPath() {
        String override = System.getProperty(DB_PATH_PROPERTY);
        if (override != null && !override.isBlank()) {
            return Path.of(override);
        }
        return Path.of(System.getProperty("user.home"), ".flightrouter", "flightrouter.db");
    }

    public static Database open(Path file) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new DataException("Cannot create database folder for " + file, e);
        }
        Database database = new Database(file);
        database.migrate();
        database.seedIfEmpty();
        return database;
    }

    public Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    public AirportRepository airports() {
        return new SqliteAirportRepository(this);
    }

    public AircraftRepository aircraft() {
        return new SqliteAircraftRepository(this);
    }

    public void resetToSampleData() {
        inTransaction(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM airports");
                statement.executeUpdate("DELETE FROM aircraft");
            }
            SqliteAirportRepository.insertAll(connection, loadSeedAirports());
            SqliteAircraftRepository.insertAll(connection, loadSeedAircraft());
        });
    }

    private void migrate() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            int current;
            try (var rs = statement.executeQuery("PRAGMA user_version")) {
                current = rs.next() ? rs.getInt(1) : 0;
            }
            if (current > SCHEMA_VERSION) {
                throw new DataException("Database schema v" + current + " is newer than this app supports (v" + SCHEMA_VERSION + ")");
            }
            for (int version = current + 1; version <= SCHEMA_VERSION; version++) {
                connection.setAutoCommit(false);
                for (String sql : statements(resource("/db/schema-v" + version + ".sql"))) {
                    statement.execute(sql);
                }
                statement.execute("PRAGMA user_version = " + version);
                connection.commit();
                connection.setAutoCommit(true);
            }
        } catch (SQLException | IOException e) {
            throw new DataException("Could not migrate database at " + url, e);
        }
    }

    private void seedIfEmpty() {
        inTransaction(connection -> {
            if (count(connection, "airports") == 0) {
                SqliteAirportRepository.insertAll(connection, loadSeedAirports());
            }
            if (count(connection, "aircraft") == 0) {
                SqliteAircraftRepository.insertAll(connection, loadSeedAircraft());
            }
        });
    }

    static List<Airport> loadSeedAirports() {
        List<Airport> airports = new ArrayList<>();
        for (Map<String, String> row : Csv.read(resource("/seed/airports.csv"))) {
            EnumSet<FuelType> fuels = EnumSet.noneOf(FuelType.class);
            if (Boolean.parseBoolean(row.get("has_avgas"))) {
                fuels.add(FuelType.AVGAS_100LL);
            }
            if (Boolean.parseBoolean(row.get("has_jet_a"))) {
                fuels.add(FuelType.JET_A);
            }
            airports.add(new Airport(
                    row.get("icao"),
                    row.get("iata"),
                    row.get("name"),
                    row.get("city"),
                    row.get("country"),
                    Double.parseDouble(row.get("latitude")),
                    Double.parseDouble(row.get("longitude")),
                    row.get("elevation_ft").isBlank() ? null : Integer.valueOf(row.get("elevation_ft")),
                    row.get("frequency_mhz").isBlank() ? null : Double.valueOf(row.get("frequency_mhz")),
                    fuels));
        }
        return airports;
    }

    static List<Aircraft> loadSeedAircraft() {
        return Csv.read(resource("/seed/aircraft.csv")).stream()
                .map(row -> new Aircraft(
                        0,
                        row.get("make"),
                        row.get("model"),
                        EngineType.valueOf(row.get("engine_type")),
                        Double.parseDouble(row.get("fuel_capacity_l")),
                        Double.parseDouble(row.get("fuel_burn_lph")),
                        Double.parseDouble(row.get("cruise_speed_kt"))))
                .toList();
    }

    @FunctionalInterface
    interface SqlWork {
        void run(Connection connection) throws SQLException;
    }

    void inTransaction(SqlWork work) {
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                work.run(connection);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate("Database transaction failed", e);
        }
    }

    private static int count(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             var rs = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static InputStream resource(String path) {
        InputStream stream = Database.class.getResourceAsStream(path);
        if (stream == null) {
            throw new DataException("Missing bundled resource " + path);
        }
        return stream;
    }

    private static List<String> statements(InputStream script) throws IOException {
        String sql = new String(script.readAllBytes(), StandardCharsets.UTF_8);
        List<String> statements = new ArrayList<>();
        for (String part : sql.split(";")) {
            if (!part.isBlank()) {
                statements.add(part.trim());
            }
        }
        return statements;
    }
}
