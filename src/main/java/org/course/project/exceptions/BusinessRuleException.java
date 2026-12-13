package org.course.project.exceptions;

/**
 * Клас призначений для повідомлення про операцію, заборонену правилами автобази.
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * Створює виняток із повідомленням про помилку.
     * @param message текст повідомлення про помилку
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}