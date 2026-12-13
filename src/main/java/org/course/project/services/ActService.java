package org.course.project.services;

import org.course.project.db.DatabaseManager;
import org.course.project.db.dao.FuelDispenseDAO;
import org.course.project.db.dao.OverspendReportDAO;
import org.course.project.db.dao.SupplyContractDAO;
import org.course.project.db.dao.TripLogDAO;
import org.course.project.db.dao.WriteoffDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.ValidationException;
import org.course.project.models.Driver;
import org.course.project.models.FuelType;
import org.course.project.models.OverspendReport;
import org.course.project.models.TripLog;
import org.course.project.models.WriteoffReport;
import org.course.project.util.FuelConsumptionCalculator;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;
import org.course.project.util.Rounding;

import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Клас призначений для формування, розгляду та видалення місячних актів списання і перевитрати палива.
 */
public class ActService {

    private static final int MAX_REASON_LENGTH = 255;
    private static final double PERCENT = 100;

    private final DatabaseManager database;
    private final TripLogDAO tripLogDAO;
    private final FuelDispenseDAO dispenseDAO;
    private final SupplyContractDAO contractDAO;
    private final WriteoffDAO writeoffDAO;
    private final OverspendReportDAO overspendDAO;
    private final FuelConsumptionCalculator calculator;

    /**
     * Створює сервіс актів.
     * @param database менеджер бази даних
     * @param tripLogDAO DAO подорожніх листів
     * @param dispenseDAO DAO видач палива
     * @param contractDAO DAO договорів
     * @param writeoffDAO DAO актів списання
     * @param overspendDAO DAO актів перевитрати
     * @param calculator калькулятор витрати палива
     */
    public ActService(
            DatabaseManager database,
            TripLogDAO tripLogDAO,
            FuelDispenseDAO dispenseDAO,
            SupplyContractDAO contractDAO,
            WriteoffDAO writeoffDAO,
            OverspendReportDAO overspendDAO,
            FuelConsumptionCalculator calculator
    ) {
        this.database = database;
        this.tripLogDAO = tripLogDAO;
        this.dispenseDAO = dispenseDAO;
        this.contractDAO = contractDAO;
        this.writeoffDAO = writeoffDAO;
        this.overspendDAO = overspendDAO;
        this.calculator = calculator;
    }

    /**
     * Повертає всі акти списання, найновіші першими.
     * @return усі акти списання, найновіші першими
     */
    public List<WriteoffReport> findWriteoffs() {
        return writeoffDAO.findAll();
    }

    /**
     * Повертає рядки акта списання.
     * @param reportId акт списання
     * @return рядки акта
     */
    public List<WriteoffReport.Row> findWriteoffRows(int reportId) {
        return writeoffDAO.findRows(reportId);
    }

    /**
     * Повертає всі акти перевитрати, найновіші першими.
     * @return усі акти перевитрати, найновіші першими
     */
    public List<OverspendReport> findOverspends() {
        return overspendDAO.findAll();
    }

    /**
     * Повертає роки, за які можна формувати акти: від року найстарішого подорожнього листа до поточного.
     * @return роки в порядку від найновішого до найстарішого
     */
    public List<Integer> availableYears() {
        int current = Year.now().getValue();
        int minYear = Limits.MIN_DATE.getYear();
        int from = tripLogDAO.findEarliestDate()
                .map(d -> Math.max(minYear, Math.min(d.getYear(), current)))
                .orElse(current);

        List<Integer> years = new ArrayList<>();

        for (int year = current; year >= from; year--) {
            years.add(year);
        }
        return years;
    }

    /**
     * Формує акт списання палива за завершений місяць.
     * @param year звітний рік
     * @param month звітний місяць
     * @throws BusinessRuleException якщо формування акта неможливе
     * @throws ValidationException якщо період некоректний
     */
    public void generateWriteoff(int year, int month) {
        YearMonth period = requirePeriod(year, month);
        if (writeoffDAO.existsForMonth(year, month)) {
            throw new BusinessRuleException("Акт списання за " + format(period) + " уже сформовано.");
        }
        List<DriverFuelTotal> totals = collectTotals(period);
        WriteoffReport report = new WriteoffReport(0, year, month, LocalDate.now());
        try {
            database.inTransaction(() -> {
                writeoffDAO.insert(report);
                for (DriverFuelTotal total : totals) {
                    writeoffDAO.insertRow(createWriteoffRow(report.getId(), total, period));
                }
            });
        } catch (RuntimeException e) {
            report.setId(0);
            throw e;
        }
    }

    /**
     * Формує рядок акта списання палива.
     * @param reportId ідентифікатор акта
     * @param total накопичені показники витрати
     * @param period звітний період
     * @return сформований рядок акта списання
     * @throws BusinessRuleException якщо немає чинного договору
     */
    private WriteoffReport.Row createWriteoffRow(
            int reportId,
            DriverFuelTotal total,
            YearMonth period
    ) {
        double price = priceOnMonthEnd(total.fuel, period);
        double mileage = Rounding.round2(total.mileage);
        double writtenOff = Rounding.round2(Math.min(total.normative, total.actual));
        double cost = Rounding.round2(writtenOff * price);
        return new WriteoffReport.Row(0, reportId, total.driver, total.fuel, mileage, writtenOff, price, cost);
    }

