package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.FuelType;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Клас призначений для доступу до довідника видів палива (таблиця {@code fuel}).
 */
public class FuelTypeDAO extends BaseDAO<FuelType> {

    static final String FUEL_COLUMNS = "f.id AS f_id, f.name AS f_name, f.unit AS f_unit";

    private static final String SELECT = "SELECT id, name, unit FROM fuel";
    private static final RowMapper<FuelType> MAPPER = rs -> new FuelType(
            rs.getInt("id"),
            rs.getString("name"),
            FuelType.Unit.fromLabel(rs.getString("unit"))
    );

    /**
     * Створює DAO видів палива.
     * @param database менеджер бази даних
     */
    public FuelTypeDAO(DatabaseManager database) {
        super(database, new Source<>("fuel", SELECT, "id", "name", MAPPER));
    }

    /**
     * Читає паливо з приєднаних колонок {@link #FUEL_COLUMNS}.
     * @param rs результат запиту
     * @return вид палива
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static FuelType readJoined(ResultSet rs) throws SQLException {
        return new FuelType(
                rs.getInt("f_id"),
                rs.getString("f_name"),
                FuelType.Unit.fromLabel(rs.getString("f_unit"))
        );
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO fuel (name, unit) VALUES (?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE fuel SET name = ?, unit = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param fuel запис {@code FuelType} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(FuelType fuel) {
        return new Object[]{fuel.getName(), fuel.getUnit().getLabel()};
    }

    /**
     * Перевіряє унікальність назви виду палива
     * без урахування регістру та пропускає поточний запис під час редагування.
     * @param fuel запис {@code FuelType} для збереження
     * @throws org.course.project.exceptions.BusinessRuleException якщо знайдено інший запис
     * із такими самими унікальними даними
     */
    @Override
    protected void validate(FuelType fuel) {
        requireNoDuplicate(
                "Паливо з такою назвою уже існує.",
                fuel.getId(),
                existing -> InputValidator.sameText(
                        existing.getName(),
                        fuel.getName()
                )
        );
    }
}