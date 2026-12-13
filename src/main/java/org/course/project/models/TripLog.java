package org.course.project.models;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Клас призначений для обліку роботи автобуса за подорожнім листом.
 * Зберігає показники пробігу й палива, маршрут, водія та коригуючі коефіцієнти.
 */
public class TripLog extends Entity {

    private final LocalDate date;
    private final Bus bus;
    private final Driver driver;
    private final Route route;
    private final LocalTime departureTime;
    private final double odoStart;
    private final double fuelStart;

    private LocalTime returnTime;
    private Double odoEnd;
    private Double fuelEnd;
    private Integer tripsDone;
    private double standardConsumption;
    private Double sumOfTripLogCoefficients;
    private Status status;
    private List<AdjustmentCoefficient> coefficients;

    /**
     * Створює подорожній лист зі значень будівельника.
     * @param builder будівельник подорожнього листа
     */
    private TripLog(Builder builder) {
        super(builder.id);
        this.date = builder.date;
        this.bus = builder.bus;
        this.driver = builder.driver;
        this.route = builder.route;
        this.departureTime = builder.departureTime;
        this.returnTime = builder.returnTime;
        this.odoStart = builder.odoStart;
        this.odoEnd = builder.odoEnd;
        this.fuelStart = builder.fuelStart;
        this.fuelEnd = builder.fuelEnd;
        this.tripsDone = builder.tripsDone;
        this.standardConsumption = builder.standardConsumption;
        this.sumOfTripLogCoefficients = builder.sumOfTripLogCoefficients;
        this.status = builder.status;
        this.coefficients = new ArrayList<>(builder.coefficients);
    }

    /**
     * Повертає новий будівельник подорожнього листа зі статусом «Відкритий».
     * @return новий будівельник подорожнього листа зі статусом «Відкритий»
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Обчислює суму відсотків коригуючих коефіцієнтів листа.
     * @return сума відсотків (0, якщо коефіцієнтів немає)
     */
    public double currentCoefficientsSum() {
        double sum = 0;
        for (AdjustmentCoefficient c : coefficients) {
            sum += c.getPercent();
        }
        return sum;
    }

    /**
     * Встановлює норму витрати палива з моделі автобуса, якщо в листі її ще не задано.
     * @param busNorm базова норма витрати палива моделі автобуса на 100 км
     */
    public void useDefaultNormIfMissing(double busNorm) {
        if (standardConsumption <= 0) {
            standardConsumption = busNorm;
        }
    }

    /**
     * Закриває лист: фіксує кінцеві показники та суму коефіцієнтів і змінює статус на «Закритий».
     * Бізнес-логіку виконує сервіс до виклику цього методу.
     * @param returnTime час повернення
     * @param odoEnd показ одометра в кінці
     * @param fuelEnd залишок палива в кінці
     * @param tripsDone кількість виконаних рейсів
     */
    public void close(LocalTime returnTime, double odoEnd, double fuelEnd, int tripsDone) {
        this.returnTime = returnTime;
        this.odoEnd = odoEnd;
        this.fuelEnd = fuelEnd;
        this.tripsDone = tripsDone;
        this.sumOfTripLogCoefficients = currentCoefficientsSum();
        this.status = Status.CLOSED;
    }

    /**
     * Повертає дату листа.
     * @return дата листа
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Повертає автобус.
     * @return автобус
     */
    public Bus getBus() {
        return bus;
    }

    /**
     * Повертає водія.
     * @return водій
     */
    public Driver getDriver() {
        return driver;
    }

    /**
     * Повертає маршрут.
     * @return маршрут
     */
    public Route getRoute() {
        return route;
    }

    /**
     * Повертає час виїзду.
     * @return час виїзду
     */
    public LocalTime getDepartureTime() {
        return departureTime;
    }

    /**
     * Повертає час повернення (null, поки лист відкритий).
     * @return час повернення (null, поки лист відкритий)
     */
    public LocalTime getReturnTime() {
        return returnTime;
    }

    /**
     * Повертає показник одометра на початку.
     * @return показник одометра на початку
     */
    public double getOdoStart() {
        return odoStart;
    }

