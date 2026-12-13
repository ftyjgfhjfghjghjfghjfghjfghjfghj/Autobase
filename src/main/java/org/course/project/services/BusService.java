package org.course.project.services;

import org.course.project.db.dao.BusDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.ValidationException;
import org.course.project.models.Bus;
import org.course.project.models.BusModel;
import org.course.project.models.FuelType;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;

import java.util.List;

/**
 * Клас призначений для керування автобусами й перевірки характеристик їхніх моделей.
 * Під час оновлення пробігу враховує статус автобуса та межу списання {@link Limits#MAX_MILEAGE_KM}.
 */
public class BusService {

    private final BusDAO busDAO;

    /**
     * Створює сервіс автобусів.
     * @param busDAO DAO автобусів
     */
    public BusService(BusDAO busDAO) {
        this.busDAO = busDAO;
    }


    /**
     * Перевіряє модель автобуса відповідно до обмежень обраного виду палива.
     * @param model модель автобуса
     * @throws ValidationException якщо модель, паливо або числові характеристики некоректні
     */
    public static void validateModel(BusModel model) {

        InputValidator.requireNotNull(model, "Модель автобуса");
        InputValidator.requireNotNull(model.getFuel(), "Паливо");

        FuelType.Unit unit = model.getFuel().getUnit();

        InputValidator.requirePositive(model.getTankCapacity(), "Місткість бака");
        InputValidator.requireAtMost(
                model.getTankCapacity(),
                unit.getMaxBusTankCapacity(),
                "Місткість бака",
                unit.getLabel()
        );

        InputValidator.requirePositive(model.getStandardConsumption(), "Норма витрати");
        InputValidator.requireAtMost(
                model.getStandardConsumption(),
                unit.getMaxConsumptionPer100Km(),
                "Норма витрати",
                unit.getLabel()
        );

        if (model.getStandardConsumption() < unit.getMinConsumptionPer100Km()) {
            throw new ValidationException(
                    "Норма менша за " + unit.getMinConsumptionPer100Km() + " " + unit.getLabel() + "/100 км."
            );
        }
    }

    /**
     * Повертає всі автобуси, відсортовані за державним номером.
     * @return всі автобуси, відсортовані за державним номером
     */
    public List<Bus> findAll() {
        return busDAO.findAll();
    }

    /**
     * Додає автобус. Якщо пробіг досяг граничного значення (3 000 000 км), автобус одразу отримує статус «Списаний».
     * @param bus новий автобус
     */
    public void create(Bus bus) {
        busDAO.insert(bus.withStatus(statusAfterEdit(bus, null)));
    }

    /**
     * Змінює автобус. Пробіг не можна зменшувати; списаний автобус залишається списаним;
     * при досягненні граничного пробігу автобус списується.
     * @param bus змінений автобус
     * @throws BusinessRuleException якщо автобус не знайдено
     * @throws ValidationException якщо пробіг зменшено
     */
    public void update(Bus bus) {
        Bus existing = busDAO.findById(bus.getId())
                .orElseThrow(() -> new BusinessRuleException("Автобус не знайдено."));
        requireMileageNotDecreased(bus, existing);
        busDAO.update(bus.withStatus(statusAfterEdit(bus, existing)));
    }

    /**
     * Перевіряє, що пробіг автобуса не зменшився порівняно зі збереженим (це порушило б дані закритих листів).
     * Використовується формою редагування, щоб показати помилку до підтвердження зміни.
     * @param bus змінений автобус
     * @throws BusinessRuleException якщо автобус не знайдено
     * @throws ValidationException якщо пробіг зменшено
     */
    public void requireMileageNotDecreased(Bus bus) {
        requireMileageNotDecreased(bus, busDAO.findById(bus.getId())
                .orElseThrow(() -> new BusinessRuleException("Автобус не знайдено."))
        );
    }

    /**
     * Перевіряє, що пробіг не менший за збережений.
     * @param bus автобус із новими даними
     * @param existing збережений автобус
     * @throws ValidationException якщо новий пробіг менший за збережений
     */
    private static void requireMileageNotDecreased(Bus bus, Bus existing) {
        if (bus.getMileage() < existing.getMileage()) {
            throw new ValidationException(
                    "Поточний пробіг не можна зменшувати: це порушить дані вже закритих подорожніх листів."
            );
        }
    }

    /**
     * Видаляє автобус.
     * @param id ідентифікатор автобуса
     */
    public void delete(int id) {
        busDAO.delete(id);
    }

    /**
     * Фіксує пробіг після закриття подорожнього листа.
     * Лише «Робочий» автобус, який досяг граничного пробігу, стає «Списаним»;
     * статус «У ремонті» під час закриття листа не змінюється.
     * @param busId автобус
     * @param mileage новий пробіг, км
     * @throws BusinessRuleException якщо автобус не знайдено
     */
    public void recordMileage(int busId, double mileage) {

        Bus bus = busDAO.findById(busId)
                .orElseThrow(() -> new BusinessRuleException("Автобус не знайдено."));

        boolean writeOff = bus.getStatus() == Bus.Status.ACTIVE && mileage >= Limits.MAX_MILEAGE_KM;

        busDAO.updateMileage(busId, mileage, writeOff ? Bus.Status.WRITTEN_OFF : bus.getStatus());
    }

    /**
     * Визначає статус при створенні чи редагуванні:
     * автобус списується при граничному пробігу, а списаний лишається списаним.
     * @param bus автобус із новими даними
     * @param existing збережений автобус або {@code null} під час створення
     * @return статус автобуса для збереження
     */
    private static Bus.Status statusAfterEdit(Bus bus, Bus existing) {
        boolean writtenOff = bus.getMileage() >= Limits.MAX_MILEAGE_KM
                || (existing != null && existing.getStatus() == Bus.Status.WRITTEN_OFF);

        return writtenOff ? Bus.Status.WRITTEN_OFF : bus.getStatus();
    }
}