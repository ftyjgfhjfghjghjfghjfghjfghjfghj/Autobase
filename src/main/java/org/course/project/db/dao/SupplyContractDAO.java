package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.FuelType;
import org.course.project.models.SupplyContract;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Клас призначений для доступу до договорів на постачання
 * (таблиця {@code supply_contract}) разом із постачальником і паливом.
 */
public class SupplyContractDAO extends BaseDAO<SupplyContract> {

    static final String CONTRACT_COLUMNS = "c.id AS c_id, c.number AS c_number, c.price AS c_price, "
            + "c.valid_from AS c_valid_from, c.valid_to AS c_valid_to, c.created_at AS c_created_at, "
            + "cf.id AS cf_id, cf.name AS cf_name, cf.unit AS cf_unit, "
            + FuelSupplierDAO.SUPPLIER_COLUMNS;

    static final String CONTRACT_JOINS =
            " JOIN supplier s ON s.id = c.supplier_id JOIN fuel cf ON cf.id = c.fuel_id";

    private static final String SELECT =
            "SELECT " + CONTRACT_COLUMNS + " FROM supply_contract c" + CONTRACT_JOINS;

    private static final RowMapper<SupplyContract> MAPPER = SupplyContractDAO::readContract;

    /**
     * Створює DAO договорів.
     * @param database менеджер бази даних
     */
    public SupplyContractDAO(DatabaseManager database) {
        super(database, new Source<>(
                "supply_contract",
                SELECT,
                "c.id",
                "c.valid_from DESC, c.id DESC",
                MAPPER
        ));
    }

    /**
     * Читає договір з приєднаних колонок {@link #CONTRACT_COLUMNS}.
     * Номер завжди виводиться з ключа, тому і старі записи показуються в єдиному форматі DOC-0001.
     * @param rs результат запиту
     * @return договір
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static SupplyContract readContract(ResultSet rs) throws SQLException {
        int id = rs.getInt("c_id");
        SupplyContract contract = new SupplyContract(
                id,
                SupplyContract.numberFor(id),
                FuelSupplierDAO.readSupplier(rs),
                new FuelType(
                        rs.getInt("cf_id"),
                        rs.getString("cf_name"),
                        FuelType.Unit.fromLabel(rs.getString("cf_unit"))
                ),
                rs.getDouble("c_price"),
                readDate(rs, "c_valid_from"),
                readDate(rs, "c_valid_to")
        );
        contract.setCreatedAt(readDate(rs, "c_created_at"));
        return contract;
    }

    /**
     * Знаходить чинний на відповідну дату договір на вказане паливо.
     * Якщо таких кілька (різні постачальники), береться той, що діє з найпізнішої дати.
     * @param fuelId паливо
     * @param date дата
     * @return чинний договір або порожнє значення
     */
    public Optional<SupplyContract> findPriceOn(int fuelId, LocalDate date) {
        return queryOne(
                SELECT
                        + " WHERE c.fuel_id = ? AND c.valid_from <= ? "
                        + "AND (c.valid_to IS NULL OR c.valid_to >= ?) "
                        + "ORDER BY c.valid_from DESC, c.id DESC LIMIT 1",
                fuelId,
                date,
                date
        );
    }

    /**
     * Перевіряє, чи є в постачальника на це паливо інший договір, період дії якого перетинається з вказаним.
     * @param supplierId постачальник
     * @param fuelId паливо
     * @param from початок періоду
     * @param toOrNull кінець періоду або {@code null} (безстроково)
     * @param excludeId договір, який не враховується (поточний)
     * @return {@code true}, якщо перетин є
     */
    public boolean existsOverlapping(int supplierId, int fuelId, LocalDate from, LocalDate toOrNull, int excludeId) {
        return exists(
                "SELECT COUNT(*) FROM supply_contract WHERE supplier_id = ? AND fuel_id = ? AND id <> ? "
                        + "AND (valid_to IS NULL OR valid_to >= ?) "
                        + "AND (? IS NULL OR valid_from <= ?)",
                supplierId,
                fuelId,
                excludeId,
                from,
                toOrNull,
                toOrNull
        );
    }

    /**
     * Перевіряє наявність надходжень за договором.
     * @param contractId договір
     * @return {@code true}, якщо надходження є
     */
    public boolean hasDeliveries(int contractId) {
        return exists("SELECT COUNT(*) FROM fuel_delivery WHERE contract_id = ?", contractId);
    }

    /**
     * Перевіряє наявність надходжень за договором, дата яких виходить за вказаний період дії.
     * @param contractId договір
     * @param from початок періоду
     * @param toOrNull кінець періоду або {@code null} (безстроково)
     * @return {@code true}, якщо є надходження поза періодом
     */
    public boolean hasDeliveriesOutside(int contractId, LocalDate from, LocalDate toOrNull) {
        return exists(
                "SELECT COUNT(*) FROM fuel_delivery WHERE contract_id = ? "
                        + "AND (date(received_at) < ? OR (? IS NOT NULL AND date(received_at) > ?))",
                contractId,
                from,
                toOrNull,
                toOrNull
        );
    }

    /**
     * Додає договір. Номер виводиться з ключа (DOC-0001), тому на час вставки йому ставиться унікальна заглушка,
     * а після отримання ключа номер оновлюється в тій самій транзакції.
     * @param contract новий договір
     */
    @Override
    public void insert(SupplyContract contract) {
        database().inTransaction(() -> {
            contract.setCreatedAt(LocalDate.now());
            super.insert(contract);
            String number = SupplyContract.numberFor(contract.getId());
            executeUpdate("UPDATE supply_contract SET number = ? WHERE id = ?", number, contract.getId());
            contract.setNumber(number);
        });
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO supply_contract (number, supplier_id, fuel_id, price, valid_from, valid_to, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    }

    /**
     * Готує значення параметрів у порядку, потрібному для додавання запису.
     * @param c запис {@code SupplyContract} для збереження
     * @return значення для підставлення в запит INSERT
     */
    @Override
    protected Object[] insertValues(SupplyContract c) {
        return new Object[]{
                "TMP-" + System.nanoTime(),
                c.getSupplier().getId(),
                c.getFuel().getId(),
                c.getPrice(),
                c.getValidFrom(),
                c.getValidTo(),
                c.getCreatedAt()
        };
    }

    /**
     * Повертає запит оновлення умов договору зі збереженням його номера та дати створення.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE supply_contract SET supplier_id = ?, fuel_id = ?, price = ?, valid_from = ?, valid_to = ? "
                + "WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param c запис {@code SupplyContract} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(SupplyContract c) {
        return new Object[]{
                c.getSupplier().getId(),
                c.getFuel().getId(),
                c.getPrice(),
                c.getValidFrom(),
                c.getValidTo()
        };
    }
}