package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.AdjustmentCoefficient;
import org.course.project.models.TripLog;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Клас призначений для доступу до подорожніх листів (таблиця {@code trip_log}) разом з автобусом, водієм,
 * маршрутом та прив'язаними коригувальними коефіцієнтами (таблиця {@code trip_log_coefficient}).
 */
public class TripLogDAO extends BaseDAO<TripLog> {

    private static final String SELECT = "SELECT l.id AS l_id, l.trip_log_date, l.departure_time, l.return_time, "
            + "l.odo_start, l.odo_end, l.fuel_start, l.fuel_end, l.trips_done, l.standard_consumption, "
            + "l.sum_of_trip_log_coefficients, l.status AS l_status, "
            + BusDAO.BUS_COLUMNS
            + ", "
            + DriverDAO.DRIVER_COLUMNS
            + ", "
            + RouteDAO.ROUTE_COLUMNS
            + " FROM trip_log l"
            + " JOIN bus b ON b.id = l.bus_id"
            + " JOIN bus_model m ON m.id = b.model_id"
            + " JOIN fuel f ON f.id = m.fuel_id"
            + " JOIN driver d ON d.id = l.driver_id"
            + " JOIN route r ON r.id = l.route_id";

    private static final RowMapper<TripLog> MAPPER = rs -> TripLog.builder()
            .id(rs.getInt("l_id"))
            .date(readDate(rs, "trip_log_date"))
            .bus(BusDAO.readBus(rs))
            .driver(DriverDAO.readDriverWithoutBus(rs))
            .route(RouteDAO.readRoute(rs))
            .departureTime(LocalTime.parse(rs.getString("departure_time")))
            .returnTime(parseTime(rs.getString("return_time")))
            .odoStart(rs.getDouble("odo_start"))
            .odoEnd(nullableDouble(rs, "odo_end"))
            .fuelStart(rs.getDouble("fuel_start"))
            .fuelEnd(nullableDouble(rs, "fuel_end"))
            .tripsDone(nullableInt(rs))
            .standardConsumption(rs.getDouble("standard_consumption"))
            .sumOfTripLogCoefficients(nullableDouble(rs, "sum_of_trip_log_coefficients"))
            .status(TripLog.Status.fromLabel(rs.getString("l_status")))
            .build();

    private final AdjustmentCoefficientDAO coefficientDAO;

    private static final String SUMMARY_SELECT = """
            WITH trip_consumption AS (
                SELECT m.fuel_id,
                       ROUND(l.fuel_start + COALESCE(SUM(x.quantity), 0) - l.fuel_end, 2) AS actual
                FROM trip_log l
                JOIN bus b ON b.id = l.bus_id
                JOIN bus_model m ON m.id = b.model_id
                LEFT JOIN fuel_dispense x ON x.trip_log_id = l.id
                WHERE l.status = 'Закритий' AND l.trip_log_date BETWEEN ? AND ?
                GROUP BY l.id, m.fuel_id, l.fuel_start, l.fuel_end
            )
            SELECT f.name AS fuel_name, f.unit AS fuel_unit,
                   ROUND(SUM(c.actual), 2) AS total_quantity, COUNT(*) AS trip_log_count,
                   ROUND(AVG(c.actual), 2) AS average_quantity
            FROM trip_consumption c JOIN fuel f ON f.id = c.fuel_id
            GROUP BY f.id, f.name, f.unit
            ORDER BY f.name
            """;

    private static final RowMapper<TripLog.ConsumptionSummary> SUMMARY_MAPPER =
            rs -> new TripLog.ConsumptionSummary(
                    rs.getString("fuel_name"),
                    rs.getString("fuel_unit"),
                    rs.getDouble("total_quantity"),
                    rs.getInt("trip_log_count"),
                    rs.getDouble("average_quantity")
            );

    /**
     * Створює DAO подорожніх листів.
     * @param database менеджер бази даних
     */
    public TripLogDAO(DatabaseManager database) {
        super(database, new Source<>(
                "trip_log",
                SELECT,
                "l.id",
                "l.trip_log_date DESC, l.id DESC",
                MAPPER
        ));
        this.coefficientDAO = new AdjustmentCoefficientDAO(database);
    }

    /**
     * Завантажує всі подорожні листи разом із їхніми коригуючими коефіцієнтами.
     * @return список листів із коефіцієнтами
     */
    @Override
    public List<TripLog> findAll() {
        return withCoefficients(super.findAll());
    }

