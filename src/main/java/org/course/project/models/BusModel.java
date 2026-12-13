package org.course.project.models;

/**
 * Клас призначений для опису марки й моделі автобуса, виду палива, місткості бака та базової норми витрати на 100 км.
 */
public class BusModel extends Entity {

    private final String brand;
    private final String model;
    private final FuelType fuel;
    private final double tankCapacity;
    private final double standardConsumption;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param brand марка автобуса
     * @param model назва моделі
     * @param fuel вид палива
     * @param tankCapacity місткість бака
     * @param standardConsumption базова норма витрати на 100 км
     */
    public BusModel(
            int id,
            String brand,
            String model,
            FuelType fuel,
            double tankCapacity,
            double standardConsumption
    ) {
        super(id);
        this.brand = brand;
        this.model = model;
        this.fuel = fuel;
        this.tankCapacity = tankCapacity;
        this.standardConsumption = standardConsumption;
    }

    /**
     * Повертає марку автобуса.
     * @return марка автобуса
     */
    public String getBrand() {
        return brand;
    }

    /**
     * Повертає назву моделі.
     * @return назва моделі
     */
    public String getModel() {
        return model;
    }

    /**
     * Повертає вид палива.
     * @return вид палива
     */
    public FuelType getFuel() {
        return fuel;
    }

    /**
     * Повертає місткість бака.
     * @return місткість бака
     */
    public double getTankCapacity() {
        return tankCapacity;
    }

    /**
     * Повертає базову норму витрати на 100 км.
     * @return базова норма витрати на 100 км
     */
    public double getStandardConsumption() {
        return standardConsumption;
    }

    /**
     * Формує текст для відображення у списках.
     * @return марка й модель автобуса
     */
    @Override
    public String toString() {
        return brand + " " + model;
    }
}