package io.github.dylanl4556.flightrouter.geo;

import java.util.ArrayList;
import java.util.List;

public final class GeoMath {

    // mean radius, 6371.0088 km. sphere is within ~0.5% of WGS-84
    public static final double EARTH_RADIUS_NM = 3440.065;

    public static final double NM_PER_DEGREE_LAT = Math.toRadians(1) * EARTH_RADIUS_NM;

    private GeoMath() {
    }

    public static double distanceNm(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = phi2 - phi1;
        double dLambda = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);
        return 2 * EARTH_RADIUS_NM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public static double initialCourse(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dLambda = Math.toRadians(lon2 - lon1);

        double y = Math.sin(dLambda) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLambda);
        double degrees = Math.toDegrees(Math.atan2(y, x));
        return (degrees + 360) % 360;
    }

    public static List<double[]> greatCirclePoints(double lat1, double lon1, double lat2, double lon2, int segments) {
        double phi1 = Math.toRadians(lat1);
        double lambda1 = Math.toRadians(lon1);
        double phi2 = Math.toRadians(lat2);
        double lambda2 = Math.toRadians(lon2);
        double delta = distanceNm(lat1, lon1, lat2, lon2) / EARTH_RADIUS_NM;

        List<double[]> points = new ArrayList<>(segments + 1);
        if (delta < 1e-9) {
            points.add(new double[]{lat1, lon1});
            points.add(new double[]{lat2, lon2});
            return points;
        }
        for (int i = 0; i <= segments; i++) {
            double f = (double) i / segments;
            double a = Math.sin((1 - f) * delta) / Math.sin(delta);
            double b = Math.sin(f * delta) / Math.sin(delta);
            double x = a * Math.cos(phi1) * Math.cos(lambda1) + b * Math.cos(phi2) * Math.cos(lambda2);
            double y = a * Math.cos(phi1) * Math.sin(lambda1) + b * Math.cos(phi2) * Math.sin(lambda2);
            double z = a * Math.sin(phi1) + b * Math.sin(phi2);
            points.add(new double[]{
                    Math.toDegrees(Math.atan2(z, Math.sqrt(x * x + y * y))),
                    Math.toDegrees(Math.atan2(y, x))
            });
        }
        return points;
    }
}
