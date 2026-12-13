package org.course.project.models;

/**
 * Клас призначений для опису виду палива та його одиниці вимірювання.
 */
public class FuelType extends Entity {

    private final String name;
    private final Unit unit;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param name назва палива
     * @param unit одиниця виміру
     */
    public FuelType(int id, String name, Unit unit) {
        super(id);
        this.name = name;
        this.unit = unit;
    }

    /**
     * Повертає назву палива.
     * @return назва палива
     */
    public String getName() {
        return name;
    }

    /**
     * Повертає одиницю виміру.
     * @return одиниця виміру
     */
    public Unit getUnit() {
        return unit;
    }

    /**
     * Формує текст для відображення у списках.
     * @return назва виду палива
     */
    @Override
    public String toString() {
        return name;
    }

    /**
     * Одиниця виміру кількості палива та пов'язані з нею граничні значення.
     */
    public enum Unit implements Labeled {
        LITER("л", 1.0),
        CUBIC_METER("м³", 1000.0);

        private static final double TANK_MAX_L = 100_000;
        private static final double DELIVERY_MAX_L = 40_000;
        private static final double DISPENSE_MAX_L = 1_000;
        private static final double BUS_TANK_MAX_L = 1_000;
        private static final double CONSUMPTION_MIN_L = 10;
        private static final double CONSUMPTION_MAX_L = 100;

        private final String label;
        private final double toLiters;

        /**
         * Задає скорочену назву одиниці виміру та коефіцієнт переведення в літри.
         * @param label текстова назва
         * @param toLiters кількість літрів в одній одиниці вимірювання
         */
        Unit(String label, double toLiters) {
            this.label = label;
            this.toLiters = toLiters;
        }

        /**
         * Знаходить одиницю виміру за скороченою назвою.
         * @param label скорочена назва («л», «м³»)
         * @return відповідна одиниця виміру
         * @throws IllegalArgumentException якщо назву не розпізнано
         */
        public static Unit fromLabel(String label) {
            return Labeled.find(values(), label, "Невідома одиниця виміру");
        }

        /**
         * Переводить літри в одиниці цього виміру.
         * @param liters кількість у літрах
         * @return кількість в одиницях цього виміру
         */
        public double fromLiters(double liters) {
            return liters / toLiters;
        }

        /**
         * Повертає найбільшу допустиму місткість резервуара.
         * @return найбільша допустима місткість резервуара
         */
        public double getMaxTankCapacity() {
            return fromLiters(TANK_MAX_L);
        }

        /**
         * Повертає найбільшу допустиму кількість палива за одне надходження.
         * @return найбільша допустима кількість палива за одне надходження
         */
        public double getMaxDeliveryQuantity() {
            return fromLiters(DELIVERY_MAX_L);
        }

        /**
         * Повертає найбільшу допустиму кількість палива за одну видачу.
         * @return найбільша допустима кількість палива за одну видачу
         */
        public double getMaxDispenseQuantity() {
            return fromLiters(DISPENSE_MAX_L);
        }

        /**
         * Повертає найбільшу допустиму місткість бака автобуса.
         * @return найбільша допустима місткість бака автобуса
         */
        public double getMaxBusTankCapacity() {
            return fromLiters(BUS_TANK_MAX_L);
        }

        /**
         * Повертає найменшу допустиму норму витрати на 100 км.
         * @return найменша допустима норма витрати на 100 км
         */
        public double getMinConsumptionPer100Km() {
            return fromLiters(CONSUMPTION_MIN_L);
        }

        /**
         * Повертає найбільшу допустиму норму витрати на 100 км.
         * @return найбільша допустима норма витрати на 100 км
         */
        public double getMaxConsumptionPer100Km() {
            return fromLiters(CONSUMPTION_MAX_L);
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