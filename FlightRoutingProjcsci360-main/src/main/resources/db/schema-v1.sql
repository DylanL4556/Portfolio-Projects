CREATE TABLE IF NOT EXISTS airports (
    icao          TEXT    PRIMARY KEY CHECK (length(icao) = 4),
    iata          TEXT    NOT NULL DEFAULT '',
    name          TEXT    NOT NULL CHECK (length(name) > 0),
    city          TEXT    NOT NULL DEFAULT '',
    country       TEXT    NOT NULL DEFAULT '',
    latitude      REAL    NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude     REAL    NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    elevation_ft  INTEGER,
    frequency_mhz REAL,
    has_avgas     INTEGER NOT NULL DEFAULT 0 CHECK (has_avgas IN (0, 1)),
    has_jet_a     INTEGER NOT NULL DEFAULT 0 CHECK (has_jet_a IN (0, 1))
);

CREATE INDEX IF NOT EXISTS idx_airports_iata ON airports (iata);

CREATE INDEX IF NOT EXISTS idx_airports_name ON airports (name COLLATE NOCASE);

CREATE TABLE IF NOT EXISTS aircraft (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    make            TEXT    NOT NULL,
    model           TEXT    NOT NULL,
    engine_type     TEXT    NOT NULL CHECK (engine_type IN ('PISTON', 'TURBOPROP', 'JET')),
    fuel_capacity_l REAL    NOT NULL CHECK (fuel_capacity_l > 0),
    fuel_burn_lph   REAL    NOT NULL CHECK (fuel_burn_lph > 0),
    cruise_speed_kt REAL    NOT NULL CHECK (cruise_speed_kt > 0),
    UNIQUE (make, model)
);
