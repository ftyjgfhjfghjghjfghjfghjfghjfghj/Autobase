package org.course.project.ui.panels;

import org.course.project.models.FuelSupplier;
import org.course.project.services.CrudService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;
import org.course.project.util.InputValidator.FormatType;

import javax.swing.*;

import java.awt.*;
import java.util.List;

/**
 * Клас призначений для відображення довідника постачальників палива: таблиця та керування записами.
 */
public class FuelSupplierTablePanel extends EntityTablePanel<FuelSupplier> {

    private final CrudService<FuelSupplier> service;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс постачальників
     */
    public FuelSupplierTablePanel(Screen.Navigator navigator, CrudService<FuelSupplier> service) {
        super(navigator, Screen.SUPPLIERS.getTitle(), List.of("ID", "Назва", "ЄДРПОУ", "IBAN", "Телефон", "Активний"));

        this.service = service;
    }

    /**
     * Завантажує постачальників для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<FuelSupplier> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює постачальника на рядок таблиці.
     * @param s запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(FuelSupplier s) {
        return new Object[]{
                s.getId(),
                s.getName(),
                s.getEdrpou(),
                s.getIban(),
                s.getPhone(),
                s.isActive() ? "Так" : "Ні"
        };
    }

    /**
     * Відкриває діалог редагування постачальника.
     * @param s запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(FuelSupplier s) {
        return new FuelSupplierDialog(owner(), service, s).showDialog();
    }

    /**
     * Видаляє постачальника через сервіс.
     * @param s запис
     */
    @Override
    protected void deleteEntity(FuelSupplier s) {
        service.delete(s.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування постачальника.
     */
    private static final class FuelSupplierDialog extends EntityDialog<FuelSupplier> {

        private final CrudService<FuelSupplier> service;
        private final FuelSupplier existing;
        private final JTextField nameField = new JTextField(24);
        private final JTextField edrpouField = new JTextField(24);
        private final JTextField ibanField = new JTextField(24);
        private final JTextField phoneField = new JTextField(24);
        private final JComboBox<String> activeBox;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param existing запис для редагування або {@code null} для створення
         */
        public FuelSupplierDialog(Window owner, CrudService<FuelSupplier> service, FuelSupplier existing) {

            super(
                    owner,
                    existing == null ? "Новий постачальник" : "Редагування даних постачальника",
                    new Dimension(520, 340),
                    existing != null
            );

            this.service = service;
            this.existing = existing;

            activeBox = yesNoBox(existing == null || existing.isActive());

            if (existing != null) {
                nameField.setText(existing.getName());
                edrpouField.setText(existing.getEdrpou());
                ibanField.setText(existing.getIban());
                phoneField.setText(existing.getPhone());
            }

            initDialog();
        }

        /**
         * Додає до форми поля постачальника.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            nameField.setToolTipText("Назва постачальника (до 100 символів)");
            edrpouField.setToolTipText("Код ЄДРПОУ: 8 цифр");

            InputFilters.text(nameField, TextType.ORGANIZATION, 100);
            InputFilters.format(edrpouField, FormatType.EDRPOU);
            InputFilters.format(ibanField, FormatType.IBAN);
            InputFilters.format(phoneField, FormatType.PHONE);

            ibanField.setToolTipText("IBAN: UA і 27 цифр");
            phoneField.setToolTipText("Телефон у форматі +380XXXXXXXXX");

            addRow(form, 0, "Назва:", nameField);
            addRow(form, 1, "ЄДРПОУ:", edrpouField);
            addRow(form, 2, "IBAN:", ibanField);
            addRow(form, 3, "Телефон:", phoneField);
            addRow(form, 4, "Активний:", activeBox);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected FuelSupplier readEntity() {

            String name = nameField.getText().trim();
            InputValidator.requireText(name, TextType.ORGANIZATION, 100, "Назва");

            String edrpou = edrpouField.getText().trim();
            InputValidator.requireEDRPOU(edrpou);

            String iban = InputValidator.normalizeIBAN(ibanField.getText());
            InputValidator.requireIBAN(iban);

            String phone = InputValidator.normalizePhone(phoneField.getText());
            InputValidator.requirePhone(phone);

            return new FuelSupplier(
                    existing == null ? 0 : existing.getId(),
                    name,
                    edrpou,
                    iban,
                    phone,
                    isYes(activeBox)
            );
        }

        /**
         * Зберігає постачальника через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(FuelSupplier entity) {
            persist(entity, service::create, service::update);
        }
    }
}