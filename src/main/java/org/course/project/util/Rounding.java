package org.course.project.util;

/**
 * Клас призначений для округлення чисел до двох десяткових знаків за допомогою {@link Math#round(double)}.
 */
public final class Rounding {

    private static final double FACTOR = 100.0;

    /**
     * Забороняє створення екземплярів.
     */
    private Rounding() {
    }

    /**
     * Округлює число до двох знаків після коми.
     * @param value число для округлення
     * @return округлене значення
     */
    public static double round2(double value) {
        return Math.round(value * FACTOR) / FACTOR;
    }
}