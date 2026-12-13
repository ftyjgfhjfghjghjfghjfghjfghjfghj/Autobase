package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.FuelSupplier;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Клас призначений для доступу до довідника постачальників палива (таблиця {@code supplier}).
 */
public class FuelSupplierDAO extends BaseDAO<FuelSupplier> {

    
    static final String SUPPLIER_COLUMNS = "s.id AS s_id, s.name AS s_name, s.edrpou AS s_edrpou, "
            + "s.iban AS s_iban, s.phone AS s_phone, s.active AS s_active";

    private static final String SELECT = "SELECT id, name, edrpou, iban, phone, active FROM supplier";
    private static final RowMapper<FuelSupplier> MAPPER = rs -> new FuelSupplier(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("edrpou"),
            rs.getString("iban"),
            rs.getString("phone"),
            readFlag(rs, "active")
    );

    /**
     * Створює DAO постачальників.
     * @param database менеджер бази даних
     */
    public FuelSupplierDAO(DatabaseManager database) {
        super(database, new Source<>("supplier", SELECT, "id", "name", MAPPER));
    }

    /**
     * Читає постачальника з приєднаних колонок {@link #SUPPLIER_COLUMNS}.
     * @param rs результат запиту
     * @return постачальник
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static FuelSupplier readSupplier(ResultSet rs) throws SQLException {
        return new FuelSupplier(
                rs.getInt("s_id"),
                rs.getString("s_name"),
                rs.getString("s_edrpou"),
                rs.getString("s_iban"),
                rs.getString("s_phone"),
                readFlag(rs, "s_active")
        );
    }

    /**
     * Повертає лише чинних постачальників.
     * @return чинні постачальники, відсортовані за назвою
     */
    public List<FuelSupplier> findActive() {
        return query(SELECT + " WHERE active = 1 ORDER BY name");
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO supplier (name, edrpou, iban, phone, active) VALUES (?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE supplier SET name = ?, edrpou = ?, iban = ?, phone = ?, active = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param s запис {@code FuelSupplier} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(FuelSupplier s) {
        return new Object[]{s.getName(), s.getEdrpou(), s.getIban(), s.getPhone(), toFlag(s.isActive())};
    }

    /**
     * Перевіряє унікальність назви та IBAN постачальника без урахування регістру.
     * @param supplier постачальник для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо назва або IBAN вже використовується
     */
    @Override
    protected void validate(FuelSupplier supplier) {
        requireNoDuplicate(
                "Постачальник із такою назвою вже існує.",
                supplier.getId(),
                s -> InputValidator.sameText(s.getName(), supplier.getName())
        );

        requireNoDuplicate(
                "Постачальник із таким IBAN вже існує.",
                supplier.getId(),
                s -> InputValidator.sameText(s.getIban(), supplier.getIban())
        );
    }
}