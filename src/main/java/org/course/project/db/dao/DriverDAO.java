package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.Bus;
import org.course.project.models.Driver;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Клас призначений для доступу до водіїв (таблиця {@code driver}) разом із закріпленим автобусом.
 */
public class DriverDAO extends BaseDAO<Driver> {

    
    static final String DRIVER_COLUMNS = "d.id AS d_id, d.full_name AS d_full_name, "
            + "d.license_number AS d_license_number, d.hire_date AS d_hire_date, d.active AS d_active";

    private static final String SELECT = "SELECT d.id AS d_id, d.full_name, d.license_number, d.hire_date, d.active, "
            + BusDAO.BUS_COLUMNS + " FROM driver d"
            + " LEFT JOIN bus b ON b.id = d.bus_id"
            + " LEFT JOIN bus_model m ON m.id = b.model_id"
            + " LEFT JOIN fuel f ON f.id = m.fuel_id";

    private static final RowMapper<Driver> MAPPER = rs -> {
        rs.getInt("b_id");
        Bus bus = rs.wasNull() ? null : BusDAO.readBus(rs);
        return new Driver(
                rs.getInt("d_id"),
                rs.getString("full_name"),
                rs.getString("license_number"),
                readDate(rs, "hire_date"),
                bus,
                readFlag(rs, "active")
        );
    };

    /**
     * Створює DAO водіїв.
     * @param database менеджер бази даних
     */
    public DriverDAO(DatabaseManager database) {
        super(database, new Source<>("driver", SELECT, "d.id", "d.full_name", MAPPER));
    }

    /**
     * Читає водія з приєднаних колонок {@link #DRIVER_COLUMNS}; закріплений автобус не завантажується.
     * @param rs результат запиту
     * @return водій без автобуса
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static Driver readDriverWithoutBus(ResultSet rs) throws SQLException {
        return new Driver(
                rs.getInt("d_id"),
                rs.getString("d_full_name"),
                rs.getString("d_license_number"),
                readDate(rs, "d_hire_date"),
                null,
                readFlag(rs, "d_active")
        );
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO driver (full_name, license_number, hire_date, bus_id, active) VALUES (?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE driver SET full_name = ?, license_number = ?, hire_date = ?, bus_id = ?, active = ? "
                + "WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param d запис {@code Driver} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(Driver d) {
        return new Object[]{d.getFullName(), d.getLicenseNumber(), d.getHireDate(),
                d.getBus() == null ? null : d.getBus().getId(), toFlag(d.isActive())};
    }

    /**
     * Перевіряє унікальність номера посвідчення водія без урахування регістру.
     * @param driver водій для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо номер посвідчення вже використовується
     */
    @Override
    protected void validate(Driver driver) {
        requireNoDuplicate(
                "Водій із таким номером посвідчення вже існує.",
                driver.getId(),
                d -> InputValidator.sameText(
                        d.getLicenseNumber(),
                        driver.getLicenseNumber()
                )
        );
    }
}