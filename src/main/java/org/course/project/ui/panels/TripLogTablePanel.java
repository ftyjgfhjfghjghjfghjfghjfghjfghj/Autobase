package org.course.project.ui.panels;

import org.course.project.exceptions.ValidationException;
import org.course.project.models.*;
import org.course.project.services.BusService;
import org.course.project.services.CrudService;
import org.course.project.util.FuelConsumptionCalculator;
import org.course.project.services.TripLogService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.Dialogs;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * Клас призначений для відображення подорожніх листів: таблиця, створення, редагування відкритих листів і закриття листа з розрахунком витрати палива.
 */
public class TripLogTablePanel extends EntityTablePanel<TripLog> {

    private final TripLogService service;
    private final BusService busService;
    private final CrudService<Driver> driverService;
    private final CrudService<Route> routeService;
    private final CrudService<AdjustmentCoefficient> coefficientService;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс подорожніх листів
     * @param busService сервіс автобусів
     * @param driverService сервіс водіїв
     * @param routeService сервіс маршрутів
     * @param coefficientService сервіс коригувальних коефіцієнтів
     */
    public TripLogTablePanel(
            Screen.Navigator navigator,
            TripLogService service,
            BusService busService,
            CrudService<Driver> driverService,
            CrudService<Route> routeService,
            CrudService<AdjustmentCoefficient> coefficientService
    ) {
        super(
                navigator,
                "Подорожні листи",
                List.of(
                        "№",
                        "Дата",
                        "Автобус",
                        "Водій",
                        "Маршрут",
                        "Виїзд",
                        "Повернення",
                        "Пробіг поч.",
                        "Пробіг кін.",
                        "Паливо поч.",
                        "Паливо кін.",
                        "Рейси",
                        "Статус"
                )
        );
        this.service = service;
        this.busService = busService;
        this.driverService = driverService;
        this.routeService = routeService;
        this.coefficientService = coefficientService;
        addExtraButton(
                this::closeSelected
        );
        showUnit(7, _ -> "км");
        showUnit(8, _ -> "км");
        showUnit(9, log -> log.getBus().getModel().getFuel().getUnit().getLabel());
        showUnit(10, log -> log.getBus().getModel().getFuel().getUnit().getLabel());
    }

    /**
     * Завантажує подорожні листи для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<TripLog> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює подорожній лист на рядок таблиці.
     * @param log запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(TripLog log) {
        return new Object[]{
                log.getId(),
                log.getDate(),
                log.getBus().getPlate(),
                log.getDriver().getFullName(),
                log.getRoute().getNumber(),
                log.getDepartureTime(),
                log.getReturnTime(),
                log.getOdoStart(),
                log.getOdoEnd(),
                log.getFuelStart(),
                log.getFuelEnd(),
                log.getTripsDone(),
                log.getStatus().getLabel()
        };
    }

    /**
     * Відкриває діалог створення подорожнього листа.
     * @return {@code true}, якщо запис створено
     */
    @Override
    protected boolean openCreateDialog() {
        List<Bus> buses = busService.findAll();
        List<Driver> drivers = driverService.findAll();
        List<Route> routes = routeService.findAll();

        if (buses.isEmpty() || drivers.isEmpty() || routes.isEmpty()) {
            Dialogs.warn(
                    this,
                    "Для створення подорожнього листа спершу додайте автобус, водія та маршрут."
            );
            return false;
        }

        return new TripLogDialog(
                owner(),
                service,
                buses,
                drivers,
                routes,
                coefficientService.findAll(),
                null
        ).showDialog();
    }

    /**
     * Відкриває діалог редагування подорожнього листа.
     * @param log запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(TripLog log) {
        if (log.getStatus() != TripLog.Status.OPEN) {
            Dialogs.warn(this, "Закритий подорожній лист не можна редагувати.");
            return false;
        }

        return new TripLogDialog(
                owner(),
                service,
                busService.findAll(),
                driverService.findAll(),
                routeService.findAll(),
                coefficientService.findAll(),
                log
        ).showDialog();
    }

    /**
     * Видаляє подорожній лист через сервіс.
     * @param log запис
     */
    @Override
    protected void deleteEntity(TripLog log) {
        service.delete(log.getId());
    }

    /**
     * Відкриває діалог закриття вибраного подорожнього листа.
     */
    private void closeSelected() {
        TripLog log = getSelectedEntity();
        if (log == null) {
            Dialogs.warn(this, "Оберіть подорожній лист.");
            return;
        }
        if (log.getStatus() != TripLog.Status.OPEN) {
            Dialogs.warn(this, "Цей подорожній лист уже закритий.");
            return;
        }
        showCloseDialog(log);
    }

