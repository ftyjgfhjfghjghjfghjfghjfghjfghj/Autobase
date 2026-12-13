package org.course.project.models;

/**
 * Клас призначений для обліку резервуара палива, його місткості, виду палива та стану використання.
 */
public class FuelTank extends Entity {

    private final String name;
    private final FuelType fuel;
    private final double capacity;
    private final boolean active;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param name назва резервуара палива
     * @param fuel вид палива
     * @param capacity місткість резервуара палива
     * @param active ознака того, що резервуар палива використовується
     */
    public FuelTank(int id, String name, FuelType fuel, double capacity, boolean active) {
        super(id);
        this.name = name;
        this.fuel = fuel;
        this.capacity = capacity;
        this.active = active;
    }

    /**
     * Повертає назву резервуара палива.
     * @return назва резервуара палива
     */
    public String getName() {
        return name;
    }

    /**
     * Повертає вид палива.
     * @return вид палива
     */
    public FuelType getFuel() {
        return fuel;
    }

    /**
     * Повертає місткість резервуара палива.
     * @return місткість резервуара палива
     */
    public double getCapacity() {
        return capacity;
    }

    /**
     * Повертає ознаку того, що резервуар палива використовується.
     * @return ознака того, що резервуар палива використовується
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Формує текст для відображення у списках.
     * @return назва резервуара палива та вид палива
     */
    @Override
    public String toString() {
        return name + " (" + fuel.getName() + ")";
    }
}