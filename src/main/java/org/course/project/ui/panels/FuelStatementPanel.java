package org.course.project.ui.panels;

import org.course.project.models.TripLog;
import org.course.project.services.TripLogService;
import org.course.project.ui.styles.ButtonStyles;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.Dialogs;
import org.course.project.util.InputValidator;

import javax.swing.*;
import org.course.project.ui.panels.EntityTablePanel.EntityTableModel;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Клас призначений для відображення відомості по витратах палива автобази за період:
 * фактична витрата за видами палива, кількість закритих листів і середня витрата за зміну.
 */
public class FuelStatementPanel extends JPanel implements Screen.View {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final TripLogService service;
    private final JTextField fromField;
    private final JTextField toField;
    private final EntityTableModel<TripLog.ConsumptionSummary> model;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс подорожніх листів
     */
    public FuelStatementPanel(
            Screen.Navigator navigator,
            TripLogService service
    ) {
        super(new BorderLayout(10, 10));

        this.service = service;

        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton back = ButtonStyles.apply(new JButton("Назад"), ButtonStyles.PURPLE);

        back.addActionListener(_ -> navigator.showHome());

        JLabel title = new JLabel("Відомість по витратах палива автобази", SwingConstants.CENTER);

        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));

        JPanel header = new JPanel(new BorderLayout());
        header.add(ButtonStyles.withShadow(back), BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);

        fromField = new JTextField(10);
        toField = new JTextField(10);
        InputFilters.date(fromField);
        InputFilters.date(toField);

        LocalDate now = LocalDate.now();

        fromField.setText(now.withDayOfMonth(1).format(FORMAT));
        toField.setText(now.format(FORMAT));

        JButton generate = ButtonStyles.apply(new JButton("Сформувати відомість"), ButtonStyles.GREEN);

        generate.addActionListener(_ -> generateReport());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));

        filters.add(new JLabel("Період від:"));
        filters.add(fromField);

        filters.add(new JLabel("до:"));
        filters.add(toField);

        filters.add(ButtonStyles.withShadow(generate));
        filters.setOpaque(false);

        model = new EntityTableModel<>(List.of(
                "Назва палива", "Загальна фактична витрата",
                "Кількість закритих листів", "Середня витрата на автобус за зміну"
        ), row -> new Object[]{
                row.fuelName(), row.totalConsumption(), row.tripLogCount(), row.averageConsumption()
        });

        JTable table = new JTable(model);
        EntityTablePanel.showUnit(table, 1, row -> model.getEntity(row).unit(), _ -> "");
        EntityTablePanel.showUnit(table, 3, row -> model.getEntity(row).unit(), _ -> "");
        table.setRowHeight(28);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.add(filters, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);
    }

    /**
     * Оновлює дані таблиці під час відкриття екрана.
     */
    @Override
    public void onShow() {
        generateReport();
    }

    /**
     * Перевіряє період і заповнює таблицю відомості.
     */
    private void generateReport() {

        final LocalDate from;
        final LocalDate to;

        try {
            from = InputValidator.parseDate(fromField.getText(), "Дата початку");
            to = InputValidator.parseDate(toField.getText(), "Дата кінця");
        } catch (org.course.project.exceptions.ValidationException e) {
            Dialogs.warn(this, e.getMessage());
            return;
        }

        if (from.isAfter(to)) {
            Dialogs.warn(this, "Початкова дата не може бути пізнішою за кінцеву.");
            return;
        }

        try {
            List<TripLog.ConsumptionSummary> rows = service.summarizeConsumptionByFuel(from, to);

            model.setEntities(rows);

            if (rows.isEmpty()) {
                Dialogs.info(this, "За вибраний період закритих подорожніх листів не знайдено.");
            }
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
        }
    }
}