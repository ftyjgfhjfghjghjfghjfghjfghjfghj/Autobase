package org.course.project.ui.panels;

import org.course.project.ui.styles.ButtonStyles;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.Dialogs;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntFunction;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Клас призначений для відображення списку записів у таблиці
 * та керування операціями створення, редагування і видалення записів.
 * @param <T> тип запису
 */
public abstract class EntityTablePanel<T> extends JPanel implements Screen.View {

    private final EntityTableModel<T> tableModel;
    private final JTable table;
    private final JPanel buttonsPanel;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param title заголовок екрана
     * @param columns назви стовпців таблиці
     */
    protected EntityTablePanel(Screen.Navigator navigator, String title, List<String> columns) {

        this(navigator, title, columns, true);
    }

    /**
     * Створює таблицю з можливістю перегляду або редагування записів.
     * @param navigator навігація до головного меню
     * @param title заголовок екрана
     * @param columns назви стовпців таблиці
     * @param showEditButton чи показувати кнопку редагування
     */
    protected EntityTablePanel(Screen.Navigator navigator, String title, List<String> columns,
                               boolean showEditButton) {
        super(new BorderLayout(10, 10));

        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tableModel = new EntityTableModel<>(columns, this::toRow);

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(26);

        DefaultTableCellRenderer centeredRenderer = new DefaultTableCellRenderer();

        centeredRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        table.setDefaultRenderer(Object.class, centeredRenderer);
        table.setDefaultRenderer(Number.class, centeredRenderer);
        table.setDefaultRenderer(Boolean.class, centeredRenderer);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(LocalDate.class, new DateCellRenderer());
        table.setDefaultRenderer(LocalDateTime.class, new DateCellRenderer());

        buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 5));

        table.setToolTipText(showEditButton
                ? "Двічі натисніть на рядок, щоб редагувати запис"
                : "Двічі клацніть на рядку, щоб переглянути деталі акта");
        table.addMouseListener(new MouseAdapter() {
            /**
             * Відкриває вибраний запис після подвійного клацання.
             * @param e подія, яка викликала обробник
             */
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    editSelected();
                }
            }
        });

        add(createHeader(navigator, title), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(createButtons(showEditButton), BorderLayout.SOUTH);
    }

    /**
     * Додає до числа одиницю вимірювання відповідного запису під час показу клітинки.
     * @param column індекс стовпця моделі
     * @param unit позначення одиниці для запису
     */
    protected void showUnit(int column, Function<T, String> unit) {
        showUnit(column, unit, _ -> "");
    }

    /**
     * Задає підпис для записів, у яких числовий показник ще недоступний.
     * @param column індекс стовпця
     * @param unit одиниця вимірювання
     * @param placeholder текст для відсутнього значення
     */
    protected void showUnit(int column, Function<T, String> unit, Function<T, String> placeholder) {
        showUnit(table, column, row -> unit.apply(tableModel.getEntity(row)),
                row -> placeholder.apply(tableModel.getEntity(row)));
    }

    /**
     * Форматує числові значення стовпця з урахуванням порядку рядків після сортування.
     * @param table таблиця даних
     * @param column індекс стовпця моделі
     * @param unit позначення одиниці за індексом рядка моделі
     * @param placeholder текст для відсутнього значення
     */
    protected static void showUnit(JTable table, int column, IntFunction<String> unit,
                                   IntFunction<String> placeholder) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("uk-UA"));
        format.setMaximumFractionDigits(2);
        table.getColumnModel().getColumn(column).setCellRenderer(new DefaultTableCellRenderer() {
            /**
             * Показує числа з одиницями, а для порожніх і текстових клітинок використовує стандартне відображення.
             * @param source таблиця даних
             * @param value значення клітинки
             * @param selected чи вибрано клітинку
             * @param focused чи має клітинка фокус
             * @param row індекс видимого рядка
             * @param col індекс видимого стовпця
             * @return компонент для показу клітинки
             */
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int col) {
                int modelRow = source.convertRowIndexToModel(row);
                Object display = value == null ? placeholder.apply(modelRow) : value;
                if (value instanceof Number number) {
                    String suffix = unit.apply(modelRow);
                    format.setMinimumFractionDigits(suffix.startsWith("грн") ? 2 : 0);
                    display = format.format(number) + " " + suffix;
                }
                super.getTableCellRendererComponent(source, display, selected, focused, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setToolTipText(display == null ? null : display.toString());
                return this;
            }
        });
    }

    /**
     * Завантажує записи для таблиці.
     * @return записи
     */
    protected abstract List<T> loadEntities();

    /**
     * Перетворює запис на значення рядка таблиці.
     * Значення {@code null} лишаються {@code null}, щоб працювали відображувачі стовпців.
     * @param entity запис
     * @return значення за стовпцями
     */
    protected abstract Object[] toRow(T entity);

    /**
     * Відкриває діалог створення нового запису.
     * @return true, якщо запис створено
     */
    protected boolean openCreateDialog() {
        return openEditDialog(null);
    }

    /**
     * Відкриває діалог створення або редагування запису.
     * @param entity запис для редагування або null для створення нового запису
     * @return true, якщо запис збережено
     */
    protected abstract boolean openEditDialog(T entity);

    /**
     * Видаляє запис через сервіс.
     * @param entity запис для видалення
     */
    protected abstract void deleteEntity(T entity);

    /**
     * Повертає вікно-власник для діалогів.
     * @return вікно, що містить екран
     */
    protected Window owner() {
        return SwingUtilities.getWindowAncestor(this);
    }

    /**
     * Оновлює дані таблиці під час відкриття екрана.
     */
    @Override
    public void onShow() {
        refresh();
    }

    /**
     * Перезавантажує таблицю й показує помилку, якщо завантаження не вдалося.
     */
    public void refresh() {
        try {
            tableModel.setEntities(loadEntities());
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
        }
    }

    /**
     * Будує заголовок екрана з кнопкою «Назад» і назвою.
     * @param navigator обробник переходів між екранами
     * @param title заголовок для відображення
     * @return налаштована панель
     */
    private JPanel createHeader(Screen.Navigator navigator, String title) {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JButton back = ButtonStyles.createButton(
                "Назад",
                "Повернутися до головного меню",
                ButtonStyles.PURPLE,
                navigator::showHome
        );

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(ButtonStyles.withShadow(back));

        JLabel label = new JLabel(title, SwingConstants.CENTER);
        label.setFont(ButtonStyles.titleFont(22f));

        header.add(ButtonStyles.withShadow(back), BorderLayout.WEST);
        header.add(label, BorderLayout.CENTER);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setPreferredSize(left.getPreferredSize());

        header.add(right, BorderLayout.EAST);

        return header;
    }

    /**
     * Повертає виділений запис або показує попередження, якщо запис не вибрано.
     * @return виділений запис або null
     */
    private T selectedEntity() {
        T entity = getSelectedEntity();
        if (entity == null) {
            Dialogs.warn(this, "Оберіть запис у таблиці.");
        }
        return entity;
    }

    /**
     * Відкриває редагування виділеного запису й оновлює таблицю, якщо запис змінено.
     */
    private void editSelected() {
        T entity = selectedEntity();
        if (entity != null && openEditDialog(entity)) {
            refresh();
        }
    }

    /**
     * Видаляє виділений запис після підтвердження.
     */
    private void deleteSelected() {
        T entity = selectedEntity();
        if (entity == null || Dialogs.confirm(this, "Ви точно хочете видалити запис?")) {
            return;
        }
        try {
            deleteEntity(entity);
            refresh();
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
        }
    }

    /**
     * Створює панель кнопок керування записами.
     * @param showEditButton чи показувати кнопку редагування
     * @return панель кнопок
     */
    private JPanel createButtons(boolean showEditButton) {

        JButton create = ButtonStyles.createButton(
                "Створити запис",
                "Додати новий запис",
                ButtonStyles.GREEN,
                () -> {
                    if (openCreateDialog()) {
                        refresh();
                    }
                });
        JButton delete = ButtonStyles.createButton(
                "Видалити запис",
                "Видалити вибраний запис",
                ButtonStyles.RED,
                this::deleteSelected
        );

        buttonsPanel.setOpaque(false);

        buttonsPanel.add(ButtonStyles.withShadow(create));
        if (showEditButton) {
            JButton edit = ButtonStyles.createButton(
                    "Редагувати запис",
                    "Змінити вибраний запис",
                    ButtonStyles.YELLOW,
                    this::editSelected
            );
            buttonsPanel.add(ButtonStyles.withShadow(edit));
        }
        buttonsPanel.add(ButtonStyles.withShadow(delete));

        buttonsPanel.setPreferredSize(new Dimension(0, 66));

        return buttonsPanel;
    }

    /**
     * Додає до панелі кнопок додаткову дію.
     *
     * @param action дія
     */
    protected final void addExtraButton(
            Runnable action
    ) {
        JButton button = ButtonStyles.apply(new JButton("Закрити лист"), ButtonStyles.PURPLE);

        button.setToolTipText("Закрити вибраний подорожній лист");
        button.addActionListener(_ -> action.run());

        buttonsPanel.add(ButtonStyles.withShadow(button));
        buttonsPanel.revalidate();
        buttonsPanel.repaint();
    }

    /**
     * Повертає виділений запис без повідомлення, якщо нічого не виділено.
     * @return виділений запис або {@code null}
     */
    protected final T getSelectedEntity() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return tableModel.getEntity(table.convertRowIndexToModel(row));
    }

    /**
     * Клас призначений для подання записів у вигляді рядків таблиці.
     * Визначає тип стовпця за першим значенням, відмінним від {@code null}.
     * @param <T> тип запису
     */
    public static class EntityTableModel<T> extends AbstractTableModel {

        private final List<String> columns;
        private final Function<T, Object[]> rowMapper;
        private List<T> entities = new ArrayList<>();

        /**
         * Створює модель.
         * @param columns назви стовпців
         * @param rowMapper перетворення запису на значення рядка
         */
        public EntityTableModel(List<String> columns, Function<T, Object[]> rowMapper) {
            this.columns = columns;
            this.rowMapper = rowMapper;
        }

        /**
         * Замінює записи моделі й оновлює таблицю.
         * @param newEntities нові записи
         */
        public void setEntities(List<T> newEntities) {
            this.entities = new ArrayList<>(newEntities);
            fireTableDataChanged();
        }

        /**
         * Повертає запис за номером рядка моделі.
         * @param modelRow номер рядка в моделі
         * @return запис
         */
        public T getEntity(int modelRow) {
            return entities.get(modelRow);
        }

        /**
         * Повертає кількість записів у моделі таблиці.
         * @return кількість рядків моделі
         */
        @Override
        public int getRowCount() {
            return entities.size();
        }

        /**
         * Повертає кількість стовпців таблиці.
         * @return кількість стовпців моделі
         */
        @Override
        public int getColumnCount() {
            return columns.size();
        }

        /**
         * Визначає тип стовпця за першим непорожнім значенням.
         * @param column індекс стовпця
         * @return клас значення або {@code Object.class}, якщо у стовпці немає даних
         */
        @Override
        public Class<?> getColumnClass(int column) {
            for (int row = 0; row < entities.size(); row++) {
                Object value = getValueAt(row, column);
                if (value != null) {
                    return value.getClass();
                }
            }
            return Object.class;
        }

        /**
         * Повертає заголовок стовпця за його індексом.
         * @param column індекс стовпця
         * @return назва стовпця
         */
        @Override
        public String getColumnName(int column) {
            return columns.get(column);
        }

        /**
         * Читає значення на перетині заданих рядка й стовпця.
         * @param rowIndex індекс рядка моделі
         * @param columnIndex індекс стовпця моделі
         * @return значення клітинки
         */
        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            return rowMapper.apply(entities.get(rowIndex))[columnIndex];
        }
    }

    /**
     * Клас призначений для показу дат і часу в клітинках таблиці у форматах дд.мм.рррр та дд.мм.рррр гг:хх.
     */
    public static class DateCellRenderer extends DefaultTableCellRenderer {

        /**
         * Створює відображувач дат.
         */
        public DateCellRenderer() {
            super();
        }

        private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        /**
         * Форматує дату або дату з часом перед показом у клітинці таблиці.
         * @param value значення для обробки
         */
        @Override
        protected void setValue(Object value) {
            if (value instanceof LocalDateTime) {
                setText(((LocalDateTime) value).format(DATE_TIME));
            } else if (value instanceof LocalDate) {
                setText(((LocalDate) value).format(DATE));
            } else {
                super.setValue(value);
            }
        }
    }
}