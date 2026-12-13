package org.course.project.models;

/**
 * Інтерфейс визначає спільний спосіб отримання текстової назви та пошуку значень переліку за цією назвою.
 */
public interface Labeled {

    /**
     * Повертає текстову назву значення.
     * @return текстова назва значення
     */
    String getLabel();

    /**
     * Знаходить значення переліку за точним збігом текстової назви.
     * @param <E> тип значення переліку з текстовою назвою
     * @param values значення переліку для пошуку
     * @param label текстова назва
     * @param errorMessage початок повідомлення про невідому назву
     * @return знайдене значення переліку
     * @throws IllegalArgumentException якщо жодне значення не має заданої назви
     */
    static <E extends Enum<E> & Labeled> E find(E[] values, String label, String errorMessage) {
        for (E value : values) {
            if (value.getLabel().equals(label)) {
                return value;
            }
        }
        throw new IllegalArgumentException(errorMessage + ": " + label);
    }
}