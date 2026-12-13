package org.course.project.ui.panels;

import org.course.project.models.Bus;
import org.course.project.models.BusModel;
import org.course.project.models.TripLog;
import org.course.project.services.BusService;
import org.course.project.services.CrudService;
import org.course.project.services.TripLogService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;

import javax.swing.*;

import java.awt.*;
import java.util.HashSet;
import java.util.Set;
import java.time.LocalDate;
import java.time.Year;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Клас призначений для відображення довідника автобусів: таблиця з залишком палива та статусом, створення, редагування й видалення.
 */
public class BusTablePanel extends EntityTablePanel<Bus> {

    private final BusService service;
    private final CrudService<BusModel> models;
    private final TripLogService tripLogService;
    private final Map<Integer, Double> fuelBalances = new HashMap<>();
    private final Set<Integer> onRoute = new HashSet<>();

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс автобусів
     * @param models сервіс моделей автобусів
     * @param tripLogService сервіс подорожніх листів (залишок палива, стан «у рейсі»)
     */
    public BusTablePanel(Screen.Navigator navigator, BusService service, CrudService<BusModel> models, TripLogService tripLogService) {
        super(navigator, Screen.BUSES.getTitle(),
                List.of("ID", "Держномер", "Модель", "Паливо", "Рік випуску", "Пробіг",
                        "Залишок палива", "Статус"));
        this.service = service;
        this.models = models;
        this.tripLogService = tripLogService;
        showUnit(5, _ -> "км");
        showUnit(6, bus -> bus.getModel().getFuel().getUnit().getLabel(),
                bus -> onRoute.contains(bus.getId()) ? "у рейсі" : "—");
    }

    /**
     * Завантажує автобуси для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<Bus> loadEntities() {
        List<Bus> buses = service.findAll();
        fuelBalances.clear();
        LocalDate today = LocalDate.now();
        onRoute.clear();
        for (Bus b : buses) {
            if (tripLogService.hasOpenLog(b.getId())) {
                onRoute.add(b.getId());
            } else {
                tripLogService.lastClosedLog(b.getId(), today)
                        .map(TripLog::getFuelEnd)
                        .ifPresent(balance -> fuelBalances.put(b.getId(), balance));
            }
        }
        return buses;
    }

    /**
     * Перетворює автобус на рядок таблиці.
     * @param b запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(Bus b) {
        return new Object[]{b.getId(), b.getPlate(), b.getModel(), b.getModel().getFuel().getName(),
                b.getManufactureYear(), b.getMileage(), fuelBalances.get(b.getId()),
                b.getStatus().getLabel()};
    }

    /**
     * Відкриває діалог редагування автобуса.
     * @param b запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(Bus b) {
        return new BusDialog(owner(), service, models.findAll(), b).showDialog();
    }

    /**
     * Видаляє автобус через сервіс.
     * @param b запис
     */
    @Override
    protected void deleteEntity(Bus b) {
        service.delete(b.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування автобуса.
     * Правило списання за пробігом застосовує сервіс.
     */
    private static final class BusDialog extends EntityDialog<Bus> {

        private static final int MIN_YEAR = Limits.MIN_DATE.getYear();

        private final BusService service;
        private final Bus existing;
        private final JComboBox<BusModel> modelBox;
        private final JTextField plateField = new JTextField(20);
        private final JTextField yearField = new JTextField(20);
        private final JTextField mileageField = new JTextField(20);
        private final JComboBox<Bus.Status> statusBox;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param models моделі автобусів для вибору
         * @param existing запис для редагування або {@code null} для створення
         */
        public BusDialog(Window owner, BusService service, List<BusModel> models, Bus existing) {
            super(owner, existing == null ? "Новий автобус" : "Редагування даних автобуса",
                    new Dimension(480, 380), existing != null);
            this.service = service;
            this.existing = existing;
            statusBox = new JComboBox<>(
                    existing != null && existing.getStatus() == Bus.Status.WRITTEN_OFF
                            ? Bus.Status.values()
                            : new Bus.Status[]{
                            Bus.Status.ACTIVE,
                            Bus.Status.IN_REPAIR
                    }
            );
            modelBox = comboOf(models);
            if (existing != null) {
                selectById(modelBox, BusModel::getId, existing.getModel().getId());
                plateField.setText(existing.getPlate());
                yearField.setText(String.valueOf(existing.getManufactureYear()));
                mileageField.setText(String.valueOf(existing.getMileage()));
                statusBox.setSelectedItem(existing.getStatus());

                if (existing.getStatus() == Bus.Status.WRITTEN_OFF) {
                    statusBox.setEnabled(false);
                }
            } else {
                mileageField.setText("0");
            }
            initDialog();
        }

        /**
         * Додає до форми поля автобуса.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            modelBox.setToolTipText("Модель визначає паливо, місткість баку й норму витрати");
            plateField.setToolTipText("Державний номер у форматі AA1234BB (латинські літери)");
            yearField.setToolTipText("Рік випуску не раніше " + MIN_YEAR);
            mileageField.setToolTipText(String.format(
                    "Поточний пробіг, км (оновлюється під час закриття листа), до %,.0f",
                    Limits.MAX_MILEAGE_KM
            ));

            InputFilters.format(plateField, InputValidator.FormatType.PLATE);
            InputFilters.integer(yearField, 4);
            InputFilters.decimal(mileageField, 7, Limits.MAX_DECIMALS, false);

            addRow(form, 0, "Модель:", modelBox);
            addRow(form, 1, "Держномер:", plateField);
            addRow(form, 2, "Рік випуску:", yearField);
            addRow(form, 3, "Поточний пробіг, км:", mileageField);
            addRow(form, 4, "Статус:", statusBox);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected Bus readEntity() {
            BusModel model = (BusModel) modelBox.getSelectedItem();
            InputValidator.requireNotNull(model, "Модель");

            String plate = InputValidator.normalizePlate(plateField.getText());
            InputValidator.requireNotBlank(plate, "Державний номер");
            InputValidator.requireMaxLength(plate, 8, "Державний номер");
            InputValidator.requirePlate(plate);

            int year = InputValidator.parseInt(yearField.getText(), "Рік випуску");
            InputValidator.requireYearBetween(year, MIN_YEAR, Year.now().getValue(), "Рік випуску");

            double mileage = InputValidator.parseNonNegative(
                    mileageField.getText(),
                    "Поточний пробіг",
                    Limits.MAX_MILEAGE_KM,
                    "км"
            );

            Bus.Status status = (Bus.Status) statusBox.getSelectedItem();
            InputValidator.requireNotNull(status, "Статус");

            Bus bus = new Bus(existing == null ? 0 : existing.getId(), model, plate, year, mileage, status);
            if (existing != null) {
                service.requireMileageNotDecreased(bus);
            }
            return bus;
        }

        /**
         * Зберігає автобус через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(Bus entity) {
            persist(entity, service::create, service::update);
        }
    }
}