    /**
     * Створює форму введення даних для закриття листа.
     * @param log відкритий подорожній лист
     */
    private void showCloseDialog(TripLog log) {
        JTextField returnField = new JTextField("18:00");
        JTextField odoField = new JTextField();
        JTextField fuelField = new JTextField();
        JTextField tripsField = new JTextField("1");

        InputFilters.time(returnField);
        InputFilters.decimal(odoField, 7, 2, false);
        InputFilters.decimal(fuelField, 4, 2, false);
        InputFilters.integer(tripsField, 2);

        Object[] fields = {
                "Час повернення (ГГ:ХХ):", returnField,
                "Одометр у кінці, км:", odoField,
                "Залишок палива в кінці:", fuelField,
                "Кількість виконаних рейсів:", tripsField
        };

        if (Dialogs.showActionDialog(
                this,
                fields,
                "Закриття подорожнього листа №" + log.getId(),
                "Закрити лист"
        )) {
            return;
        }
        closeTripLog(
                log,
                returnField.getText(),
                odoField.getText(),
                fuelField.getText(),
                tripsField.getText()
        );
    }

    /**
     * Перевіряє введені дані та закриває подорожній лист.
     * @param log подорожній лист
     * @param returnText введений час повернення
     * @param odometerText введений кінцевий пробіг
     * @param fuelText введений кінцевий залишок палива
     * @param tripsText введена кількість виконаних рейсів
     */
    private void closeTripLog(
            TripLog log,
            String returnText,
            String odometerText,
            String fuelText,
            String tripsText
    ) {
        try {
            LocalTime returnTime = LocalTime.parse(returnText.trim());
            BusModel model = log.getBus().getModel();
            double odometerEnd = InputValidator.parseNonNegative(
                    odometerText,
                    "Одометр у кінці",
                    Limits.MAX_MILEAGE_KM,
                    "км"
            );
            double fuelEnd = InputValidator.parseNonNegative(
                    fuelText,
                    "Залишок палива в кінці",
                    model.getTankCapacity(),
                    model.getFuel().getUnit().getLabel()
            );
            int tripsDone = InputValidator.parseIntInRange(
                    tripsText,
                    "Кількість виконаних рейсів",
                    0,
                    Limits.MAX_PLANNED_TRIPS
            );
            FuelConsumptionCalculator.Consumption consumption =
                    service.close(log.getId(), returnTime, odometerEnd, fuelEnd, tripsDone);
            refresh();
            showClosingResult(consumption, model.getFuel().getUnit().getLabel());
        } catch (RuntimeException exception) {
            Dialogs.showFailure(this, exception);
        }
    }

    /**
     * Відображає результати розрахунку витрат палива після закриття подорожнього листа.
     * @param consumption результати розрахунку витрат палива
     * @param unit одиниця вимірювання палива автобуса
     */
    private void showClosingResult(FuelConsumptionCalculator.Consumption consumption, String unit) {
        Dialogs.info(this, String.format(
                """ 
                        Подорожній лист закрито!
    
                        Пробіг: %.2f км
                        Нормативна витрата: %.2f %s
                        Фактична витрата: %.2f %s
                        Відхилення: %.2f %s (%.2f%%)""",
                consumption.mileage(),
                consumption.normative(), unit,
                consumption.actual(), unit,
                consumption.deviation(), unit,
                consumption.deviationPercent()
        ));
    }

    /**
     * Клас призначений для показу діалогу створення й редагування відкритого подорожнього листа.
     */
    private static final class TripLogDialog extends EntityDialog<TripLog> {

        private static final double FUEL_TOLERANCE = 0.5;
        private static final Color WARNING_COLOR = new Color(0xB4, 0x53, 0x09);

        private final TripLogService tripLogService;
        private final TripLog existingLog;

        private final CheckComboBox<AdjustmentCoefficient> coefficientBox;
        private final JComboBox<Bus> busBox;
        private final JComboBox<Driver> driverBox;
        private final JComboBox<Route> routeBox;
        private final JTextField dateField;
        private final JTextField departureTimeField = new JTextField("08:00", 12);
        private final JTextField odometerField = new JTextField(12);
        private final JTextField initialFuelField = new JTextField(12);
        private final JLabel initialFuelHint = new JLabel(" ");

