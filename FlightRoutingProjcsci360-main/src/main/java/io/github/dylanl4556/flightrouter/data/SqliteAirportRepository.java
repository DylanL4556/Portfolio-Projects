package io.github.dylanl4556.flightrouter.data;

import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.FuelType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class SqliteAirportRepository implements AirportRepository {

    private static final String COLUMNS =
            "icao, iata, name, city, country, latitude, longitude, elevation_ft, frequency_mhz, has_avgas, has_jet_a";

    private static final String INSERT =
            "INSERT INTO airports (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final Database database;

    SqliteAirportRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Airport> findAll() {
        return query("SELECT " + COLUMNS + " FROM airports ORDER BY icao", statement -> { });
    }

    @Override
    public Optional<Airport> findByIcao(String icao) {
        if (icao == null || icao.isBlank()) {
            return Optional.empty();
        }
        String code = icao.trim().toUpperCase(Locale.ROOT);
        return query("SELECT " + COLUMNS + " FROM airports WHERE icao = ?", statement -> statement.setString(1, code))
                .stream().findFirst();
    }

    @Override
    public List<Airport> search(String query, int limit) {
        String text = query == null ? "" : query.trim();
        if (text.isEmpty()) {
            return query("SELECT " + COLUMNS + " FROM airports ORDER BY icao LIMIT ?", statement -> statement.setInt(1, limit));
        }
        String code = text.toUpperCase(Locale.ROOT);
        String pattern = "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        String sql = "SELECT " + COLUMNS + " FROM airports"
                + " WHERE icao LIKE ?1 ESCAPE '\\' OR iata LIKE ?1 ESCAPE '\\'"
                + " OR name LIKE ?1 ESCAPE '\\' OR city LIKE ?1 ESCAPE '\\'"
                + " ORDER BY CASE WHEN icao = ?2 OR iata = ?2 THEN 0 ELSE 1 END, icao"
                + " LIMIT ?3";
        return query(sql, statement -> {
            statement.setString(1, pattern);
            statement.setString(2, code);
            statement.setInt(3, limit);
        });
    }

    @Override
    public int count() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM airports");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not count airports", e);
        }
    }

    @Override
    public void insert(Airport airport) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            bind(statement, airport);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not save airport " + airport.icao(), "An airport with ICAO code " + airport.icao() + " already exists", e);
        }
    }

    @Override
    public void update(String originalIcao, Airport airport) {
        String sql = "UPDATE airports SET icao = ?, iata = ?, name = ?, city = ?, country = ?, latitude = ?,"
                + " longitude = ?, elevation_ft = ?, frequency_mhz = ?, has_avgas = ?, has_jet_a = ? WHERE icao = ?";
        int changed;
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, airport);
            statement.setString(12, originalIcao.trim().toUpperCase(Locale.ROOT));
            changed = statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not save airport " + airport.icao(), "An airport with ICAO code " + airport.icao() + " already exists", e);
        }
        if (changed == 0) {
            throw new DataException("No airport with ICAO code " + originalIcao);
        }
    }

    @Override
    public boolean delete(String icao) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM airports WHERE icao = ?")) {
            statement.setString(1, icao.trim().toUpperCase(Locale.ROOT));
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not delete airport " + icao, e);
        }
    }

    static void insertAll(Connection connection, List<Airport> airports) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            for (Airport airport : airports) {
                bind(statement, airport);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private static void bind(PreparedStatement statement, Airport airport) throws SQLException {
        statement.setString(1, airport.icao());
        statement.setString(2, airport.iata());
        statement.setString(3, airport.name());
        statement.setString(4, airport.city());
        statement.setString(5, airport.country());
        statement.setDouble(6, airport.latitude());
        statement.setDouble(7, airport.longitude());
        if (airport.elevationFt() == null) {
            statement.setNull(8, Types.INTEGER);
        } else {
            statement.setInt(8, airport.elevationFt());
        }
        if (airport.frequencyMhz() == null) {
            statement.setNull(9, Types.REAL);
        } else {
            statement.setDouble(9, airport.frequencyMhz());
        }
        statement.setInt(10, airport.sells(FuelType.AVGAS_100LL) ? 1 : 0);
        statement.setInt(11, airport.sells(FuelType.JET_A) ? 1 : 0);
    }

    private static Airport map(ResultSet rs) throws SQLException {
        EnumSet<FuelType> fuels = EnumSet.noneOf(FuelType.class);
        if (rs.getInt("has_avgas") == 1) {
            fuels.add(FuelType.AVGAS_100LL);
        }
        if (rs.getInt("has_jet_a") == 1) {
            fuels.add(FuelType.JET_A);
        }
        int elevation = rs.getInt("elevation_ft");
        Integer elevationFt = rs.wasNull() ? null : elevation;
        double frequency = rs.getDouble("frequency_mhz");
        Double frequencyMhz = rs.wasNull() ? null : frequency;
        return new Airport(
                rs.getString("icao"),
                rs.getString("iata"),
                rs.getString("name"),
                rs.getString("city"),
                rs.getString("country"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude"),
                elevationFt,
                frequencyMhz,
                fuels);
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }

    private List<Airport> query(String sql, Binder binder) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rs = statement.executeQuery()) {
                List<Airport> airports = new ArrayList<>();
                while (rs.next()) {
                    airports.add(map(rs));
                }
                return airports;
            }
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not read airports", e);
        }
    }
}
