package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.TankInventory;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Клас призначений для доступу до інвентаризацій резервуарів палива (таблиця {@code inventory})
 * разом із резервуаром палива.
 */
public class TankInventoryDAO extends BaseDAO<TankInventory> {

    private static final String SELECT = "SELECT i.id AS i_id, i.inventory_date, i.recorded_balance, "
            + "i.actual_balance, i.difference, " + FuelTankDAO.TANK_WITH_FUEL_COLUMNS
            + " FROM inventory i"
            + " JOIN tank t ON t.id = i.tank_id"
            + " JOIN fuel f ON f.id = t.fuel_id";

    private static final RowMapper<TankInventory> MAPPER = rs -> new TankInventory(
            rs.getInt("i_id"),
            FuelTankDAO.readTank(rs),
            readDate(rs, "inventory_date"),
            rs.getDouble("recorded_balance"),
            rs.getDouble("actual_balance"),
            rs.getDouble("difference")
    );

    /**
     * Створює DAO інвентаризацій.
     * @param database менеджер бази даних
     */
    public TankInventoryDAO(DatabaseManager database) {
        super(database, new Source<>(
                "inventory",
                SELECT,
                "i.id",
                "i.inventory_date DESC, t.name",
                MAPPER
        ));
    }

    /**
     * Знаходить останню інвентаризацію резервуара палива.
     * @param tankId резервуар палива
     * @return остання інвентаризація або порожнє значення
     */
    public Optional<TankInventory> findLatest(int tankId) {
        return queryOne(SELECT + " WHERE i.tank_id = ? ORDER BY i.inventory_date DESC LIMIT 1", tankId);
    }

    /**
     * Знаходить останню інвентаризацію резервуара палива строго раніше за дату.
     * @param tankId резервуар палива
     * @param date дата
     * @return інвентаризація або порожнє значення
     */
    public Optional<TankInventory> findLatestBefore(int tankId, LocalDate date) {
        return queryOne(
                SELECT + " WHERE i.tank_id = ? AND i.inventory_date < ? "
                        + "ORDER BY i.inventory_date DESC LIMIT 1",
                tankId,
                date
        );
    }

    /**
     * Знаходить останню інвентаризацію резервуара палива на дату або раніше.
     * @param tankId резервуар палива
     * @param date дата
     * @return інвентаризація або порожнє значення
     */
    public Optional<TankInventory> findLatestOnOrBefore(int tankId, LocalDate date) {
        return queryOne(
                SELECT + " WHERE i.tank_id = ? AND i.inventory_date <= ? "
                        + "ORDER BY i.inventory_date DESC LIMIT 1",
                tankId,
                date
        );
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO inventory (tank_id, inventory_date, recorded_balance, actual_balance, difference) "
                + "VALUES (?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE inventory SET tank_id = ?, inventory_date = ?, recorded_balance = ?, actual_balance = ?, "
                + "difference = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param i запис {@code TankInventory} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(TankInventory i) {
        return new Object[]{
                i.getTank().getId(),
                i.getInventoryDate(),
                i.getRecordedBalance(),
                i.getActualBalance(),
                i.getDifference()
        };
    }
}