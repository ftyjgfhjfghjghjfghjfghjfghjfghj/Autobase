package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.BusModel;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Клас призначений для доступу до довідника моделей автобусів (таблиця {@code bus_model}) разом із паливом.
 */
public class BusModelDAO extends BaseDAO<BusModel> {

    static final String MODEL_COLUMNS = "m.id AS m_id, m.brand AS m_brand, m.model AS m_model, "
            + "m.tank_capacity AS m_tank_capacity, m.standard_consumption AS m_standard_consumption, "
            + FuelTypeDAO.FUEL_COLUMNS;

    private static final String SELECT = "SELECT "
            + MODEL_COLUMNS
            + " FROM bus_model m JOIN fuel f ON f.id = m.fuel_id";

    private static final RowMapper<BusModel> MAPPER = BusModelDAO::readModel;

    /**
     * Створює DAO моделей автобусів.
     * @param database менеджер бази даних
     */
    public BusModelDAO(DatabaseManager database) {
        super(database, new Source<>("bus_model", SELECT, "m.id", "m.brand, m.model", MAPPER));
    }

    /**
     * Читає модель з приєднаних колонок {@link #MODEL_COLUMNS}.
     * @param rs результат запиту
     * @return модель автобуса
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static BusModel readModel(ResultSet rs) throws SQLException {
        return new BusModel(
                rs.getInt("m_id"),
                rs.getString("m_brand"),
                rs.getString("m_model"),
                FuelTypeDAO.readJoined(rs),
                rs.getDouble("m_tank_capacity"),
                rs.getDouble("m_standard_consumption")
        );
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO bus_model (brand, model, fuel_id, tank_capacity, standard_consumption) "
                + "VALUES (?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE bus_model SET brand = ?, model = ?, fuel_id = ?, tank_capacity = ?, "
                + "standard_consumption = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param m запис {@code BusModel} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(BusModel m) {
        return new Object[]{
                m.getBrand(),
                m.getModel(),
                m.getFuel().getId(),
                m.getTankCapacity(),
                m.getStandardConsumption()
        };
    }

    /**
     * Перевіряє унікальність поєднання марки та моделі автобуса без урахування регістру.
     * @param model модель автобуса для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо така комбінація вже існує
     */
    @Override
    protected void validate(BusModel model) {
        requireNoDuplicate(
                "Автобус із такою маркою та моделлю вже існує.",
                model.getId(),
                m -> InputValidator.sameText(m.getBrand(), model.getBrand())
                        && InputValidator.sameText(m.getModel(), model.getModel())
        );
    }
}