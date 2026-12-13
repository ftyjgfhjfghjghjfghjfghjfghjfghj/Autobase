package org.course.project.ui.panels;

import org.course.project.models.WriteoffReport;
import org.course.project.services.ActService;
import org.course.project.ui.styles.ButtonStyles;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.ActPeriodDialog;
import org.course.project.ui.dialogs.Dialogs;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

/**
 * Клас призначений для відображення актів списання палива:
 * таблиця, формування акта за місяць, перегляд рядків і видалення.
 */
public class WriteoffReportTablePanel extends EntityTablePanel<WriteoffReport> {

    private static final DateTimeFormatter PERIOD_FORMAT =
            DateTimeFormatter.ofPattern("LLLL yyyy", Locale.forLanguageTag("uk"));

    private final ActService actService;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param actService сервіс актів
     */
    public WriteoffReportTablePanel(Screen.Navigator navigator, ActService actService) {
        super(
                navigator,
                "Акти списання палива",
                List.of("№", "Період", "Дата створення", "Кількість записів", "Загальна сума"),
                false
        );
        this.actService = actService;
        showUnit(4, _ -> "грн");
    }

    /**
     * Завантажує акти списання для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<WriteoffReport> loadEntities() {
        return actService.findWriteoffs();
    }

    /**
     * Перетворює акт на рядок таблиці.
     * @param report запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(WriteoffReport report) {
        List<WriteoffReport.Row> rows = actService.findWriteoffRows(report.getId());
        double totalCost = rows.stream().mapToDouble(WriteoffReport.Row::getCost).sum();
        return new Object[]{
                report.getId(),
                report.getPeriod().format(PERIOD_FORMAT),
                report.getCreatedAt(),
                rows.size(),
                totalCost
        };
    }

    /**
     * Відкриває діалог формування акта списання.
     * @return {@code true}, якщо акт сформовано
     */
    @Override
    protected boolean openCreateDialog() {
        return ActPeriodDialog.generate(this, actService::availableYears, this::generateWriteoff);
    }

    /**
     * Формує акт списання палива за вибраний період.
     * @param period звітний період
     */
    private void generateWriteoff(YearMonth period) {
        actService.generateWriteoff(period.getYear(), period.getMonthValue());
        Dialogs.info(this, "Акт списання палива за " + period + " успішно сформовано.");
    }

    /**
     * Відкриває деталі акта списання для перегляду.
     * @param report вибраний акт списання
     * @return {@code false}, оскільки перегляд не змінює акт
     */
    @Override
    protected boolean openEditDialog(WriteoffReport report) {
        WriteoffReportDetailsDialog.showDialog(owner(), report, actService);
        return false;
    }

    /**
     * Видаляє акт через сервіс.
     * @param report запис
     */
    @Override
    protected void deleteEntity(WriteoffReport report) {
        actService.deleteWriteOff(report.getId());
        Dialogs.info(this, "Акт списання палива успішно видалено.");
    }

    /**
     * Клас призначений для показу діалогу перегляду рядків акта списання з підсумками.
     */
    private static final class WriteoffReportDetailsDialog extends JDialog {

        private static final NumberFormat MONEY_FORMAT =
                NumberFormat.getNumberInstance(Locale.forLanguageTag("uk-UA"));

        private final WriteoffReport report;
        private final ActService actService;

        private DefaultTableModel tableModel;
        private List<WriteoffReport.Row> rows = List.of();

        private JPanel footer;

        /**
         * Готує вікно перегляду рядків і підсумків акта списання.
         * @param owner батьківське вікно діалогу
         * @param report акт для перегляду або обробки
         * @param actService сервіс роботи з актами
         */
        public WriteoffReportDetailsDialog(Window owner, WriteoffReport report, ActService actService) {
            super(owner, "Деталі акта списання палива", ModalityType.APPLICATION_MODAL);

            this.report = report;
            this.actService = actService;


            MONEY_FORMAT.setMinimumFractionDigits(2);
            MONEY_FORMAT.setMaximumFractionDigits(2);

            initialize();
            loadRows();

            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setResizable(false);
            setSize(1050, 520);
            setLocationRelativeTo(owner);
        }

        /**
         * Відкриває діалог перегляду рядків акта списання.
         * @param owner батьківське вікно діалогу
         * @param report акт для перегляду або обробки
         * @param actService сервіс роботи з актами
         */
        public static void showDialog(Window owner, WriteoffReport report, ActService actService) {
            WriteoffReportDetailsDialog dialog = new WriteoffReportDetailsDialog(owner, report, actService);
            dialog.setVisible(true);
        }