        /**
         * Створює діалог створення або редагування подорожнього листа.
         * @param owner вікно-власник
         * @param service сервіс подорожніх листів
         * @param buses доступні автобуси
         * @param drivers доступні водії
         * @param routes доступні маршрути
         * @param coefficients доступні коригувальні коефіцієнти
         * @param existing наявний подорожній лист або null
         */
        public TripLogDialog(
                Window owner,
                TripLogService service,
                List<Bus> buses,
                List<Driver> drivers,
                List<Route> routes,
                List<AdjustmentCoefficient> coefficients,
                TripLog existing
        ) {
            super(
                    owner,
                    existing == null ? "Новий подорожній лист" : "Редагування подорожнього листа",
                    new Dimension(560, 580),
                    existing != null
            );
            this.tripLogService = service;
            this.existingLog = existing;

            coefficientBox = new CheckComboBox<>(
                    coefficients,
                    coefficient -> coefficient.getName()
                            + " (" + (coefficient.getPercent() > 0 ? "+" : "") + coefficient.getPercent() + "%)"
            );
            busBox = comboOf(buses, bus -> bus.getPlate() + " — " + bus.getModel());
            driverBox = comboOf(drivers, Driver::getFullName);
            routeBox = comboOf(
                    routes,
                    route -> route.getNumber() + ": " + route.getStartPoint() + " — " + route.getEndPoint()
            );
            dateField = dateField(existing == null ? LocalDate.now() : existing.getDate());

            initializeValues();
            registerListeners();
            refreshFuelHint();
            initDialog();
        }

        /**
         * Встановлює початкові значення полів подорожнього листа.
         */
        private void initializeValues() {
            if (existingLog == null) {
                odometerField.setText("0");
                return;
            }
            selectById(busBox, Bus::getId, existingLog.getBus().getId());
            selectById(driverBox, Driver::getId, existingLog.getDriver().getId());
            selectById(routeBox, Route::getId, existingLog.getRoute().getId());

            coefficientBox.setSelectedItems(
                    existingLog.getCoefficients(),
                    (first, second) -> first.getId() == second.getId()
            );
            departureTimeField.setText(existingLog.getDepartureTime().toString());
            odometerField.setText(String.valueOf(existingLog.getOdoStart()));
            initialFuelField.setText(String.valueOf(existingLog.getFuelStart()));
        }

        /**
         * Реєструє оброблювачів зміни даних подорожнього листа.
         */
        private void registerListeners() {
            busBox.addActionListener(_ -> refreshFuelHint());
            InputFilters.onTextChange(dateField, this::refreshFuelHint);
            InputFilters.onTextChange(initialFuelField, this::refreshFuelHint);
        }

        /**
         * Додає поля подорожнього листа до форми.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            configureInputFields();
            addRow(form, 0, "Дата:", dateField);
            addRow(form, 1, "Автобус:", busBox);
            addRow(form, 2, "Водій:", driverBox);
            addRow(form, 3, "Маршрут:", routeBox);
            addRow(form, 4, "Час виїзду:", departureTimeField);
            addRow(form, 5, "Одометр на початку, км:", odometerField);
            addRow(form, 6, "Залишок палива на початку:", initialFuelField);
            addRow(form, 7, "", initialFuelHint);
            addRow(form, 8, "Коефіцієнти", coefficientBox);
        }

        /**
         * Налаштовує фільтри введення та підказки полів.
         */
        private void configureInputFields() {
            initialFuelField.setToolTipText(
                    "Залиште порожнім, щоб узяти залишок із кінця "
                            + "попереднього закритого листа цього автобуса. "
                            + "Впишіть значення, якщо механік виміряв інше"
            );
            InputFilters.decimal(odometerField, 7, false);
            InputFilters.decimal(initialFuelField, 4, false);
        }

        /**
         * Читає дату з форми; за помилки повертає {@code null}.
         * @return введена дата або {@code null}, якщо її не вдалося розібрати
         */
        private LocalDate dateOrNull() {
            try {
                return InputValidator.parseDate(dateField.getText(), "Дата");
            } catch (RuntimeException e) {
                return null;
            }
        }

        /**
         * Знаходить останній закритий подорожній лист автобуса для заданої дати.
         * @param bus вибраний автобус
         * @param date дата подорожнього листа
         * @return попередній закритий лист або порожній Optional
         */
        private Optional<TripLog> previousClosedLog(Bus bus, LocalDate date) {
            if (bus == null || date == null) {
                return Optional.empty();
            }
            try {
                return tripLogService.lastClosedLog(bus.getId(), date);
            } catch (RuntimeException exception) {
                return Optional.empty();
            }
        }

