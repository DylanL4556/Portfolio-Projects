package io.github.dylanl4556.flightrouter.data;

import io.github.dylanl4556.flightrouter.model.Aircraft;
import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.EngineType;
import io.github.dylanl4556.flightrouter.model.FuelType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseTest {

    @TempDir
    Path folder;

    private Database database;
    private AirportRepository airports;
    private AircraftRepository aircraft;

    @BeforeEach
    void open() {
        database = Database.open(folder.resolve("nested").resolve("test.db"));
        airports = database.airports();
        aircraft = database.aircraft();
    }

    private static Airport testAirport(String icao) {
        return new Airport(icao, "", "Test Field", "Testville", "US", 10, -20, 100, 122.8, EnumSet.of(FuelType.AVGAS_100LL));
    }

    @Nested
    class Setup {

        @Test
        void seedsSampleDataOnFirstOpen() {
            assertEquals(Database.loadSeedAirports().size(), airports.count());
            assertEquals(Database.loadSeedAircraft().size(), aircraft.count());
            assertTrue(airports.count() > 5000);
        }

        @Test
        void reopeningDoesNotDuplicateOrWipeData() {
            airports.insert(testAirport("ZZZ1"));
            int before = airports.count();

            Database reopened = Database.open(folder.resolve("nested").resolve("test.db"));
            assertEquals(before, reopened.airports().count());
            assertTrue(reopened.airports().findByIcao("ZZZ1").isPresent());
        }

        @Test
        void resetRestoresTheSampleData() {
            airports.insert(testAirport("ZZZ1"));
            aircraft.delete(aircraft.findAll().getFirst().id());

            database.resetToSampleData();

            assertTrue(airports.findByIcao("ZZZ1").isEmpty());
            assertEquals(Database.loadSeedAircraft().size(), aircraft.count());
        }

        @Test
        void seededCoordinatesUseNegativeWestLongitudes() {
            Airport atlanta = airports.findByIcao("KATL").orElseThrow();
            assertEquals(33.64, atlanta.latitude(), 0.01);
            assertEquals(-84.43, atlanta.longitude(), 0.01);
        }
    }

    @Nested
    class Airports {

        @Test
        void insertsAndReadsBackEveryField() {
            Airport airport = testAirport("ZZZ1");
            airports.insert(airport);
            assertEquals(airport, airports.findByIcao("zzz1").orElseThrow());
        }

        @Test
        void keepsUnknownValuesNull() {
            Airport airport = new Airport("ZZZ2", "", "Unknowns", "", "", 1, 1, null, null, EnumSet.noneOf(FuelType.class));
            airports.insert(airport);
            Airport stored = airports.findByIcao("ZZZ2").orElseThrow();
            assertNull(stored.elevationFt());
            assertNull(stored.frequencyMhz());
            assertTrue(stored.fuels().isEmpty());
        }

        @Test
        void rejectsDuplicateIcao() {
            airports.insert(testAirport("ZZZ1"));
            assertThrows(DataException.Duplicate.class, () -> airports.insert(testAirport("ZZZ1")));
        }

        @Test
        void updateCanRenameTheIcaoCode() {
            airports.insert(testAirport("ZZZ1"));
            airports.update("ZZZ1", testAirport("ZZZ9"));
            assertTrue(airports.findByIcao("ZZZ1").isEmpty());
            assertTrue(airports.findByIcao("ZZZ9").isPresent());
        }

        @Test
        void updateRejectsTakingAnotherAirportsCode() {
            airports.insert(testAirport("ZZZ1"));
            assertThrows(DataException.Duplicate.class, () -> airports.update("ZZZ1", testAirport("KATL")));
        }

        @Test
        void updateOfMissingAirportFails() {
            assertThrows(DataException.class, () -> airports.update("NOPE", testAirport("ZZZ1")));
        }

        @Test
        void deleteReportsWhetherAnythingWasRemoved() {
            airports.insert(testAirport("ZZZ1"));
            assertTrue(airports.delete("ZZZ1"));
            assertFalse(airports.delete("ZZZ1"));
        }

        @Test
        void searchPutsExactCodeMatchesFirst() {
            List<Airport> results = airports.search("atl", 10);
            assertEquals("KATL", results.getFirst().icao());
        }

        @Test
        void searchMatchesNamesAndCitiesCaseInsensitively() {
            assertTrue(airports.search("heathrow", 5).stream().anyMatch(a -> a.icao().equals("EGLL")));
            assertTrue(airports.search("SEATTLE", 20).stream().anyMatch(a -> a.icao().equals("KSEA")));
        }

        @Test
        void searchTreatsWildcardsLiterally() {
            assertTrue(airports.search("%", 10).isEmpty());
            assertTrue(airports.search("_", 10).isEmpty());
        }
    }

    @Nested
    class AircraftProfiles {

        private final Aircraft trainer = new Aircraft(0, "Diamond", "DA40 NG", EngineType.PISTON, 150, 26, 140);

        @Test
        void insertAssignsAnId() {
            Aircraft saved = aircraft.insert(trainer);
            assertTrue(saved.id() > 0);
            assertEquals(saved, aircraft.findById(saved.id()).orElseThrow());
        }

        @Test
        void rejectsDuplicateMakeAndModel() {
            aircraft.insert(trainer);
            assertThrows(DataException.Duplicate.class, () -> aircraft.insert(trainer));
        }

        @Test
        void updateChangesTheStoredProfile() {
            Aircraft saved = aircraft.insert(trainer);
            Aircraft faster = new Aircraft(saved.id(), "Diamond", "DA40 NG", EngineType.PISTON, 150, 26, 150);
            aircraft.update(faster);
            assertEquals(150, aircraft.findById(saved.id()).orElseThrow().cruiseSpeedKt());
        }

        @Test
        void findByNameMatchesExactlyOrByUniqueFragment() {
            assertEquals("172S Skyhawk", aircraft.findByName("cessna 172s skyhawk").orElseThrow().model());
            assertEquals("SR22", aircraft.findByName("sr22").orElseThrow().model());
            assertTrue(aircraft.findByName("concorde").isEmpty());
        }

        @Test
        void findByNameRefusesToGuessBetweenSeveralMatches() {
            assertThrows(DataException.class, () -> aircraft.findByName("boeing"));
        }

        @Test
        void deleteRemovesTheProfile() {
            Aircraft saved = aircraft.insert(trainer);
            assertTrue(aircraft.delete(saved.id()));
            assertTrue(aircraft.findById(saved.id()).isEmpty());
        }
    }
}
