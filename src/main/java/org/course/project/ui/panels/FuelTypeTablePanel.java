package org.course.project.ui.panels;

import org.course.project.models.FuelType;
import org.course.project.services.CrudService;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.ui.InputFilters;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;

import javax.swing.*;

import java.awt.*;
import java.util.List;

/**
 * Клас призначений для відображення довідника видів палива: таблиця та керування записами.
 */
public class FuelTypeTablePanel extends EntityTablePanel<FuelType> {

    private final CrudService<FuelType> service;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс видів палива
     */
    public FuelTypeTablePanel(Screen.Navigator navigator, CrudService<FuelType> service) {
        super(navigator, Screen.FUEL_TYPES.getTitle(), List.of("ID", "Назва", "Одиниця виміру"));
        this.service = service;
    }

    /**
     * Завантажує види палива для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<FuelType> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює вид палива на рядок таблиці.
     * @param fuel запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(FuelType fuel) {
        return new Object[]{fuel.getId(), fuel.getName(), fuel.getUnit().getLabel()};
    }

    /**
     * Відкриває діалог редагування виду палива.
     * @param fuel запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(FuelType fuel) {
        return new FuelTypeDialog(owner(), service, fuel).showDialog();
    }

    /**
     * Видаляє вид палива через сервіс.
     * @param fuel запис
     */
    @Override
    protected void deleteEntity(FuelType fuel) {
        service.delete(fuel.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування виду палива.
     */
    private static final class FuelTypeDialog extends EntityDialog<FuelType> {

        private static final int NAME_MAX_LENGTH = 30;

        private final CrudService<FuelType> service;
        private final FuelType existing;
        private final JTextField nameField = new JTextField(20);
        private final JComboBox<FuelType.Unit> unitBox = new JComboBox<>(FuelType.Unit.values());

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param existing запис для редагування або {@code null} для створення
         */
        public FuelTypeDialog(Window owner, CrudService<FuelType> service, FuelType existing) {
            super(owner, existing == null ? "Нове паливо" : "Редагування даних палива",
                    new Dimension(420, 220), existing != null);
            this.service = service;
            this.existing = existing;
            if (existing != null) {
                nameField.setText(existing.getName());
                unitBox.setSelectedItem(existing.getUnit());
            }
            initDialog();
        }

        /**
         * Додає до форми поля виду палива.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            InputFilters.text(nameField, TextType.NAME, NAME_MAX_LENGTH);
            nameField.setToolTipText("Назва палива, наприклад: Дизель (до 30 символів)");
            unitBox.setToolTipText("Одиниця виміру: літри або кубічні метри");

            addRow(form, 0, "Назва:", nameField);
            addRow(form, 1, "Одиниця виміру:", unitBox);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected FuelType readEntity() {
            String name = nameField.getText().trim();
            InputValidator.requireText(name, TextType.NAME, NAME_MAX_LENGTH, "Назва");

            FuelType.Unit unit = (FuelType.Unit) unitBox.getSelectedItem();
            InputValidator.requireNotNull(unit, "Одиниця виміру");

            return new FuelType(existing == null ? 0 : existing.getId(), name, unit);
        }

        /**
         * Зберігає вид палива через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(FuelType entity) {
            persist(entity, service::create, service::update);
        }
    }
}