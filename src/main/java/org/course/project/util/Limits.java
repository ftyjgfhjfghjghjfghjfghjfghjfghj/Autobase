package org.course.project.util;

import java.time.LocalDate;

/**
 * Клас призначений для централізованого зберігання граничних значень та обмежень предметної області.
 */
public final class Limits {

    public static final LocalDate MIN_DATE =
            LocalDate.of(1990, 1, 1);

    public static final int MIN_PLANNED_TRIPS = 1;
    public static final int MAX_PLANNED_TRIPS = 10;

    public static final int COEFFICIENT_MAX_YEARS = 5;
    public static final int CONTRACT_MAX_YEARS = 10;

    public static final double MAX_ROUTE_LENGTH_KM = 1_000;
    public static final double MAX_MILEAGE_KM = 3_000_000;
    public static final double MAX_PRICE_UAH = 1_000;

    public static final int MAX_DECIMALS = 2;

    /**
     * Забороняє створення екземплярів класу.
     */
    private Limits() {
    }
}