package io.github.dylanl4556.flightrouter.util;

import io.github.dylanl4556.flightrouter.model.Airport;
import io.github.dylanl4556.flightrouter.model.FuelType;

import java.util.Locale;
import java.util.stream.Collectors;

public final class Formats {

    private Formats() {
    }

    public static String nm(double nauticalMiles) {
        return String.format(Locale.US, "%,.0f nm", nauticalMiles);
    }

    public static String liters(double liters) {
        return String.format(Locale.US, "%,.0f L", liters);
    }

    public static String duration(double hours) {
        long minutes = Math.round(hours * 60);
        return String.format(Locale.US, "%dh %02dm", minutes / 60, minutes % 60);
    }

    // 360 not 000, pilot convention
    public static String course(double degrees) {
        long rounded = Math.round(degrees) % 360;
        return String.format(Locale.US, "%03d", rounded == 0 ? 360 : rounded);
    }

    public static String frequency(Double mhz) {
        return mhz == null ? "" : String.format(Locale.US, "%.3f", mhz);
    }

    public static String elevation(Integer feet) {
        return feet == null ? "" : String.format(Locale.US, "%,d ft", feet);
    }

    public static String coordinates(double latitude, double longitude) {
        return String.format(Locale.US, "%.4f, %.4f", latitude, longitude);
    }

    public static String fuels(Airport airport) {
        if (airport.fuels().isEmpty()) {
            return "none";
        }
        return airport.fuels().stream().map(FuelType::label).collect(Collectors.joining(", "));
    }

    public static String number(double value, int decimals) {
        return String.format(Locale.US, "%,." + decimals + "f", value);
    }
}
