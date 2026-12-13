package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.FuelDispense;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Клас призначений для доступу до видач палива (таблиця {@code fuel_dispense}) разом із резервуаром палива.
 */
public class FuelDispenseDAO extends BaseDAO<FuelDispense> {

    private static final String SELECT = "SELECT x.id AS x_id, x.trip_log_id, x.issued_at, x.quantity AS x_quantity, "
            + FuelTankDAO.TANK_WITH_FUEL_COLUMNS
            + " FROM fuel_dispense x"
            + " JOIN tank t ON t.id = x.tank_id"
            + " JOIN fuel f ON f.id = t.fuel_id";

    private static final RowMapper<FuelDispense> MAPPER = rs -> new FuelDispense(
            rs.getInt("x_id"),
            rs.getInt("trip_log_id"),
            FuelTankDAO.readTank(rs),
            LocalDateTime.parse(rs.getString("issued_at")),
            rs.getDouble("x_quantity")
    );

    /**
     * Створює DAO видач палива.
     * @param database менеджер бази даних
     */
    public FuelDispenseDAO(DatabaseManager database) {
        super(database, new Source<>("fuel_dispense", SELECT, "x.id", "x.issued_at DESC", MAPPER));
    }

    /**
     * Повертає видачі за подорожнім листом.
     * @param tripLogId подорожній лист
     * @return видачі, відсортовані за часом
     */
    public List<FuelDispense> findByTripLog(int tripLogId) {
        return query(SELECT + " WHERE x.trip_log_id = ? ORDER BY x.issued_at", tripLogId);
    }

    /**
     * Сумує видачі з резервуара палива за період.
     * @param tankId резервуар палива
     * @param afterExclusive видачі після цієї дати (не включно) або {@code null}
     * @param upToInclusive видачі до цієї дати включно
     * @return сумарна кількість
     */
    public double sumQuantity(int tankId, LocalDate afterExclusive, LocalDate upToInclusive) {
        return sumQuantity("fuel_dispense", "issued_at", tankId, afterExclusive, upToInclusive);
    }

    /**
     * Сумує видачі за подорожнім листом.
     * @param tripLogId подорожній лист
     * @return сумарна кількість виданого палива
     */
    public double sumByTripLog(int tripLogId) {
        return queryDouble("SELECT COALESCE(SUM(quantity), 0) FROM fuel_dispense WHERE trip_log_id = ?", tripLogId);
    }
    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO fuel_dispense (trip_log_id, tank_id, issued_at, quantity) VALUES (?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE fuel_dispense SET trip_log_id = ?, tank_id = ?, issued_at = ?, quantity = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param d запис {@code FuelDispense} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(FuelDispense d) {
        return new Object[]{d.getTripLogId(), d.getTank().getId(), d.getIssuedAt(), d.getQuantity()};
    }
}