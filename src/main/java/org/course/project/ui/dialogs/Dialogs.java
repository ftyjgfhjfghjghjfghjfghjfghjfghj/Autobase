package org.course.project.ui.dialogs;

import org.course.project.exceptions.BusinessRuleException;
import org.course.project.exceptions.DatabaseException;
import org.course.project.exceptions.ValidationException;
import org.course.project.ui.styles.ButtonStyles;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.File;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Клас призначений для показу повідомлень, запитів підтвердження, помилок і вікон вибору файлу бази.
 */
public final class Dialogs {

    private static final String EXTENSION = "db";

    /**
     * Забороняє створення екземплярів.
     */
    private Dialogs() {
    }

    /**
     * Показує інформаційне повідомлення.
     * @param parent вікно-власник
     * @param message текст повідомлення
     */
    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Інформація", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Показує попередження.
     * @param parent вікно-власник
     * @param message текст попередження
     */
    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Попередження", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Показує повідомлення про помилку.
     * @param parent вікно-власник
     * @param message текст помилки
     */
    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Помилка", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Відображає модальний діалог із кнопками підтвердження та скасування.
     * @param parent компонент-власник діалогу
     * @param content вміст діалогу
     * @param title заголовок діалогу
     * @param actionText текст кнопки підтвердження
     * @return true, якщо користувач підтвердив дію
     */
    public static boolean showActionDialog(Component parent, Object content, String title, String actionText) {

        JButton cancelBtn = ButtonStyles.apply(new JButton("Скасувати"), ButtonStyles.RED);
        JButton actionBtn = ButtonStyles.apply(new JButton(actionText), ButtonStyles.GREEN);

        Object[] options = {ButtonStyles.withShadow(cancelBtn), ButtonStyles.withShadow(actionBtn)};

        JOptionPane pane = new JOptionPane(
                content,
                JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                options,
                options[1]
        );

        cancelBtn.addActionListener(_ -> pane.setValue(options[0]));
        actionBtn.addActionListener(_ -> pane.setValue(options[1]));

        JDialog dialog = pane.createDialog(parent, title);

        dialog.setResizable(false);
        dialog.getRootPane().setDefaultButton(actionBtn);

        try {
            dialog.setVisible(true);
            return pane.getValue() != options[1];
        } finally {
            dialog.dispose();
        }
    }

    /**
     * Запитує підтвердження; кнопкою за замовчуванням є «Ні».
     * @param parent вікно-власник
     * @param message запитання
     * @return {@code true}, якщо користувач натиснув «Так»
     */
    public static boolean confirm(Component parent, String message) {

        JButton yesBtn = ButtonStyles.apply(new JButton("Так"), ButtonStyles.GREEN);
        JButton noBtn = ButtonStyles.apply(new JButton("Ні"), ButtonStyles.RED);

        Object[] options = {ButtonStyles.withShadow(yesBtn), ButtonStyles.withShadow(noBtn)};

        JOptionPane pane = new JOptionPane(message, JOptionPane.QUESTION_MESSAGE, JOptionPane.YES_NO_OPTION,
                null, options, options[1]);

        yesBtn.addActionListener(_ -> pane.setValue(options[0]));
        noBtn.addActionListener(_ -> pane.setValue(options[1]));

        JDialog dialog = pane.createDialog(parent, "Підтвердження");
        dialog.getRootPane().setDefaultButton(noBtn);
        dialog.setVisible(true);
        dialog.dispose();

        return pane.getValue() != options[0];
    }

    /**
     * Показує повідомлення про помилку відповідно до типу отриманого винятку.
     * @param parent вікно-власник
     * @param exception виняток, що виник
     */
    public static void showFailure(Component parent, RuntimeException exception) {
        if (exception instanceof ValidationException || exception instanceof BusinessRuleException) {
            warn(parent, exception.getMessage());
        } else if (exception instanceof DatabaseException) {
            error(parent, exception.getMessage());
        } else {
            error(parent, "Неочікувана помилка: " + exception.getMessage());
        }
    }

    /**
     * Просить обрати файл бази даних для відкриття.
     * @param parent вікно-власник
     * @return шлях до файлу або {@code null}, якщо вибір скасовано
     */
    public static Path chooseDatabaseToOpen(Component parent) {
        JFileChooser chooser = createChooser("Завантаження бази даних");
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        return chooser.getSelectedFile().toPath();
    }

    /**
     * Просить вказати файл для збереження бази даних; розширення {@code .db} додається автоматично.
     * @param parent вікно-власник
     * @param title заголовок вікна
     * @return шлях до файлу або {@code null}, якщо вибір скасовано
     */
    public static Path chooseDatabaseToSave(Component parent, String title) {
        JFileChooser chooser = createChooser(title);
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith("." + EXTENSION)) {
            file = new File(file.getParentFile(), file.getName() + "." + EXTENSION);
        }
        return file.toPath();
    }

    /**
     * Створює вікно вибору файлу бази даних із заданим заголовком.
     * @param title заголовок для відображення
     * @return налаштоване вікно вибору файлу
     */
    private static JFileChooser createChooser(String title) {
        JFileChooser chooser = new JFileChooser(new File(System.getProperty("user.dir")));
        chooser.setDialogTitle(title);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(
                "База даних SQLite (*." + EXTENSION + ")",
                EXTENSION)
        );
        return chooser;
    }
}