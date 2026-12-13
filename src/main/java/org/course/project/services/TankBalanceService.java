package org.course.project.services;

import org.course.project.db.dao.FuelDeliveryDAO;
import org.course.project.db.dao.FuelDispenseDAO;
import org.course.project.db.dao.FuelTankDAO;
import org.course.project.db.dao.TankInventoryDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.models.TankInventory;
import org.course.project.util.Rounding;

import java.time.LocalDate;

/**
 * Клас призначений для розрахунку облікових залишків палива в резервуарах палива на основі надходжень,
 * видач та результатів інвентаризацій.
 */
public class TankBalanceService {

    private final FuelTankDAO tankDAO;
    private final FuelDeliveryDAO deliveryDAO;
    private final FuelDispenseDAO dispenseDAO;
    private final TankInventoryDAO inventoryDAO;

    /**
     * Створює сервіс залишків.
     * @param tankDAO DAO резервуарів палива
     * @param deliveryDAO DAO надходжень
     * @param dispenseDAO DAO видач
     * @param inventoryDAO DAO інвентаризацій
     */
    public TankBalanceService(
            FuelTankDAO tankDAO,
            FuelDeliveryDAO deliveryDAO,
            FuelDispenseDAO dispenseDAO,
            TankInventoryDAO inventoryDAO
    ) {
        this.tankDAO = tankDAO;
        this.deliveryDAO = deliveryDAO;
        this.dispenseDAO = dispenseDAO;
        this.inventoryDAO = inventoryDAO;
    }

    /**
     * Обчислює залишок на кінець вказаної дати включно.
     * @param tankId ідентифікатор резервуара палива
     * @param date дата обчислення залишку
     * @return залишок, округлений до двох знаків
     * @throws BusinessRuleException якщо резервуар палива не знайдено
     */
    public double balanceOn(int tankId, LocalDate date) {
        requireTank(tankId);

        TankInventory baseInventory = inventoryDAO
                .findLatestOnOrBefore(tankId, date)
                .orElse(null);

        return compute(tankId, date, baseInventory);
    }

    /**
     * Обчислює поточний залишок на сьогодні.
     * @param tankId резервуар палива
     * @return залишок, округлений до двох знаків
     */
    public double currentBalance(int tankId) {
        return balanceOn(tankId, LocalDate.now());
    }

    /**
     * Обчислює обліковий залишок для нової інвентаризації на основі попередньої інвентаризації.
     * @param tankId ідентифікатор резервуара палива
     * @param inventoryDate дата нової інвентаризації
     * @return обліковий залишок, округлений до двох знаків
     * @throws BusinessRuleException якщо резервуар палива не знайдено
     */
    public double balanceBeforeInventory(int tankId, LocalDate inventoryDate) {
        requireTank(tankId);

        TankInventory baseInventory = inventoryDAO
                .findLatestBefore(tankId, inventoryDate)
                .orElse(null);

        return compute(tankId, inventoryDate, baseInventory);
    }

    /**
     * Перевіряє, що резервуар палива існує.
     * @param tankId ідентифікатор резервуара палива
     * @throws BusinessRuleException якщо резервуар палива не знайдено
     */
    private void requireTank(int tankId) {
        tankDAO.findById(tankId).orElseThrow(() -> new BusinessRuleException("Резервуар не знайдено"));
    }

    /**
     * Додає надходження до фактичного залишку базової інвентаризації та віднімає видачі,
     * а за відсутності інвентаризації починає розрахунок із нуля.
     * @param tankId ідентифікатор резервуара палива
     * @param date кінцева дата обчислення
     * @param baseInventory базова інвентаризація або null
     * @return залишок, округлений до двох знаків
     */
    private double compute(int tankId, LocalDate date, TankInventory baseInventory) {

        double initialBalance = baseInventory == null ? 0.0 : baseInventory.getActualBalance();
        LocalDate fromDate = baseInventory == null ? null : baseInventory.getInventoryDate();

        double delivered = deliveryDAO.sumQuantity(tankId, fromDate, date);
        double dispensed = dispenseDAO.sumQuantity(tankId, fromDate, date);

        return Rounding.round2(initialBalance + delivered - dispensed);
    }
}