    /**
     * Формує акти перевитрати палива за звітний місяць.
     * @param year звітний рік
     * @param month звітний місяць
     * @param thresholdPercent допустимий поріг відхилення
     * @return сформовані акти перевитрати
     * @throws BusinessRuleException якщо формування неможливе
     * @throws ValidationException якщо параметри некоректні
     */
    public List<OverspendReport> generateOverspend(int year, int month, double thresholdPercent) {
        InputValidator.requireNonNegative(thresholdPercent, "Поріг відхилення, %");
        YearMonth period = requirePeriod(year, month);
        if (overspendDAO.existsForMonth(year, month)) {
            throw new BusinessRuleException(
                    "Акти перевитрати за " + format(period)
                            + " уже сформовано. "
                            + "Щоб сформувати заново, "
                            + "видаліть незатверджені акти."
            );
        }
        List<OverspendReport> created = new ArrayList<>();
        for (DriverFuelTotal total : collectTotals(period)) {
            double deviation = Rounding.round2(total.actual - total.normative);
            if (deviation <= 0) {
                continue;
            }
            double percent = total.normative == 0 ? Double.POSITIVE_INFINITY : deviation / total.normative * PERCENT;
            if (percent <= thresholdPercent) {
                continue;
            }
            created.add(createOverspendReport(total, period, deviation));
        }
        try {
            database.inTransaction(() -> created.forEach(overspendDAO::insert));
        } catch (RuntimeException e) {
            created.forEach(act -> act.setId(0));
            throw e;
        }
        return created;
    }

    /**
     * Створює акт перевитрати палива для водія.
     * @param total накопичені показники витрати
     * @param period звітний період
     * @param deviation кількість перевитраченого палива
     * @return сформований акт перевитрати
     * @throws BusinessRuleException якщо немає чинного договору
     */
    private OverspendReport createOverspendReport(
            DriverFuelTotal total,
            YearMonth period,
            double deviation
    ) {
        double price = priceOnMonthEnd(total.fuel, period);
        return new OverspendReport(
                0,
                total.driver,
                period.getYear(),
                period.getMonthValue(),
                total.fuel,
                LocalDate.now(),
                Rounding.round2(total.normative),
                Rounding.round2(total.actual),
                deviation,
                price,
                calculator.deviationCost(deviation, price)
        );
    }

    /**
     * Зберігає результати розгляду акта перевитрати.
     * @param id ідентифікатор акта
     * @param reason причина перевитрати
     * @param decision прийняте рішення
     * @param status новий статус акта
     * @throws BusinessRuleException якщо акт не знайдено або вже затверджено
     * @throws ValidationException якщо дані некоректні
     */
    public void reviewOverspend(
            int id,
            String reason,
            OverspendReport.Decision decision,
            OverspendReport.Status status
    ) {
        InputValidator.requireNotNull(status, "Статус");

        OverspendReport act = requireOverspend(id);

        if (act.getStatus() == OverspendReport.Status.APPROVED) {
            throw new BusinessRuleException("Затверджений акт не редагується.");
        }

        String cleanReason = reason == null || reason.isBlank() ? null : reason.trim();

        if (cleanReason != null && cleanReason.length() > MAX_REASON_LENGTH) {
            throw new ValidationException("Причина не може бути довшою за " + MAX_REASON_LENGTH + " символів.");
        }

        if (status == OverspendReport.Status.APPROVED && (decision == null || cleanReason == null)) {
            throw new ValidationException("Для затвердження акта вкажіть причину й рішення.");
        }

        act.applyReview(cleanReason, decision, status);
        overspendDAO.updateReview(act);
    }

    /**
     * Видаляє незатверджений акт перевитрати.
     * @param id ідентифікатор акта
     * @throws BusinessRuleException якщо акт не знайдено або вже затверджено
     */
    public void deleteOverspend(int id) {
        OverspendReport act = requireOverspend(id);
        if (act.getStatus() == OverspendReport.Status.APPROVED) {
            throw new BusinessRuleException("Затверджений акт не видаляється.");
        }
        overspendDAO.delete(id);
    }

    /**
     * Видаляє акт списання, якщо за цей місяць немає затверджених актів перевитрати
     * (інакше місяць відкрився б для змін).
     * @param reportId акт списання
     * @throws BusinessRuleException якщо акт не знайдено або є затверджена перевитрата
     */
    public void deleteWriteOff(int reportId) {
        WriteoffReport report = writeoffDAO.findById(reportId)
                .orElseThrow(() -> new BusinessRuleException("Акт списання не знайдено."));

        if (overspendDAO.existsApprovedForMonth(report.getYear(), report.getMonth())) {
            throw new BusinessRuleException(
                    "За " + format(report.getPeriod())
                            + " є затверджені акти перевитрати. "
                            + "Видалення акта списання відкрило б місяць для змін, тому воно неможливе."
            );
        }
        writeoffDAO.delete(reportId);
    }

