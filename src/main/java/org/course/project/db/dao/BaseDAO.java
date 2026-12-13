package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.DatabaseException;
import org.course.project.models.Entity;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Клас призначений для читання та збереження записів через JDBC.
 * Використовує SQL-запити й правила перетворення рядків, які надає конкретний DAO.
 * @param <T> тип сутності
 */
public abstract class BaseDAO<T extends Entity> {

    /**
     * Перетворює поточний рядок {@link ResultSet} на об'єкт.
     * @param <R> тип результату
     */
    @FunctionalInterface
    public interface RowMapper<R> {

        /**
         * Читає поточний рядок результату.
         * @param rs результат запиту, встановлений на потрібному рядку
         * @return прочитаний об'єкт
         * @throws SQLException якщо колонку не вдалося прочитати
         */
        R map(ResultSet rs) throws SQLException;
    }

    /**
     * Опис джерела даних сутності: таблиця, базовий SELECT, колонка ключа, сортування та мапер.
     * @param <T> тип сутності
     * @param table назва таблиці (для DELETE)
     * @param select запит SELECT без WHERE та ORDER BY
     * @param idColumn назва колонки ключа в запиті SELECT (якщо є псевдонім, то повертає його також)
     * @param orderBy сортування за замовчуванням
     * @param mapper перетворення рядка результату на сутність
     */
    protected record Source<T>(String table, String select, String idColumn, String orderBy, RowMapper<T> mapper) {
    }

    private final DatabaseManager database;
    private final Source<T> source;

    /**
     * Створює DAO для заданого джерела даних.
     * @param database підключення до бази
     * @param source опис джерела даних сутності
     */
    protected BaseDAO(DatabaseManager database, Source<T> source) {
        this.database = database;
        this.source = source;
    }

    /**
     * Повертає менеджер бази даних, з яким працює DAO.
     * @return менеджер бази даних, з яким працює DAO
     */
    protected DatabaseManager database() {
        return database;
    }

    /**
     * Повертає всі записи в порядку за замовчуванням.
     * @return список сутностей
     */
    public List<T> findAll() {
        return query(source.select() + " ORDER BY " + source.orderBy());
    }

    /**
     * Шукає запис за ключем.
     * @param id ідентифікатор запису
     * @return знайдена сутність або порожнє значення
     */
    public Optional<T> findById(int id) {
        return queryOne(source.select() + " WHERE " + source.idColumn() + " = ?", id);
    }

    /**
     * Додає запис і присвоює сутності згенерований ключ.
     * @param entity нова сутність
     * @throws UnsupportedOperationException якщо DAO не підтримує вставку
     * @throws BusinessRuleException якщо запис дублює наявний
     * @throws DatabaseException якщо вставка не вдалася
     */
    public void insert(T entity) {
        validate(entity);
        entity.setId(executeInsert(insertSql(), insertValues(entity)));
    }

    /**
     * Оновлює запис за ключем сутності.
     * @param entity змінена сутність
     * @throws UnsupportedOperationException якщо DAO не підтримує оновлення
     * @throws BusinessRuleException якщо запис дублює наявний
     * @throws DatabaseException якщо запис не знайдено або оновлення не вдалося
     */
    public void update(T entity) {
        validate(entity);
        Object[] values = columnValues(entity);
        Object[] withId = Arrays.copyOf(values, values.length + 1);
        withId[values.length] = entity.getId();
        requireChanged(executeUpdate(updateSql(), withId));
    }

    /**
     * Видаляє запис за ключем.
     * @param id ідентифікатор запису
     * @throws DatabaseException якщо запис не знайдено або він пов'язаний з іншими записами
     */
    public void delete(int id) {
        requireChanged(executeUpdate("DELETE FROM " + source.table() + " WHERE id = ?", id));
    }

    /**
     * Повертає SQL-запит на вставки з параметрами {@code ?} для значень {@link #insertValues}.
     * @return SQL вставки з параметрами {@code ?} для значень {@link #insertValues}
     * @throws UnsupportedOperationException якщо конкретний DAO не визначив цю операцію
     */
    protected String insertSql() {
        throw new UnsupportedOperationException("Вставка не підтримується для " + source.table());
    }

    /**
     * Повертає SQL-запит на оновлення; останній параметр {@code ?} ключ запису.
     * @return SQL оновлення; останній параметр {@code ?} ключ запису
     * @throws UnsupportedOperationException якщо конкретний DAO не визначив цю операцію
     */
    protected String updateSql() {
        throw new UnsupportedOperationException("Оновлення не підтримується для " + source.table());
    }

