package org.course.project.ui.dialogs;

import org.course.project.ui.styles.ButtonStyles;
import org.course.project.ui.InputFilters;
import org.course.project.util.InputValidator;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * Клас призначений для створення модальних діалогових вікон додавання та редагування записів.
 * @param <T> тип запису
 */
public abstract class EntityDialog<T> extends JDialog {

    private final boolean editing;
    private final Dimension fixedSize;
    private boolean saved;

    /**
     * Створює діалог.
     * @param owner вікно-власник
     * @param title заголовок діалогу
     * @param size фіксований розмір діалогу
     * @param editing {@code true}, якщо запис редагується, {@code false}, якщо створюється
     */
    protected EntityDialog(Window owner, String title, Dimension size, boolean editing) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.editing = editing;
        this.fixedSize = size;
        setResizable(false);
    }

    /**
     * Створює поле дати з фільтром введення дд.мм.рррр.
     * @param initial початкове значення (може бути null)
     * @return текстове поле
     */
    protected static JTextField dateField(LocalDate initial) {
        JTextField field = new JTextField(InputValidator.formatDate(initial), 10);
        field.setToolTipText("Дата у форматі дд.мм.рррр, наприклад 05.03.2026 (не раніше 01.01.1990)");
        InputFilters.date(field);
        return field;
    }

    /**
     * Створює список «Так / Ні».
     * @param yes початкове значення
     * @return список з двома значеннями
     */
    protected static JComboBox<String> yesNoBox(boolean yes) {
        JComboBox<String> box = new JComboBox<>(new String[]{"Так", "Ні"});
        box.setSelectedIndex(yes ? 0 : 1);
        return box;
    }

    /**
     * Перевіряє, що в списку «Так / Ні» обрано «Так».
     * @param box список «Так / Ні»
     * @return {@code true}, якщо обрано «Так»
     */
    protected static boolean isYes(JComboBox<String> box) {
        return box.getSelectedIndex() == 0;
    }

    /**
     * Створює випадний список елементів.
     * @param <E> тип елемента
     * @param items елементи списку
     * @param label отримання підпису елемента
     * @return випадний список
     */
    protected static <E> JComboBox<E> comboOf(List<E> items, Function<E, String> label) {
        JComboBox<E> box = new JComboBox<>(new DefaultComboBoxModel<>(new java.util.Vector<>(items)));
        box.setRenderer(new DefaultListCellRenderer() {

            /**
             * Готує компонент для показу елемента випадного списку з урахуванням вибору та фокусу.
             * @param list – список, у якому відображається елемент
             * @param value – значення для обробки
             * @param index – індекс елемента у списку
             * @param selected – чи вибрано елемент
             * @param focus – чи має елемент фокус
             * @return компонент із підписом елемента
             */
            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                String text = value == null ? "наразі тут нічого немає" : label.apply((E) value);
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        return box;
    }

    /**
     * Створює випадний список елементів із підписом {@code toString()}.
     * @param <E> тип елемента
     * @param items елементи списку
     * @return випадний список
     */
    protected static <E> JComboBox<E> comboOf(List<E> items) {
        return comboOf(items, String::valueOf);
    }

    /**
     * Обирає у списку елемент із заданим ключем.
     * @param <E> тип елемента
     * @param box випадний список
     * @param idOf отримання ключа елемента
     * @param id ключ шуканого елемента
     */
    protected static <E> void selectById(JComboBox<E> box, ToIntFunction<E> idOf, int id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            E item = box.getItemAt(i);
            if (item != null && idOf.applyAsInt(item) == id) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    /**
     * Додає до форми поля введення.
     * @param form панель форми
     */
    protected abstract void buildForm(JPanel form);

    /**
     * Зчитує значення з форми та перевіряє їх.
     * @return запис із даними форми
     * @throws org.course.project.exceptions.ValidationException якщо значення некоректні
     */
    protected abstract T readEntity();

    /**
     * Зберігає запис через сервіс.
     * @param entity запис для збереження
     */
    protected abstract void persist(T entity);

    /**
     * Зберігає запис відповідно до поточного режиму діалогу.
     * @param entity запис для збереження
     * @param createAction операція створення запису
     * @param updateAction операція оновлення запису
     */
    protected final void persist(T entity, Consumer<T> createAction, Consumer<T> updateAction) {
        if (isEditing()) {
            updateAction.accept(entity);
        } else {
            createAction.accept(entity);
        }
    }

    /**
     * Повертає режим діалогу.
     * @return {@code true}, якщо запис редагується
     */
    protected boolean isEditing() {
        return editing;
    }

    /**
     * Будує вікно: форму, кнопки «Зберегти» й «Скасувати». Викликається в кінці конструктора спадкоємця.
     */
    protected final void initDialog() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        buildForm(form);

        JButton cancel = ButtonStyles.apply(new JButton("Скасувати"), ButtonStyles.RED);
        cancel.setToolTipText("Закрити вікно без збереження");
        cancel.addActionListener(_ -> dispose());

        JButton save = ButtonStyles.apply(new JButton("Зберегти"), ButtonStyles.GREEN);
        save.setToolTipText("Зберегти запис");
        save.addActionListener(_ -> onSave());


        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));

        buttons.setOpaque(false);
        buttons.add(ButtonStyles.withShadow(cancel));
        buttons.add(ButtonStyles.withShadow(save));

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /**
     * Показує діалог і чекає його закриття.
     * @return {@code true}, якщо запис збережено
     */
    public boolean showDialog() {
        if (fixedSize != null) {
            setSize(fixedSize);
        } else {
            pack();
        }
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return saved;
    }

    /**
     * Додає до форми рядок із підписом та полем введення.
     * @param form панель форми
     * @param row номер рядка
     * @param label підпис поля
     * @param field компонент введення
     */
    protected void addRow(
            JPanel form,
            int row,
            String label,
            JComponent field
    ) {
        GridBagConstraints constraints = new GridBagConstraints();

        constraints.gridy = row;
        constraints.insets = new Insets(6, 0, 6, 12);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.gridx = 0;

        form.add(new JLabel(label), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.insets = new Insets(6, 0, 6, 0);
        constraints.fill = GridBagConstraints.HORIZONTAL;

        form.add(field, constraints);
    }

    /**
     * Зчитує форму, просить підтвердження змін, зберігає запис і показує результат або помилку.
     */
    private void onSave() {
        try {
            T entity = readEntity();
            if (editing && Dialogs.confirm(this, "Ви точно хочете змінити запис?")) {
                return;
            }
            persist(entity);
            saved = true;
            Dialogs.info(this, editing ? "Запис успішно змінено!" : "Запис успішно створено!");
            dispose();
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
        }
    }
}