package org.course.project.models;

import java.time.LocalDate;

/**
 * Клас призначений для опису відсоткової поправки до норми витрати палива та періоду її дії.
 */
public class AdjustmentCoefficient extends Entity {

    private final String name;
    private final double percent;
    private final LocalDate validFrom;
    private final LocalDate validTo;

    private LocalDate createdAt;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису (0 для ще не збереженого)
     * @param name назва коефіцієнта
     * @param percent відсоток зі знаком
     * @param validFrom початок дії
     * @param validTo кінець дії (null — безстроково)
     */
    public AdjustmentCoefficient(
            int id,
            String name,
            double percent,
            LocalDate validFrom,
            LocalDate validTo
    ) {
        super(id);
        this.name = name;
        this.percent = percent;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /**
     * Повертає назву коефіцієнта.
     * @return назва коефіцієнта
     */
    public String getName() {
        return name;
    }

    /**
     * Повертає відсоток зі знаком.
     * @return відсоток зі знаком
     */
    public double getPercent() {
        return percent;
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
     * Форматує відсоток зі знаком: «+10%», «-5.5%».
     * @param percent значення відсотка
     * @return текстове подання
     */
    public static String formatPercent(double percent) {
        String text = percent == Math.rint(percent) ? String.valueOf((long) percent) : String.valueOf(percent);
        return (percent > 0 ? "+" : "") + text + "%";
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
     * @return назва коефіцієнта та відсоток коригування
     */
    @Override
    public String toString() {
        return name + " (" + formatPercent(percent) + ")";
    }
}