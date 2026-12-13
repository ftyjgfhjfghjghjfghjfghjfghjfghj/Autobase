CREATE TABLE fuel
(
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE CHECK (length(name) BETWEEN 1 AND 30),
    unit TEXT NOT NULL CHECK (unit IN ('л', 'м³'))
);

CREATE TABLE tank
(
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    name            TEXT    NOT NULL UNIQUE CHECK (length(name) BETWEEN 1 AND 50),
    fuel_id         INTEGER NOT NULL REFERENCES fuel (id),
    capacity        REAL    NOT NULL CHECK (capacity > 0),
    actual_balance  REAL    NOT NULL DEFAULT 0 CHECK (actual_balance >= 0 AND actual_balance <= capacity),
    active          INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
);

CREATE TABLE bus_model
(
    id                   INTEGER PRIMARY KEY AUTOINCREMENT,
    brand                TEXT    NOT NULL CHECK (length(brand) BETWEEN 1 AND 25),
    model                TEXT    NOT NULL CHECK (length(model) BETWEEN 1 AND 35),
    fuel_id              INTEGER NOT NULL REFERENCES fuel (id),
    tank_capacity        REAL    NOT NULL CHECK (tank_capacity > 0),
    standard_consumption REAL    NOT NULL CHECK (standard_consumption > 0),
    UNIQUE (brand, model)
);

CREATE TABLE bus
(
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    model_id         INTEGER NOT NULL REFERENCES bus_model (id),
    manufacture_year INTEGER NOT NULL CHECK (manufacture_year >= 1990),
    plate            TEXT    NOT NULL UNIQUE CHECK (length(plate) >= 1 and length(plate) <= 8),
    mileage          REAL    NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    status           TEXT    NOT NULL DEFAULT 'Робочий' CHECK (status IN ('Робочий', 'У ремонті', 'Списаний'))
);

CREATE TABLE driver
(
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name      TEXT    NOT NULL CHECK (length(full_name) BETWEEN 1 AND 100),
    license_number TEXT    NOT NULL UNIQUE CHECK (length(license_number) BETWEEN 1 AND 9),
    hire_date      TEXT    NOT NULL CHECK (hire_date >= '1990-01-01'),
    bus_id         INTEGER REFERENCES bus (id),
    active         INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
);

CREATE TABLE route
(
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    number        TEXT    NOT NULL UNIQUE CHECK (length(number) BETWEEN 1 AND 10),
    start_point   TEXT    NOT NULL CHECK (length(start_point) BETWEEN 1 AND 60),
    end_point     TEXT    NOT NULL CHECK (length(end_point) BETWEEN 1 AND 60),
    route_length  REAL    NOT NULL CHECK (route_length > 0),
    planned_trips INTEGER NOT NULL CHECK (planned_trips BETWEEN 1 AND 10),
    active        INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
);

CREATE TABLE supplier
(
    id     INTEGER PRIMARY KEY AUTOINCREMENT,
    name   TEXT    NOT NULL CHECK (length(name) BETWEEN 1 AND 100),
    edrpou TEXT    NOT NULL UNIQUE CHECK (length(edrpou) = 8),
    iban   TEXT    NOT NULL UNIQUE CHECK (length(iban) = 29),
    phone  TEXT    NOT NULL CHECK (length(phone) BETWEEN 1 AND 19),
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
);

CREATE TABLE coefficient
(
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    name       TEXT NOT NULL CHECK (length(name) BETWEEN 1 AND 60),
    percent    REAL NOT NULL CHECK (percent > -100 AND percent <= 100 AND percent <> 0),
    valid_from TEXT NOT NULL CHECK (valid_from >= '1990-01-01'),
    valid_to   TEXT,
    created_at TEXT NOT NULL DEFAULT (date('now', 'localtime')),
    CHECK (valid_to IS NULL OR valid_to >= valid_from),
    CHECK (valid_to IS NULL OR valid_to <= date(created_at, '+5 years'))
);

CREATE TABLE supply_contract
(
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    number      TEXT    NOT NULL,
    supplier_id INTEGER NOT NULL REFERENCES supplier (id),
    fuel_id     INTEGER NOT NULL REFERENCES fuel (id),
    price       REAL    NOT NULL CHECK (price > 0),
    valid_from  TEXT    NOT NULL CHECK (valid_from >= '1990-01-01'),
    valid_to    TEXT,
    created_at  TEXT    NOT NULL DEFAULT (date('now', 'localtime')),
    CHECK (valid_to IS NULL OR valid_to >= valid_from),
    CHECK (valid_to IS NULL OR valid_to <= date(created_at, '+10 years')),
    UNIQUE (supplier_id, fuel_id, number)
);

CREATE TABLE fuel_delivery
(
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    invoice_id     TEXT    NOT NULL,
    invoice_date   TEXT    NOT NULL CHECK (invoice_date >= '1990-01-01'),
    received_at    TEXT    NOT NULL CHECK (received_at >= '1990-01-01'),
    contract_id    INTEGER NOT NULL REFERENCES supply_contract (id),
    tank_id        INTEGER NOT NULL REFERENCES tank (id),
    quantity       REAL    NOT NULL CHECK (quantity > 0),
    purchase_price REAL    NOT NULL CHECK (purchase_price > 0)
);

