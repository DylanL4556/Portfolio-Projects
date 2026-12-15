package io.github.dylanl4556.flightrouter.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AircraftTest {

    private final Aircraft skyhawk = new Aircraft(0, "Cessna", "172S", EngineType.PISTON, 200, 34, 122);

    @Test
    void rangeIsEnduranceTimesSpeed() {
        assertEquals(200.0 / 34, skyhawk.enduranceHours(), 1e-9);
        assertEquals(200.0 / 34 * 122, skyhawk.maxLegNm(0), 1e-9);
    }

    @Test
    void reserveIsSubtractedFromEndurance() {
        assertEquals((200.0 / 34 - 0.5) * 122, skyhawk.maxLegNm(30), 1e-9);
    }

    @Test
    void reserveLongerThanEnduranceLeavesNoRange() {
        assertEquals(0, skyhawk.maxLegNm(600));
    }

    @Test
    void engineTypeDecidesFuel() {
        assertEquals(FuelType.AVGAS_100LL, skyhawk.fuel());
        assertEquals(FuelType.JET_A, new Aircraft(0, "Pilatus", "PC-12", EngineType.TURBOPROP, 1500, 235, 280).fuel());
    }

    @Test
    void rejectsNonPositivePerformance() {
        assertThrows(IllegalArgumentException.class, () -> new Aircraft(0, "A", "B", EngineType.JET, 0, 10, 100));
        assertThrows(IllegalArgumentException.class, () -> new Aircraft(0, "A", "B", EngineType.JET, 10, -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Aircraft(0, "A", "B", EngineType.JET, 10, 1, Double.NaN));
    }

    @Test
    void rejectsBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> new Aircraft(0, " ", "B", EngineType.JET, 10, 1, 100));
    }
}
