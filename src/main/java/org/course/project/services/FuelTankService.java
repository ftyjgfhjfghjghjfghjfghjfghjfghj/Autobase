package org.course.project.services;

import org.course.project.db.dao.FuelTankDAO;
import org.course.project.exceptions.ValidationException;
import org.course.project.models.FuelTank;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;

import java.util.List;

/**
 * Клас призначений для керування резервуарами палива, перевірки їхньої місткості та допустимості зміни виду палива.
 */
public class FuelTankService {

    private final FuelTankDAO tankDAO;
    private final TankBalanceService balanceService;

    /**
     * Створює сервіс резервуарів палива.
     * @param tankDAO DAO резервуарів палива
     * @param balanceService сервіс облікових залишків
     */
    public FuelTankService(FuelTankDAO tankDAO, TankBalanceService balanceService) {
        this.tankDAO = tankDAO;
        this.balanceService = balanceService;
    }

    /**
     * Повертає всі резервуари палива, відсортовані за назвою.
     * @return усі резервуари палива, відсортовані за назвою
     */
    public List<FuelTank> findAll() {
        return tankDAO.findAll();
    }

    /**
     * Повертає лише чинні резервуари палива.
     * @return лише чинні резервуари палива
     */
    public List<FuelTank> findActive() {
        return tankDAO.findActive();
    }

    /**
     * Створює резервуар палива.
     * @param tank новий резервуар палива
     */
    public void create(FuelTank tank) {
        InputValidator.requireText(tank.getName(), TextType.NAME, 50, "Назва резервуара");
        tankDAO.insert(tank);
    }

    /**
     * Змінює резервуар палива після перевірки {@link #validateEdit(FuelTank)}.
     * @param tank змінений резервуар палива
     * @throws ValidationException якщо зміна суперечить поточному стану резервуара палива
     */
    public void update(FuelTank tank) {
        validateEdit(tank);
        tankDAO.update(tank);
    }

    /**
     * Видаляє резервуар.
     * @param id ідентифікатор резервуара палива
     */
    public void delete(int id) {
        tankDAO.delete(id);
    }

    /**
     * Перевіряє зміни наявного резервуара палива: місткість не менша за поточний баланс,
     * а паливо незмінне, якщо за резервуаром палива є операції.
     * Форма редагування викликає цей метод до підтвердження зміни.
     * @param tank змінений резервуар палива
     * @throws ValidationException якщо зміна суперечить поточному стану резервуара палива
     */
    public void validateEdit(FuelTank tank) {
        InputValidator.requireText(tank.getName(), TextType.NAME, 50, "Назва резервуара");
        validateCapacity(tank);
        validateFuelChange(tank);
    }

    /**
     * Перевіряє відповідність місткості резервуара палива його поточному обліковому залишку.
     * @param tank резервуар палива
     * @throws ValidationException якщо місткість менша за залишок
     */
    private void validateCapacity(FuelTank tank) {
        double balance = balanceService.currentBalance(tank.getId());

        if (tank.getCapacity() < balance) {
            throw new ValidationException(String.format(
                    "Місткість не може бути меншою за поточний баланс резервуара (%.2f).",
                    balance
            ));
        }
    }

    /**
     * Перевіряє допустимість зміни виду палива резервуара палива.
     * @param tank змінений резервуар палива
     * @throws ValidationException якщо за резервуаром палива уже зареєстровано операції з паливом
     */
    private void validateFuelChange(FuelTank tank) {
        FuelTank old = tankDAO.findById(tank.getId()).orElse(null);

        if (old != null && tank.getFuel().getId() != old.getFuel().getId() && tankDAO.hasOperations(tank.getId())) {
            throw new ValidationException(
                    "Не можна змінити паливо резервуара, за яким уже є "
                    + "надходження, видачі або інвентаризації."
            );
        }
    }
}