package org.course.project.models;

import java.time.LocalDateTime;

/**
 * Клас призначений для обліку видачі палива з резервуара палива за подорожнім листом.
 */
public class FuelDispense extends Entity {

    private final int tripLogId;
    private final FuelTank tank;
    private final LocalDateTime issuedAt;
    private final double quantity;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param tripLogId ідентифікатор подорожнього листа
     * @param tank резервуар палива
     * @param issuedAt дата й час видачі
     * @param quantity видана кількість
     */
    public FuelDispense(int id, int tripLogId, FuelTank tank, LocalDateTime issuedAt, double quantity) {
        super(id);
        this.tripLogId = tripLogId;
        this.tank = tank;
        this.issuedAt = issuedAt;
        this.quantity = quantity;
    }

    /**
     * Повертає ідентифікатор подорожнього листа.
     * @return ідентифікатор подорожнього листа
     */
    public int getTripLogId() {
        return tripLogId;
    }

    /**
     * Повертає резервуар палива.
     * @return резервуар палива
     */
    public FuelTank getTank() {
        return tank;
    }

    /**
     * Повертає дату й час видачі.
     * @return дата й час видачі
     */
    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    /**
     * Повертає видану кількість.
     * @return видана кількість
     */
    public double getQuantity() {
        return quantity;
    }
}