    /**
     * Шукає подорожній лист за ідентифікатором і завантажує його коефіцієнти.
     * @param id ідентифікатор подорожнього листа
     * @return лист із коефіцієнтами або порожній {@code Optional}
     */
    @Override
    public Optional<TripLog> findById(int id) {
        Optional<TripLog> log = super.findById(id);
        log.ifPresent(this::loadCoefficients);
        return log;
    }

    /**
     * Повертає листи за період дат.
     * @param from початок періоду включно
     * @param toInclusive кінець періоду включно
     * @return листи, відсортовані за датою
     */
    public List<TripLog> findBetween(LocalDate from, LocalDate toInclusive) {
        return withCoefficients(query(
                SELECT + " WHERE l.trip_log_date >= ? AND l.trip_log_date <= ? ORDER BY l.trip_log_date, l.id",
                from,
                toInclusive
        ));
    }

    /**
     * Повертає відкриті листи.
     * @return відкриті листи, відсортовані за датою
     */
    public List<TripLog> findOpen() {
        return withCoefficients(query(
                SELECT + " WHERE l.status = ? ORDER BY l.trip_log_date, l.id",
                TripLog.Status.OPEN.getLabel()
        ));
    }

    /**
     * Знаходить останній закритий подорожній лист автобуса з датою не пізнішою за вказану.
     * Його залишок палива в кінці — останній виміряний залишок у баку автобуса.
     * @param busId автобус
     * @param onOrBefore найпізніша допустима дата листа
     * @return останній закритий лист або порожнє значення
     */
    public Optional<TripLog> findLastClosedForBus(int busId, LocalDate onOrBefore) {
        Optional<TripLog> log = queryOne(
                SELECT + " WHERE l.bus_id = ? AND l.status = ? AND l.trip_log_date <= ? "
                        + "ORDER BY l.trip_log_date DESC, l.id DESC LIMIT 1",
                busId,
                TripLog.Status.CLOSED.getLabel(),
                onOrBefore
        );
        log.ifPresent(this::loadCoefficients);
        return log;
    }

    /**
     * Перевіряє, чи має автобус інший подорожній лист із пізнішою датою.
     * @param busId ідентифікатор вибраного автобуса
     * @param date дата листа, який зберігається
     * @param excludeId ідентифікатор редагованого листа або нуль для нового
     * @return {@code true}, якщо знайдено пізніший лист
     */
    public boolean hasLaterLogForBus(int busId, LocalDate date, int excludeId) {
        return exists("SELECT COUNT(*) FROM trip_log WHERE bus_id = ? AND id <> ? AND trip_log_date > ?",
                busId, excludeId, date.toString());
    }

    /**
     * Перевіряє, чи є в автобуса відкритий лист (крім вказаного).
     * @param busId автобус
     * @param excludeId лист, який не враховується
     * @return {@code true}, якщо інший відкритий лист існує
     */
    public boolean hasOpenForBus(int busId, int excludeId) {
        return exists(
                "SELECT COUNT(*) FROM trip_log WHERE status = ? AND bus_id = ? AND id <> ?",
                TripLog.Status.OPEN.getLabel(),
                busId,
                excludeId
        );
    }

    /**
     * Перевіряє, чи є у водія відкритий лист (крім вказаного).
     * @param driverId водій
     * @param excludeId лист, який не враховується
     * @return {@code true}, якщо інший відкритий лист існує
     */
    public boolean hasOpenForDriver(int driverId, int excludeId) {
        return exists(
                "SELECT COUNT(*) FROM trip_log WHERE status = ? AND driver_id = ? AND id <> ?",
                TripLog.Status.OPEN.getLabel(),
                driverId,
                excludeId
        );
    }

    /**
     * Знаходить дату найстарішого подорожнього листа.
     * @return найстаріша дата або порожнє значення, якщо листів немає
     */
    public Optional<LocalDate> findEarliestDate() {
        String text = queryString();
        return Optional.ofNullable(text == null ? null : LocalDate.parse(text));
    }

    /**
     * Додає лист разом з його коефіцієнтами в одній транзакції.
     * @param log новий лист
     */
    @Override
    public void insert(TripLog log) {
        database().inTransaction(() -> {
            super.insert(log);
            replaceCoefficients(log);
        });
    }

