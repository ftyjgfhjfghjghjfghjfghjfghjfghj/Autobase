package org.course.project.models;

import java.time.LocalDate;

/**
 * Клас призначений для обліку водія, його посвідчення та закріпленого за ним автобуса.
 */
public class Driver extends Entity {

    private final String fullName;
    private final String licenseNumber;
    private final LocalDate hireDate;
    private final Bus bus;
    private final boolean active;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param fullName повне ім'я
     * @param licenseNumber номер посвідчення водія
     * @param hireDate дата прийняття на роботу
     * @param bus закріплений автобус (може бути null)
     * @param active ознака того, що водій працює
     */
    public Driver(
            int id,
            String fullName,
            String licenseNumber,
            LocalDate hireDate,
            Bus bus,
            boolean active
    ) {
        super(id);
        this.fullName = fullName;
        this.licenseNumber = licenseNumber;
        this.hireDate = hireDate;
        this.bus = bus;
        this.active = active;
    }

    /**
     * Повертає повне ім'я.
     * @return повне ім'я
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Повертає номер посвідчення водія.
     * @return номер посвідчення водія
     */
    public String getLicenseNumber() {
        return licenseNumber;
    }

    /**
     * Повертає дату прийняття на роботу.
     * @return дата прийняття на роботу
     */
    public LocalDate getHireDate() {
        return hireDate;
    }

    /**
     * Повертає закріплений автобус (може бути null).
     * @return закріплений автобус (може бути null)
     */
    public Bus getBus() {
        return bus;
    }

    /**
     * Повертає ознаку того, чи працює водій.
     * @return ознака того, чи працює водій
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Формує текст для відображення у списках.
     * @return повне ім’я водія
     */
    @Override
    public String toString() {
        return fullName;
    }
}