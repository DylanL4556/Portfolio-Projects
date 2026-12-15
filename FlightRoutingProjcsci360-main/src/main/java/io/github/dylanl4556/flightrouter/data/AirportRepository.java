package io.github.dylanl4556.flightrouter.data;

import io.github.dylanl4556.flightrouter.model.Airport;

import java.util.List;
import java.util.Optional;

public interface AirportRepository {

    List<Airport> findAll();

    Optional<Airport> findByIcao(String icao);

    List<Airport> search(String query, int limit);

    int count();

    void insert(Airport airport);

    void update(String originalIcao, Airport airport);

    boolean delete(String icao);
}
