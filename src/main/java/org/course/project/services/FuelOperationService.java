package org.course.project.services;

import org.course.project.db.DatabaseManager;
import org.course.project.db.dao.FuelDeliveryDAO;
import org.course.project.db.dao.FuelDispenseDAO;
import org.course.project.db.dao.FuelTankDAO;
import org.course.project.db.dao.SupplyContractDAO;
import org.course.project.db.dao.TankInventoryDAO;
import org.course.project.db.dao.TripLogDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.ValidationException;
import org.course.project.models.FuelDelivery;
import org.course.project.models.FuelDispense;
import org.course.project.models.FuelTank;
import org.course.project.models.FuelType;
import org.course.project.models.SupplyContract;
import org.course.project.models.TripLog;
import org.course.project.util.InputValidator;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Клас призначений для керування операціями надходження та видачі палива, перевірки договорів постачання,
 * подорожніх листів і допустимих залишків резервуарів.
 */
public class FuelOperationService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final DatabaseManager database;
    private final FuelTankDAO tankDao;
    private final FuelDeliveryDAO deliveryDao;
    private final FuelDispenseDAO dispenseDao;
    private final TankInventoryDAO inventoryDao;
    private final TripLogDAO tripLogDao;
    private final SupplyContractDAO contractDao;
    private final TankBalanceService balanceService;

    /**
     * Створює сервіс руху палива.
     * @param database менеджер бази даних
     * @param tankDao DAO резервуарів
     * @param deliveryDao DAO надходжень
     * @param dispenseDao DAO видач
     * @param inventoryDao DAO інвентаризацій
     * @param tripLogDao DAO подорожніх листів
     * @param contractDao DAO договорів
     * @param balanceService сервіс облікових залишків
     */
    public FuelOperationService(
            DatabaseManager database,
            FuelTankDAO tankDao,
            FuelDeliveryDAO deliveryDao,
            FuelDispenseDAO dispenseDao,
            TankInventoryDAO inventoryDao,
            TripLogDAO tripLogDao,
            SupplyContractDAO contractDao,
            TankBalanceService balanceService
    ) {
        this.database = database;
        this.tankDao = tankDao;
        this.deliveryDao = deliveryDao;
        this.dispenseDao = dispenseDao;
        this.inventoryDao = inventoryDao;
        this.tripLogDao = tripLogDao;
        this.contractDao = contractDao;
        this.balanceService = balanceService;
    }

    /**
     * Повертає всі надходження, найновіші першими.
     * @return усі надходження, найновіші першими
     */
    public List<FuelDelivery> findDeliveries() {
        return deliveryDao.findAll();
    }

    /**
     * Повертає всі видачі, найновіші першими.
     * @return усі видачі, найновіші першими
     */
    public List<FuelDispense> findDispenses() {
        return dispenseDao.findAll();
    }

    /**
     * Реєструє надходження: перевіряє дані, договір і період, фіксує ціну договору та перевіряє залишок.
     * @param delivery нове надходження
     * @throws BusinessRuleException якщо порушено бізнес-правила
     * @throws ValidationException якщо дані некоректні
     */
    public void addDelivery(FuelDelivery delivery) {
        validateDelivery(delivery);

        int tankId = delivery.getTank().getId();
        requireAvailableTank(tankId, delivery.getReceivedAt().toLocalDate());

        SupplyContract contract = checkedContract(delivery);
        delivery.bindContract(contract, contract.getPrice());

        try {
            database.inTransaction(() -> {
                requireChronologicalOrder(tankId, delivery.getReceivedAt());
                deliveryDao.insert(delivery);
                verifyBalance(tankId);
            });
        } catch (RuntimeException e) {
            delivery.setId(0);
            throw e;
        }
    }

    /**
     * Змінює надходження. Якщо договір не змінився, зберігається ціна, що зафіксована на момент надходження.
     * @param delivery змінене надходження
     * @throws BusinessRuleException якщо порушено бізнес-правила
     * @throws ValidationException якщо дані некоректні
     */
    public void updateDelivery(FuelDelivery delivery) {
        validateDelivery(delivery);

        FuelDelivery old = deliveryDao.findById(delivery.getId())
                .orElseThrow(() -> new BusinessRuleException("Надходження не знайдено."));
        requireOpenPeriod(old.getTank().getId(), old.getReceivedAt().toLocalDate());

        int newTankId = delivery.getTank().getId();
        requireAvailableTank(newTankId, delivery.getReceivedAt().toLocalDate());

        SupplyContract contract = checkedContract(delivery);
        delivery.bindContract(
                contract,
                old.getContract().getId() == contract.getId() ? old.getUnitPrice() : contract.getPrice()
        );

        database.inTransaction(() -> {
            deliveryDao.update(delivery);
            requireChronologicalOrder(newTankId, delivery.getReceivedAt());
            verifyAffectedBalances(old.getTank().getId(), newTankId);
        });
    }

    /**
     * Видаляє надходження, якщо залишок резервуара після цього лишається допустимим.
     * @param deliveryId надходження
     * @throws BusinessRuleException якщо порушено бізнес-правила
     */
    public void deleteDelivery(int deliveryId) {
        FuelDelivery old = deliveryDao.findById(deliveryId)
                .orElseThrow(() -> new BusinessRuleException("Надходження не знайдено."));

        int tankId = old.getTank().getId();
        requireOpenPeriod(tankId, old.getReceivedAt().toLocalDate());

        database.inTransaction(() -> {
            deliveryDao.delete(deliveryId);
            verifyBalance(tankId);
        });
    }

    /**
     * Реєструє видачу палива під відкритий подорожній лист.
     * @param dispense нова видача
     * @throws BusinessRuleException якщо порушено бізнес-правила
     * @throws ValidationException якщо дані некоректні
     */
    public void addDispense(FuelDispense dispense) {
        validateDispense(dispense);

        int tankId = dispense.getTank().getId();
        requireAvailableTank(tankId, dispense.getIssuedAt().toLocalDate());
        requireOpenTripLogWithSameFuel(dispense.getTripLogId(), tankId);

        try {
            database.inTransaction(() -> {
                requireChronologicalOrder(tankId, dispense.getIssuedAt());
                dispenseDao.insert(dispense);
                verifyBalance(tankId);
            });
        } catch (RuntimeException e) {
            dispense.setId(0);
            throw e;
        }
    }

    /**
     * Змінює видачу палива.
     * @param dispense змінена видача
     * @throws BusinessRuleException якщо порушено бізнес-правила
     * @throws ValidationException якщо дані некоректні
     */
    public void updateDispense(FuelDispense dispense) {
        validateDispense(dispense);

        FuelDispense old = dispenseDao.findById(dispense.getId())
                .orElseThrow(() -> new BusinessRuleException("Видачу не знайдено."));
        requireOpenPeriod(old.getTank().getId(), old.getIssuedAt().toLocalDate());
        requireOpenTripLog(old.getTripLogId());

        int newTankId = dispense.getTank().getId();
        requireAvailableTank(newTankId, dispense.getIssuedAt().toLocalDate());
        requireOpenTripLogWithSameFuel(dispense.getTripLogId(), newTankId);

        database.inTransaction(() -> {
            dispenseDao.update(dispense);
            requireChronologicalOrder(newTankId, dispense.getIssuedAt());
            verifyAffectedBalances(old.getTank().getId(), newTankId);
        });
    }

    /**
     * Видаляє видачу палива.
     * @param dispenseId видача
     * @throws BusinessRuleException якщо порушено бізнес-правила
     */
    public void deleteDispense(int dispenseId) {
        FuelDispense old = dispenseDao.findById(dispenseId)
                .orElseThrow(() -> new BusinessRuleException("Видачу не знайдено."));

        int tankId = old.getTank().getId();
        requireOpenPeriod(tankId, old.getIssuedAt().toLocalDate());
        requireOpenTripLog(old.getTripLogId());

        database.inTransaction(() -> {
            dispenseDao.delete(dispenseId);
            verifyBalance(tankId);
        });
    }

    /**
     * Повертає подорожній лист і перевіряє, що він відкритий.
     * @param tripLogId ідентифікатор подорожнього листа
     * @return знайдений відкритий подорожній лист
     * @throws BusinessRuleException якщо лист не знайдено або він закритий
     */
    private TripLog requireOpenTripLog(int tripLogId) {
        TripLog log = tripLogDao.findById(tripLogId)
                .orElseThrow(() -> new BusinessRuleException("Подорожній лист не знайдено."));
        if (log.getStatus() != TripLog.Status.OPEN) {
            throw new BusinessRuleException("Видачі палива можна змінювати лише під відкритий подорожній лист.");
        }
        return log;
    }

    /**
     * Перевіряє, що лист відкритий і паливо резервуара збігається з паливом автобуса.
     * @param tripLogId ідентифікатор подорожнього листа
     * @param tankId ідентифікатор резервуара
     * @throws BusinessRuleException якщо лист недоступний для видачі, резервуар відсутній або види палива різні
     */
    private void requireOpenTripLogWithSameFuel(int tripLogId, int tankId) {
        TripLog log = requireOpenTripLog(tripLogId);
        FuelTank tank = requireTank(tankId);
        FuelType busFuel = log.getBus().getModel().getFuel();

        if (tank.getFuel().getId() != busFuel.getId()) {
            throw new BusinessRuleException(String.format(
                    "Паливо резервуара «%s» (%s) не збігається з паливом автобуса %s (%s).",
                    tank.getName(),
                    tank.getFuel().getName(),
                    log.getBus().getPlate(),
                    busFuel.getName()
            ));
        }
    }

    /**
     * Перевіряє спільні характеристики операції з паливом.
     * @param tank резервуар
     * @param dateTime дата й час операції
     * @param quantity кількість палива
     * @param operationName назва операції в родовому відмінку
     * @throws ValidationException якщо дані некоректні
     */
    private void validateOperation(FuelTank tank, LocalDateTime dateTime, double quantity, String operationName) {
        InputValidator.requireNotNull(tank, "Резервуар");

        String dateTimeLabel = "Дата й час " + operationName;
        InputValidator.requireNotNull(dateTime, dateTimeLabel);

        InputValidator.requirePositive(quantity, "Кількість");

        LocalDate date = dateTime.toLocalDate();
        InputValidator.requireNotInFuture(date, dateTimeLabel);
        InputValidator.requireNotBeforeMinDate(date, "Дата " + operationName);
    }

    /**
     * Перевіряє коректність даних надходження палива.
     * @param delivery надходження палива
     * @throws ValidationException якщо дані некоректні
     * @throws BusinessRuleException якщо резервуар не знайдено
     */
    private void validateDelivery(FuelDelivery delivery) {

        InputValidator.requireNotBlank(delivery.getInvoiceNumber(), "Номер накладної");
        InputValidator.requireNotNull(delivery.getContract(), "Договір постачання");
        InputValidator.requireNotNull(delivery.getTank(), "Резервуар");
        InputValidator.requireNotNull(delivery.getInvoiceDate(), "Дата накладної");

        validateOperation(
                delivery.getTank(),
                delivery.getReceivedAt(),
                delivery.getQuantity(),
                "надходження"
        );
        InputValidator.requireNotBeforeMinDate(delivery.getInvoiceDate(), "Дата накладної");

        FuelTank tank = requireTank(delivery.getTank().getId());
        FuelType.Unit unit = tank.getFuel().getUnit();
        InputValidator.requireAtMost(
                delivery.getQuantity(),
                unit.getMaxDeliveryQuantity(),
                "Кількість палива",
                unit.getLabel()
        );

        if (delivery.getInvoiceDate().isAfter(delivery.getReceivedAt().toLocalDate())) {
            throw new ValidationException("Дата накладної не може бути пізнішою за дату надходження.");
        }
    }

    /**
     * Перевіряє, що договір існує, діє на дату надходження і стосується палива резервуара.
     * @param d надходження, для якого перевіряється договір
     * @return актуальний запис договору з бази (а не копія з форми)
     * @throws BusinessRuleException якщо договір чи резервуар відсутній,
     * паливо різне або договір не діє на дату надходження
     */
    private SupplyContract checkedContract(FuelDelivery d) {
        SupplyContract contract = contractDao.findById(d.getContract().getId())
                .orElseThrow(() -> new BusinessRuleException("Договір постачання не знайдено."));

        FuelTank tank = requireTank(d.getTank().getId());

        if (contract.getFuel().getId() != tank.getFuel().getId()) {
            throw new BusinessRuleException(String.format(
                    "Договір №%s стосується палива «%s», а в резервуар «%s» надходить «%s».",
                    contract.getNumber(),
                    contract.getFuel().getName(),
                    tank.getName(),
                    tank.getFuel().getName()
            ));
        }

        LocalDate day = d.getReceivedAt().toLocalDate();

        if (!contract.isValidOn(day)) {
            throw new BusinessRuleException(String.format(
                    "Договір №%s не діє на дату надходження %s.",
                    contract.getNumber(),
                    day.format(DATE_FORMAT)
            ));
        }
        return contract;
    }

    /**
     * Перевіряє коректність даних видачі палива.
     * @param dispense видача палива
     * @throws ValidationException якщо дані некоректні
     * @throws BusinessRuleException якщо резервуар не знайдено
     */
    private void validateDispense(FuelDispense dispense) {
        if (dispense.getTripLogId() <= 0) {
            throw new ValidationException("Оберіть подорожній лист, під який видається паливо.");
        }

        validateOperation(dispense.getTank(), dispense.getIssuedAt(), dispense.getQuantity(), "видачі");

        FuelTank tank = requireTank(dispense.getTank().getId());
        FuelType.Unit unit = tank.getFuel().getUnit();
        InputValidator.requireAtMost(
                dispense.getQuantity(),
                unit.getMaxDispenseQuantity(),
                "Кількість палива",
                unit.getLabel()
        );
    }

    /**
     * Повертає резервуар палива за його ідентифікатором.
     * @param tankId ідентифікатор резервуара палива
     * @return знайдений резервуар палива
     * @throws BusinessRuleException якщо резервуар палива не знайдено
     */
    private FuelTank requireTank(int tankId) {
        return tankDao.findById(tankId)
                .orElseThrow(() -> new BusinessRuleException("Резервуар не знайдено."));
    }

    /**
     * Перевіряє хронологічну послідовність операцій руху палива.
     * @param tankId ідентифікатор резервуара
     * @param dateTime дата й час операції
     * @throws BusinessRuleException якщо існує пізніша операція
     */
    private void requireChronologicalOrder(int tankId, LocalDateTime dateTime) {
        if (tankDao.hasLaterOperation(tankId, dateTime)) {
            throw new BusinessRuleException(
                    "Для цього резервуара вже існує пізніше "
                            + "надходження або видача палива."
            );
        }
    }

    /**
     * Перевіряє, що резервуар існує і використовується.
     * @param tankId ідентифікатор резервуара
     * @throws BusinessRuleException якщо резервуар палива не знайдено або він неактивний
     */
    private void requireActiveTank(int tankId) {
        FuelTank tank = requireTank(tankId);
        if (!tank.isActive()) {
            throw new BusinessRuleException("Резервуар «" + tank.getName() + "» не використовується.");
        }
    }

    /**
     * Перевіряє доступність резервуара палива для проведення операції з паливом на вказану дату.
     * @param tankId ідентифікатор резервуара палива
     * @param date дата операції
     * @throws BusinessRuleException якщо резервуар палива неактивний або період закрито інвентаризацією
     */
    private void requireAvailableTank(int tankId, LocalDate date) {
        requireActiveTank(tankId);
        requireOpenPeriod(tankId, date);
    }

    /**
     * Перевіряє, що дата операції пізніша за останню інвентаризацію резервуара палива.
     * @param tankId ідентифікатор резервуара палива
     * @param date дата операції
     * @throws BusinessRuleException якщо дата операції припадає на день останньої інвентаризації або раніше
     */
    private void requireOpenPeriod(int tankId, LocalDate date) {
        inventoryDao.findLatest(tankId).ifPresent(inv -> {
            if (!date.isAfter(inv.getInventoryDate())) {
                throw new BusinessRuleException(
                        "Період до "
                                + inv.getInventoryDate().format(DATE_FORMAT)
                                + " закрито інвентаризацією резервуара. Операції з такою датою неможливі."
                );
            }
        });
    }

    /**
     * Перевіряє, що поточний залишок резервуара палива в межах від нуля до місткості.
     * @param tankId ідентифікатор резервуара палива
     * @throws BusinessRuleException якщо резервуар палива відсутній
     * або залишок виходить за межі від нуля до його місткості
     */
    private void verifyBalance(int tankId) {
        FuelTank tank = requireTank(tankId);
        double balance = balanceService.currentBalance(tankId);
        if (balance < 0 || balance > tank.getCapacity()) {
            throw new BusinessRuleException(String.format(
                    "Операція неможлива: залишок резервуара «%s» становитиме %.2f, допустимо від 0 до %.2f.",
                    tank.getName(),
                    balance,
                    tank.getCapacity()
            ));
        }
    }

    /**
     * Перевіряє залишки резервуарів палива після зміни операції.
     * @param oldTankId ідентифікатор попереднього резервуара палива
     * @param newTankId ідентифікатор нового резервуара палива
     * @throws BusinessRuleException якщо залишок недопустимий
     */
    private void verifyAffectedBalances(int oldTankId, int newTankId) {
        verifyBalance(oldTankId);

        if (oldTankId != newTankId) {
            verifyBalance(newTankId);
        }
    }
}