    /**
     * Оновлює лист разом з його коефіцієнтами в одній транзакції.
     * @param log змінений лист
     */
    @Override
    public void update(TripLog log) {
        database().inTransaction(() -> {
            super.update(log);
            replaceCoefficients(log);
        });
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO trip_log (trip_log_date, bus_id, driver_id, route_id, departure_time, return_time, "
                + "odo_start, odo_end, fuel_start, fuel_end, trips_done, standard_consumption, "
                + "sum_of_trip_log_coefficients, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE trip_log SET trip_log_date = ?, bus_id = ?, driver_id = ?, route_id = ?, "
                + "departure_time = ?, return_time = ?, odo_start = ?, odo_end = ?, fuel_start = ?, fuel_end = ?, "
                + "trips_done = ?, standard_consumption = ?, sum_of_trip_log_coefficients = ?, status = ? "
                + "WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param log запис {@code TripLog} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(TripLog log) {
        return new Object[]{
                log.getDate(),
                log.getBus().getId(),
                log.getDriver().getId(),
                log.getRoute().getId(),
                log.getDepartureTime(),
                log.getReturnTime(),
                log.getOdoStart(),
                log.getOdoEnd(),
                log.getFuelStart(),
                log.getFuelEnd(),
                log.getTripsDone(),
                log.getStandardConsumption(),
                log.getSumOfTripLogCoefficients(),
                log.getStatus().getLabel()
        };
    }

    /**
     * Замінює зв'язки листа з коефіцієнтами на поточний набір.
     * @param log подорожній лист
     */
    private void replaceCoefficients(TripLog log) {
        executeUpdate("DELETE FROM trip_log_coefficient WHERE trip_log_id = ?", log.getId());
        log.getCoefficients().forEach(c -> executeUpdate(
                "INSERT INTO trip_log_coefficient (trip_log_id, coefficient_id) VALUES (?, ?)",
                log.getId(),
                c.getId()
        ));
    }

    /**
     * Завантажує з бази коефіцієнти листа та записує їх у лист.
     * @param log подорожній лист
     */
    private void loadCoefficients(TripLog log) {
        log.setCoefficients(coefficientDAO.findByTripLog(log.getId()));
    }


    /**
     * Завантажує коефіцієнти для всіх подорожніх листів одним запитом.
     * @param logs список подорожніх листів
     * @return листи із завантаженими коефіцієнтами
     */
    private List<TripLog> withCoefficients(List<TripLog> logs) {
        if (logs.isEmpty()) {
            return logs;
        }
        Map<Integer, List<AdjustmentCoefficient>> coefficients =
                coefficientDAO.findByTripLogs(
                        logs.stream()
                        .map(TripLog::getId)
                        .toList()
                );
        logs.forEach(log -> log.setCoefficients(coefficients.getOrDefault(log.getId(), List.of())));
        return logs;
    }

    /**
     * Розбирає час або повертає {@code null}, якщо значення відсутнє.
     * @param text текст для обробки
     * @return час із текстового значення або {@code null} за відсутності часу
     */
    private static LocalTime parseTime(String text) {
        return text == null ? null : LocalTime.parse(text);
    }

    /**
     * Читає дробове число, зберігаючи {@code null} для відсутнього значення.
     * @param rs поточний рядок результату SQL-запиту
     * @param column назва стовпця результату
     * @return дробове число або {@code null} для SQL NULL
     * @throws SQLException якщо значення стовпця не вдалося прочитати
     */
    private static Double nullableDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }

    /**
     * Читає ціле число, зберігаючи {@code null} для відсутнього значення.
     * @param rs поточний рядок результату SQL-запиту
     * @return ціле число або {@code null} для SQL NULL
     * @throws SQLException якщо кількість рейсів не вдалося прочитати
     */
    private static Integer nullableInt(ResultSet rs) throws SQLException {
        int value = rs.getInt("trips_done");
        return rs.wasNull() ? null : value;
    }

    /**
     * Обчислює сумарну й середню фактичну витрату за закритими листами, дати яких належать до вибраного періоду.
     * @param from початок періоду включно
     * @param to кінець періоду включно
     * @return підсумки, відсортовані за назвою палива
     */
    public List<TripLog.ConsumptionSummary> summarizeConsumptionByFuel(LocalDate from, LocalDate to) {
        return queryAs(
                SUMMARY_SELECT,
                SUMMARY_MAPPER,
                from,
                to
        );
    }
}