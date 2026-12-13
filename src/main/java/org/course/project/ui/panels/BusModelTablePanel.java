package org.course.project.ui.panels;

import org.course.project.models.BusModel;
import org.course.project.models.FuelType;
import org.course.project.services.CrudService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;

import javax.swing.*;

import java.awt.*;
import java.util.List;

/**
 * Клас призначений для відображення довідника моделей автобусів: марка, паливо, місткість бака та норма витрати.
 */
public class BusModelTablePanel extends EntityTablePanel<BusModel> {

    private final CrudService<BusModel> service;
    private final CrudService<FuelType> fuels;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс моделей автобусів
     * @param fuels сервіс видів палива (для вибору палива)
     */
    public BusModelTablePanel(Screen.Navigator navigator, CrudService<BusModel> service, CrudService<FuelType> fuels) {
        super(
                navigator,
                Screen.BUS_MODELS.getTitle(),
                List.of("ID", "Марка", "Модель", "Паливо", "Місткість бака", "Норма витрати")
        );
        this.service = service;
        this.fuels = fuels;
        showUnit(4, model -> model.getFuel().getUnit().getLabel());
        showUnit(5, model -> model.getFuel().getUnit().getLabel() + "/100 км");
    }

    /**
     * Завантажує моделі автобусів для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<BusModel> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює модель автобуса на рядок таблиці.
     * @param m запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(BusModel m) {
        return new Object[]{
                m.getId(),
                m.getBrand(),
                m.getModel(),
                m.getFuel().getName(),
                m.getTankCapacity(),
                m.getStandardConsumption()};
    }

    /**
     * Відкриває діалог редагування моделі автобуса.
     * @param m запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(BusModel m) {
        return new BusModelDialog(owner(), service, fuels.findAll(), m).showDialog();
    }

    /**
     * Видаляє модель автобуса через сервіс.
     * @param m запис
     */
    @Override
    protected void deleteEntity(BusModel m) {
        service.delete(m.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування моделі автобуса.
     */
    private static final class BusModelDialog extends EntityDialog<BusModel> {

        private final CrudService<BusModel> service;
        private final BusModel existing;
        private final JTextField brandField = new JTextField(20);
        private final JTextField modelField = new JTextField(20);
        private final JComboBox<FuelType> fuelBox;
        private final JTextField capacityField = new JTextField(20);
        private final JTextField consumptionField = new JTextField(20);

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param fuels види палива для вибору
         * @param existing запис для редагування або {@code null} для створення
         */
        public BusModelDialog(Window owner, CrudService<BusModel> service, List<FuelType> fuels, BusModel existing) {
            super(
                    owner,
                    existing == null ? "Нова модель автобуса" : "Редагування характеристик автобуса",
                    new Dimension(500, 360),
                    existing != null
            );

            this.service = service;
            this.existing = existing;

            fuelBox = comboOf(fuels);

            if (existing != null) {
                brandField.setText(existing.getBrand());
                modelField.setText(existing.getModel());
                selectById(fuelBox, FuelType::getId, existing.getFuel().getId());
                capacityField.setText(String.valueOf(existing.getTankCapacity()));
                consumptionField.setText(String.valueOf(existing.getStandardConsumption()));
            }
            initDialog();
        }

        /**
         * Додає до форми поля моделі автобуса.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            brandField.setToolTipText("Марка, наприклад: Богдан (до 25 символів)");
            modelField.setToolTipText("Модель, наприклад: 777 (до 35 символів)");
            capacityField.setToolTipText("Місткість паливного баку (до 1 000 л або 1 м³ залежно від палива)");
            consumptionField.setToolTipText(
                    "Базова норма витрати на 100 км для середніх умов "
                    + "(до 100 л або до 0.1 м³ залежно від одиниці вимірювання палива)"
            );

            InputFilters.text(brandField, TextType.NAME, 25);
            InputFilters.text(modelField, TextType.NAME, 35);

            InputFilters.decimal(capacityField, 4, false);
            InputFilters.decimal(consumptionField, 3, false);

            addRow(form, 0, "Марка:", brandField);
            addRow(form, 1, "Модель:", modelField);
            addRow(form, 2, "Паливо:", fuelBox);
            addRow(form, 3, "Місткість баку:", capacityField);
            addRow(form, 4, "Норма на 100 км:", consumptionField);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected BusModel readEntity() {
            String brand = brandField.getText().trim();
            InputValidator.requireText(brand, TextType.NAME, 25, "Марка");

            String model = modelField.getText().trim();
            InputValidator.requireText(model, TextType.NAME, 35, "Модель");

            FuelType fuel = (FuelType) fuelBox.getSelectedItem();
            InputValidator.requireNotNull(fuel, "Паливо");

            String unit = fuel.getUnit().getLabel();

            double capacity = InputValidator.parsePositive(
                    capacityField.getText(),
                    "Місткість баку",
                    fuel.getUnit().getMaxBusTankCapacity(),
                    unit
            );
            double consumption = InputValidator.parsePositive(
                    consumptionField.getText(),
                    "Норма на 100 км",
                    fuel.getUnit().getMaxConsumptionPer100Km(),
                    unit
            );

            return new BusModel(existing == null ? 0 : existing.getId(), brand, model, fuel, capacity, consumption);
        }

        /**
         * Зберігає модель автобуса через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(BusModel entity) {
            persist(entity, service::create, service::update);
        }
    }
}