package org.course.project.models;

import org.course.project.util.Rounding;

import java.time.LocalDate;

/**
 * Клас призначений для обліку фактичного й розрахункового залишків палива в резервуарі палива на дату інвентаризації.
 */
public class TankInventory extends Entity {

    private final FuelTank tank;
    private final LocalDate inventoryDate;
    private final double recordedBalance;
    private double actualBalance;
    private double difference;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param tank резервуар палива
     * @param inventoryDate дата інвентаризації
     * @param recordedBalance обліковий залишок
     * @param actualBalance фактичний залишок
     * @param difference різниця між фактичним і обліковим залишками палива
     */
    public TankInventory(
            int id,
            FuelTank tank,
            LocalDate inventoryDate,
            double recordedBalance,
            double actualBalance,
            double difference
    ) {
        super(id);
        this.tank = tank;
        this.inventoryDate = inventoryDate;
        this.recordedBalance = recordedBalance;
        this.actualBalance = actualBalance;
        this.difference = difference;
    }

    /**
     * Повертає резервуар палива.
     * @return резервуар палива
     */
    public FuelTank getTank() {
        return tank;
    }

    /**
     * Повертає дату інвентаризації.
     * @return дата інвентаризації
     */
    public LocalDate getInventoryDate() {
        return inventoryDate;
    }

    /**
     * Повертає обліковий залишок.
     * @return обліковий залишок
     */
    public double getRecordedBalance() {
        return recordedBalance;
    }

    /**
     * Повертає фактичний залишок.
     * @return фактичний залишок
     */
    public double getActualBalance() {
        return actualBalance;
    }

    /**
     * Повертає різницю між фактичним і обліковим залишками палива.
     * @return різниця між фактичним і обліковим залишками палива
     */
    public double getDifference() {
        return difference;
    }

    /**
     * Змінює фактичний залишок і перераховує різницю з обліковим залишком.
     * @param newActualBalance новий фактичний залишок
     */
    public void reviseActualBalance(double newActualBalance) {
        this.actualBalance = newActualBalance;
        this.difference = Rounding.round2(newActualBalance - recordedBalance);
    }

    /**
     * Створює нову інвентаризацію з обчисленою різницею.
     * @param tank резервуар палива
     * @param inventoryDate дата інвентаризації
     * @param recordedBalance обліковий залишок
     * @param actualBalance фактичний залишок
     * @return нова інвентаризація без ідентифікатора
     */
    public static TankInventory forNew(
            FuelTank tank,
            LocalDate inventoryDate,
            double recordedBalance,
            double actualBalance
    ) {
        return new TankInventory(
                0,
                tank,
                inventoryDate,
                recordedBalance,
                actualBalance,
                Rounding.round2(actualBalance - recordedBalance)
        );
    }
}