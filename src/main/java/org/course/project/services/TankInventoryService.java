package org.course.project.services;

import org.course.project.db.DatabaseManager;
import org.course.project.db.dao.FuelTankDAO;
import org.course.project.db.dao.TankInventoryDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.ValidationException;
import org.course.project.models.FuelTank;
import org.course.project.models.TankInventory;
import org.course.project.util.InputValidator;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Клас призначений для створення, редагування та видалення інвентаризацій резервуарів палива,
 * перевірки фактичних залишків і періодів обліку.
 */
public class TankInventoryService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final DatabaseManager database;
    private final FuelTankDAO tankDAO;
    private final TankInventoryDAO inventoryDAO;
    private final TankBalanceService balanceService;

    /**
     * Створює сервіс інвентаризацій.
     * @param database менеджер бази даних
     * @param tankDAO DAO резервуарів палива
     * @param inventoryDAO DAO інвентаризацій
     * @param balanceService сервіс облікових залишків
     */
    public TankInventoryService(
            DatabaseManager database,
            FuelTankDAO tankDAO,
            TankInventoryDAO inventoryDAO,
            TankBalanceService balanceService
    ) {
        this.database = database;
        this.tankDAO = tankDAO;
        this.inventoryDAO = inventoryDAO;
        this.balanceService = balanceService;
    }

    /**
     * Повертає всі інвентаризації, найновіші першими.
     * @return усі інвентаризації, найновіші першими
     */
    public List<TankInventory> findAll() {
        return inventoryDAO.findAll();
    }

    /**
     * Створює інвентаризацію резервуара палива з автоматичним розрахунком облікового залишку.
     * @param tank резервуар палива
     * @param date дата інвентаризації
     * @param actualBalance фактичний залишок палива
     * @throws ValidationException якщо дані некоректні
     * @throws BusinessRuleException якщо порушено правила інвентаризації
     */
    public void create(FuelTank tank, LocalDate date, double actualBalance) {
        validateInventoryFields(tank, date, actualBalance);

        FuelTank fresh = tankDAO.findById(tank.getId())
                .orElseThrow(() -> new BusinessRuleException("Резервуар не знайдено."));

        requireWithinCapacity(fresh, actualBalance);
        requireNewInventoryDate(fresh.getId(), date);

        double recordedBalance = balanceService.balanceBeforeInventory(fresh.getId(), date);
        TankInventory inventory = TankInventory.forNew(fresh, date, recordedBalance, actualBalance);

        database.inTransaction(() -> inventoryDAO.insert(inventory));
    }

    /**
     * Змінює фактичний залишок останньої інвентаризації резервуара палива.
     * @param inventoryId інвентаризація
     * @param newActualBalance новий фактичний залишок
     * @throws BusinessRuleException якщо інвентаризація не остання
     */
    public void updateActualBalance(int inventoryId, double newActualBalance) {
        InputValidator.requireNonNegative(newActualBalance, "Фактичний залишок");

        TankInventory inventory = requireLatest(inventoryId);
        requireWithinCapacity(inventory.getTank(), newActualBalance);

        inventory.reviseActualBalance(newActualBalance);

        database.inTransaction(() -> inventoryDAO.update(inventory));
    }

    /**
     * Видаляє останню інвентаризацію резервуара палива.
     * @param inventoryId інвентаризація
     * @throws BusinessRuleException якщо інвентаризація не остання
     */
    public void delete(int inventoryId) {
        requireLatest(inventoryId);
        database.inTransaction(() -> inventoryDAO.delete(inventoryId));
    }

    /**
     * Перевіряє обов'язкові поля нової інвентаризації.
     * @param tank резервуар палива
     * @param date дата інвентаризації
     * @param actualBalance фактичний залишок
     * @throws ValidationException якщо дані некоректні
     */
    private void validateInventoryFields(FuelTank tank, LocalDate date, double actualBalance) {
        InputValidator.requireNotNull(tank, "Резервуар");
        InputValidator.requireNotNull(date, "Дата");
        InputValidator.requireNotInFuture(date, "Дата");
        InputValidator.requireNotBeforeMinDate(date, "Дата");
        InputValidator.requireNonNegative(actualBalance, "Фактичний залишок");
    }

    /**
     * Перевіряє, що дата нової інвентаризації пізніша за дату попередньої.
     * @param tankId ідентифікатор резервуара палива
     * @param date дата нової інвентаризації
     * @throws BusinessRuleException якщо дата недопустима
     */
    private void requireNewInventoryDate(int tankId, LocalDate date) {

        inventoryDAO.findLatest(tankId).ifPresent(last -> {
            if (!date.isAfter(last.getInventoryDate())) {
                throw new BusinessRuleException(
                        "Нова інвентаризація має бути пізнішою за попередню ("
                                + last.getInventoryDate().format(DATE_FORMAT)
                                + ")."
                );
            }
        });
    }

    /**
     * Повертає інвентаризацію та перевіряє, що вона є останньою для відповідного резервуара палива.
     * @param inventoryId ідентифікатор інвентаризації
     * @return остання інвентаризація резервуара палива
     * @throws BusinessRuleException якщо інвентаризацію не знайдено або вона не є останньою
     */
    private TankInventory requireLatest(int inventoryId) {

        TankInventory inventory = inventoryDAO.findById(inventoryId)
                .orElseThrow(() -> new BusinessRuleException("Інвентаризацію не знайдено."));

        TankInventory latest = inventoryDAO.findLatest(inventory.getTank().getId()).orElse(null);

        if (latest == null || latest.getId() != inventoryId) {
            throw new BusinessRuleException("Змінювати й видаляти можна лише останню інвентаризацію резервуара.");
        }
        return inventory;
    }

    /**
     * Перевіряє відповідність фактичного залишку місткості резервуара палива.
     * @param tank резервуар палива
     * @param actualBalance фактичний залишок палива
     * @throws ValidationException якщо залишок перевищує місткість
     */
    private void requireWithinCapacity(FuelTank tank, double actualBalance) {
        if (actualBalance > tank.getCapacity()) {
            throw new ValidationException(String.format(
                    "Фактичний залишок перевищує місткість резервуара (%.2f).", tank.getCapacity()
            ));
        }
    }
}