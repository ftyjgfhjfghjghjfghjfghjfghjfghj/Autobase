package org.course.project.models;

import java.time.LocalDate;

/**
 * Клас призначений для обліку умов постачання одного виду палива за погодженою ціною від визначеного постачальника.
 */
public class SupplyContract extends Entity {

    private String number;
    private final FuelSupplier supplier;
    private final FuelType fuel;
    private final double price;
    private final LocalDate validFrom;
    private final LocalDate validTo;

    private LocalDate createdAt;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param number номер договору
     * @param supplier постачальник
     * @param fuel вид палива
     * @param price ціна за одиницю виміру
     * @param validFrom початок дії
     * @param validTo кінець дії (null — безстроково)
     */
    public SupplyContract(
            int id,
            String number,
            FuelSupplier supplier,
            FuelType fuel,
            double price,
            LocalDate validFrom,
            LocalDate validTo
    ) {
        super(id);
        this.number = number;
        this.supplier = supplier;
        this.fuel = fuel;
        this.price = price;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /**
     * Повертає номер договору.
     * @return номер договору
     */
    public String getNumber() {
        return number;
    }

    /**
     * Повертає постачальника.
     * @return постачальник
     */
    public FuelSupplier getSupplier() {
        return supplier;
    }

    /**
     * Повертає вид палива.
     * @return вид палива
     */
    public FuelType getFuel() {
        return fuel;
    }

    /**
     * Повертає ціну за одиницю виміру.
     * @return ціна за одиницю виміру
     */
    public double getPrice() {
        return price;
    }

    /**
     * Повертає початок дії.
     * @return початок дії
     */
    public LocalDate getValidFrom() {
        return validFrom;
    }

    /**
     * Повертає кінець дії (null — безстроково).
     * @return кінець дії (null — безстроково)
     */
    public LocalDate getValidTo() {
        return validTo;
    }

    /**
     * Формує єдиний формат номера договору, виведений із ключа: DOC-0001.
     * @param id ідентифікатор договору
     * @return номер договору
     */
    public static String numberFor(int id) {
        return String.format("DOC-%04d", id);
    }

    /**
     * Встановлює номер договору; викликається шаром доступу до даних, коли номер виводиться з ключа запису.
     * @param number номер договору
     */
    public void setNumber(String number) {
        this.number = number;
    }

    /**
     * Повертає день фактичного створення запису (від нього відраховується максимальний строк дії).
     * @return день фактичного створення запису (від нього відраховується максимальний строк дії)
     */
    public LocalDate getCreatedAt() {
        return createdAt;
    }

    /**
     * Встановлює день створення запису;
     * викликається сервісом перед збереженням або шаром доступу до даних під час читання.
     * @param createdAt день створення запису
     */
    public void setCreatedAt(LocalDate createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Перевіряє, чи діє запис на вказану дату.
     * @param date дата перевірки
     * @return {@code true}, якщо дата входить у період дії
     */
    public boolean isValidOn(LocalDate date) {
        return !date.isBefore(validFrom) && (validTo == null || !date.isAfter(validTo));
    }

    /**
     * Формує текст для відображення у списках.
     * @return номер договору та назва постачальника
     */
    @Override
    public String toString() {
        return number + " — " + supplier.getName();
    }
}