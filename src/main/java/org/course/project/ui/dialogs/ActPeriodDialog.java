package org.course.project.ui.dialogs;

import org.course.project.ui.styles.ButtonStyles;

import javax.swing.*;
import java.awt.*;
import java.time.Month;
import java.time.YearMonth;
import java.util.function.Consumer;
import java.util.List;
import java.util.function.Supplier;

/**
 * Клас призначений для вибору року й місяця для формування акта.
 * Показує українські назви місяців і повертає вибраний звітний період.
 */
public class ActPeriodDialog extends JDialog {

    private final JComboBox<Integer> yearBox;
    private final JComboBox<Month> monthBox;
    private YearMonth selectedPeriod;

    
    private static final String[] MONTH_NAMES = {
            "Січень",
            "Лютий",
            "Березень",
            "Квітень",
            "Травень",
            "Червень",
            "Липень",
            "Серпень",
            "Вересень",
            "Жовтень",
            "Листопад",
            "Грудень"
    };

    /**
     * Створює діалог вибору звітного періоду.
     * @param owner вікно-власник
     * @param years доступні роки
     */
    public ActPeriodDialog(Window owner, List<Integer> years) {
        super(owner, "Формування акта", ModalityType.APPLICATION_MODAL);

        yearBox = new JComboBox<>(years.toArray(new Integer[0]));
        monthBox = new JComboBox<>(Month.values());

        configureMonthRenderer();

        setLayout(new BorderLayout());
        add(createForm(), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setSize(new Dimension(420, 160));
        setLocationRelativeTo(owner);
    }

    /**
     * Налаштовує відображення українських назв місяців.
     */
    private void configureMonthRenderer() {
        monthBox.setRenderer(
                (list, month, _, isSelected, _) -> {
                    JLabel label = new JLabel(month == null ? "" : MONTH_NAMES[month.getValue() - 1]);
                    label.setOpaque(true);
                    label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                    label.setBackground(isSelected ? list.getSelectionBackground() : list.getBackground());
                    label.setForeground(isSelected ? list.getSelectionForeground() : list.getForeground());
                    return label;
                });
    }

    /**
     * Створює панель вибору року та місяця.
     * @return панель вибору періоду
     */
    private JPanel createForm() {
        JPanel form = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 20));
        form.add(new JLabel("Рік:"));
        form.add(yearBox);
        form.add(new JLabel("Місяць:"));
        form.add(monthBox);
        return form;
    }

    /**
     * Створює панель кнопок керування діалогом.
     * @return панель кнопок
     */
    private JPanel createButtons() {
        JButton cancel = ButtonStyles.createButton(
                "Скасувати",
                null,
                ButtonStyles.RED,
                this::dispose
        );
        JButton generate = ButtonStyles.createButton(
                "Продовжити",
                null,
                ButtonStyles.GREEN,
                this::selectPeriod
        );
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));

        buttons.setOpaque(false);
        buttons.add(ButtonStyles.withShadow(cancel));
        buttons.add(ButtonStyles.withShadow(generate));

        return buttons;
    }

    /**
     * Зберігає вибраний звітний період та закриває діалог.
     */
    private void selectPeriod() {
        Integer year = (Integer) yearBox.getSelectedItem();
        Month month = (Month) monthBox.getSelectedItem();
        if (year != null && month != null) {
            selectedPeriod = YearMonth.of(year, month);
            dispose();
        }
    }

    /**
     * Показує діалог і чекає на вибір значень.
     * @param owner вікно-власник
     * @param years доступні роки
     * @return обраний період або {@code null}, якщо діалог скасовано
     */
    public static YearMonth showDialog(Window owner, List<Integer> years) {
        if (years == null || years.isEmpty()) {
            Dialogs.warn(owner, "Немає доступних років для формування акта.");
            return null;
        }
        ActPeriodDialog dialog = new ActPeriodDialog(owner, years);
        dialog.setVisible(true);
        return dialog.selectedPeriod;
    }

    /**
     * Виконує формування акта за вибраний звітний період.
     * @param parent компонент-власник
     * @param yearsSupplier операція отримання доступних років
     * @param action операція формування акта
     * @return true, якщо операцію успішно виконано
     */
    public static boolean generate(
            Component parent,
            Supplier<List<Integer>> yearsSupplier,
            Consumer<YearMonth> action
    ) {
        try {
            Window owner = SwingUtilities.getWindowAncestor(parent);
            YearMonth period = showDialog(owner, yearsSupplier.get());
            if (period == null) {
                return false;
            }
            action.accept(period);
            return true;
        } catch (RuntimeException exception) {
            Dialogs.showFailure(parent, exception);
            return false;
        }
    }
}