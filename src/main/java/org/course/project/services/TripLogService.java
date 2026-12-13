package org.course.project.services;

import org.course.project.db.DatabaseManager;
import org.course.project.db.dao.BusDAO;
import org.course.project.db.dao.DriverDAO;
import org.course.project.db.dao.FuelDispenseDAO;
import org.course.project.db.dao.RouteDAO;
import org.course.project.db.dao.TripLogDAO;
import org.course.project.db.dao.WriteoffDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.ValidationException;
import org.course.project.models.AdjustmentCoefficient;
import org.course.project.models.Bus;
import org.course.project.models.Driver;
import org.course.project.models.Route;
import org.course.project.models.TripLog;
import org.course.project.util.FuelConsumptionCalculator;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Клас призначений для створення, редагування та закриття подорожніх листів.
 * Використовує показники пробігу, залишки палива, видачі й коригуючі коефіцієнти для розрахунку витрати.
 */
public class TripLogService {

    private static final double FUEL_BALANCE_TOLERANCE = 0.005;
    private static final double MIN_COEFFICIENTS_SUM = -100;

    private final DatabaseManager database;
    private final TripLogDAO tripLogDAO;
    private final BusDAO busDAO;
    private final BusService busService;
    private final DriverDAO driverDAO;
    private final RouteDAO routeDAO;
    private final FuelDispenseDAO dispenseDAO;
    private final WriteoffDAO writeoffDAO;
    private final FuelConsumptionCalculator calculator;

    /**
     * Створює сервіс подорожніх листів.
     * @param database менеджер бази даних
     * @param tripLogDAO DAO подорожніх листів
     * @param busDAO DAO автобусів
     * @param busService сервіс автобусів (оновлення пробігу з правилом списання)
     * @param driverDAO DAO водіїв
     * @param routeDAO DAO маршрутів
     * @param dispenseDAO DAO видач палива
     * @param writeoffDAO DAO актів списання (для перевірки закритого місяця)
     * @param calculator калькулятор витрати палива
     */
    public TripLogService(
            DatabaseManager database,
            TripLogDAO tripLogDAO,
            BusDAO busDAO,
            BusService busService,
            DriverDAO driverDAO,
            RouteDAO routeDAO,
            FuelDispenseDAO dispenseDAO,
            WriteoffDAO writeoffDAO,
            FuelConsumptionCalculator calculator
    ) {
        this.database = database;
        this.tripLogDAO = tripLogDAO;
        this.busDAO = busDAO;
        this.busService = busService;
        this.driverDAO = driverDAO;
        this.routeDAO = routeDAO;
        this.dispenseDAO = dispenseDAO;
        this.writeoffDAO = writeoffDAO;
        this.calculator = calculator;
    }

    /**
     * Повертає всі подорожні листи, найновіші першими.
     * @return усі подорожні листи, найновіші першими
     */
    public List<TripLog> findAll() {
        return tripLogDAO.findAll();
    }

    /**
     * Повертає відкриті подорожні листи.
     * @return відкриті подорожні листи
     */
    public List<TripLog> findOpen() {
        return tripLogDAO.findOpen();
    }

    /**
     * Шукає лист за ключем.
     * @param id ідентифікатор листа
     * @return лист або порожнє значення
     */
    public Optional<TripLog> findById(int id) {
        return tripLogDAO.findById(id);
    }

    /**
     * Перевіряє, чи є в автобуса відкритий подорожній лист («у рейсі»).
     * @param busId автобус
     * @return {@code true}, якщо відкритий лист є
     */
    public boolean hasOpenLog(int busId) {
        return tripLogDAO.hasOpenForBus(busId, 0);
    }

    /**
     * Повертає останній закритий лист автобуса: його кінцевий залишок палива — останній виміряний залишок у баку.
     * @param busId автобус
     * @param onOrBefore найпізніша допустима дата листа
     * @return останній закритий лист або порожнє значення
     */
    public Optional<TripLog> lastClosedLog(int busId, LocalDate onOrBefore) {
        return tripLogDAO.findLastClosedForBus(busId, onOrBefore);
    }

    /**
     * Створює відкритий подорожній лист. Якщо норму витрати не задано, береться норма моделі автобуса.
     * @param log новий лист
     * @throws BusinessRuleException якщо порушено бізнес-правила
     * @throws ValidationException якщо дані некоректні
     */
    public void create(TripLog log) {
        requireOpenMonth(log.getDate());

        log.useDefaultNormIfMissing(log.getBus().getModel().getStandardConsumption());

        validateOpenLog(log, 0);

        try {
            tripLogDAO.insert(log);
        } catch (RuntimeException e) {
            log.setId(0);
            throw e;
        }
    }

