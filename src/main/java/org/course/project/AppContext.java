package org.course.project;

import org.course.project.db.DatabaseManager;
import org.course.project.db.dao.AdjustmentCoefficientDAO;
import org.course.project.db.dao.BusDAO;
import org.course.project.db.dao.BusModelDAO;
import org.course.project.db.dao.DriverDAO;
import org.course.project.db.dao.FuelDeliveryDAO;
import org.course.project.db.dao.FuelDispenseDAO;
import org.course.project.db.dao.FuelSupplierDAO;
import org.course.project.db.dao.FuelTankDAO;
import org.course.project.db.dao.FuelTypeDAO;
import org.course.project.db.dao.OverspendReportDAO;
import org.course.project.db.dao.RouteDAO;
import org.course.project.db.dao.SupplyContractDAO;
import org.course.project.db.dao.TankInventoryDAO;
import org.course.project.db.dao.TripLogDAO;
import org.course.project.db.dao.WriteoffDAO;
import org.course.project.models.AdjustmentCoefficient;
import org.course.project.models.BusModel;
import org.course.project.models.Driver;
import org.course.project.models.FuelSupplier;
import org.course.project.models.FuelType;
import org.course.project.models.Route;
import org.course.project.services.ActService;
import org.course.project.services.AppSettings;
import org.course.project.services.BusService;
import org.course.project.services.CrudService;
import org.course.project.util.FuelConsumptionCalculator;
import org.course.project.services.FuelOperationService;
import org.course.project.services.FuelTankService;
import org.course.project.services.SupplyContractService;
import org.course.project.services.TankBalanceService;
import org.course.project.services.TankInventoryService;
import org.course.project.services.TripLogService;

import java.nio.file.Path;

/**
 * Клас призначений для створення спільних сервісів застосунку та надання доступу до них.
 * Використовує один менеджер бази даних для всіх DAO.
 */
public class AppContext {

    private static final Path SETTINGS_FILE = Path.of("settings.properties");

    private final DatabaseManager database = new DatabaseManager();
    private final AppSettings settings = new AppSettings(SETTINGS_FILE);

    private final CrudService<FuelType> fuelTypes;
    private final CrudService<FuelSupplier> suppliers;
    private final CrudService<Route> routes;
    private final CrudService<AdjustmentCoefficient> coefficients;
    private final CrudService<Driver> drivers;
    private final CrudService<BusModel> busModels;

    private final BusService buses;
    private final SupplyContractService contracts;
    private final TankBalanceService tankBalances;
    private final FuelTankService tanks;
    private final TankInventoryService tankInventories;
    private final FuelOperationService fuelOperations;
    private final TripLogService tripLogs;
    private final ActService acts;

    /**
     * Створює контекст застосунку та ініціалізує залежності між DAO і сервісами.
     */
    public AppContext() {
        FuelConsumptionCalculator calculator = new FuelConsumptionCalculator();

        FuelTypeDAO fuelTypeDAO = new FuelTypeDAO(database);
        FuelSupplierDAO supplierDAO = new FuelSupplierDAO(database);
        SupplyContractDAO contractDAO = new SupplyContractDAO(database);
        RouteDAO routeDAO = new RouteDAO(database);
        AdjustmentCoefficientDAO coefficientDAO = new AdjustmentCoefficientDAO(database);
        FuelTankDAO tankDAO = new FuelTankDAO(database);
        BusModelDAO busModelDAO = new BusModelDAO(database);
        BusDAO busDAO = new BusDAO(database);
        DriverDAO driverDAO = new DriverDAO(database);
        FuelDeliveryDAO deliveryDAO = new FuelDeliveryDAO(database);
        FuelDispenseDAO dispenseDAO = new FuelDispenseDAO(database);
        TankInventoryDAO inventoryDAO = new TankInventoryDAO(database);
        TripLogDAO tripLogDAO = new TripLogDAO(database);
        WriteoffDAO writeoffDAO = new WriteoffDAO(database);
        OverspendReportDAO overspendDAO = new OverspendReportDAO(database);

        fuelTypes = CrudService.of(fuelTypeDAO);
        suppliers = new CrudService<>(supplierDAO, _ -> { }, supplierDAO::findActive);
        routes = CrudService.of(routeDAO);
        coefficients = CrudService.of(coefficientDAO);
        drivers = CrudService.of(driverDAO);
        busModels = new CrudService<>(busModelDAO, BusService::validateModel, null);
        buses = new BusService(busDAO);
        contracts = new SupplyContractService(contractDAO);
        tankBalances = new TankBalanceService(tankDAO, deliveryDAO, dispenseDAO, inventoryDAO);
        tanks = new FuelTankService(tankDAO, tankBalances);
        tankInventories = new TankInventoryService(database, tankDAO, inventoryDAO, tankBalances);
        fuelOperations = new FuelOperationService(
                database,
                tankDAO,
                deliveryDAO,
                dispenseDAO,
                inventoryDAO,
                tripLogDAO,
                contractDAO,
                tankBalances
        );
        tripLogs = new TripLogService(
                database,
                tripLogDAO,
                busDAO,
                buses,
                driverDAO,
                routeDAO,
                dispenseDAO,
                writeoffDAO,
                calculator
        );
        acts = new ActService(
                database,
                tripLogDAO,
                dispenseDAO,
                contractDAO,
                writeoffDAO,
                overspendDAO,
                calculator
        );
    }

