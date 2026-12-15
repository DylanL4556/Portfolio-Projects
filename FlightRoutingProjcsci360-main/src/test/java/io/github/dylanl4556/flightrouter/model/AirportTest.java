package io.github.dylanl4556.flightrouter.model;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirportTest {

    private static Airport airport(String icao, double lat, double lon) {
        return new Airport(icao, "", "Test Field", "Town", "us", lat, lon, null, null, EnumSet.of(FuelType.JET_A));
    }

    @Test
    void normalisesCodes() {
        Airport a = airport(" kags ", 33.37, -81.96);
        assertEquals("KAGS", a.icao());
        assertEquals("US", a.country());
    }

    @Test
    void rejectsBadCodesAndCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> airport("KAG", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> airport("KAG$", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> airport("KAGS", 91, 0));
        assertThrows(IllegalArgumentException.class, () -> airport("KAGS", 0, -181));
    }

    @Test
    void fuelsAreImmutable() {
        Airport a = airport("KAGS", 0, 0);
        assertTrue(a.sells(FuelType.JET_A));
        assertFalse(a.sells(FuelType.AVGAS_100LL));
        assertThrows(UnsupportedOperationException.class, () -> a.fuels().add(FuelType.AVGAS_100LL));
    }

    @Test
    void emptyFuelsAreAllowed() {
        Airport a = new Airport("KXYZ", "", "No Fuel", "", "", 0, 0, null, null, Set.of());
        assertTrue(a.fuels().isEmpty());
    }
}
