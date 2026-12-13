package org.course.project.ui.panels;

import org.course.project.models.OverspendReport;
import org.course.project.services.ActService;
import org.course.project.services.AppSettings;
import org.course.project.ui.styles.ButtonStyles;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.ActPeriodDialog;
import org.course.project.ui.dialogs.Dialogs;

import javax.swing.*;

import java.awt.*;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

/**
 * Клас призначений для відображення актів перевитрат палива: таблиця,
 * формування за місяць, розгляд і видалення незатверджених актів перевитрат палива.
 */
public class OverspendReportTablePanel extends EntityTablePanel<OverspendReport> {

    private final ActService actService;
    private final AppSettings settings;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param actService сервіс актів перевитрат палива
     * @param settings налаштування (поріг відхилення)
     */
    public OverspendReportTablePanel(Screen.Navigator navigator, ActService actService, AppSettings settings) {
        super(
                navigator,
                "Акти перевитрат палива",
                List.of(
                        "№",
                        "Водій",
                        "Період",
                        "Паливо",
                        "Норма",
                        "Фактично",
                        "Перевитрата",
                        "Вартість",
                        "Рішення",
                        "Статус"
                )
        );
        this.actService = actService;
        this.settings = settings;
        showUnit(4, report -> report.getFuel().getUnit().getLabel());
        showUnit(5, report -> report.getFuel().getUnit().getLabel());
        showUnit(6, report -> report.getFuel().getUnit().getLabel());
        showUnit(7, _ -> "грн");
    }

    /**
     * Завантажує акти перевитрат палива для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<OverspendReport> loadEntities() {
        return actService.findOverspends();
    }

    /**
     * Перетворює акт перевитрати палива на рядок таблиці.
     * @param report запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(OverspendReport report) {
        return new Object[]{
                report.getId(),
                report.getDriver().getFullName(),
                report.getPeriod(),
                report.getFuel().getName(),
                report.getNorm(),
                report.getActual(),
                report.getDeviation(),
                report.getCost(),
                report.getDecision() == null ? "Не визначено" : report.getDecision().getLabel(),
                report.getStatus().getLabel()
        };
    }

    /**
     * Відкриває діалог формування актів перевитрат палива.
     * @return true, якщо формування виконано
     */
    @Override
    protected boolean openCreateDialog() {
        return ActPeriodDialog.generate(this, actService::availableYears, this::generateOverspend);
    }

    /**
     * Формує акти перевитрат палива за вибраний період.
     * @param period звітний період
     */
    private void generateOverspend(YearMonth period) {
        List<OverspendReport> created =
                actService.generateOverspend(
                        period.getYear(),
                        period.getMonthValue(),
                        settings.getOverspendThresholdPercent()
                );

        if (created.isEmpty()) {
            Dialogs.info(
                    this,
                    "За період " + period + " не виявлено перевитрат, " + "що перевищують встановлений поріг."
            );
        } else {
            Dialogs.info(
                    this,
                    "За період " + period + " сформовано актів перевитрат: " + created.size() + "."
            );
        }
    }

    /**
     * Відкриває діалог редагування акта перевитрати палива.
     * @param report запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(OverspendReport report) {
        return new OverspendReviewDialog(owner(), report, actService).showDialog();
    }

    /**
     * Видаляє акт перевитрати палива через сервіс.
     * @param report запис
     */
    @Override
    protected void deleteEntity(OverspendReport report) {
        actService.deleteOverspend(report.getId());
        Dialogs.info(this, "Акт перевитрати палива успішно видалено.");
    }

    /**
     * Клас призначений для показу діалогу розгляду акта перевитрати палива:
     * причина, рішення й статус. Затверджений акт перевитрати палива лише переглядається.
     */
    private static final class OverspendReviewDialog extends JDialog {

        private static final NumberFormat NUMBER_FORMAT =
                NumberFormat.getNumberInstance(Locale.forLanguageTag("uk-UA"));
        private static final NumberFormat MONEY_FORMAT =
                NumberFormat.getNumberInstance(Locale.forLanguageTag("uk-UA"));

        private final OverspendReport report;
        private final ActService actService;

        private final JTextArea reasonArea = new JTextArea(4, 30);

        private final JComboBox<OverspendReport.Decision> decisionBox = new JComboBox<>();
        private final JComboBox<OverspendReport.Status> statusBox = new JComboBox<>(OverspendReport.Status.values());

        private boolean saved;

        /**
         * Готує вікно розгляду акта перевитрати палива.
         * @param owner батьківське вікно діалогу
         * @param report акт перевитрати палива для перегляду або обробки
         * @param actService сервіс роботи з актами перевитрат палива
         */
        public OverspendReviewDialog(Window owner, OverspendReport report, ActService actService) {

            super(owner, "Перегляд акта перевитрати палива", ModalityType.APPLICATION_MODAL);

            this.report = report;
            this.actService = actService;

            NUMBER_FORMAT.setMinimumFractionDigits(2);
            NUMBER_FORMAT.setMaximumFractionDigits(2);

            MONEY_FORMAT.setMinimumFractionDigits(2);
            MONEY_FORMAT.setMaximumFractionDigits(2);

            initialize();

            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setResizable(false);
            setSize(620, 620);
            setLocationRelativeTo(owner);
        }

        /**
         * Ініціалізує графічні компоненти діалогу розгляду акта перевитрати палива.
         */
        private void initialize() {
            setLayout(new BorderLayout(10, 10));

            JPanel content = new JPanel(new BorderLayout(10, 15));
            content.setBorder(BorderFactory.createEmptyBorder(15, 20, 10, 20));

            JLabel title = new JLabel("Акт перевитрати палива №" + report.getId());
            title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));

