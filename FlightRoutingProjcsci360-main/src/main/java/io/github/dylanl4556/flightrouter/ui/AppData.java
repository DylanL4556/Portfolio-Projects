package io.github.dylanl4556.flightrouter.ui;

import io.github.dylanl4556.flightrouter.data.AircraftRepository;
import io.github.dylanl4556.flightrouter.data.AirportRepository;
import io.github.dylanl4556.flightrouter.data.Database;
import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// EDT only
final class AppData {

    private final Database database;
    private final Path databasePath;
    private final AirportRepository airportRepository;
    private final AircraftRepository aircraftRepository;
    private final List<Runnable> airportListeners = new ArrayList<>();
    private final List<Runnable> aircraftListeners = new ArrayList<>();

    private List<Airport> airports;
    private List<Aircraft> aircraft;

    AppData(Database database, Path databasePath) {
        this.database = database;
        this.databasePath = databasePath;
        this.airportRepository = database.airports();
        this.aircraftRepository = database.aircraft();
        this.airports = airportRepository.findAll();
        this.aircraft = aircraftRepository.findAll();
    }

    Path databasePath() {
        return databasePath;
    }

    List<Airport> airports() {
        return airports;
    }

    List<Aircraft> aircraft() {
        return aircraft;
    }

    List<Airport> searchAirports(String query, int limit) {
        return airportRepository.search(query, limit);
    }

    void saveAirport(String originalIcao, Airport airport) {
        if (originalIcao == null) {
            airportRepository.insert(airport);
        } else {
            airportRepository.update(originalIcao, airport);
        }
        reloadAirports();
    }

    void deleteAirport(String icao) {
        airportRepository.delete(icao);
        reloadAirports();
    }

    Aircraft saveAircraft(Aircraft profile) {
        Aircraft saved;
        if (profile.id() == 0) {
            saved = aircraftRepository.insert(profile);
        } else {
            aircraftRepository.update(profile);
            saved = profile;
        }
        reloadAircraft();
        return saved;
    }

    void deleteAircraft(long id) {
        aircraftRepository.delete(id);
        reloadAircraft();
    }

    // slow, off EDT. call reloadAll() on EDT after
    void resetToSampleDataInBackground() {
        database.resetToSampleData();
    }

    void reloadAll() {
        reloadAirports();
        reloadAircraft();
    }

    void onAirportsChanged(Runnable listener) {
        airportListeners.add(listener);
    }

    void onAircraftChanged(Runnable listener) {
        aircraftListeners.add(listener);
    }

    private void reloadAirports() {
        airports = airportRepository.findAll();
        airportListeners.forEach(Runnable::run);
    }

    private void reloadAircraft() {
        aircraft = aircraftRepository.findAll();
        aircraftListeners.forEach(Runnable::run);
    }
}
