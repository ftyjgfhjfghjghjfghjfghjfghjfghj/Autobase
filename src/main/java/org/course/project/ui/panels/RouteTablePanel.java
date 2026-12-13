package org.course.project.ui.panels;

import org.course.project.models.Route;
import org.course.project.services.CrudService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;
import org.course.project.util.InputValidator.FormatType;
import org.course.project.util.Limits;

import javax.swing.*;

import java.awt.*;
import java.util.List;

/**
 * Клас призначений для відображення довідника маршрутів: таблиця, створення, редагування та видалення записів.
 */
public class RouteTablePanel extends EntityTablePanel<Route> {

    private final CrudService<Route> service;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс маршрутів
     */
    public RouteTablePanel(Screen.Navigator navigator, CrudService<Route> service) {
        super(
                navigator,
                Screen.ROUTES.getTitle(),
                List.of(
                        "ID",
                        "Номер",
                        "Початкова точка",
                        "Кінцева точка",
                        "Довжина",
                        "Рейси за планом",
                        "Активний")
        );

        this.service = service;
        showUnit(4, _ -> "км");
    }

    /**
     * Завантажує маршрути для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<Route> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює маршрут на рядок таблиці.
     * @param r запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(Route r) {
        return new Object[]{
                r.getId(),
                r.getNumber(),
                r.getStartPoint(),
                r.getEndPoint(),
                r.getLength(),
                r.getPlannedTrips(),
                r.isActive() ? "Так" : "Ні"
        };
    }

    /**
     * Відкриває діалог редагування маршруту.
     * @param r запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(Route r) {
        return new RouteDialog(owner(), service, r).showDialog();
    }

    /**
     * Видаляє маршрут через сервіс.
     * @param r запис
     */
    @Override
    protected void deleteEntity(Route r) {
        service.delete(r.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування маршруту.
     */
    private static final class RouteDialog extends EntityDialog<Route> {

        private final CrudService<Route> service;
        private final Route existing;
        private final JTextField numberField = new JTextField(20);
        private final JTextField startField = new JTextField(20);
        private final JTextField endField = new JTextField(20);
        private final JTextField lengthField = new JTextField(20);
        private final JTextField tripsField = new JTextField(20);
        private final JComboBox<String> activeBox;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param existing запис для редагування або {@code null} для створення
         */
        public RouteDialog(Window owner, CrudService<Route> service, Route existing) {
            super(
                    owner,
                    existing == null ? "Новий маршрут" : "Редагування даних маршруту",
                    new Dimension(480, 390),
                    existing != null
            );

            this.service = service;
            this.existing = existing;

            activeBox = yesNoBox(existing == null || existing.isActive());

            if (existing != null) {
                numberField.setText(existing.getNumber());
                startField.setText(existing.getStartPoint());
                endField.setText(existing.getEndPoint());
                lengthField.setText(String.valueOf(existing.getLength()));
                tripsField.setText(String.valueOf(existing.getPlannedTrips()));
            }

            initDialog();
        }

        /**
         * Додає до форми поля маршруту.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {

            numberField.setToolTipText("Номер маршруту (до 10 символів) у форматі ROUTE-0001");
            lengthField.setToolTipText(String.format(
                    "Довжина маршруту в кілометрах (до %,.0f км)",
                    Limits.MAX_ROUTE_LENGTH_KM)
            );
            tripsField.setToolTipText(
                    "Кількість рейсів за графіком: від "
                    + Limits.MIN_PLANNED_TRIPS
                    + " до "
                    + Limits.MAX_PLANNED_TRIPS
            );

            InputFilters.format(numberField, FormatType.ROUTE_NUMBER);

            InputFilters.text(startField, TextType.LOCATION, 60);
            InputFilters.text(endField, TextType.LOCATION, 60);

            InputFilters.decimal(lengthField, 4, Limits.MAX_DECIMALS, false);
            InputFilters.integer(tripsField, 2);

            addRow(form, 0, "Номер:", numberField);
            addRow(form, 1, "Початкова точка:", startField);
            addRow(form, 2, "Кінцева точка:", endField);
            addRow(form, 3, "Довжина, км:", lengthField);
            addRow(form, 4, "Рейси за планом:", tripsField);
            addRow(form, 5, "Активний:", activeBox);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected Route readEntity() {

            String number = numberField.getText().trim();
            InputValidator.requireNotBlank(number, "Номер");
            InputValidator.requireRouteNumber(number);

            String start = startField.getText().trim();
            InputValidator.requireText(start, TextType.LOCATION, 60, "Початкова точка");

            String end = endField.getText().trim();
            InputValidator.requireText(end, TextType.LOCATION, 60, "Кінцева точка");

            double length = InputValidator.parsePositive(
                    lengthField.getText(),
                    "Довжина",
                    Limits.MAX_ROUTE_LENGTH_KM,
                    "км"
            );

            int trips = InputValidator.parseIntInRange(
                    tripsField.getText(),
                    "Рейси за планом",
                    Limits.MIN_PLANNED_TRIPS,
                    Limits.MAX_PLANNED_TRIPS
            );

            return new Route(
                    existing == null ? 0 : existing.getId(),
                    number,
                    start,
                    end,
                    length,
                    trips,
                    isYes(activeBox)
            );
        }

        /**
         * Зберігає маршрут через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(Route entity) {
            persist(entity, service::create, service::update);
        }
    }
}