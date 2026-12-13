package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.WriteoffReport;

import java.util.List;

/**
 * Клас призначений для доступу до актів списання палива:
 * заголовків ({@code writeoff_report}) та їхніх рядків ({@code writeoff_row}).
 * Рядки видаляються разом з актом каскадно на рівні бази даних.
 */
public class WriteoffDAO extends BaseDAO<WriteoffReport> {

    private static final String SELECT = "SELECT id, report_year, report_month, created_at FROM writeoff_report";

    private static final RowMapper<WriteoffReport> MAPPER = rs -> new WriteoffReport(
            rs.getInt("id"),
            rs.getInt("report_year"),
            rs.getInt("report_month"),
            readDate(rs, "created_at")
    );

    private static final String ROW_SELECT = "SELECT w.id AS w_id, w.report_id, w.mileage, w.written_off, "
            + "w.price, w.cost, " + DriverDAO.DRIVER_COLUMNS + ", " + FuelTypeDAO.FUEL_COLUMNS
            + " FROM writeoff_row w"
            + " JOIN driver d ON d.id = w.driver_id"
            + " JOIN fuel f ON f.id = w.fuel_id";

    private static final RowMapper<WriteoffReport.Row> ROW_MAPPER = rs -> new WriteoffReport.Row(
            rs.getInt("w_id"),
            rs.getInt("report_id"),
            DriverDAO.readDriverWithoutBus(rs),
            FuelTypeDAO.readJoined(rs),
            rs.getDouble("mileage"),
            rs.getDouble("written_off"),
            rs.getDouble("price"),
            rs.getDouble("cost")
    );

    /**
     * Створює DAO актів списання.
     * @param database менеджер бази даних
     */
    public WriteoffDAO(DatabaseManager database) {
        super(database, new Source<>(
                "writeoff_report",
                SELECT, "id",
                "report_year DESC, report_month DESC",
                MAPPER
        ));
    }

    /**
     * Перевіряє наявність акта списання за місяць.
     * @param year рік
     * @param month місяць (з Січня по Грудень)
     * @return {@code true}, якщо акт існує
     */
    public boolean existsForMonth(int year, int month) {
        return exists(
                "SELECT COUNT(*) FROM writeoff_report WHERE report_year = ? AND report_month = ?",
                year,
                month
        );
    }

    /**
     * Повертає рядки акта списання.
     * @param reportId акт
     * @return рядки, відсортовані за іменем водія та назвою палива
     */
    public List<WriteoffReport.Row> findRows(int reportId) {
        return queryAs(ROW_SELECT + " WHERE w.report_id = ? ORDER BY d.full_name, f.name", ROW_MAPPER, reportId);
    }

    /**
     * Додає рядок акта списання й присвоює йому згенерований ключ.
     * @param row новий рядок
     */
    public void insertRow(WriteoffReport.Row row) {
        row.setId(executeInsert(
                "INSERT INTO writeoff_row (report_id, driver_id, fuel_id, mileage, "
                        + "written_off, price, cost) VALUES (?, ?, ?, ?, ?, ?, ?)",
                row.getReportId(),
                row.getDriver().getId(),
                row.getFuel().getId(),
                row.getMileage(),
                row.getWrittenOff(),
                row.getPrice(),
                row.getCost()
        ));
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO writeoff_report (report_year, report_month, created_at) VALUES (?, ?, ?)";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param r акт списання для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(WriteoffReport r) {
        return new Object[]{r.getYear(), r.getMonth(), r.getCreatedAt()};
    }
}