    /**
     * Повертає показник одометра в кінці (null, поки лист відкритий).
     * @return показник одометра в кінці (null, поки лист відкритий)
     */
    public Double getOdoEnd() {
        return odoEnd;
    }

    /**
     * Повертає залишок палива на початку.
     * @return залишок палива на початку
     */
    public double getFuelStart() {
        return fuelStart;
    }

    /**
     * Повертає залишок палива в кінці (null, поки лист відкритий).
     * @return залишок палива в кінці (null, поки лист відкритий)
     */
    public Double getFuelEnd() {
        return fuelEnd;
    }

    /**
     * Повертає кількість виконаних рейсів (null, поки лист відкритий).
     * @return кількість виконаних рейсів (null, поки лист відкритий)
     */
    public Integer getTripsDone() {
        return tripsDone;
    }

    /**
     * Повертає базову норму витрати на 100 км, що зафіксована в листі.
     * @return базова норма витрати на 100 км, що зафіксована в листі
     */
    public double getStandardConsumption() {
        return standardConsumption;
    }

    /**
     * Повертає суму коригуючих коефіцієнтів, що зафіксована під час закриття (null, поки лист відкритий).
     * @return сума коригуючих коефіцієнтів, що зафіксована під час закриття (null, поки лист відкритий)
     */
    public Double getSumOfTripLogCoefficients() {
        return sumOfTripLogCoefficients;
    }

    /**
     * Повертає статус листа.
     * @return статус листа
     */
    public Status getStatus() {
        return status;
    }

    /**
     * Замінює список коригуючих коефіцієнтів листа;
     * використовується шаром доступу до даних після завантаження зв'язаних записів.
     * @param coefficients нові коефіцієнти (null вважається порожнім списком)
     */
    public void setCoefficients(List<AdjustmentCoefficient> coefficients) {
        this.coefficients = coefficients == null ? new ArrayList<>() : new ArrayList<>(coefficients);
    }

    /**
     * Повертає незмінний список коригуючих коефіцієнтів листа.
     * @return незмінний список коригуючих коефіцієнтів листа
     */
    public List<AdjustmentCoefficient> getCoefficients() {
        return Collections.unmodifiableList(coefficients);
    }

    /**
     * Клас призначений для поетапного заповнення подорожнього листа.
     * За замовчуванням створює відкритий лист без коригувальних коефіцієнтів.
     */
    public static final class Builder {

        private int id;
        private LocalDate date;
        private Bus bus;
        private Driver driver;
        private Route route;
        private LocalTime departureTime;
        private LocalTime returnTime;
        private double odoStart;
        private Double odoEnd;
        private double fuelStart;
        private Double fuelEnd;
        private Integer tripsDone;
        private double standardConsumption;
        private Double sumOfTripLogCoefficients;
        private Status status = Status.OPEN;
        private List<AdjustmentCoefficient> coefficients = new ArrayList<>();

        /**
         * Забороняє створення будівельника поза {@link TripLog#builder()}.
         */
        private Builder() {
        }

        /**
         * Задає ідентифікатор запису).
         * @param id ідентифікатор запису
         * @return цей будівельник
         */
        public Builder id(int id) {
            this.id = id;
            return this;
        }

        /**
         * Задає дату листа.
         * @param date дата листа
         * @return цей будівельник
         */
        public Builder date(LocalDate date) {
            this.date = date;
            return this;
        }

        /**
         * Задає автобус.
         * @param bus автобус
         * @return цей будівельник
         */
        public Builder bus(Bus bus) {
            this.bus = bus;
            return this;
        }

        /**
         * Задає водія.
         * @param driver водій
         * @return цей будівельник
         */
        public Builder driver(Driver driver) {
            this.driver = driver;
            return this;
        }

        /**
         * Задає маршрут.
         * @param route маршрут
         * @return цей будівельник
         */
        public Builder route(Route route) {
            this.route = route;
            return this;
        }

        /**
         * Задає час виїзду.
         * @param departureTime час виїзду
         * @return цей будівельник
         */
        public Builder departureTime(LocalTime departureTime) {
            this.departureTime = departureTime;
            return this;
        }

