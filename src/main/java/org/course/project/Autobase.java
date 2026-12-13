package org.course.project;

import com.formdev.flatlaf.FlatLightLaf;
import org.course.project.ui.styles.AppTheme;
import org.course.project.ui.MainFrame;

import javax.swing.SwingUtilities;

/**
 * Клас призначений для налаштування оформлення та відкриття головного вікна застосунку.
 */
public final class Autobase {

    /**
     * Забороняє створення екземплярів, оскільки клас містить лише точку входу.
     */
    private Autobase() {
    }

    /**
     * Запускає застосунок у потоці Swing.
     */
    static void main() {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            AppTheme.applyLocalization();
            new MainFrame(new AppContext()).setVisible(true);
        });
    }
}