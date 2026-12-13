package org.course.project.util;

import org.course.project.exceptions.BusinessRuleException;
import org.course.project.models.TripLog;

import static org.course.project.util.Rounding.round2;

/**
 * Клас призначений для розрахунку витрат палива за подорожнім листом.
 */
public final class FuelConsumptionCalculator {

    private static final double NORM_PER_KM = 0.01;
    private static final double PERCENT = 100;

    /**
     * Створює калькулятор, але без стану.
     */
    public FuelConsumptionCalculator() {
    }

    /**
     * Результат розрахунку витрати палива.
     * @param mileage пробіг, км
     * @param normative нормативна витрата
     * @param actual фактична витрата
     * @param deviation відхилення фактичної витрати від нормативної
     * @param deviationPercent відхилення у відсотках від нормативної витрати
     */
    public record Consumption(
            double mileage,
            double normative,
            double actual,
            double deviation,
            double deviationPercent
    ) {
    }

    /**
     * Обчислює пробіг, нормативну та фактичну витрату й відхилення.
     * @param baseNorm базова норма витрати на 100 км
     * @param surchargePercent сума коригувальних коефіцієнтів, %
     * @param odoStart показ одометра на початку
     * @param odoEnd показ одометра в кінці
     * @param fuelStart залишок палива на початку
     * @param dispensed видане паливо за листом
     * @param fuelEnd залишок палива в кінці
     * @return результат розрахунку
     */
    public Consumption calculate(
            double baseNorm,
            double surchargePercent,
            double odoStart,
            double odoEnd,
            double fuelStart,
            double dispensed,
            double fuelEnd
    ) {
        double mileage = round2(odoEnd - odoStart);
        double normative = round2(NORM_PER_KM * baseNorm * mileage * (1 + NORM_PER_KM * surchargePercent));
        double actual = round2(fuelStart + dispensed - fuelEnd);
        double deviation = round2(actual - normative);
        double percent = normative == 0 ? 0 : round2(deviation / normative * PERCENT);
        return new Consumption(mileage, normative, actual, deviation, percent);
    }

    /**
     * Обчислює витрату для закритого подорожнього листа.
     * @param log закритий подорожній лист
     * @param dispensed видане за листом паливо
     * @return результат розрахунку
     * @throws BusinessRuleException якщо лист ще не закрито
     */
    public Consumption calculateClosed(TripLog log, double dispensed) {
        if (log.getOdoEnd() == null || log.getFuelEnd() == null || log.getSumOfTripLogCoefficients() == null) {
            throw new BusinessRuleException("Розрахунок можливий лише для закритого подорожнього листа.");
        }
        return calculate(
                log.getStandardConsumption(),
                log.getSumOfTripLogCoefficients(),
                log.getOdoStart(),
                log.getOdoEnd(),
                log.getFuelStart(),
                dispensed,
                log.getFuelEnd()
        );
    }

    /**
     * Обчислює грошову вартість відхилення.
     * @param deviation відхилення витрати
     * @param price ціна одиниці палива
     * @return вартість відхилення, округлена до двох знаків
     */
    public double deviationCost(double deviation, double price) {
        return round2(deviation * price);
    }
}