        /**
         * Задає час повернення (null, поки лист відкритий).
         * @param returnTime час повернення (null, поки лист відкритий)
         * @return цей будівельник
         */
        public Builder returnTime(LocalTime returnTime) {
            this.returnTime = returnTime;
            return this;
        }

        /**
         * Задає показник одометра на початку.
         * @param odoStart показник одометра на початку
         * @return цей будівельник
         */
        public Builder odoStart(double odoStart) {
            this.odoStart = odoStart;
            return this;
        }

        /**
         * Задає показник одометра в кінці (null, поки лист відкритий).
         * @param odoEnd показник одометра в кінці (null, поки лист відкритий)
         * @return цей будівельник
         */
        public Builder odoEnd(Double odoEnd) {
            this.odoEnd = odoEnd;
            return this;
        }

        /**
         * Задає залишок палива на початку.
         * @param fuelStart залишок палива на початку
         * @return цей будівельник
         */
        public Builder fuelStart(double fuelStart) {
            this.fuelStart = fuelStart;
            return this;
        }

        /**
         * Задає залишок палива в кінці (null, поки лист відкритий).
         * @param fuelEnd залишок палива в кінці (null, поки лист відкритий)
         * @return цей будівельник
         */
        public Builder fuelEnd(Double fuelEnd) {
            this.fuelEnd = fuelEnd;
            return this;
        }

        /**
         * Задає кількість виконаних рейсів (null, поки лист відкритий).
         * @param tripsDone кількість виконаних рейсів (null, поки лист відкритий)
         * @return цей будівельник
         */
        public Builder tripsDone(Integer tripsDone) {
            this.tripsDone = tripsDone;
            return this;
        }

        /**
         * Задає базову норму витрати на 100 км, що зафіксована в листі.
         * @param standardConsumption базова норма витрати на 100 км, що зафіксована в листі
         * @return цей будівельник
         */
        public Builder standardConsumption(double standardConsumption) {
            this.standardConsumption = standardConsumption;
            return this;
        }

        /**
         * Задає суму коригуючих коефіцієнтів, що зафіксована під час закриття (null, поки лист відкритий).
         * @param sumOfTripLogCoefficients сума коригуючих коефіцієнтів,
         * що зафіксована під час закриття (null, поки лист відкритий)
         * @return цей будівельник
         */
        public Builder sumOfTripLogCoefficients(Double sumOfTripLogCoefficients) {
            this.sumOfTripLogCoefficients = sumOfTripLogCoefficients;
            return this;
        }

        /**
         * Задає статус листа.
         * @param status статус листа
         * @return цей будівельник
         */
        public Builder status(Status status) {
            this.status = status;
            return this;
        }

        /**
         * Задає коригувальні коефіцієнти листа (null вважається порожнім списком).
         * @param coefficients коригувальні коефіцієнти листа (null вважається порожнім списком)
         * @return цей будівельник
         */
        public Builder coefficients(List<AdjustmentCoefficient> coefficients) {
            this.coefficients = coefficients == null ? new ArrayList<>() : new ArrayList<>(coefficients);
            return this;
        }

        /**
         * Повертає створений подорожній лист.
         * @return створений подорожній лист
         */
        public TripLog build() {
            return new TripLog(this);
        }
    }

    /**
     * Статус подорожнього листа.
     */
    public enum Status implements Labeled {
        OPEN("Відкритий"),
        CLOSED("Закритий");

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
            return Labeled.find(values(), label, "Невідомий статус подорожнього листа");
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
     * Підсумок фактичних витрат палива одного виду для відомості по витратах.
     * @param fuelName назва палива
     * @param unit одиниця виміру
     * @param totalConsumption загальна фактична витрата
     * @param tripLogCount кількість закритих подорожніх листів
     * @param averageConsumption середня фактична витрата за один закритий лист
     */
    public record ConsumptionSummary(
            String fuelName,
            String unit,
            double totalConsumption,
            int tripLogCount,
            double averageConsumption
    ) {
    }
}