    /**
     * Визначає значення полів у порядку параметрів оновлення без ідентифікатора запису.
     * @param entity сутність
     * @return значення параметрів
     * @throws UnsupportedOperationException якщо конкретний DAO не визначив цю операцію
     */
    protected Object[] columnValues(T entity) {
        throw new UnsupportedOperationException("Значення колонок не задано для " + source.table());
    }

    /**
     * Готує параметри для додавання запису, за замовчуванням використовуючи {@link #columnValues}.
     * @param entity сутність
     * @return значення параметрів
     */
    protected Object[] insertValues(T entity) {
        return columnValues(entity);
    }

    /**
     * Дає дочірньому DAO можливість перевірити запис перед збереженням. Базова реалізація пропускає перевірку.
     * @param entity сутність, що зберігається
     * @throws BusinessRuleException якщо збереження порушує правило
     */
    protected void validate(T entity) {
    }

    /**
     * Виконує запит і перетворює рядки результату за маппером сутності цього DAO.
     * @param sql запит SQL
     * @param params значення параметрів
     * @return список сутностей
     */
    protected List<T> query(String sql, Object... params) {
        return queryAs(sql, source.mapper(), params);
    }


    /**
     * Виконує запит та повертає першу знайдену сутність.
     * @param sql запит SQL
     * @param params параметри запиту
     * @return знайдена сутність або порожнє значення
     */
    protected Optional<T> queryOne(String sql, Object... params) {
        return Optional.ofNullable(queryScalar(sql, source.mapper(), null, params));
    }