    /**
     * Форматує період як мм.рррр.
     * @param period звітний місяць і рік
     * @return звітний період у форматі ММ.РРРР
     */
    private static String format(YearMonth period) {
        return String.format("%02d.%d", period.getMonthValue(), period.getYear());
    }

    /**
     * Знаходить акт перевитрати за ідентифікатором.
     * @param id ідентифікатор акта
     * @return знайдений акт перевитрати
     * @throws BusinessRuleException якщо акт не знайдено
     */
    private OverspendReport requireOverspend(int id) {
        return overspendDAO.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Акт перевитрати не знайдено."));
    }

    /**
     * Перевіряє, що місяць коректний і завершений, і повертає його як період.
     * @param year звітний рік
     * @param month номер звітного місяця
     * @return перевірений звітний місяць
     * @throws ValidationException якщо номер місяця менший за 1 або більший за 12 або рік менший за мінімальний
     * @throws BusinessRuleException якщо звітний місяць ще не завершився
     */
    private YearMonth requirePeriod(int year, int month) {
        int minYear = Limits.MIN_DATE.getYear();
        if (month < 1 || month > 12) {
            throw new ValidationException("Можна вказати місяць лише за номерами від 1 (Січень) до 12 (Грудень).");
        }
        if (year < minYear) {
            throw new ValidationException("Рік має бути не меншим за " + minYear + ".");
        }
        YearMonth period = YearMonth.of(year, month);
        if (!period.isBefore(YearMonth.now())) {
            throw new BusinessRuleException("Акти формуються лише за місяць, що завершився. "
                    + format(period) + " ще не завершився.");
        }
        return period;
    }

    /**
     * Групує витрати палива за водіями та видами палива за завершений звітний місяць.
     * @param period звітний період
     * @return згруповані показники витрати палива
     * @throws BusinessRuleException якщо є відкриті листи або за період немає подорожніх листів
     */
    private List<DriverFuelTotal> collectTotals(YearMonth period) {

        List<TripLog> logs = tripLogDAO.findBetween(period.atDay(1), period.atEndOfMonth());

        long openCount = logs.stream()
                .filter(log -> log.getStatus() == TripLog.Status.OPEN)
                .count();

        if (openCount > 0) {
            throw new BusinessRuleException(String.format(
                    "За %s є відкриті подорожні листи (%d). "
                            + "Закрийте їх перед формуванням актів.",
                    format(period), openCount)
            );
        }

        Map<DriverFuelKey, DriverFuelTotal> grouped = new LinkedHashMap<>();

        for (TripLog log : logs) {
            Driver driver = log.getDriver();
            FuelType fuel = log.getBus().getModel().getFuel();
            DriverFuelKey key = new DriverFuelKey(driver.getId(), fuel.getId());
            DriverFuelTotal total = grouped.computeIfAbsent(key, _ -> new DriverFuelTotal(driver, fuel));

            total.add(calculator.calculateClosed(log, dispenseDAO.sumByTripLog(log.getId())));
        }

        if (grouped.isEmpty()) {
            throw new BusinessRuleException("За " + format(period) + " немає подорожніх листів.");
        }

        List<DriverFuelTotal> result = new ArrayList<>(grouped.values());

        result.sort(Comparator.comparing((DriverFuelTotal total) -> total.driver.getFullName())
                .thenComparing(total -> total.fuel.getName()));
        return result;
    }

    /**
     * Знаходить ціну палива за договором, чинним на останній день місяця.
     * @param fuel вид палива
     * @param period звітний місяць і рік
     * @return ціна одиниці палива за договором на останній день місяця
     * @throws BusinessRuleException якщо на останній день місяця немає договору для цього палива
     */
    private double priceOnMonthEnd(FuelType fuel, YearMonth period) {
        return contractDAO.findPriceOn(fuel.getId(), period.atEndOfMonth())
                .orElseThrow(() -> new BusinessRuleException("На " + period.atEndOfMonth()
                        + " немає чинного договору постачання палива «" + fuel.getName() + "»."))
                .getPrice();
    }

    /**
     * Запис призначений для ідентифікації групи витрат за водієм та видом палива.
     * @param driverId ідентифікатор водія
     * @param fuelId ідентифікатор виду палива
     */
    private record DriverFuelKey(int driverId, int fuelId) {
    }

    /**
     * Клас призначений для підсумовування витрат одного виду палива за подорожніми листами одного водія.
     */
    private static final class DriverFuelTotal {

        private final Driver driver;
        private final FuelType fuel;
        private double mileage;
        private double normative;
        private double actual;

        /**
         * Створює порожній накопичувач для водія й виду палива.
         * @param driver водій
         * @param fuel вид палива
         */
        private DriverFuelTotal(Driver driver, FuelType fuel) {
            this.driver = driver;
            this.fuel = fuel;
        }

        /**
         * Додає до підсумків пробіг, нормативну й фактичну витрату одного листа.
         * @param consumption розрахована витрата за листом
         */
        private void add(FuelConsumptionCalculator.Consumption consumption) {
            mileage += consumption.mileage();
            normative += consumption.normative();
            actual += consumption.actual();
        }
    }
}