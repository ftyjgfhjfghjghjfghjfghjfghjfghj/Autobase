package org.course.project.ui.panels;

import org.course.project.models.FuelDispense;
import org.course.project.models.FuelTank;
import org.course.project.models.TripLog;
import org.course.project.services.FuelOperationService;
import org.course.project.services.FuelTankService;
import org.course.project.services.TripLogService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.Dialogs;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;

import javax.swing.*;

import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Клас призначений для відображення видач палива під відкриті подорожні листи: таблиця та керування записами.
 */
public class FuelDispenseTablePanel extends EntityTablePanel<FuelDispense> {

    private final FuelOperationService service;
    private final FuelTankService tankService;
    private final TripLogService tripLogService;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс руху палива
     * @param tankService сервіс резервуарів
     * @param tripLogService сервіс подорожніх листів
     */
    public FuelDispenseTablePanel(
            Screen.Navigator navigator,
            FuelOperationService service,
            FuelTankService tankService,
            TripLogService tripLogService
    ) {
        super(
                navigator,
                Screen.FUEL_DISPENSES.getTitle(),
                List.of(
                        "ID",
                        "№ подорожнього листа",
                        "Автобус",
                        "Водій",
                        "Резервуар",
                        "Тип палива",
                        "Дата та час видачі",
                        "Кількість"
                )
        );
        this.service = service;
        this.tankService = tankService;
        this.tripLogService = tripLogService;
        showUnit(7, dispense -> dispense.getTank().getFuel().getUnit().getLabel());
    }

    /**
     * Завантажує видачі для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<FuelDispense> loadEntities() {
        return service.findDispenses();
    }

    /**
     * Перетворює видачу на рядок таблиці.
     * @param dispense запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(FuelDispense dispense) {

        var tripLog = tripLogService.findById(dispense.getTripLogId()).orElse(null);

        String bus = tripLog == null ? "—" : tripLog.getBus().getPlate();
        String driver = tripLog == null ? "—" : tripLog.getDriver().getFullName();

        return new Object[]{
                dispense.getId(),
                dispense.getTripLogId(),
                bus,
                driver,
                dispense.getTank().getName(),
                dispense.getTank().getFuel().getName(),
                dispense.getIssuedAt(),
                dispense.getQuantity()
        };
    }

    /**
     * Відкриває діалог створення видачі палива.
     * @return {@code true}, якщо запис створено
     */
    @Override
    protected boolean openCreateDialog() {

        var tripLogs = tripLogService.findOpen();
        var tanks = tankService.findActive();

        if (tripLogs.isEmpty()) {
            Dialogs.warn(this, "Немає відкритих подорожніх листів. Спочатку створіть подорожній лист.");
            return false;
        }

        if (tanks.isEmpty()) {
            Dialogs.warn(this, "Немає активних резервуарів.");
            return false;
        }

        return new FuelDispenseDialog(
                owner(),
                service,
                tripLogs,
                tanks,
                null
        ).showDialog();
    }

    /**
     * Відкриває діалог редагування видачі палива.
     * @param dispense запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(FuelDispense dispense) {

        var tripLog = tripLogService.findById(
                dispense.getTripLogId()
        ).orElse(null);

        if (tripLog == null || tripLog.getStatus() != TripLog.Status.OPEN) {
            Dialogs.warn(this, "Не можна редагувати видачу: подорожній лист закритий або не знайдений.");
            return false;
        }

        var tripLogs = tripLogService.findOpen();
        var tanks = tankService.findActive();

        if (tanks.isEmpty()) {
            Dialogs.warn(this, "Немає активних резервуарів.");
            return false;
        }

        return new FuelDispenseDialog(
                owner(),
                service,
                tripLogs,
                tanks,
                dispense
        ).showDialog();
    }

    /**
     * Видаляє видачу через сервіс.
     * @param dispense запис
     */
    @Override
    protected void deleteEntity(FuelDispense dispense) {
        service.deleteDispense(dispense.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування видачі палива під відкритий подорожній лист.
     */
    private static final class FuelDispenseDialog extends EntityDialog<FuelDispense> {

        private final FuelOperationService service;
        private final FuelDispense existing;

        private final JComboBox<TripLog> tripLogBox;
        private final JComboBox<FuelTank> tankBox;

        private final JTextField dateField;
        private final JTextField timeField = new JTextField(18);
        private final JTextField quantityField = new JTextField(18);

        /**
         * Готує форму видачі палива за подорожнім листом.
         * @param owner батьківське вікно діалогу
         * @param service сервіс руху палива
         * @param tripLogs подорожні листи для вибору
         * @param tanks резервуари для вибору
         * @param existing попередні дані для редагування або {@code null} для нового запису
         */
        public FuelDispenseDialog(
                Window owner,
                FuelOperationService service,
                List<TripLog> tripLogs,
                List<FuelTank> tanks,
                FuelDispense existing
        ) {
            super(
                    owner,
                    existing == null
                            ? "Нова видача палива"
                            : "Редагування видачі палива",
                    new Dimension(500, 300),
                    existing != null
            );

            this.service = service;
            this.existing = existing;

            tripLogBox = comboOf(
                    tripLogs,
                    log -> String.format(
                            "№%d | %s | %s | %s",
                            log.getId(),
                            InputValidator.formatDate(log.getDate()),
                            log.getBus().getPlate(),
                            log.getDriver().getFullName()
                    )
            );

            tankBox = comboOf(tanks, FuelTank::toString);

            dateField = dateField(existing == null ? LocalDate.now() : existing.getIssuedAt().toLocalDate());

            if (existing == null) {
                timeField.setText("08:00");
                quantityField.setText("");
            } else {
                selectById(tripLogBox, TripLog::getId, existing.getTripLogId());

                selectById(tankBox, FuelTank::getId, existing.getTank().getId());

                timeField.setText(
                        existing.getIssuedAt().toLocalTime()
                                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                );

                quantityField.setText(String.valueOf(existing.getQuantity()));
            }

            initDialog();
        }

        /**
         * Додає до форми поля видачі палива.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            InputFilters.time(timeField);
            InputFilters.decimal(quantityField, 4, false);
            addRow(form, 0, "Подорожній лист:", tripLogBox);
            addRow(form, 1, "Резервуар:", tankBox);
            addRow(form, 2, "Дата видачі:", dateField);
            addRow(form, 3, "Час видачі:", timeField);
            addRow(form, 4, "Кількість палива:", quantityField);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected FuelDispense readEntity() {

            TripLog tripLog = (TripLog) tripLogBox.getSelectedItem();
            FuelTank tank = (FuelTank) tankBox.getSelectedItem();

            InputValidator.requireNotNull(tripLog, "Подорожній лист");
            InputValidator.requireNotNull(tank, "Резервуар");

            LocalDate date = InputValidator.parseDate(dateField.getText(), "Дата видачі");
            LocalTime time = InputValidator.parseTime(timeField.getText(), "Час видачі");

            double quantity = InputValidator.parsePositive(
                    quantityField.getText(),
                    "Кількість палива",
                    tank.getFuel().getUnit().getMaxDispenseQuantity(),
                    tank.getFuel().getUnit().getLabel()
            );

            return new FuelDispense(
                    existing == null ? 0 : existing.getId(),
                    tripLog.getId(),
                    tank,
                    LocalDateTime.of(date, time),
                    quantity
            );
        }

        /**
         * Зберігає видачу через сервіс: створює новий запис або оновлює наявний.
         * @param dispense запис
         */
        @Override
        protected void persist(FuelDispense dispense) {
            persist(dispense, service::addDispense, service::updateDispense);
        }
    }
}