        /**
         * Ініціалізує графічні компоненти діалогу перегляду акта.
         */
        private void initialize() {
            setLayout(new BorderLayout(12, 12));
            add(createHeader(), BorderLayout.NORTH);
            add(new JScrollPane(createTable()), BorderLayout.CENTER);
            footer = createFooter();
            add(footer, BorderLayout.SOUTH);
        }

        /**
         * Створює таблицю рядків акта списання палива.
         * @return таблиця рядків акта
         */
        private JTable createTable() {
            String[] columns = {
                    "№",
                    "Водій",
                    "Вид палива",
                    "Списано",
                    "Ціна",
                    "Вартість"
            };
            tableModel = new DefaultTableModel(columns, 0) {
                /**
                 * Визначає тип стовпця для числового сортування кількості, ціни та вартості.
                 * @param column індекс стовпця
                 * @return тип значень стовпця
                 */
                @Override
                public Class<?> getColumnClass(int column) {
                    return switch (column) {
                        case 0 -> Integer.class;
                        case 1, 2 -> String.class;
                        default -> Double.class;
                    };
                }

                /**
                 * Забороняє редагування клітинок таблиці.
                 * @param row індекс рядка
                 * @param column індекс стовпця
                 * @return {@code false} для кожної клітинки
                 */
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            JTable table = new JTable(tableModel);
            showUnit(table, 3, row -> rows.get(row).getFuel().getUnit().getLabel(), _ -> "");
            showUnit(table, 4, row -> "грн/" + rows.get(row).getFuel().getUnit().getLabel(), _ -> "");
            showUnit(table, 5, _ -> "грн", _ -> "");
            table.setRowHeight(28);
            table.setAutoCreateRowSorter(true);
            table.getTableHeader().setReorderingAllowed(false);

            return table;
        }

        /**
         * Створює нижню панель діалогу перегляду акта.
         * @return нижня панель діалогу
         */
        private JPanel createFooter() {
            JButton close = ButtonStyles.createButton(
                    "Закрити",
                    null,
                    ButtonStyles.PURPLE,
                    this::dispose
            );
            JPanel panel = new JPanel(new BorderLayout());

            panel.setBorder(BorderFactory.createEmptyBorder(8, 15, 12, 15));
            panel.add(ButtonStyles.withShadow(close), BorderLayout.EAST);
            return panel;
        }

        /**
         * Будує заголовок діалогу з номером акта та періодом.
         * @return налаштована панель
         */
        private JPanel createHeader() {

            JPanel header = new JPanel(new GridLayout(2, 1, 4, 4));
            header.setBorder(BorderFactory.createEmptyBorder(12, 15, 8, 15));

            JLabel title = new JLabel("Акт списання палива №" + report.getId());
            title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));

            JLabel period = new JLabel(
                    "Період: "
                            + report.getPeriod().format(PERIOD_FORMAT)
                            + "     Дата створення: "
                            + report.getCreatedAt()
            );

            period.setFont(period.getFont().deriveFont(14f));

            header.add(title);
            header.add(period);

            return header;
        }

        /**
         * Завантажує рядки акта та відображає загальну суму списання.
         */
        private void loadRows() {
            try {
                rows = actService.findWriteoffRows(report.getId());
                double totalCost = 0;
                for (int i = 0; i < rows.size(); i++) {
                    WriteoffReport.Row row = rows.get(i);
                    totalCost += row.getCost();
                    tableModel.addRow(toTableRow(i + 1, row));
                }
                showTotalCost(totalCost);
            } catch (RuntimeException exception) {
                Dialogs.showFailure(this, exception);
            }
        }

        /**
         * Перетворює рядок акта на значення стовпців таблиці.
         * @param number порядковий номер рядка
         * @param row рядок акта списання
         * @return масив значень стовпців
         */
        private Object[] toTableRow(int number, WriteoffReport.Row row) {
            return new Object[]{
                    number,
                    row.getDriver().getFullName(),
                    row.getFuel().getName(),
                    row.getWrittenOff(),
                    row.getPrice(),
                    row.getCost()
            };
        }

        /**
         * Відображає загальну вартість списаного палива.
         * @param totalCost загальна вартість списання
         */
        private void showTotalCost(double totalCost) {
            JLabel total = new JLabel("Загальна сума списання: " + MONEY_FORMAT.format(totalCost) + " грн");
            total.setFont(total.getFont().deriveFont(Font.BOLD, 15f));
            footer.add(total, BorderLayout.WEST);
            footer.revalidate();
        }
    }
}