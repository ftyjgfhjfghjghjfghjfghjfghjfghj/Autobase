package org.course.project.models;

/**
 * Клас призначений для зберігання даних автобуса, зокрема моделі, державного номера, пробігу та статусу.
 */
public class Bus extends Entity {

    private final BusModel model;
    private final String plate;
    private final int manufactureYear;
    private final double mileage;
    private final Status status;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param model модель автобуса
     * @param plate державний номер
     * @param manufactureYear рік випуску
     * @param mileage поточний пробіг, км
     * @param status поточний статус
     */
    public Bus(int id, BusModel model, String plate, int manufactureYear, double mileage, Status status) {
        super(id);
        this.model = model;
        this.plate = plate;
        this.manufactureYear = manufactureYear;
        this.mileage = mileage;
        this.status = status;
    }

    /**
     * Повертає модель автобуса.
     * @return модель автобуса
     */
    public BusModel getModel() {
        return model;
    }

    /**
     * Повертає державний номер.
     * @return державний номер
     */
    public String getPlate() {
        return plate;
    }

    /**
     * Повертає рік випуску.
     * @return рік випуску
     */
    public int getManufactureYear() {
        return manufactureYear;
    }

    /**
     * Повертає поточний пробіг, км.
     * @return поточний пробіг, км
     */
    public double getMileage() {
        return mileage;
    }

    /**
     * Повертає поточний статус.
     * @return поточний статус
     */
    public Status getStatus() {
        return status;
    }

    /**
     * Створює копію автобуса з іншим статусом (сам об'єкт ми не змінюємо).
     * @param newStatus новий статус
     * @return автобус із тими самими даними та вказаним статусом
     */
    public Bus withStatus(Status newStatus) {
        return new Bus(getId(), model, plate, manufactureYear, mileage, newStatus);
    }

    /**
     * Формує текст для відображення у списках.
     * @return державний номер, марка й модель автобуса
     */
    @Override
    public String toString() {
        return plate + " (" + model.getBrand() + " " + model.getModel() + ")";
    }

    /**
     * Статус автобуса.
     */
    public enum Status implements Labeled {
        ACTIVE("Робочий"),
        IN_REPAIR("У ремонті"),
        WRITTEN_OFF("Списаний");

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
            return Labeled.find(values(), label, "Невідомий статус автобуса");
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