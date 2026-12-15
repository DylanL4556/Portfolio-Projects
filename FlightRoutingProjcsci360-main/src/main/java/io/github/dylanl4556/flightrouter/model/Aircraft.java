package io.github.dylanl4556.flightrouter.model;

import java.util.Objects;

public record Aircraft(
        long id,
        String make,
        String model,
        EngineType engine,
        double fuelCapacityL,
        double fuelBurnLph,
        double cruiseSpeedKt) {

    public static final int MAX_TEXT_LENGTH = 40;

    public Aircraft {
        make = Objects.requireNonNull(make, "make").trim();
        model = Objects.requireNonNull(model, "model").trim();
        Objects.requireNonNull(engine, "engine");

        if (make.isEmpty() || make.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Make must be 1-" + MAX_TEXT_LENGTH + " characters");
        }
        if (model.isEmpty() || model.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Model must be 1-" + MAX_TEXT_LENGTH + " characters");
        }
        requirePositive(fuelCapacityL, "Fuel capacity");
        requirePositive(fuelBurnLph, "Fuel burn");
        requirePositive(cruiseSpeedKt, "Cruise speed");
        if (cruiseSpeedKt > 1000) {
            throw new IllegalArgumentException("Cruise speed must be under 1000 knots");
        }
    }

    public Aircraft withId(long newId) {
        return new Aircraft(newId, make, model, engine, fuelCapacityL, fuelBurnLph, cruiseSpeedKt);
    }

    public FuelType fuel() {
        return engine.fuel();
    }

    public double enduranceHours() {
        return fuelCapacityL / fuelBurnLph;
    }

    public double maxLegNm(double reserveMinutes) {
        double usableHours = enduranceHours() - reserveMinutes / 60.0;
        return Math.max(0, usableHours * cruiseSpeedKt);
    }

    public String displayName() {
        return make + " " + model;
    }

    @Override
    public String toString() {
        return displayName();
    }

    private static void requirePositive(double value, String field) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(field + " must be greater than 0");
        }
    }
}
