package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.FuelTank;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Клас призначений для доступу до резервуарів палива (таблиця {@code tank}) разом із видом палива.
 */
public class FuelTankDAO extends BaseDAO<FuelTank> {

    
    static final String TANK_WITH_FUEL_COLUMNS = "t.id AS t_id, t.name AS t_name, t.capacity AS t_capacity, "
            + "t.active AS t_active, "
            + FuelTypeDAO.FUEL_COLUMNS;

    private static final String SELECT = "SELECT "
            + TANK_WITH_FUEL_COLUMNS
            + " FROM tank t JOIN fuel f ON f.id = t.fuel_id";

    private static final RowMapper<FuelTank> MAPPER = FuelTankDAO::readTank;

    /**
     * Створює DAO резервуарів палива.
     * @param database менеджер бази даних
     */
    public FuelTankDAO(DatabaseManager database) {
        super(database, new Source<>("tank", SELECT, "t.id", "t.name", MAPPER));
    }

    /**
     * Читає резервуар палива з приєднаних колонок {@link #TANK_WITH_FUEL_COLUMNS}.
     * @param rs результат запиту
     * @return резервуар палива
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static FuelTank readTank(ResultSet rs) throws SQLException {
        return new FuelTank(
                rs.getInt("t_id"),
                rs.getString("t_name"),
                FuelTypeDAO.readJoined(rs),
                rs.getDouble("t_capacity"),
                readFlag(rs, "t_active")
        );
    }

    /**
     * Повертає лише чинні резервуари.
     * @return чинні резервуари палива, відсортовані за назвою
     */
    public List<FuelTank> findActive() {
        return query(SELECT + " WHERE t.active = 1 ORDER BY t.name");
    }

    /**
     * Перевіряє, чи є за резервуаром палива хоч одне надходження, видача або інвентаризація.
     * @param tankId резервуар палива
     * @return {@code true}, якщо операції є
     */
    public boolean hasOperations(int tankId) {
        return exists(
                "SELECT (SELECT COUNT(*) FROM fuel_delivery WHERE tank_id = ?) "
                        + "+ (SELECT COUNT(*) FROM fuel_dispense WHERE tank_id = ?) "
                        + "+ (SELECT COUNT(*) FROM inventory WHERE tank_id = ?)",
                tankId,
                tankId,
                tankId
        );
    }

    /**
     * Перевіряє наявність пізніших операцій руху палива в резервуарі.
     * @param tankId ідентифікатор резервуара
     * @param dateTime дата й час операції
     * @return {@code true}, якщо існує пізніша операція
     */
    public boolean hasLaterOperation(int tankId, LocalDateTime dateTime) {
        return exists(
                "SELECT COUNT(*) FROM fuel_delivery "
                        + "WHERE tank_id = ? AND datetime(received_at) > datetime(?)",
                tankId, dateTime
        ) || exists(
                "SELECT COUNT(*) FROM fuel_dispense "
                        + "WHERE tank_id = ? AND datetime(issued_at) > datetime(?)",
                tankId, dateTime
        );
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO tank (name, fuel_id, capacity, active) VALUES (?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE tank SET name = ?, fuel_id = ?, capacity = ?, active = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param t запис {@code FuelTank} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(FuelTank t) {
        return new Object[]{t.getName(), t.getFuel().getId(), t.getCapacity(), toFlag(t.isActive())};
    }

    /**
     * Перевіряє унікальність назви резервуара без урахування регістру.
     * @param tank резервуар для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо назва вже використовується
     */
    @Override
    protected void validate(FuelTank tank) {
        requireNoDuplicate(
                "Резервуар із такою назвою вже існує.",
                tank.getId(),
                t -> InputValidator.sameText(t.getName(), tank.getName())
        );
    }
}