            JPanel center = new JPanel(new BorderLayout(10, 15));
            center.add(createDetails(), BorderLayout.NORTH);
            center.add(createReviewForm(), BorderLayout.CENTER);

            content.add(title, BorderLayout.NORTH);
            content.add(center, BorderLayout.CENTER);

            add(content, BorderLayout.CENTER);
            add(createButtons(), BorderLayout.SOUTH);
        }

        /**
         * Створює панель інформації про акт перевитрати палива.
         * @return панель інформації про акт перевитрати палива
         */
        private JPanel createDetails() {
            JPanel details = new JPanel(new GridLayout(0, 2, 12, 8));
            addDetail(details, "Водій:", report.getDriver().getFullName());
            addDetail(details, "Період:", report.getPeriod().toString());
            addDetail(details, "Вид палива:", report.getFuel().getName());
            addDetail(details, "Дата створення:", report.getCreatedAt().toString());
            String unit = report.getFuel().getUnit().getLabel();
            addDetail(details, "Нормативна витрата:", NUMBER_FORMAT.format(report.getNorm()) + " " + unit);
            addDetail(details, "Фактична витрата:", NUMBER_FORMAT.format(report.getActual()) + " " + unit);
            addDetail(details, "Перевитрата:", NUMBER_FORMAT.format(report.getDeviation()) + " " + unit);
            addDetail(details, "Ціна:", MONEY_FORMAT.format(report.getPrice()) + " грн/" + unit);
            addDetail(details, "Вартість перевитрати:", MONEY_FORMAT.format(report.getCost()) + " грн");
            return details;
        }

        /**
         * Створює форму розгляду акта перевитрати палива.
         * @return панель полів розгляду
         */
        private JPanel createReviewForm() {
            initializeFields();
            JPanel form = new JPanel(new GridBagLayout());
            form.setBorder(BorderFactory.createTitledBorder("Розгляд акта"));
            GridBagConstraints constraints = new GridBagConstraints();

            constraints.insets = new Insets(6, 5, 6, 5);
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.weightx = 1;

            constraints.gridx = 0;
            constraints.gridy = 0;
            constraints.gridwidth = 2;

            form.add(new JLabel("Причина перевитрати:"), constraints);

            constraints.gridy = 1;
            constraints.weighty = 1;
            constraints.fill = GridBagConstraints.BOTH;

            form.add(new JScrollPane(reasonArea), constraints);

            constraints.gridy = 2;
            constraints.weighty = 0;
            constraints.gridwidth = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;

            form.add(new JLabel("Рішення:"), constraints);

            constraints.gridx = 1;
            form.add(decisionBox, constraints);

            constraints.gridx = 0;
            constraints.gridy = 3;

            form.add(new JLabel("Статус:"), constraints);

            constraints.gridx = 1;
            form.add(statusBox, constraints);

            return form;
        }

        /**
         * Заповнює поля розгляду наявними значеннями акта перевитрати палива.
         */
        private void initializeFields() {
            reasonArea.setLineWrap(true);
            reasonArea.setWrapStyleWord(true);
            reasonArea.setText(report.getReason() == null ? "" : report.getReason());

            decisionBox.addItem(null);
            for (OverspendReport.Decision decision : OverspendReport.Decision.values()) {
                decisionBox.addItem(decision);
            }
            decisionBox.setSelectedItem(report.getDecision());
            statusBox.setSelectedItem(report.getStatus());
        }

        /**
         * Створює панель кнопок розгляду акта перевитрати палива.
         * @return панель кнопок
         */
        private JPanel createButtons() {

            JButton close = ButtonStyles.createButton(
                    "Закрити",
                    null,
                    ButtonStyles.PURPLE,
                    this::dispose
            );

            JButton save = ButtonStyles.createButton(
                    "Зберегти",
                    null,
                    ButtonStyles.GREEN,
                    this::saveReview
            );

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            buttons.setBorder(BorderFactory.createEmptyBorder(0, 15, 10, 15));

            if (report.getStatus() != OverspendReport.Status.APPROVED) {
                buttons.add(ButtonStyles.withShadow(save));
            } else {
                reasonArea.setEditable(false);
                decisionBox.setEnabled(false);
                statusBox.setEnabled(false);
            }
            buttons.add(ButtonStyles.withShadow(close));

            return buttons;
        }

        /**
         * Додає до панелі рядок «підпис: значення».
         * @param panel панель для виведення даних
         * @param label текстова назва
         * @param value значення для обробки
         */
        private void addDetail(JPanel panel, String label, String value) {
            JLabel name = new JLabel(label);
            name.setFont(name.getFont().deriveFont(Font.BOLD));

            panel.add(name);
            panel.add(new JLabel(value == null ? "—" : value));
        }

        /**
         * Зберігає розгляд акта перевитрати палива через сервіс і закриває діалог.
         */
        private void saveReview() {
            try {
                String reason = reasonArea.getText();
                OverspendReport.Decision decision = (OverspendReport.Decision) decisionBox.getSelectedItem();
                OverspendReport.Status status = (OverspendReport.Status) statusBox.getSelectedItem();
                actService.reviewOverspend(report.getId(), reason, decision, status);
                saved = true;
                Dialogs.info(this, "Результати розгляду акта перевитрати палива успішно збережено.");
                dispose();
            } catch (RuntimeException e) {
                Dialogs.showFailure(this, e);
            }
        }

        /**
         * Показує діалог і чекає його закриття.
         * @return {@code true}, якщо розгляд акта перевитрати палива збережено
         */
        public boolean showDialog() {
            setVisible(true);
            return saved;
        }
    }
}