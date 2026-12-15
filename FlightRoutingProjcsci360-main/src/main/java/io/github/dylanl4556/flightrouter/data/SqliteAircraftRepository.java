package io.github.dylanl4556.flightrouter.data;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.EngineType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class SqliteAircraftRepository implements AircraftRepository {

    private static final String COLUMNS = "id, make, model, engine_type, fuel_capacity_l, fuel_burn_lph, cruise_speed_kt";

    private static final String INSERT = "INSERT INTO aircraft (make, model, engine_type, fuel_capacity_l, fuel_burn_lph,"
            + " cruise_speed_kt) VALUES (?, ?, ?, ?, ?, ?)";

    private final Database database;

    SqliteAircraftRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Aircraft> findAll() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM aircraft ORDER BY make COLLATE NOCASE, model COLLATE NOCASE");
             ResultSet rs = statement.executeQuery()) {
            List<Aircraft> aircraft = new ArrayList<>();
            while (rs.next()) {
                aircraft.add(map(rs));
            }
            return aircraft;
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not read aircraft", e);
        }
    }

    @Override
    public Optional<Aircraft> findById(long id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("SELECT " + COLUMNS + " FROM aircraft WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not read aircraft " + id, e);
        }
    }

    @Override
    public Optional<Aircraft> findByName(String name) {
        String wanted = name.trim().toLowerCase(Locale.ROOT);
        List<Aircraft> all = findAll();
        Optional<Aircraft> exact = all.stream()
                .filter(a -> a.displayName().toLowerCase(Locale.ROOT).equals(wanted))
                .findFirst();
        if (exact.isPresent()) {
            return exact;
        }
        List<Aircraft> partial = all.stream()
                .filter(a -> a.displayName().toLowerCase(Locale.ROOT).contains(wanted))
                .toList();
        if (partial.size() > 1) {
            throw new DataException("'" + name + "' matches several aircraft: "
                    + String.join(", ", partial.stream().map(Aircraft::displayName).toList()));
        }
        return partial.stream().findFirst();
    }

    @Override
    public int count() {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM aircraft");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not count aircraft", e);
        }
    }

    @Override
    public Aircraft insert(Aircraft aircraft) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, aircraft);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataException("Database did not return an id for the new aircraft");
                }
                return aircraft.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not save " + aircraft.displayName(), aircraft.displayName() + " already exists", e);
        }
    }

    @Override
    public void update(Aircraft aircraft) {
        String sql = "UPDATE aircraft SET make = ?, model = ?, engine_type = ?, fuel_capacity_l = ?, fuel_burn_lph = ?,"
                + " cruise_speed_kt = ? WHERE id = ?";
        int changed;
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, aircraft);
            statement.setLong(7, aircraft.id());
            changed = statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not save " + aircraft.displayName(), aircraft.displayName() + " already exists", e);
        }
        if (changed == 0) {
            throw new DataException("No aircraft with id " + aircraft.id());
        }
    }

    @Override
    public boolean delete(long id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM aircraft WHERE id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.translate("Could not delete aircraft " + id, e);
        }
    }

    static void insertAll(Connection connection, List<Aircraft> aircraft) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            for (Aircraft a : aircraft) {
                bind(statement, a);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private static void bind(PreparedStatement statement, Aircraft aircraft) throws SQLException {
        statement.setString(1, aircraft.make());
        statement.setString(2, aircraft.model());
        statement.setString(3, aircraft.engine().name());
        statement.setDouble(4, aircraft.fuelCapacityL());
        statement.setDouble(5, aircraft.fuelBurnLph());
        statement.setDouble(6, aircraft.cruiseSpeedKt());
    }

    private static Aircraft map(ResultSet rs) throws SQLException {
        return new Aircraft(
                rs.getLong("id"),
                rs.getString("make"),
                rs.getString("model"),
                EngineType.valueOf(rs.getString("engine_type")),
                rs.getDouble("fuel_capacity_l"),
                rs.getDouble("fuel_burn_lph"),
                rs.getDouble("cruise_speed_kt"));
    }
}
