package io.github.dylanl4556.flightrouter.data;

import io.github.dylanl4556.flightrouter.model.Aircraft;

import java.util.List;
import java.util.Optional;

public interface AircraftRepository {

    List<Aircraft> findAll();

    Optional<Aircraft> findById(long id);

    Optional<Aircraft> findByName(String name);

    int count();

    Aircraft insert(Aircraft aircraft);

    void update(Aircraft aircraft);

    boolean delete(long id);
}