    /**
     * Змінює відкритий подорожній лист. Не можна змінити автобус на автобус з іншим паливом, поки під лист є видачі.
     * @param log змінений лист
     * @throws BusinessRuleException якщо порушено бізнес-правила
     * @throws ValidationException якщо дані некоректні
     */
    public void update(TripLog log) {
        TripLog old = requireOpen(log.getId());
        requireOpenMonth(old.getDate());
        requireOpenMonth(log.getDate());

        validateOpenLog(log, log.getId());

        Bus newBus = busDAO.findById(log.getBus().getId())
                .orElseThrow(() -> new BusinessRuleException("Автобус не знайдено."));

        boolean fuelChanged = old.getBus().getModel().getFuel().getId() != newBus.getModel().getFuel().getId();

        if (fuelChanged && !dispenseDAO.findByTripLog(log.getId()).isEmpty()) {
            throw new BusinessRuleException(
                    "Не можна змінити автобус на автобус з іншим паливом, поки під лист є видачі палива."
            );
        }
        tripLogDAO.update(log);
    }

    /**
     * Видаляє відкритий подорожній лист без видач палива.
     * @param id лист
     * @throws BusinessRuleException якщо лист закритий, місяць закрито актом або є видачі
     */
    public void delete(int id) {
        TripLog old = requireOpen(id);
        requireOpenMonth(old.getDate());
        if (!dispenseDAO.findByTripLog(id).isEmpty()) {
            throw new BusinessRuleException("Спершу видаліть видачі палива цього подорожнього листа.");
        }
        tripLogDAO.delete(id);
    }

    /**
     * Закриває подорожній лист, оновлює пробіг автобуса та розраховує витрати палива.
     * @param id ідентифікатор подорожнього листа
     * @param returnTime час повернення автобуса
     * @param odoEnd кінцевий показник одометра
     * @param fuelEnd кінцевий залишок палива
     * @param tripsDone кількість виконаних рейсів
     * @return результати розрахунку витрат палива
     * @throws ValidationException якщо введені дані некоректні
     * @throws BusinessRuleException якщо порушено бізнес-правила
     */
    public FuelConsumptionCalculator.Consumption close(
            int id,
            LocalTime returnTime,
            double odoEnd,
            double fuelEnd,
            int tripsDone
    ) {
        TripLog log = requireOpen(id);
        requireOpenMonth(log.getDate());

        validateCloseFields(log, returnTime, odoEnd, fuelEnd, tripsDone);

        double dispensed = dispenseDAO.sumByTripLog(id);

        validateFuelBalance(log, dispensed, fuelEnd);
        validateBusMileage(log, odoEnd);

        log.useDefaultNormIfMissing(log.getBus().getModel().getStandardConsumption());
        log.close(returnTime, odoEnd, fuelEnd, tripsDone);

        database.inTransaction(() -> {
            tripLogDAO.update(log);
            busService.recordMileage(log.getBus().getId(), odoEnd);
        });

        return calculator.calculateClosed(log, dispensed);
    }

    /**
     * Перевіряє коректність даних при закритті подорожнього листа.
     * @param log подорожній лист
     * @param returnTime час повернення
     * @param odoEnd кінцевий показник одометра
     * @param fuelEnd кінцевий залишок палива
     * @param tripsDone кількість виконаних рейсів
     * @throws ValidationException якщо дані некоректні
     */
    private void validateCloseFields(
            TripLog log,
            LocalTime returnTime,
            double odoEnd,
            double fuelEnd,
            int tripsDone
    ) {
        InputValidator.requireNotNull(returnTime, "Час повернення");
        InputValidator.requireNonNegative(fuelEnd, "Залишок палива в кінці");
        InputValidator.requireNonNegative(tripsDone, "Виконані рейси");

        double capacity = log.getBus().getModel().getTankCapacity();
        String unit = log.getBus().getModel().getFuel().getUnit().getLabel();

        InputValidator.requireAtMost(log.getFuelStart(), capacity, "Пальне на початок", unit);

        if (log.getFuelEnd() != null) {
            InputValidator.requireAtMost(log.getFuelEnd(), capacity, "Пальне на кінець", unit);
        }

        if (tripsDone > Limits.MAX_PLANNED_TRIPS) {
            throw new ValidationException(
                    "Кількість виконаних рейсів не може перевищувати " + Limits.MAX_PLANNED_TRIPS + "."
            );
        }

        InputValidator.requireAtMost(odoEnd, Limits.MAX_MILEAGE_KM, "Одометр в кінці", "км");

        if (odoEnd < log.getOdoStart()) {
            throw new ValidationException("Одометр в кінці не може бути меншим за одометр на початку.");
        }

        if (fuelEnd > capacity) {
            throw new ValidationException(String.format(
                    "Залишок палива в кінці перевищує місткість баку (%.1f).",
                    capacity)
            );
        }
    }

