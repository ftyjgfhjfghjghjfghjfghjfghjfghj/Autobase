package org.course.project.exceptions;

/**
 * Клас призначений для повідомлення про відсутнє або некоректне значення поля.
 */
public class ValidationException extends RuntimeException {

    /**
     * Створює виняток із повідомленням про помилку.
     * @param message текст повідомлення про помилку
     */
    public ValidationException(String message) {
        super(message);
    }
}