        /**
         * Оновлює підказку щодо початкового залишку палива.
         */
        private void refreshFuelHint() {
            Bus bus = (Bus) busBox.getSelectedItem();
            LocalDate date = dateOrNull();

            if (bus == null || date == null) {
                setHint(" ", false);
                return;
            }

            Optional<TripLog> previous = previousClosedLog(bus, date);

            if (previous.isEmpty()) {
                setHint(
                        "Закритих листів цього автобуса ще немає — " + "вкажіть залишок палива вручну.",
                        false
                );
                return;
            }
            updatePreviousFuelHint(previous.get());
        }

        /**
         * Формує підказку на основі залишку палива попереднього закритого подорожнього листа.
         * @param previous попередній закритий подорожній лист
         */
        private void updatePreviousFuelHint(TripLog previous) {
            double previousFuel = previous.getFuelEnd();
            String unit = previous.getBus().getModel().getFuel().getUnit().getLabel();
            String source = String.format(
                    "лист №%d від %s, залишок у кінці %.2f %s",
                    previous.getId(),
                    InputValidator.formatDate(previous.getDate()),
                    previousFuel, unit
            );
            String fuelText = initialFuelField.getText();

            if (fuelText == null || fuelText.isBlank()) {
                setHint("Буде взято з попереднього листа: " + source + ".", false);
                return;
            }

            double enteredFuel;

            try {
                enteredFuel = InputValidator.parseDouble(fuelText, "Залишок палива на початку");
            } catch (RuntimeException exception) {
                setHint(" ", false);
                return;
            }

            double difference = Math.round((enteredFuel - previousFuel) * 100.0) / 100.0;
            showFuelDifference(difference, source, unit);
        }

        /**
         * Відображає результат порівняння введеного та попереднього залишків палива.
         * @param difference різниця залишків палива
         * @param source інформація про попередній лист
         * @param unit одиниця вимірювання палива автобуса
         */
        private void showFuelDifference(double difference, String source, String unit) {
            if (Math.abs(difference) <= FUEL_TOLERANCE) {
                setHint("Збігається із залишком у кінці " + "попереднього листа (" + source + ").", false);
                return;
            }
            setHint(
                    String.format(
                            "Розбіжність із попереднім листом: "
                                    + "%+.2f %s (%s). Між листами паливо "
                                    + "не видавалося — перевірте вимір.",
                            difference, unit,
                            source),
                    true
            );
        }

        /**
         * Показує текст підказки (з попереджувальним кольором, якщо потрібно).
         * @param text текст для обробки
         * @param warning чи виділити текст кольором попередження
         */
        private void setHint(String text, boolean warning) {
            initialFuelHint.setText("<html><div style='width:270px'>" + text + "</div></html>");
            initialFuelHint.setForeground(warning ? WARNING_COLOR : UIManager.getColor("Label.disabledForeground"));
        }

        /**
         * Зчитує та перевіряє дані форми подорожнього листа.
         * @return подорожній лист із даними форми
         */
        @Override
        protected TripLog readEntity() {
            LocalDate date = InputValidator.parseDate(
                    dateField.getText(), "Дата");

            Bus bus = (Bus) busBox.getSelectedItem();
            Driver driver = (Driver) driverBox.getSelectedItem();
            Route route = (Route) routeBox.getSelectedItem();

            InputValidator.requireNotNull(bus, "Автобус");
            InputValidator.requireNotNull(driver, "Водій");
            InputValidator.requireNotNull(route, "Маршрут");

            LocalTime departure = readDepartureTime();
            double odometer = InputValidator.parseNonNegative(
                    odometerField.getText(),
                    "Одометр на початку",
                    Limits.MAX_MILEAGE_KM,
                    "км"
            );
            double fuel = readInitialFuel(bus, date);

            return TripLog.builder()
                    .id(existingLog == null ? 0 : existingLog.getId())
                    .date(date)
                    .bus(bus)
                    .driver(driver)
                    .route(route)
                    .departureTime(departure)
                    .odoStart(odometer)
                    .fuelStart(fuel)
                    .standardConsumption(bus.getModel().getStandardConsumption())
                    .coefficients(coefficientBox.getSelectedItems())
                    .build();
        }

        /**
         * Зчитує час виїзду автобуса.
         * @return час виїзду
         * @throws IllegalArgumentException якщо формат часу неправильний
         */
        private LocalTime readDepartureTime() {
            try {
                return LocalTime.parse(departureTimeField.getText().trim());
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Час виїзду введіть у форматі HH:MM, " + "наприклад 08:30.");
            }
        }