    /**
     * Перевіряє допустимість кінцевого залишку палива.
     * @param log подорожній лист
     * @param dispensed кількість виданого палива
     * @param fuelEnd кінцевий залишок палива
     * @throws BusinessRuleException якщо порушено баланс палива
     */
    private void validateFuelBalance(TripLog log, double dispensed, double fuelEnd) {
        if (log.getFuelStart() + dispensed - fuelEnd < -FUEL_BALANCE_TOLERANCE) {
            throw new BusinessRuleException(
                    "Залишок палива в кінці більший за суму початкового залишку "
                            + "й виданого палива. Перевірте видачі та введені значення."
            );
        }
    }

    /**
     * Перевіряє відповідність кінцевого показника одометра поточному пробігу автобуса.
     * @param log подорожній лист
     * @param odoEnd кінцевий показник одометра
     * @throws ValidationException якщо показник одометра менший за поточний пробіг автобуса
     */
    private void validateBusMileage(TripLog log, double odoEnd) {
        double mileage = log.getBus().getMileage();

        if (odoEnd < mileage) {
            throw new ValidationException(String.format(
                    "Одометр в кінці (%.1f) не може бути меншим " + "за поточний пробіг автобуса (%.1f км).",
                    odoEnd,
                    mileage
            ));
        }
    }

    /**
     * Перевіряє, що місяць дати не закрито актом списання.
     * @param date дата операції
     * @throws BusinessRuleException якщо місяць закрито актом списання
     */
    private void requireOpenMonth(LocalDate date) {
        if (writeoffDAO.existsForMonth(date.getYear(), date.getMonthValue())) {
            throw new BusinessRuleException(String.format(
                    "Місяць %02d.%d закрито актом списання: подорожні листи цього місяця не змінюються.",
                    date.getMonthValue(),
                    date.getYear()
            ));
        }
    }

    /**
     * Повертає лист і перевіряє, що він відкритий.
     * @param id ідентифікатор подорожнього листа
     * @return знайдений відкритий подорожній лист
     * @throws BusinessRuleException якщо лист не знайдено або він закритий
     */
    private TripLog requireOpen(int id) {
        TripLog log = tripLogDAO.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Подорожній лист не знайдено."));
        if (log.getStatus() != TripLog.Status.OPEN) {
            throw new BusinessRuleException("Закритий подорожній лист не редагується.");
        }
        return log;
    }

    /**
     * Перевіряє дані та бізнес-умови створення або редагування відкритого подорожнього листа.
     * @param log подорожній лист дані для перевірки
     * @param excludeId ідентифікатор листа виключається з перевірки відкритих записів
     * @throws ValidationException якщо дані листа некоректні
     * @throws BusinessRuleException якщо порушено бізнес-правила
     */
    private void validateOpenLog(TripLog log, int excludeId) {
        InputValidator.requireNotNull(log, "Подорожній лист");

        validateBasicFields(log);

        if (tripLogDAO.hasLaterLogForBus(log.getBus().getId(), log.getDate(), excludeId)) {
            throw new BusinessRuleException(
                    "Для автобуса " + log.getBus().getPlate() + " уже існує подорожній лист із пізнішою датою."
            );
        }

        Bus bus = validateBus(log);
        Driver driver = validateDriver(log);

        validateRoute(log);
        validateNoOtherOpenLogs(bus, driver, excludeId);
        validateCoefficients(log);
    }

    /**
     * Перевіряє обов'язкові поля та дату подорожнього листа.
     * @param log подорожній лист
     * @throws ValidationException якщо обов'язкові поля або дата некоректні
     */
    private void validateBasicFields(TripLog log) {
        InputValidator.requireNotNull(log.getDate(), "Дата");
        InputValidator.requireNotNull(log.getBus(), "Автобус");
        InputValidator.requireNotNull(log.getDriver(), "Водій");
        InputValidator.requireNotNull(log.getRoute(), "Маршрут");
        InputValidator.requireNotNull(log.getDepartureTime(), "Час виїзду");
        InputValidator.requireNotInFuture(log.getDate(), "Дата");
        InputValidator.requireNotBeforeMinDate(log.getDate(), "Дата");
    }

