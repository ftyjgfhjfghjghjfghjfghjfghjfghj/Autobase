package org.course.project.ui.panels;

import org.course.project.models.FuelTank;
import org.course.project.models.FuelType;
import org.course.project.services.CrudService;
import org.course.project.services.FuelTankService;
import org.course.project.services.TankBalanceService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;

import javax.swing.*;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Клас призначений для відображення довідника резервуарів:
 * таблиця з поточним балансом, створення, редагування та видалення.
 */
public class FuelTankTablePanel extends EntityTablePanel<FuelTank> {

    private final FuelTankService service;
    private final CrudService<FuelType> fuels;
    private final TankBalanceService balanceService;
    private final Map<Integer, Double> balances = new HashMap<>();

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс резервуарів
     * @param fuels сервіс видів палива
     * @param balanceService сервіс облікових залишків (поточний баланс у таблиці)
     */
    public FuelTankTablePanel(Screen.Navigator navigator, FuelTankService service, CrudService<FuelType> fuels,
                              TankBalanceService balanceService) {
        super(navigator, Screen.FUEL_TANKS.getTitle(),
                List.of("ID", "Назва", "Паливо", "Місткість", "Поточний баланс", "Активний"));
        this.service = service;
        this.fuels = fuels;
        this.balanceService = balanceService;
        showUnit(3, tank -> tank.getFuel().getUnit().getLabel());
        showUnit(4, tank -> tank.getFuel().getUnit().getLabel());
    }

    /**
     * Завантажує резервуари для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<FuelTank> loadEntities() {
        List<FuelTank> tanks = service.findAll();
        balances.clear();
        for (FuelTank t : tanks) {
            balances.put(t.getId(), balanceService.currentBalance(t.getId()));
        }
        return tanks;
    }

    /**
     * Перетворює резервуар на рядок таблиці.
     * @param t запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(FuelTank t) {
        return new Object[]{t.getId(), t.getName(), t.getFuel().getName(), t.getCapacity(),
                balances.getOrDefault(t.getId(), 0.0), t.isActive() ? "Так" : "Ні"};
    }

    /**
     * Відкриває діалог редагування резервуара.
     * @param t запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(FuelTank t) {
        return new FuelTankDialog(owner(), service, fuels.findAll(), t).showDialog();
    }

    /**
     * Видаляє резервуар через сервіс.
     * @param t запис
     */
    @Override
    protected void deleteEntity(FuelTank t) {
        service.delete(t.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування резервуара.
     */
    private static final class FuelTankDialog extends EntityDialog<FuelTank> {

        private final FuelTankService service;
        private final FuelTank existing;
        private final JTextField nameField = new JTextField(20);
        private final JComboBox<FuelType> fuelBox;
        private final JTextField capacityField = new JTextField(20);
        private final JComboBox<String> activeBox;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param fuels види палива для вибору
         * @param existing запис для редагування або {@code null} для створення
         */
        public FuelTankDialog(Window owner, FuelTankService service, List<FuelType> fuels, FuelTank existing) {
            super(owner, existing == null ? "Новий резервуар" : "Редагування даних резервуара",
                    new Dimension(480, 320), existing != null);
            this.service = service;
            this.existing = existing;
            fuelBox = comboOf(fuels);
            activeBox = yesNoBox(existing == null || existing.isActive());
            if (existing != null) {
                nameField.setText(existing.getName());
                selectById(fuelBox, FuelType::getId, existing.getFuel().getId());
                capacityField.setText(String.valueOf(existing.getCapacity()));
            }
            initDialog();
        }

        /**
         * Додає до форми поля резервуара.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            nameField.setToolTipText("Назва або номер резервуара (до 50 символів)");
            fuelBox.setToolTipText("У резервуарі зберігається лише один вид палива");

            InputFilters.text(nameField, InputValidator.TextType.NAME, 50);
            InputFilters.decimal(capacityField, 6, false);

            fuelBox.addActionListener(_ -> updateCapacityTooltip());
            updateCapacityTooltip();

            addRow(form, 0, "Назва:", nameField);
            addRow(form, 1, "Паливо:", fuelBox);
            addRow(form, 2, "Місткість:", capacityField);
            addRow(form, 3, "Активний:", activeBox);
        }

        /**
         * Встановлює підказку до поля місткості з межами для палива в літрах і кубометрах.
         */
        private void updateCapacityTooltip() {
            String limit = "Для палива в літрах - до 100000. Для палива в кубометрах - до 100.";
            capacityField.setToolTipText(
                    "Місткість резервуара. Баланс рахується автоматично з надходжень, видач "
                    + "та інвентаризацій. "
                    + limit
            );
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected FuelTank readEntity() {
            String name = nameField.getText().trim();
            InputValidator.requireText(name, InputValidator.TextType.NAME, 50, "Назва");

            FuelType fuel = (FuelType) fuelBox.getSelectedItem();
            InputValidator.requireNotNull(fuel, "Паливо");

            double capacity = InputValidator.parsePositive(
                    capacityField.getText(),
                    "Місткість",
                    fuel.getUnit().getMaxTankCapacity(),
                    fuel.getUnit().getLabel()
            );

            FuelTank tank =
                    new FuelTank(existing == null ? 0 : existing.getId(), name, fuel, capacity, isYes(activeBox));

            if (existing != null) {
                service.validateEdit(tank);
            }
            return tank;
        }

        /**
         * Зберігає резервуар через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(FuelTank entity) {
            persist(entity, service::create, service::update);
        }
    }
}