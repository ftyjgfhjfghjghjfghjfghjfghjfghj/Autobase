package org.course.project.db;

import org.course.project.exceptions.DatabaseException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Клас призначений для керування підключенням до SQLite.
 * Створює базу зі схеми, перевіряє наявність контрольної таблиці
 * під час відкриття файлу та виконує операції в транзакції.
 */
public class DatabaseManager implements AutoCloseable {

    private static final String SCHEMA_RESOURCE = "/schema.sql";
    private static final String CONTROL_TABLE = "trip_log";

    private Connection connection;
    private Path file;

    /**
     * Створює менеджер без підключення; базу потрібно створити або відкрити.
     */
    public DatabaseManager() {
    }

    /**
     * Створює нову базу даних за схемою застосунку. Якщо схему застосувати не вдалося, створений файл видаляється.
     * @param target шлях до нового файлу бази
     * @throws DatabaseException якщо файл уже існує або створення таблиць не вдалося
     */
    public void create(Path target) {
        if (Files.exists(target)) {
            throw new DatabaseException("Файл уже існує: " + target.getFileName());
        }
        connect(target);
        try {
            applySchema();
        } catch (DatabaseException e) {
            close();
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
            }
            throw e;
        }
    }

    /**
     * Відкриває наявну базу даних і за потреби оновлює її структуру до поточної.
     * @param source шлях до файлу бази
     * @throws DatabaseException якщо файл не знайдено, пошкоджений або не є базою цього застосунку
     */
    public void open(Path source) {
        if (!Files.isRegularFile(source)) {
            throw new DatabaseException("Файл не знайдено: " + source);
        }
        connect(source);
        boolean found;
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT 1 FROM sqlite_master WHERE type='table' AND name='" + CONTROL_TABLE + "'"
             )) {
            found = rs.next();
        } catch (SQLException e) {
            close();
            throw new DatabaseException("Файл пошкоджений або не є базою даних SQLite.", e);
        }
        if (!found) {
            close();
            throw new DatabaseException("Обраний файл не є базою даних цього застосунку.");
        }
    }

    /**
     * Перевіряє, чи база наразі не підключена.
     * @return {@code true}, якщо підключення відсутнє або закрите
     */
    public boolean isClosed() {
        try {
            return connection == null || connection.isClosed();
        } catch (SQLException e) {
            return true;
        }
    }

    /**
     * Повертає активне підключення.
     * @return підключення до бази
     * @throws DatabaseException якщо базу не відкрито
     */
    public Connection getConnection() {
        if (isClosed()) {
            throw new DatabaseException("База даних не відкрита. Створіть або завантажте базу.");
        }
        return connection;
    }

    /**
     * Виконує дію в транзакції: за успіху фіксує зміни, за винятку скасовує їх.
     * Якщо транзакція вже відкрита, дія виконується в її межах.
     * @param action дія, що змінює дані
     * @throws DatabaseException якщо не вдалося виконати операцію JDBC з транзакцією
     */
    public void inTransaction(Runnable action) {
        Connection c = getConnection();
        try {
            if (!c.getAutoCommit()) {
                action.run();
                return;
            }
            c.setAutoCommit(false);
            try {
                action.run();
                c.commit();
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Помилка транзакції: " + e.getMessage(), e);
        }
    }

    /**
     * Копіює файл відкритої бази даних (для функції її вивантаження); наявний файл призначення перезаписується.
     * @param target шлях до файлу копії
     * @throws DatabaseException якщо базу не відкрито або копіювання не вдалося
     */
    public void copyTo(Path target) {
        if (isClosed()) {
            throw new DatabaseException("База даних не відкрита. Створіть або завантажте базу.");
        }
        try {
            Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new DatabaseException("Не вдалося скопіювати файл бази даних: " + e.getMessage(), e);
        }
    }

    /**
     * Закриває підключення. Повторний виклик безпечний.
     */
    @Override
    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
        connection = null;
        file = null;
    }

    /**
     * Відкриває підключення до файлу SQLite та вмикає перевірку зовнішніх ключів.
     * @param target шлях до файлу бази даних
     * @throws DatabaseException якщо не вдалося відкрити або налаштувати підключення
     */
    private void connect(Path target) {
        close();
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + target.toAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
            file = target;
        } catch (SQLException e) {
            close();
            throw new DatabaseException("Не вдалося підключитися до бази: " + e.getMessage(), e);
        }
    }

    /**
     * Створює таблиці й індекси зі схеми застосунку в одній транзакції.
     * @throws DatabaseException якщо виконання SQL-схеми завершилося помилкою
     */
    private void applySchema() {
        String script = readSchema();
        inTransaction(() -> {
            try (Statement st = connection.createStatement()) {
                for (String sql : script.split(";")) {
                    if (!sql.isBlank()) {
                        st.execute(sql);
                    }
                }
            } catch (SQLException e) {
                throw new DatabaseException("Помилка створення таблиць: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Читає SQL-схему з ресурсів, пропускаючи рядки-коментарі.
     * @return текст SQL-схеми з ресурсів застосунку
     * @throws DatabaseException якщо ресурс схеми відсутній або його не вдалося прочитати
     */
    private String readSchema() {
        InputStream in = DatabaseManager.class.getResourceAsStream(SCHEMA_RESOURCE);
        if (in == null) {
            throw new DatabaseException("Не знайдено джерело схеми: " + SCHEMA_RESOURCE);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().startsWith("--")) {
                    sb.append(line).append('\n');
                }
            }
        } catch (IOException e) {
            throw new DatabaseException("Не вдалося прочитати схему бази даних", e);
        }
        return sb.toString();
    }
}