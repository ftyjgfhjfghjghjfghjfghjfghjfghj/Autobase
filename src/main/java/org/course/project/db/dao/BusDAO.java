package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.Bus;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Клас призначений для доступу до автобусів (таблиця {@code bus}) разом із моделлю та паливом.
 */
public class BusDAO extends BaseDAO<Bus> {

    static final String BUS_COLUMNS = "b.id AS b_id, b.plate AS b_plate, b.manufacture_year AS b_manufacture_year, "
            + "b.mileage AS b_mileage, b.status AS b_status, "
            + BusModelDAO.MODEL_COLUMNS;

    private static final String SELECT = "SELECT "
            + BUS_COLUMNS
            + " FROM bus b JOIN bus_model m ON m.id = b.model_id JOIN fuel f ON f.id = m.fuel_id";

    private static final RowMapper<Bus> MAPPER = BusDAO::readBus;

    /**
     * Створює DAO автобусів.
     * @param database менеджер бази даних
     */
    public BusDAO(DatabaseManager database) {
        super(database, new Source<>("bus", SELECT, "b.id", "b.plate", MAPPER));
    }

    /**
     * Читає автобус із приєднаних колонок {@link #BUS_COLUMNS}.
     * @param rs результат запиту
     * @return автобус
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static Bus readBus(ResultSet rs) throws SQLException {
        return new Bus(
                rs.getInt("b_id"),
                BusModelDAO.readModel(rs),
                rs.getString("b_plate"),
                rs.getInt("b_manufacture_year"),
                rs.getDouble("b_mileage"),
                Bus.Status.fromLabel(rs.getString("b_status"))
        );
    }

    /**
     * Зберігає новий пробіг і статус автобуса. Рішення про зміну статусу ухвалює {@code BusService}.
     * @param busId автобус
     * @param mileage новий пробіг, км
     * @param status статус автобуса після оновлення пробігу
     */
    public void updateMileage(int busId, double mileage, Bus.Status status) {
        requireChanged(executeUpdate(
                "UPDATE bus SET mileage = ?, status = ? WHERE id = ?",
                mileage,
                status.getLabel(),
                busId
        ));
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO bus (model_id, plate, manufacture_year, mileage, status) VALUES (?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE bus SET model_id = ?, plate = ?, manufacture_year = ?, mileage = ?, status = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param b запис {@code Bus} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(Bus b) {
        return new Object[]{
                b.getModel().getId(),
                b.getPlate(),
                b.getManufactureYear(),
                b.getMileage(),
                b.getStatus().getLabel()
        };
    }

    /**
     * Перевіряє унікальність державного номера автобуса без урахування регістру.
     * @param bus автобус для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо державний номер вже використовується
     */
    @Override
    protected void validate(Bus bus) {
        requireNoDuplicate(
                "Автобус із таким державним номером вже існує.",
                bus.getId(),
                b -> InputValidator.sameText(b.getPlate(), bus.getPlate())
        );
    }
}