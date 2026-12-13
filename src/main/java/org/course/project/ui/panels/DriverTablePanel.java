package org.course.project.ui.panels;

import org.course.project.models.Bus;
import org.course.project.models.Driver;
import org.course.project.services.BusService;
import org.course.project.services.CrudService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;
import org.course.project.util.InputValidator.FormatType;

import javax.swing.*;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Клас призначений для відображення довідника водіїв: таблиця, а також створення, редагування та видалення записів.
 */
public class DriverTablePanel extends EntityTablePanel<Driver> {

    private final CrudService<Driver> service;
    private final BusService buses;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс водіїв
     * @param buses сервіс автобусів
     */
    public DriverTablePanel(Screen.Navigator navigator, CrudService<Driver> service, BusService buses) {
        super(
                navigator,
                Screen.DRIVERS.getTitle(),
                List.of("ID", "ПІБ", "Автобус", "Номер посвідчення", "Прийом на роботу", "Активний")
        );
        this.service = service;
        this.buses = buses;
    }

    /**
     * Завантажує водіїв для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<Driver> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює водія на рядок таблиці.
     * @param d запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(Driver d) {
        return new Object[]{
                d.getId(),
                d.getFullName(),
                d.getBus() == null ? "—" : d.getBus().getPlate(),
                d.getLicenseNumber(),
                d.getHireDate(),
                d.isActive() ? "Так" : "Ні"};
    }

    /**
     * Відкриває діалог редагування водія.
     * @param d запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(Driver d) {
        return new DriverDialog(owner(), service, buses.findAll(), d).showDialog();
    }

    /**
     * Видаляє водія через сервіс.
     * @param d запис
     */
    @Override
    protected void deleteEntity(Driver d) {
        service.delete(d.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування водія.
     */
    private static final class DriverDialog extends EntityDialog<Driver> {

        private final CrudService<Driver> service;
        private final Driver existing;
        private final JTextField nameField = new JTextField(22);
        private final JComboBox<Bus> busBox;
        private final JTextField licenseField = new JTextField(22);
        private final JTextField hireDateField;
        private final JComboBox<String> activeBox;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param buses автобуси для вибору
         * @param existing запис для редагування або {@code null} для створення
         */
        public DriverDialog(Window owner, CrudService<Driver> service, List<Bus> buses, Driver existing) {
            super(
                    owner,
                    existing == null ? "Новий водій" : "Редагування даних водія",
                    new Dimension(520, 400),
                    existing != null
            );

            this.service = service;
            this.existing = existing;

            List<Bus> options = new ArrayList<>();

            options.add(null);
            options.addAll(buses);

            busBox = comboOf(options);
            busBox.setRenderer(new DefaultListCellRenderer() {
                /**
                 * Готує компонент для показу елемента випадного списку з урахуванням вибору та фокусу.
                 * @param list список, у якому відображається елемент
                 * @param value значення для обробки
                 * @param index індекс елемента у списку
                 * @param selected чи вибрано елемент
                 * @param focus чи має елемент фокус
                 * @return компонент із підписом елемента
                 */
                @Override
                public Component getListCellRendererComponent(
                        JList<?> list,
                        Object value,
                        int index,
                        boolean selected,
                        boolean focus
                ) {
                    String text = value == null ? "— без автобуса —" : value.toString();
                    return super.getListCellRendererComponent(list, text, index, selected, focus);
                }
            });
            hireDateField = dateField(existing == null ? LocalDate.now() : existing.getHireDate());
            activeBox = yesNoBox(existing == null || existing.isActive());
            if (existing != null) {
                nameField.setText(existing.getFullName());
                licenseField.setText(existing.getLicenseNumber());
                if (existing.getBus() != null) {
                    selectById(busBox, Bus::getId, existing.getBus().getId());
                }
            }
            initDialog();
        }

        /**
         * Додає до форми поля водія.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {

            InputFilters.text(nameField, TextType.PERSON_NAME, 100);
            InputFilters.format(licenseField, FormatType.LICENSE);

            nameField.setToolTipText("Прізвище, ім'я, по батькові (до 100 символів)");
            busBox.setToolTipText("Автобус, який підставляється у новий подорожній лист; можна не вказувати");
            licenseField.setToolTipText("Номер посвідчення: три латинські літери і шість цифр, наприклад ABC000001");

            addRow(form, 0, "Прізвище Ім'я По батькові:", nameField);
            addRow(form, 1, "Автобус:", busBox);
            addRow(form, 2, "Номер посвідчення:", licenseField);
            addRow(form, 3, "Дата прийому на роботу:", hireDateField);
            addRow(form, 4, "Активний:", activeBox);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected Driver readEntity() {
            String name = nameField.getText().trim();
            InputValidator.requireText(name, TextType.PERSON_NAME, 100, "Прізвище Ім'я По батькові");

            String license = InputValidator.normalizeLicenseNumber(licenseField.getText());
            InputValidator.requireLicenseNumber(license);

            LocalDate hireDate = InputValidator.parseDate(hireDateField.getText(), "Дата прийому на роботу");
            InputValidator.requireNotInFuture(hireDate, "Дата прийому на роботу");

            Bus bus = (Bus) busBox.getSelectedItem();

            return new Driver(existing == null ? 0 : existing.getId(), name, license, hireDate, bus, isYes(activeBox));
        }

        /**
         * Зберігає водія через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(Driver entity) {
            persist(entity, service::create, service::update);
        }
    }
}