    /**
     * Виконує запит із власним маппером для рядків, що не є сутністю цього DAO.
     * @param <R> тип елемента результату
     * @param sql запит SQL
     * @param mapper перетворення рядка результату
     * @param params значення параметрів
     * @return список прочитаних об'єктів
     */
    @SuppressWarnings("SqlSourceToSinkFlow")
    protected <R> List<R> queryAs(String sql, RowMapper<R> mapper, Object... params) {
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<R> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /**
     * Виконує запит та повертає значення першого рядка.
     * @param <R> тип результату
     * @param sql запит SQL
     * @param mapper перетворення рядка результату
     * @param defaultValue значення за відсутності рядків
     * @param params параметри запиту
     * @return отримане значення або значення за замовчуванням
     * @throws DatabaseException якщо виконання запиту не вдалося
     */
    private <R> R queryScalar(String sql, RowMapper<R> mapper, R defaultValue, Object... params) {
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper.map(rs) : defaultValue;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /**
     * Виконує запит, що повертає числове значення.
     * @param sql запит SQL
     * @param params параметри запиту
     * @return число з першої колонки першого рядка або 0
     */
    protected double queryDouble(String sql, Object... params) {
        return queryScalar(sql, rs -> rs.getDouble(1), 0.0, params);
    }

    /**
     * Виконує запит, що повертає текстове значення.
     * @param params параметри запиту
     * @return текст із першої колонки першого рядка або null
     */
    protected String queryString(Object... params) {
        return queryScalar("SELECT MIN(trip_log_date) FROM trip_log", rs -> rs.getString(1), null, params);
    }

    /**
     * Виконує INSERT і повертає згенерований ключ.
     * @param sql запит INSERT
     * @param params значення параметрів
     * @return згенерований ключ
     * @throws DatabaseException якщо запис не створено
     */
    @SuppressWarnings("SqlSourceToSinkFlow")
    protected int executeInsert(String sql, Object... params) {
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DatabaseException("Запис не створено.");
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /**
     * Виконує запит на оновлення або видалення записів.
     * @param sql параметризований SQL-запит
     * @param params значення параметрів запиту
     * @return кількість змінених записів
     * @throws DatabaseException якщо виконання запиту завершилося помилкою
     */
    @SuppressWarnings("SqlSourceToSinkFlow")
    protected int executeUpdate(String sql, Object... params) {
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /**
     * Перевіряє, що запит {@code SELECT COUNT(*)} повертає додатне число.
     * @param countSql запит, що повертає кількість рядків
     * @param params значення параметрів
     * @return {@code true}, якщо така кількість більша за нуль
     */
    protected boolean exists(String countSql, Object... params) {
        return queryDouble(countSql, params) > 0;
    }

    /**
     * Сумує кількість за резервуаром до вказаної дати включно та, за потреби, лише після іншої дати.
     * @param table таблиця операцій по резервуару (надходження, видачі)
     * @param dateColumn колонка з датою й часом операції
     * @param tankId резервуар
     * @param afterExclusive нижня межа дати (не включно) або {@code null}
     * @param upToInclusive верхня межа дати (включно)
     * @return сума кількості
     */
    protected double sumQuantity(
            String table,
            String dateColumn,
            int tankId,
            LocalDate afterExclusive,
            LocalDate upToInclusive
    ) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM "
                + table + " WHERE tank_id = ? AND date(" + dateColumn + ") <= ?";
        if (afterExclusive == null) {
            return queryDouble(sql, tankId, upToInclusive);
        }
        return queryDouble(sql + " AND date(" + dateColumn + ") > ?", tankId, upToInclusive, afterExclusive);
    }

    /**
     * Перевіряє відсутність дубліката сутності.
     * @param message повідомлення про дублікат
     * @param excludeId ідентифікатор запису, який не враховується
     * @param condition умова
     * @throws BusinessRuleException якщо знайдено дублікат
     */
    protected void requireNoDuplicate(
            String message,
            int excludeId,
            Predicate<T> condition) {

        for (T item : findAll()) {
            if (item.getId() != excludeId
                    && condition.test(item)) {

                throw new BusinessRuleException(message);
            }
        }
    }

    /**
     * Перевіряє, що операція змінила хоча б один рядок.
     * @param changedRows кількість змінених рядків
     * @throws DatabaseException якщо жоден рядок не змінено
     */
    protected void requireChanged(int changedRows) {
        if (changedRows == 0) {
            throw new DatabaseException("Запис не знайдено, можливо, його вже видалено.");
        }
    }

    /**
     * Читає дату, збережену текстом у форматі ISO.
     * @param rs результат запиту
     * @param column назва колонки
     * @return дата або {@code null}, якщо значення відсутнє
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    protected static LocalDate readDate(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalDate.parse(text);
    }

    /**
     * Читає булеве значення, збережене як 0 або 1.
     * @param rs результат запиту
     * @param column назва колонки
     * @return {@code true}, якщо в колонці 1
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    protected static boolean readFlag(ResultSet rs, String column) throws SQLException {
        return rs.getInt(column) == 1;
    }

    /**
     * Перетворює булеве значення на 0 або 1 для збереження.
     * @param value булеве значення
     * @return 1 для {@code true}, інакше 0
     */
    protected static int toFlag(boolean value) {
        return value ? 1 : 0;
    }

    /**
     * Прив'язує параметри до підготовленого SQL-запиту.
     * @param statement підготовлений SQL-запит
     * @param params значення параметрів
     * @throws SQLException якщо не вдалося прив'язати параметр
     */
    private void bind(
            PreparedStatement statement,
            Object[] params
    ) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            int index = i + 1;

            switch (params[i]) {
                case null -> statement.setNull(index, Types.NULL);
                case LocalDateTime dateTime -> statement.setString(
                        index,
                        dateTime.truncatedTo(ChronoUnit.SECONDS).toString()
                );
                case LocalTime time -> statement.setString(index, time.truncatedTo(ChronoUnit.SECONDS).toString());
                case LocalDate date -> statement.setString(index, date.toString());
                default -> statement.setObject(index, params[i]);
            }
        }
    }

    /**
     * Перетворює помилку JDBC на {@link DatabaseException} із повідомленням, зрозумілим користувачу.
     * @param e початковий виняток JDBC
     * @return виняток доступу до бази зі зрозумілим повідомленням
     */
    private DatabaseException translate(SQLException e) {
        String m = String.valueOf(e.getMessage());
        if (m.contains("FOREIGN KEY")) {
            return new DatabaseException(
                    "Операція неможлива: запис пов'язаний з іншими записами або посилається на неіснуючий.", e
            );
        }
        if (m.contains("UNIQUE")) {
            return new DatabaseException("Запис із такими значеннями вже існує.", e);
        }
        if (m.contains("NOT NULL")) {
            return new DatabaseException("Не заповнено обов'язкове поле.", e);
        }
        if (m.contains("CHECK")) {
            return new DatabaseException("Порушено обмеження CHECK у базі даних.\nДеталі: " + m, e);
        }
        return new DatabaseException("Помилка бази даних: " + m, e);
    }
}