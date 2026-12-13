package org.course.project.ui.panels;

import org.course.project.models.FuelTank;
import org.course.project.models.TankInventory;
import org.course.project.services.FuelTankService;
import org.course.project.services.TankBalanceService;
import org.course.project.services.TankInventoryService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.Dialogs;
import org.course.project.util.InputValidator;

import javax.swing.*;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Клас призначений для відображення інвентаризації резервуарів: таблиця, створення інвентаризації з автоматичним обліковим залишком, зміна фактичного залишку й видалення останньої інвентаризації.
 */
public class TankInventoryTablePanel extends EntityTablePanel<TankInventory> {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final FuelTankService tankService;
    private final TankInventoryService inventoryService;
    private final TankBalanceService balanceService;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param tankService сервіс резервуарів
     * @param inventoryService сервіс інвентаризацій
     * @param balanceService сервіс облікових залишків
     */
    public TankInventoryTablePanel(
            Screen.Navigator navigator,
            FuelTankService tankService,
            TankInventoryService inventoryService,
            TankBalanceService balanceService
    ) {
        super(
                navigator,
                Screen.INVENTORIES.getTitle(),
                List.of(
                        "ID",
                        "Резервуар",
                        "Тип палива",
                        "Дата інвентаризації",
                        "Обліковий залишок",
                        "Фактичний залишок",
                        "Різниця"
                )
        );
        this.tankService = tankService;
        this.inventoryService = inventoryService;
        this.balanceService = balanceService;
        showUnit(4, inventory -> inventory.getTank().getFuel().getUnit().getLabel());
        showUnit(5, inventory -> inventory.getTank().getFuel().getUnit().getLabel());
        showUnit(6, inventory -> inventory.getTank().getFuel().getUnit().getLabel());
    }

    /**
     * Завантажує інвентаризації для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<TankInventory> loadEntities() {
        return inventoryService.findAll();
    }

    /**
     * Перетворює інвентаризацію на рядок таблиці.
     * @param inventory запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(TankInventory inventory) {
        return new Object[]{
                inventory.getId(),
                inventory.getTank().getName(),
                inventory.getTank().getFuel().getName(),
                inventory.getInventoryDate(),
                inventory.getRecordedBalance(),
                inventory.getActualBalance(),
                inventory.getDifference()
        };
    }

    /**
     * Відкриває діалог створення інвентаризації.
     * @return {@code true}, якщо запис створено
     */
    @Override
    protected boolean openCreateDialog() {

        List<FuelTank> tanks = tankService.findActive();

        if (tanks.isEmpty()) {
            Dialogs.warn(this, "Немає активних резервуарів. Спочатку створіть резервуар.");
            return false;
        }
        JComboBox<FuelTank> tankBox = new JComboBox<>(tanks.toArray(new FuelTank[0]));

        JTextField dateField = new JTextField(LocalDate.now().format(DATE_FORMAT), 12);
        JTextField actualField = new JTextField(12);

        InputFilters.date(dateField);
        InputFilters.decimal(actualField, 7, false);

        JLabel recordedLabel = new JLabel("—");

        Runnable refreshRecorded = () -> {
            try {
                FuelTank selected = (FuelTank) tankBox.getSelectedItem();
                LocalDate date = LocalDate.parse(dateField.getText().trim(), DATE_FORMAT);
                recordedLabel.setText(selected == null ? "—" : String.format(
                        "%.2f",
                        balanceService.balanceBeforeInventory(selected.getId(), date))
                );
            } catch (RuntimeException e) {
                recordedLabel.setText("—");
            }
        };

        tankBox.addActionListener(_ -> refreshRecorded.run());
        InputFilters.onTextChange(dateField, refreshRecorded);
        refreshRecorded.run();

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Резервуар:"));
        form.add(tankBox);
        form.add(new JLabel("Дата (ДД.ММ.РРРР):"));
        form.add(dateField);
        form.add(new JLabel("Обліковий залишок:"));
        form.add(recordedLabel);
        form.add(new JLabel("Фактичний залишок:"));
        form.add(actualField);

        if (Dialogs.showActionDialog(owner(), form, "Нова інвентаризація", "Зберегти")) {
            return false;
        }

        try {
            FuelTank tank = (FuelTank) tankBox.getSelectedItem();
            InputValidator.requireNotNull(tank, "Резервуар");
            LocalDate date = InputValidator.parseDate(dateField.getText(), "Дата");
            double actual = InputValidator.parseNonNegative(
                    actualField.getText(),
                    "Фактичний залишок",
                    tank.getCapacity(),
                    tank.getFuel().getUnit().getLabel()
            );
            inventoryService.create(tank, date, actual);
            Dialogs.info(this, "Інвентаризацію успішно створено.");

            return true;
        } catch (DateTimeParseException e) {
            Dialogs.warn(this, "Неправильний формат дати. Використовуйте ДД.ММ.РРРР.");
            return false;
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
            return false;
        }
    }

    /**
     * Відкриває діалог редагування інвентаризації.
     * @param inventory запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(TankInventory inventory) {

        JTextField actualField = new JTextField(String.valueOf(inventory.getActualBalance()), 12);
        InputFilters.decimal(actualField, 7, false);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Резервуар:"));
        form.add(new JLabel(inventory.getTank().getName()));

        form.add(new JLabel("Дата:"));
        form.add(new JLabel(inventory.getInventoryDate().format(DATE_FORMAT)));

        form.add(new JLabel("Обліковий залишок:"));
        form.add(new JLabel(String.valueOf(inventory.getRecordedBalance())));

        form.add(new JLabel("Новий фактичний залишок:"));
        form.add(actualField);

        if (Dialogs.showActionDialog(owner(), form, "Редагування інвентаризації", "Зберегти")) {
            return false;
        }

        try {
            double actual = InputValidator.parseNonNegative(
                    actualField.getText(),
                    "Фактичний залишок",
                    inventory.getTank().getCapacity(),
                    inventory.getTank().getFuel().getUnit().getLabel()
            );

            inventoryService.updateActualBalance(inventory.getId(), actual);

            Dialogs.info(this, "Інвентаризацію успішно оновлено.");
            return true;
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
            return false;
        }
    }

    /**
     * Видаляє інвентаризацію через сервіс.
     * @param inventory запис
     */
    @Override
    protected void deleteEntity(TankInventory inventory) {
        inventoryService.delete(inventory.getId());
    }
}