    /**
     * Повертає менеджер бази даних.
     * @return менеджер бази даних
     */
    public DatabaseManager getDatabase() {
        return database;
    }

    /**
     * Повертає налаштування застосунку.
     * @return налаштування застосунку
     */
    public AppSettings getSettings() {
        return settings;
    }

    /**
     * Повертає сервіс видів палива.
     * @return сервіс видів палива
     */
    public CrudService<FuelType> getFuelTypes() {
        return fuelTypes;
    }

    /**
     * Повертає сервіс постачальників.
     * @return сервіс постачальників
     */
    public CrudService<FuelSupplier> getSuppliers() {
        return suppliers;
    }

    /**
     * Повертає сервіс маршрутів.
     * @return сервіс маршрутів
     */
    public CrudService<Route> getRoutes() {
        return routes;
    }

    /**
     * Повертає сервіс коригуючих коефіцієнтів.
     * @return сервіс коригуючих коефіцієнтів
     */
    public CrudService<AdjustmentCoefficient> getCoefficients() {
        return coefficients;
    }

    /**
     * Повертає сервіс водіїв.
     * @return сервіс водіїв
     */
    public CrudService<Driver> getDrivers() {
        return drivers;
    }

    /**
     * Повертає сервіс моделей автобусів.
     * @return сервіс моделей автобусів
     */
    public CrudService<BusModel> getBusModels() {
        return busModels;
    }

    /**
     * Повертає сервіс автобусів.
     * @return сервіс автобусів
     */
    public BusService getBuses() {
        return buses;
    }

    /**
     * Повертає сервіс договорів на постачання.
     * @return сервіс договорів на постачання
     */
    public SupplyContractService getContracts() {
        return contracts;
    }

    /**
     * Повертає сервіс облікових залишків резервуарів палива.
     * @return сервіс облікових залишків резервуарів палива
     */
    public TankBalanceService getTankBalances() {
        return tankBalances;
    }

    /**
     * Повертає сервіс резервуарів палива.
     * @return сервіс резервуарів палива
     */
    public FuelTankService getTanks() {
        return tanks;
    }

    /**
     * Повертає сервіс інвентаризацій резервуарів палива.
     * @return сервіс інвентаризацій резервуарів палива
     */
    public TankInventoryService getTankInventories() {
        return tankInventories;
    }

    /**
     * Повертає сервіс руху палива (надходження й видачі).
     * @return сервіс руху палива (надходження й видачі)
     */
    public FuelOperationService getFuelOperations() {
        return fuelOperations;
    }

    /**
     * Повертає сервіс подорожніх листів.
     * @return сервіс подорожніх листів
     */
    public TripLogService getTripLogs() {
        return tripLogs;
    }

    /**
     * Повертає сервіс актів списання та перевитрати палива.
     * @return сервіс актів списання та перевитрати палива
     */
    public ActService getActs() {
        return acts;
    }

    /**
     * Закриває підключення до бази даних.
     */
    public void close() {
        database.close();
    }
}