        /**
         * Визначає початковий залишок палива за введеним значенням або попереднім закритим подорожнім листом.
         * @param bus вибраний автобус
         * @param date дата подорожнього листа
         * @return початковий залишок палива
         * @throws ValidationException якщо залишок не визначено або він некоректний
         */
        private double readInitialFuel(Bus bus, LocalDate date) {
            String fuelText = initialFuelField.getText();
            String fuelUnit = bus.getModel().getFuel().getUnit().getLabel();
            double fuel;

            if (fuelText == null || fuelText.isBlank()) {
                fuel = previousClosedLog(bus, date)
                        .map(TripLog::getFuelEnd)
                        .orElseThrow(() -> new ValidationException(
                                "Для першого подорожнього листа "
                                        + "цього автобуса вкажіть "
                                        + "залишок палива на початку."
                        ));
            } else {
                fuel = InputValidator.parseNonNegative(
                        fuelText,
                        "Залишок палива на початку",
                        bus.getModel().getTankCapacity(),
                        fuelUnit
                );
            }
            InputValidator.requireNonNegative(fuel, "Залишок палива на початку");
            return fuel;
        }

        /**
         * Зберігає подорожній лист через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(TripLog entity) {
            persist(entity, tripLogService::create, tripLogService::update);
        }
    }

    /**
     * Клас призначений для вибору кількох елементів у випадному списку з прапорцями.
     * @param <T> тип елементів списку
     */
    private static final class CheckComboBox<T> extends JButton {

        private static final int POPUP_WIDTH = 320;
        private static final int POPUP_MAX_HEIGHT = 220;
        private static final int ROW_HEIGHT = 26;
        private static final int POPUP_PADDING = 8;
        private static final int MAX_NAMES_SHOWN = 2;

        private final transient Map<T, JCheckBox> boxes = new LinkedHashMap<>();
        private final JPopupMenu popup = new JPopupMenu();
        private final transient Function<T, String> labeler;
        private final String placeholder;

        /**
         * Створює список із прапорцями.
         * @param items елементи для вибору
         * @param labeler отримання підпису елемента
         */
        private CheckComboBox(List<T> items, Function<T, String> labeler) {
            this.labeler = labeler;
            this.placeholder = "Оберіть коефіцієнти";

            JPanel list = new JPanel();
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

            for (T item : items) {
                JCheckBox cb = new JCheckBox(labeler.apply(item));
                cb.setFocusPainted(false);
                cb.addActionListener(_ -> updateText());
                boxes.put(item, cb);
                list.add(cb);
            }

            JScrollPane sp = new JScrollPane(list);
            sp.setBorder(null);
            sp.setPreferredSize(new Dimension(
                    POPUP_WIDTH,
                    Math.min(POPUP_MAX_HEIGHT, ROW_HEIGHT * Math.max(items.size(), 1) + POPUP_PADDING)
            ));
            popup.add(sp);

            setHorizontalAlignment(SwingConstants.LEFT);

            addActionListener(_ -> {
                if (popup.isVisible()) {
                    popup.setVisible(false);
                } else {
                    popup.show(this, 0, getHeight());
                }
            });
            updateText();
        }

        /**
         * Збирає позначені елементи у початковому порядку списку.
         * @return обрані елементи у порядку списку
         */
        public List<T> getSelectedItems() {
            List<T> result = new ArrayList<>();
            boxes.forEach((item, box) -> {
                if (box.isSelected()) {
                    result.add(item);
                }
            });
            return result;
        }

        /**
         * Позначає елементи, що збігаються з переданими.
         * @param selected елементи, які треба позначити
         * @param same порівняння двох елементів (наприклад, за ключем)
         */
        public void setSelectedItems(Collection<T> selected, BiPredicate<T, T> same) {
            boxes.forEach((item, box) ->
                    box.setSelected(selected.stream().anyMatch(s -> same.test(s, item))));
            updateText();
        }

        /**
         * Оновлює текст кнопки та підказку за обраними елементами.
         */
        private void updateText() {
            List<String> names = new ArrayList<>();

            boxes.forEach((item, box) -> {
                if (box.isSelected()) {
                    names.add(labeler.apply(item));
                }
            });

            String text = names.isEmpty() ? placeholder : names.size() <= MAX_NAMES_SHOWN ?
                    String.join(", ", names) : "Обрано: " + names.size();

            setText(text + "  ▾");
            setToolTipText(names.isEmpty() ? null : String.join(", ", names));
        }
    }
}