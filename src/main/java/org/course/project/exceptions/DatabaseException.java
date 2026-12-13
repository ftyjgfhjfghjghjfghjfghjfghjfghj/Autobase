package org.course.project.exceptions;

/**
 * Клас призначений для передавання повідомлення про помилку доступу до бази даних і,
 * за наявності, її початкової причини.
 */
public class DatabaseException extends RuntimeException {

    /**
     * Створює виняток із повідомленням про помилку.
     * @param message текст повідомлення про помилку
     */
    public DatabaseException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням про помилку та зберігає її причину.
     * @param message текст повідомлення про помилку
     * @param cause початкова причина помилки
     */
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}