package io.github.dylanl4556.flightrouter.geo;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeoMathTest {

    @Test
    void oneDegreeOfLongitudeOnTheEquatorIsAboutSixtyNauticalMiles() {
        assertEquals(60.04, GeoMath.distanceNm(0, 0, 0, 1), 0.01);
    }

    @Test
    void atlantaToLosAngelesMatchesPublishedGreatCircleDistance() {
        double nm = GeoMath.distanceNm(33.6367, -84.4281, 33.9425, -118.4081);
        assertEquals(1692, nm, 1692 * 0.01);
    }

    @Test
    void distanceIsSymmetricAndZeroForSamePoint() {
        assertEquals(GeoMath.distanceNm(10, 20, -30, 140), GeoMath.distanceNm(-30, 140, 10, 20), 1e-9);
        assertEquals(0, GeoMath.distanceNm(45, -100, 45, -100), 1e-9);
    }

    @Test
    void shortestWayAcrossTheAntimeridianIsShort() {
        assertEquals(120.08, GeoMath.distanceNm(0, 179, 0, -179), 0.01);
    }

    @Test
    void cardinalCourses() {
        assertEquals(0, GeoMath.initialCourse(0, 0, 10, 0), 1e-9);
        assertEquals(90, GeoMath.initialCourse(0, 0, 0, 10), 1e-9);
        assertEquals(180, GeoMath.initialCourse(10, 0, 0, 0), 1e-9);
        assertEquals(270, GeoMath.initialCourse(0, 10, 0, 0), 1e-9);
    }

    @Test
    void newYorkToLondonDepartsNortheast() {
        assertEquals(51.4, GeoMath.initialCourse(40.6398, -73.7789, 51.4706, -0.4619), 0.5);
    }

    @Test
    void greatCirclePointsStartAndEndAtTheEndpoints() {
        List<double[]> points = GeoMath.greatCirclePoints(40.6398, -73.7789, 51.4706, -0.4619, 16);
        assertEquals(17, points.size());
        assertEquals(40.6398, points.getFirst()[0], 1e-6);
        assertEquals(-73.7789, points.getFirst()[1], 1e-6);
        assertEquals(51.4706, points.getLast()[0], 1e-6);
        assertEquals(-0.4619, points.getLast()[1], 1e-6);
    }
}
