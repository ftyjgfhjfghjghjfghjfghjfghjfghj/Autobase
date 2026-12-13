package org.course.project.services;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Клас призначений для читання налаштувань застосунку з файлу властивостей.
 */
public class AppSettings {

    public static final double DEFAULT_OVERSPEND_THRESHOLD_PERCENT = 5.0;
    private static final String THRESHOLD_KEY = "overspend.threshold.percent";
    private final Properties properties = new Properties();

    /**
     * Читає налаштування з файлу, якщо він існує.
     * @param file шлях до файлу налаштувань
     * @throws SettingsException якщо файл існує, але його не вдалося прочитати
     */
    public AppSettings(Path file) {
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                properties.load(in);
            } catch (IOException e) {
                throw new SettingsException("Не вдалося прочитати файл налаштувань " + file.getFileName(), e);
            }
        }
    }

    /**
     * Повертає поріг відхилення фактичної витрати від нормативної, після якого формується акт перевитрати.
     * @return поріг у відсотках; значення за замовчуванням, якщо налаштування відсутнє, некоректне або від'ємне
     */
    public double getOverspendThresholdPercent() {
        String text = properties.getProperty(THRESHOLD_KEY);
        if (text == null) {
            return DEFAULT_OVERSPEND_THRESHOLD_PERCENT;
        }
        try {
            double value = Double.parseDouble(text);
            return value >= 0 ? value : DEFAULT_OVERSPEND_THRESHOLD_PERCENT;
        } catch (NumberFormatException e) {
            return DEFAULT_OVERSPEND_THRESHOLD_PERCENT;
        }
    }

    /**
     * Клас призначений для представлення помилок роботи з налаштуваннями застосунку.
     */
    public static class SettingsException extends RuntimeException {

        /**
         * Створює виняток із повідомленням та першопричиною.
         * @param message текст повідомлення
         * @param cause початковий виняток
         */
        public SettingsException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}