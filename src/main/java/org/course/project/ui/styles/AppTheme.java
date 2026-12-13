package org.course.project.ui.styles;

import javax.imageio.ImageIO;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * Клас призначений для оформлення застосунку та локалізації діалогів.
 */
public final class AppTheme {

    private static final String ICON_RESOURCE = "/icon.png";
    private static final int ICON_SIZE = 64;
    private static final int ICON_COLOR = 0x2F6FDE;
    private static final int ICON_MARGIN = 2;
    private static final int ICON_RADIUS = 16;
    private static final int ICON_FONT_SIZE = 38;

    /**
     * Забороняє створення екземплярів.
     */
    private AppTheme() {
    }

    /**
     * Встановлює українські написи кнопок і підказок стандартних діалогів.
     */
    public static void applyLocalization() {

        UIManager.put("OptionPane.yesButtonText", "Так");
        UIManager.put("OptionPane.noButtonText", "Ні");
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("OptionPane.cancelButtonText", "Скасувати");
        UIManager.put("FileChooser.openButtonText", "Відкрити");
        UIManager.put("FileChooser.saveButtonText", "Зберегти");
        UIManager.put("FileChooser.cancelButtonText", "Скасувати");
        UIManager.put("FileChooser.openDialogTitleText", "Відкриття файлу");
        UIManager.put("FileChooser.saveDialogTitleText", "Збереження файлу");
        UIManager.put("FileChooser.lookInLabelText", "Папка:");
        UIManager.put("FileChooser.saveInLabelText", "Папка:");
        UIManager.put("FileChooser.fileNameLabelText", "Ім'я файлу:");
        UIManager.put("FileChooser.filesOfTypeLabelText", "Тип файлів:");
        UIManager.put("FileChooser.upFolderToolTipText", "На рівень вище");
        UIManager.put("FileChooser.homeFolderToolTipText", "Домашня папка");
        UIManager.put("FileChooser.newFolderToolTipText", "Нова папка");
        UIManager.put("FileChooser.listViewButtonToolTipText", "Список");
        UIManager.put("FileChooser.detailsViewButtonToolTipText", "Таблиця");
    }

    /**
     * Повертає картинку застосунку: файл {@code /icon.png}, якщо немає - поверне конкретний напис.
     * @return {@code drawDefaultIcon}
     */
    public static Image applicationIcon() {
        try (InputStream in = AppTheme.class.getResourceAsStream(ICON_RESOURCE)) {
            if (in != null) {
                Image image = ImageIO.read(in);
                if (image != null) {
                    return image;
                }
            }
        } catch (IOException ignored) {
        }
        return drawDefaultIcon();
    }

    /**
     * Створює стандартну іконку за відсутності зображення в ресурсах застосунку.
     * @return згенерована іконка
     */
    private static Image drawDefaultIcon() {
        BufferedImage image = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(new Color(ICON_COLOR));

            int side = ICON_SIZE - ICON_RADIUS;

            graphics.fillRoundRect(
                    ICON_MARGIN,
                    ICON_MARGIN,
                    side,
                    side,
                    ICON_RADIUS,
                    ICON_RADIUS
            );
            graphics.setColor(Color.WHITE);
            graphics.setFont(new Font(
                    Font.SANS_SERIF,
                    Font.BOLD,
                    ICON_FONT_SIZE
            ));

            FontMetrics metrics = graphics.getFontMetrics();
            String text = "Нічого немає)";

            graphics.drawString(
                    text,
                    (ICON_SIZE - metrics.stringWidth(text)) / 2,
                    (ICON_SIZE - metrics.getHeight()) / 2 + metrics.getAscent()
            );
        } finally {
            graphics.dispose();
        }
        return image;
    }
}