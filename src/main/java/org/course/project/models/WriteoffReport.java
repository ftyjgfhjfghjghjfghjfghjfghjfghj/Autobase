package org.course.project.models;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Клас призначений для представлення місячного акта списання палива.
 * Використовує {@link Row} для деталізації списання за водієм і видом палива.
 */
public class WriteoffReport extends Entity {

    private final int year;
    private final int month;
    private final LocalDate createdAt;

    /**
     * Створює акт списання палива.
     * @param id ідентифікатор запису
     * @param year рік періоду
     * @param month місяць періоду (з Січня по Грудень)
     * @param createdAt дата створення акта списання палива
     */
    public WriteoffReport(int id, int year, int month, LocalDate createdAt) {
        super(id);
        this.year = year;
        this.month = month;
        this.createdAt = createdAt;
    }

    /**
     * Повертає рік періоду.
     * @return рік періоду
     */
    public int getYear() {
        return year;
    }

    /**
     * Повертає місяць періоду (з Січня по Грудень).
     * @return місяць періоду (з Січня по Грудень)
     */
    public int getMonth() {
        return month;
    }

    /**
     * Повертає дату створення акта списання палива.
     * @return дата створення акта списання палива
     */
    public LocalDate getCreatedAt() {
        return createdAt;
    }

    /**
     * Повертає період акта списання палива (рік і місяць).
     * @return період акта списання палива (рік і місяць)
     */
    public YearMonth getPeriod() {
        return YearMonth.of(year, month);
    }

    /**
     * Клас призначений для зберігання даних про списання одного виду палива
     * для одного водія в межах акта списання палива.
     */
    public static class Row extends Entity {

        private final int reportId;
        private final Driver driver;
        private final FuelType fuel;
        private final double mileage;
        private final double writtenOff;
        private final double price;
        private final double cost;

        /**
         * Створює рядок акта списання палива.
         * @param id ідентифікатор запису
         * @param reportId ідентифікатор акта списання палива
         * @param driver водій
         * @param fuel вид палива
         * @param mileage сумарний пробіг, км
         * @param writtenOff списана кількість палива
         * @param price ціна одиниці палива
         * @param cost вартість списаного палива
         */
        public Row(
                int id,
                int reportId,
                Driver driver,
                FuelType fuel,
                double mileage,
                double writtenOff,
                double price,
                double cost
        ) {
            super(id);
            this.reportId = reportId;
            this.driver = driver;
            this.fuel = fuel;
            this.mileage = mileage;
            this.writtenOff = writtenOff;
            this.price = price;
            this.cost = cost;
        }

        /**
         * Повертає ідентифікатор акта, якому належить рядок.
         * @return ідентифікатор акта, якому належить рядок
         */
        public int getReportId() {
            return reportId;
        }

        /**
         * Повертає водія.
         * @return водій
         */
        public Driver getDriver() {
            return driver;
        }

        /**
         * Повертає вид палива.
         * @return вид палива
         */
        public FuelType getFuel() {
            return fuel;
        }

        /**
         * Повертає сумарний пробіг, км.
         * @return сумарний пробіг, км
         */
        public double getMileage() {
            return mileage;
        }

        /**
         * Повертає списану кількість палива.
         * @return списана кількість палива
         */
        public double getWrittenOff() {
            return writtenOff;
        }

        /**
         * Повертає ціну одиниці палива.
         * @return ціна одиниці палива
         */
        public double getPrice() {
            return price;
        }

        /**
         * Повертає вартість списаного палива.
         * @return вартість списаного палива
         */
        public double getCost() {
            return cost;
        }
    }
}