package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.OverspendReport;

/**
 * Клас призначений для доступу до актів перевитрати палива
 * (таблиця {@code overspend_report})разом із водієм і паливом.
 * Акти лише створюються, переглядаються (змінюються саме причина, рішення і статус) та видаляються.
 */
public class OverspendReportDAO extends BaseDAO<OverspendReport> {

    private static final String SELECT = "SELECT o.id AS o_id, o.report_year, o.report_month, o.created_at, "
            + "o.norm, o.actual, o.deviation, o.price, o.cost, o.reason, o.decision, o.status AS o_status, "
            + DriverDAO.DRIVER_COLUMNS
            + ", "
            + FuelTypeDAO.FUEL_COLUMNS
            + " FROM overspend_report o"
            + " JOIN driver d ON d.id = o.driver_id"
            + " JOIN fuel f ON f.id = o.fuel_id";

    private static final RowMapper<OverspendReport> MAPPER = rs -> {
        OverspendReport report = new OverspendReport(
                rs.getInt("o_id"),
                DriverDAO.readDriverWithoutBus(rs),
                rs.getInt("report_year"),
                rs.getInt("report_month"),
                FuelTypeDAO.readJoined(rs),
                readDate(rs, "created_at"),
                rs.getDouble("norm"),
                rs.getDouble("actual"),
                rs.getDouble("deviation"),
                rs.getDouble("price"),
                rs.getDouble("cost")
        );

        String decision = rs.getString("decision");

        report.applyReview(
                rs.getString("reason"),
                decision == null ? null : OverspendReport.Decision.fromLabel(decision),
                OverspendReport.Status.fromLabel(rs.getString("o_status"))
        );

        return report;
    };

    /**
     * Створює DAO актів перевитрати.
     * @param database менеджер бази даних
     */
    public OverspendReportDAO(DatabaseManager database) {
        super(database, new Source<>(
                "overspend_report",
                SELECT,
                "o.id",
                "o.report_year DESC, o.report_month DESC, d.full_name",
                MAPPER
        ));
    }

    /**
     * Перевіряє наявність актів перевитрати за місяць.
     * @param year рік
     * @param month місяць (з Січня по Грудень)
     * @return {@code true}, якщо акти є
     */
    public boolean existsForMonth(int year, int month) {
        return exists(
                "SELECT COUNT(*) FROM overspend_report WHERE report_year = ? AND report_month = ?",
                year,
                month
        );
    }

    /**
     * Перевіряє наявність затверджених актів перевитрати за місяць.
     * @param year рік
     * @param month місяць (з Січня по Грудень)
     * @return {@code true}, якщо є затверджений акт
     */
    public boolean existsApprovedForMonth(int year, int month) {
        return exists(
                "SELECT COUNT(*) FROM overspend_report "
                        + "WHERE report_year = ? AND report_month = ? AND status = ?",
                year,
                month,
                OverspendReport.Status.APPROVED.getLabel()
        );
    }

    /**
     * Зберігає причину, рішення й статус акта.
     * @param report акт зі зміненим розглядом
     */
    public void updateReview(OverspendReport report) {
        requireChanged(executeUpdate(
                "UPDATE overspend_report SET reason = ?, decision = ?, status = ? WHERE id = ?",
                report.getReason(),
                decisionLabel(report),
                report.getStatus().getLabel(),
                report.getId()
        ));
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO overspend_report (driver_id, report_year, report_month, fuel_id, "
                + "created_at, norm, actual, deviation, price, cost, reason, decision, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param r запис {@code OverspendReport} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(OverspendReport r) {
        return new Object[]{
                r.getDriver().getId(),
                r.getYear(),
                r.getMonth(),
                r.getFuel().getId(),
                r.getCreatedAt(),
                r.getNorm(),
                r.getActual(),
                r.getDeviation(),
                r.getPrice(),
                r.getCost(),
                r.getReason(),
                decisionLabel(r),
                r.getStatus().getLabel()
        };
    }

    /**
     * Повертає текстову назву рішення акта або {@code null}, якщо рішення ще немає.
     * @param report акт для перегляду або обробки
     * @return назва рішення або {@code null}, якщо його ще немає
     */
    private static String decisionLabel(OverspendReport report) {
        return report.getDecision() == null ? null : report.getDecision().getLabel();
    }
}