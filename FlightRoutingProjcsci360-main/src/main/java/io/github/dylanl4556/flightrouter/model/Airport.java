package io.github.dylanl4556.flightrouter.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public record Airport(
        String icao,
        String iata,
        String name,
        String city,
        String country,
        double latitude,
        double longitude,
        Integer elevationFt,
        Double frequencyMhz,
        Set<FuelType> fuels) {

    public static final Pattern ICAO_PATTERN = Pattern.compile("[A-Z0-9]{4}");
    public static final Pattern IATA_PATTERN = Pattern.compile("[A-Z0-9]{3}");
    public static final int MAX_NAME_LENGTH = 120;

    public Airport {
        icao = Objects.requireNonNull(icao, "icao").trim().toUpperCase(Locale.ROOT);
        iata = iata == null ? "" : iata.trim().toUpperCase(Locale.ROOT);
        name = Objects.requireNonNull(name, "name").trim();
        city = city == null ? "" : city.trim();
        country = country == null ? "" : country.trim().toUpperCase(Locale.ROOT);
        fuels = fuels == null || fuels.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(fuels));

        if (!ICAO_PATTERN.matcher(icao).matches()) {
            throw new IllegalArgumentException("ICAO code must be 4 letters or digits: '" + icao + "'");
        }
        if (!iata.isEmpty() && !IATA_PATTERN.matcher(iata).matches()) {
            throw new IllegalArgumentException("IATA code must be 3 letters or digits: '" + iata + "'");
        }
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name must be 1-" + MAX_NAME_LENGTH + " characters");
        }
        if (!(latitude >= -90 && latitude <= 90)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if (!(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
        if (frequencyMhz != null && !(frequencyMhz > 0 && frequencyMhz < 1000)) {
            throw new IllegalArgumentException("Frequency must be between 0 and 1000 MHz");
        }
    }

    public boolean sells(FuelType fuel) {
        return fuels.contains(fuel);
    }

    public String label() {
        return icao + " – " + name;
    }

    public String location() {
        if (city.isEmpty()) {
            return country;
        }
        return country.isEmpty() ? city : city + ", " + country;
    }

    @Override
    public String toString() {
        return label();
    }
}