CREATE TABLE trip_log
(
    id                           INTEGER PRIMARY KEY AUTOINCREMENT,
    trip_log_date                TEXT    NOT NULL CHECK (trip_log_date >= '1990-01-01'),
    bus_id                       INTEGER NOT NULL REFERENCES bus (id),
    driver_id                    INTEGER NOT NULL REFERENCES driver (id),
    route_id                     INTEGER NOT NULL REFERENCES route (id),
    departure_time               TEXT    NOT NULL,
    return_time                  TEXT,
    odo_start                    REAL    NOT NULL CHECK (odo_start >= 0),
    odo_end                      REAL,
    fuel_start                   REAL    NOT NULL CHECK (fuel_start >= 0),
    fuel_end                     REAL CHECK (fuel_end IS NULL OR fuel_end >= 0),
    trips_done                   INTEGER CHECK (trips_done IS NULL OR trips_done >= 0),
    standard_consumption         REAL    NOT NULL,
    sum_of_trip_log_coefficients REAL,
    status                       TEXT    NOT NULL DEFAULT 'Відкритий' CHECK (status IN ('Відкритий', 'Закритий')),
    CHECK (odo_end IS NULL OR odo_end >= odo_start),
    CHECK (
        status = 'Відкритий' OR (
            return_time IS NOT NULL
                AND odo_end IS NOT NULL
                AND fuel_end IS NOT NULL
                AND trips_done IS NOT NULL
                AND standard_consumption IS NOT NULL
                AND sum_of_trip_log_coefficients IS NOT NULL
            )
        )
);

CREATE UNIQUE INDEX ux_trip_log_open_bus
    ON trip_log (bus_id)
    WHERE status = 'Відкритий';

CREATE UNIQUE INDEX ux_trip_log_open_driver
    ON trip_log (driver_id)
    WHERE status = 'Відкритий';

CREATE TABLE trip_log_coefficient
(
    trip_log_id    INTEGER NOT NULL REFERENCES trip_log (id) ON DELETE CASCADE,
    coefficient_id INTEGER NOT NULL REFERENCES coefficient (id),
    PRIMARY KEY (trip_log_id, coefficient_id)
);

CREATE TABLE fuel_dispense
(
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    trip_log_id INTEGER NOT NULL REFERENCES trip_log (id),
    tank_id     INTEGER NOT NULL REFERENCES tank (id),
    issued_at   TEXT    NOT NULL CHECK (issued_at >= '1990-01-01'),
    quantity    REAL    NOT NULL CHECK (quantity > 0)
);

CREATE TABLE writeoff_report
(
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    report_year  INTEGER NOT NULL CHECK (report_year >= 1990),
    report_month INTEGER NOT NULL CHECK (report_month BETWEEN 1 AND 12),
    created_at   TEXT    NOT NULL,
    UNIQUE (report_year, report_month)
);

CREATE TABLE writeoff_row
(
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    report_id   INTEGER NOT NULL REFERENCES writeoff_report (id) ON DELETE CASCADE,
    driver_id   INTEGER NOT NULL REFERENCES driver (id),
    fuel_id     INTEGER NOT NULL REFERENCES fuel (id),
    mileage     REAL    NOT NULL,
    written_off REAL    NOT NULL,
    price       REAL    NOT NULL,
    cost        REAL    NOT NULL,
    UNIQUE (report_id, driver_id, fuel_id)
);

CREATE TABLE overspend_report
(
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    driver_id    INTEGER NOT NULL REFERENCES driver (id),
    report_year  INTEGER NOT NULL CHECK (report_year >= 1990),
    report_month INTEGER NOT NULL CHECK (report_month BETWEEN 1 AND 12),
    fuel_id      INTEGER NOT NULL REFERENCES fuel (id),
    created_at   TEXT    NOT NULL,
    norm         REAL    NOT NULL,
    actual       REAL    NOT NULL,
    deviation    REAL    NOT NULL,
    price        REAL    NOT NULL,
    cost         REAL    NOT NULL,
    reason       TEXT CHECK (reason IS NULL OR length(reason) <= 255),
    decision     TEXT CHECK (decision IS NULL OR decision IN
                                                 ('Списати на витрати', 'Утримати з водія', 'Призначити перевірку',
                                                  'Скоригувати норму')),
    status       TEXT    NOT NULL DEFAULT 'Проєкт' CHECK (status IN ('Проєкт', 'Затверджений')),
    UNIQUE (driver_id, report_year, report_month, fuel_id)
);

CREATE TABLE inventory
(
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    tank_id          INTEGER NOT NULL REFERENCES tank (id),
    inventory_date   TEXT    NOT NULL CHECK (inventory_date >= '1990-01-01'),
    recorded_balance REAL    NOT NULL,
    actual_balance   REAL    NOT NULL CHECK (actual_balance >= 0),
    difference       REAL    NOT NULL,
    UNIQUE (tank_id, inventory_date),
    CHECK (ABS(difference - (actual_balance - recorded_balance)) <= 0.01)
);