package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.AdjustmentCoefficient;
import org.course.project.util.InputValidator;

import java.time.LocalDate;
import java.util.*;

/**
 * Клас призначений для доступу до коригуючих коефіцієнтів норми витрати (таблиця {@code coefficient}).
 */
public class AdjustmentCoefficientDAO extends BaseDAO<AdjustmentCoefficient> {

    private static final String SELECT = "SELECT id, name, percent, valid_from, valid_to, created_at FROM coefficient";
    private static final RowMapper<AdjustmentCoefficient> MAPPER = rs -> {
        AdjustmentCoefficient c = new AdjustmentCoefficient(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getDouble("percent"),
                readDate(rs, "valid_from"),
                readDate(rs, "valid_to"));
        c.setCreatedAt(readDate(rs, "created_at"));
        return c;
    };

    /**
     * Створює DAO коефіцієнтів.
     * @param database менеджер бази даних
     */
    public AdjustmentCoefficientDAO(DatabaseManager database) {
        super(database, new Source<>("coefficient", SELECT, "id", "name, valid_from", MAPPER));
    }

    /**
     * Повертає коефіцієнти, прив'язані до подорожнього листа.
     * @param tripLogId подорожній лист
     * @return коефіцієнти листа, відсортовані за назвою
     */
    public List<AdjustmentCoefficient> findByTripLog(int tripLogId) {
        return query("SELECT c.id, c.name, c.percent, c.valid_from, c.valid_to, c.created_at FROM coefficient c "
                        + "JOIN trip_log_coefficient tc ON tc.coefficient_id = c.id "
                        + "WHERE tc.trip_log_id = ? ORDER BY c.name",
                tripLogId
        );
    }

    /**
     * Повертає коефіцієнти для кількох подорожніх листів одним запитом.
     * @param tripLogIds ідентифікатори подорожніх листів
     * @return відповідність ідентифікаторів листів їхнім коефіцієнтам
     */
    public Map<Integer, List<AdjustmentCoefficient>> findByTripLogs(List<Integer> tripLogIds) {
        if (tripLogIds == null || tripLogIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(", ", Collections.nCopies(tripLogIds.size(), "?"));
        String sql = "SELECT tc.trip_log_id, c.id, c.name, c.percent, "
                + "c.valid_from, c.valid_to, c.created_at "
                + "FROM coefficient c "
                + "JOIN trip_log_coefficient tc ON tc.coefficient_id = c.id "
                + "WHERE tc.trip_log_id IN (" + placeholders + ") "
                + "ORDER BY tc.trip_log_id, c.name";

        Map<Integer, List<AdjustmentCoefficient>> result = new LinkedHashMap<>();

        queryAs(sql, rs -> new AbstractMap.SimpleImmutableEntry<>(
                        rs.getInt("trip_log_id"),
                        MAPPER.map(rs)
                ),
                tripLogIds.toArray()).forEach(entry ->
                result.computeIfAbsent(entry.getKey(), _ -> new ArrayList<>()).add(entry.getValue())
        );
        return result;
    }

    /**
     * Додає коефіцієнт; день створення коефіцієнта - поточний.
     * @param coefficient новий коефіцієнт
     */
    @Override
    public void insert(AdjustmentCoefficient coefficient) {
        coefficient.setCreatedAt(LocalDate.now());
        super.insert(coefficient);
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO coefficient (name, percent, valid_from, valid_to, created_at) VALUES (?, ?, ?, ?, ?)";
    }

    /**
     * Готує значення параметрів у порядку, потрібному для додавання запису.
     * @param c запис {@code AdjustmentCoefficient} для збереження
     * @return значення для підставлення в запит INSERT
     */
    @Override
    protected Object[] insertValues(AdjustmentCoefficient c) {
        return new Object[]{c.getName(), c.getPercent(), c.getValidFrom(), c.getValidTo(), c.getCreatedAt()};
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE coefficient SET name = ?, percent = ?, valid_from = ?, valid_to = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param c запис {@code AdjustmentCoefficient} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(AdjustmentCoefficient c) {
        return new Object[]{c.getName(), c.getPercent(), c.getValidFrom(), c.getValidTo()};
    }

    /**
     * Перевіряє унікальність назви коригуючого коефіцієнта без урахування регістру.
     * @param coefficient коригуючий коефіцієнт для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо назва вже використовується
     */
    @Override
    protected void validate(AdjustmentCoefficient coefficient) {
        requireNoDuplicate(
                "Коригуючий коефіцієнт із такою назвою вже існує.",
                coefficient.getId(),
                c -> InputValidator.sameText(c.getName(), coefficient.getName())
        );
    }
}