    /**
     * Перевіряє автобус, його модель, вид палива, статус, пробіг і початковий залишок.
     * @param log подорожній лист
     * @return актуальні дані автобуса з бази даних
     * @throws BusinessRuleException якщо автобус не знайдено або він не може виїхати на лінію
     * @throws ValidationException якщо пробіг або залишок палива некоректні
     */
    private Bus validateBus(TripLog log) {
        Bus bus = busDAO.findById(log.getBus().getId())
                .orElseThrow(() -> new BusinessRuleException("Автобус не знайдено."));

        if (bus.getStatus() != Bus.Status.ACTIVE) {
            throw new BusinessRuleException(
                    "Автобус " + bus.getPlate() + " має статус «" + bus.getStatus() + "» і не може виїхати на лінію."
            );
        }

        InputValidator.requireNotNull(bus.getModel(), "Модель автобуса");
        InputValidator.requireNotNull(bus.getModel().getFuel(), "Паливо автобуса");

        double capacity = bus.getModel().getTankCapacity();
        String unit = bus.getModel().getFuel().getUnit().getLabel();

        InputValidator.requireAtMost(
                log.getOdoStart(),
                Limits.MAX_MILEAGE_KM,
                "Одометр на початку",
                "км"
        );
        InputValidator.requireNonNegative(log.getOdoStart(), "Одометр на початку");
        InputValidator.requireNonNegative(log.getFuelStart(), "Залишок палива на початку");
        InputValidator.requireAtMost(log.getFuelStart(), capacity, "Пальне на початок", unit);

        if (log.getFuelEnd() != null) {
            InputValidator.requireAtMost(log.getFuelEnd(), capacity, "Пальне на кінець", unit);
        }

        if (log.getOdoStart() < bus.getMileage()) {
            throw new ValidationException(String.format(
                    "Одометр на початку не може бути меншим за поточний пробіг автобуса (%.1f км).",
                    bus.getMileage()
            ));
        }

        return bus;
    }

    /**
     * Перевіряє, чи водій працює або ж чи прийнято його на роботу на момент створення листа.
     * @param log подорожній лист
     * @return актуальні дані водія з бази даних
     * @throws BusinessRuleException якщо водія не знайдено або він не працює
     * @throws ValidationException якщо дата листа передує даті прийняття водія на роботу
     */
    private Driver validateDriver(TripLog log) {
        Driver driver = driverDAO.findById(log.getDriver().getId())
                .orElseThrow(() -> new BusinessRuleException("Водія не знайдено."));
        if (!driver.isActive()) {
            throw new BusinessRuleException("Водій «" + driver.getFullName() + "» не працює.");
        }
        if (log.getDate().isBefore(driver.getHireDate())) {
            throw new ValidationException(
                    "Дата подорожнього листа не може передувати даті прийняття водія на роботу ("
                            + InputValidator.formatDate(driver.getHireDate()) + ")."
            );
        }
        return driver;
    }

    /**
     * Перевіряє наявність та активність маршруту.
     * @param log подорожній лист
     * @throws BusinessRuleException якщо маршрут не знайдено або він не діє
     */
    private void validateRoute(TripLog log) {
        Route route = routeDAO.findById(log.getRoute().getId())
                .orElseThrow(() -> new BusinessRuleException("Маршрут не знайдено."));
        if (!route.isActive()) {
            throw new BusinessRuleException("Маршрут «" + route.getNumber() + "» не діє.");
        }
    }

    /**
     * Перевіряє відсутність інших відкритих листів для автобуса та водія.
     * @param bus автобус
     * @param driver водій
     * @param excludeId ідентифікатор поточного листа, який не враховується
     * @throws BusinessRuleException якщо автобус або водій уже має відкритий лист
     */
    private void validateNoOtherOpenLogs(Bus bus, Driver driver, int excludeId) {
        if (tripLogDAO.hasOpenForBus(bus.getId(), excludeId)) {
            throw new BusinessRuleException(
                    "Для автобуса " + bus.getPlate() + " уже є відкритий подорожній лист."
            );
        }
        if (tripLogDAO.hasOpenForDriver(driver.getId(), excludeId)) {
            throw new BusinessRuleException(
                    "Для водія «" + driver.getFullName() + "» уже є відкритий подорожній лист."
            );
        }
    }

    /**
     * Перевіряє чинність коригуючих коефіцієнтів та їхню суму.
     * @param log подорожній лист
     * @throws BusinessRuleException якщо коефіцієнт не діє або сума робить норму недопустимою
     */
    private void validateCoefficients(TripLog log) {
        for (AdjustmentCoefficient coefficient : log.getCoefficients()) {
            if (!coefficient.isValidOn(log.getDate())) {
                throw new BusinessRuleException("Коефіцієнт «" + coefficient.getName() + "» не діє на дату листа.");
            }
        }
        double sum = log.currentCoefficientsSum();
        if (sum <= MIN_COEFFICIENTS_SUM) {
            throw new BusinessRuleException(String.format(
                    "Сума коригуючих коефіцієнтів (%.2f%%) має бути більшою за -100%%, "
                            + "інакше норма витрати стає нульовою або від'ємною.",
                    sum
            ));
        }
    }

    /**
     * Повертає фактичні витрати за видами палива за період.
     * @param from початок періоду включно
     * @param to кінець періоду включно
     * @return підсумки витрат за видом палива
     */
    public List<TripLog.ConsumptionSummary> summarizeConsumptionByFuel(LocalDate from, LocalDate to) {
        return tripLogDAO.summarizeConsumptionByFuel(from, to);
    }
}