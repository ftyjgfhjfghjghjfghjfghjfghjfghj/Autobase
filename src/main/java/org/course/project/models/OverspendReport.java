package org.course.project.models;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Клас призначений для обліку місячної перевитрати палива водієм і результату розгляду акта.
 */
public class OverspendReport extends Entity {

    private final Driver driver;
    private final int year;
    private final int month;
    private final FuelType fuel;
    private final LocalDate createdAt;
    private final double norm;
    private final double actual;
    private final double deviation;
    private final double price;
    private final double cost;

    private String reason;
    private Decision decision;
    private Status status = Status.DRAFT;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param driver водій
     * @param year рік періоду
     * @param month місяць періоду (з Січня по Грудень)
     * @param fuel вид палива
     * @param createdAt дата створення акта
     * @param norm нормативна витрата за період
     * @param actual фактична витрата за період
     * @param deviation відхилення фактичної витрати від нормативної
     * @param price ціна одиниці палива
     * @param cost вартість перевитрати
     */
    public OverspendReport(
            int id,
            Driver driver,
            int year,
            int month,
            FuelType fuel,
            LocalDate createdAt,
            double norm,
            double actual,
            double deviation,
            double price,
            double cost
    ) {
        super(id);
        this.driver = driver;
        this.year = year;
        this.month = month;
        this.fuel = fuel;
        this.createdAt = createdAt;
        this.norm = norm;
        this.actual = actual;
        this.deviation = deviation;
        this.price = price;
        this.cost = cost;
    }

    /**
     * Повертає водія.
     * @return водій
     */
    public Driver getDriver() {
        return driver;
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
     * Повертає вид палива.
     * @return вид палива
     */
    public FuelType getFuel() {
        return fuel;
    }

    /**
     * Повертає дату створення акта.
     * @return дата створення акта
     */
    public LocalDate getCreatedAt() {
        return createdAt;
    }

    /**
     * Повертає нормативну витрату за період.
     * @return нормативна витрата за період
     */
    public double getNorm() {
        return norm;
    }

    /**
     * Повертає фактичну витрату за період.
     * @return фактична витрата за період
     */
    public double getActual() {
        return actual;
    }

    /**
     * Повертає відхилення фактичної витрати від нормативної.
     * @return відхилення фактичної витрати від нормативної
     */
    public double getDeviation() {
        return deviation;
    }

    /**
     * Повертає ціну одиниці палива.
     * @return ціна одиниці палива
     */
    public double getPrice() {
        return price;
    }

    /**
     * Повертає вартість перевитрати.
     * @return вартість перевитрати
     */
    public double getCost() {
        return cost;
    }

    /**
     * Повертає причину перевитрати (null, якщо ще не вказана).
     * @return причина перевитрати (null, якщо ще не вказана)
     */
    public String getReason() {
        return reason;
    }

    /**
     * Повертає прийняте рішення (null, якщо ще не прийняте).
     * @return прийняте рішення (null, якщо ще не прийняте)
     */
    public Decision getDecision() {
        return decision;
    }

    /**
     * Повертає статус акта перевитрати палива.
     * @return статус акта перевитрати палива
     */
    public Status getStatus() {
        return status;
    }

    /**
     * Фіксує результат розгляду акта перевитрати палива.
     * Заборону на зміну затвердженого акту перевитрати палива перевіряє сервіс.
     * @param reason причина перевитрати
     * @param decision прийняте рішення
     * @param status новий статус акта перевитрати палива
     */
    public void applyReview(String reason, Decision decision, Status status) {
        this.reason = reason;
        this.decision = decision;
        this.status = status;
    }

    /**
     * Повертає період формування акта перевитрати палива (рік і місяць).
     * @return період формування акта перевитрати палива (рік і місяць)
     */
    public YearMonth getPeriod() {
        return YearMonth.of(year, month);
    }

    /**
     * Статус акта перевитрати палива.
     */
    public enum Status implements Labeled {
        DRAFT("Проєкт"),
        APPROVED("Затверджений");
        private final String label;

        /**
         * Задає текстову назву значення переліку.
         * @param label текстова назва
         */
        Status(String label) {
            this.label = label;
        }

        /**
         * Знаходить значення за текстовою назвою, збереженою в базі даних.
         * @param label назва значення
         * @return відповідне значення переліку
         * @throws IllegalArgumentException якщо назву не розпізнано
         */
        public static Status fromLabel(String label) {
            return Labeled.find(values(), label, "Невідомий статус акта");
        }
        /**
         * Повертає текстову назву значення переліку.
         * @return текстова назва значення
         */
        @Override
        public String getLabel() {
            return label;
        }
        /**
         * Формує текст для відображення у списках.
         * @return текстова назва значення переліку
         */
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * Рішення щодо перевитрати палива.
     */
    public enum Decision implements Labeled {
        WRITE_OFF("Списати на витрати"),
        WITHHOLD_FROM_DRIVER("Утримати з водія"),
        INSPECTION("Призначити перевірку"),
        ADJUST_NORM("Скоригувати норму");

        private final String label;

        /**
         * Задає текстову назву рішення.
         * @param label текстова назва
         */
        Decision(String label) {
            this.label = label;
        }

        /**
         * Знаходить значення за текстовою назвою, збереженою в базі даних.
         * @param label назва значення
         * @return відповідне значення переліку
         * @throws IllegalArgumentException якщо назву не розпізнано
         */
        public static Decision fromLabel(String label) {
            return Labeled.find(values(), label, "Невідоме рішення");
        }

        /**
         * Повертає текстову назву значення переліку.
         * @return текстова назва значення
         */
        @Override
        public String getLabel() {
            return label;
        }

        /**
         * Формує текст для відображення у списках.
         * @return текстова назва значення переліку
         */
        @Override
        public String toString() {
            return label;
        }
    }
}