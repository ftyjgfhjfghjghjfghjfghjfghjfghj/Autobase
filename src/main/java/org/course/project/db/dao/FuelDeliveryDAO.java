package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.FuelDelivery;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Клас призначений для доступу до надходжень палива (таблиця {@code fuel_delivery})
 * разом із договором і резервуаром палива.
 */
public class FuelDeliveryDAO extends BaseDAO<FuelDelivery> {

    private static final String SELECT = "SELECT d.id AS d_id, d.invoice_id, d.invoice_date, d.received_at, "
            + "d.quantity AS d_quantity, d.purchase_price, "
            + SupplyContractDAO.CONTRACT_COLUMNS + ", " + FuelTankDAO.TANK_WITH_FUEL_COLUMNS
            + " FROM fuel_delivery d"
            + " JOIN supply_contract c ON c.id = d.contract_id"
            + SupplyContractDAO.CONTRACT_JOINS
            + " JOIN tank t ON t.id = d.tank_id"
            + " JOIN fuel f ON f.id = t.fuel_id";

    private static final RowMapper<FuelDelivery> MAPPER = rs -> new FuelDelivery(
            rs.getInt("d_id"),
            rs.getString("invoice_id"),
            readDate(rs, "invoice_date"),
            LocalDateTime.parse(rs.getString("received_at")),
            SupplyContractDAO.readContract(rs),
            FuelTankDAO.readTank(rs),
            rs.getDouble("d_quantity"),
            rs.getDouble("purchase_price")
    );

    /**
     * Створює DAO надходжень.
     * @param database менеджер бази даних
     */
    public FuelDeliveryDAO(DatabaseManager database) {
        super(database, new Source<>(
                "fuel_delivery",
                SELECT,
                "d.id",
                "d.received_at DESC",
                MAPPER
        ));
    }

    /**
     * Підсумовує надходження до резервуара палива за період.
     * @param tankId резервуар палива
     * @param afterExclusive надходження після цієї дати (не включно) або {@code null}
     * @param upToInclusive надходження до цієї дати включно
     * @return сумарна кількість
     */
    public double sumQuantity(int tankId, LocalDate afterExclusive, LocalDate upToInclusive) {
        return sumQuantity("fuel_delivery", "received_at", tankId, afterExclusive, upToInclusive);
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO fuel_delivery (invoice_id, invoice_date, received_at, contract_id, tank_id, "
                + "quantity, purchase_price) VALUES (?, ?, ?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE fuel_delivery SET invoice_id = ?, invoice_date = ?, received_at = ?, contract_id = ?, "
                + "tank_id = ?, quantity = ?, purchase_price = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param d запис {@code FuelDelivery} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(FuelDelivery d) {
        return new Object[]{
                d.getInvoiceNumber(),
                d.getInvoiceDate(),
                d.getReceivedAt(),
                d.getContract().getId(),
                d.getTank().getId(),
                d.getQuantity(),
                d.getUnitPrice()
        };
    }
}