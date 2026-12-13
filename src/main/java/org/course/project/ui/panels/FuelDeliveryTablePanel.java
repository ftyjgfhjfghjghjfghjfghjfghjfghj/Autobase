package org.course.project.ui.panels;

import org.course.project.models.FuelDelivery;
import org.course.project.models.FuelTank;
import org.course.project.models.SupplyContract;
import org.course.project.services.FuelOperationService;
import org.course.project.services.FuelTankService;
import org.course.project.services.SupplyContractService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;

import javax.swing.*;

import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Vector;

/**
 * Клас призначений для відображення надходжень палива: таблиця та керування записами.
 * Ціна фіксується за договором на момент надходження.
 */
public class FuelDeliveryTablePanel extends EntityTablePanel<FuelDelivery> {

    private final FuelOperationService service;
    private final SupplyContractService contractService;
    private final FuelTankService tankService;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс руху палива
     * @param contractService сервіс договорів
     * @param tankService сервіс резервуарів
     */
    public FuelDeliveryTablePanel(
            Screen.Navigator navigator,
            FuelOperationService service,
            SupplyContractService contractService,
            FuelTankService tankService
    ) {
        super(
                navigator,
                Screen.FUEL_DELIVERIES.getTitle(),
                List.of(
                        "ID",
                        "Номер накладної",
                        "Дата накладної",
                        "Дата надходження",
                        "Договір",
                        "Постачальник",
                        "Резервуар",
                        "Кількість",
                        "Загальна вартість"
                )
        );

        this.service = service;
        this.contractService = contractService;
        this.tankService = tankService;
        showUnit(7, delivery -> delivery.getTank().getFuel().getUnit().getLabel());
        showUnit(8, _ -> "грн");
    }

    /**
     * Завантажує надходження для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<FuelDelivery> loadEntities() {
        return service.findDeliveries();
    }

    /**
     * Перетворює надходження на рядок таблиці.
     * @param d запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(FuelDelivery d) {
        return new Object[]{
                d.getId(),
                d.getInvoiceNumber(),
                d.getInvoiceDate(),
                d.getReceivedAt(),
                d.getContract().getNumber(),
                d.getSupplier().getName(),
                d.getTank().getName(),
                d.getQuantity(),
                d.getTotalCost()
        };
    }

    /**
     * Відкриває діалог створення надходження палива.
     * @return {@code true}, якщо запис створено
     */
    @Override
    protected boolean openCreateDialog() {
        List<SupplyContract> contracts = contractService
                .findAll()
                .stream()
                .filter(c -> c.getSupplier().isActive())
                .toList();
        return new FuelDeliveryDialog(owner(), service, contracts, tankService.findActive(), null).showDialog();
    }

    /**
     * Відкриває діалог редагування надходження палива.
     * @param delivery запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(FuelDelivery delivery) {
        return new FuelDeliveryDialog(
                owner(),
                service,
                contractService.findAll(),
                tankService.findAll(),
                delivery
        ).showDialog();
    }

    /**
     * Видаляє надходження через сервіс.
     * @param delivery запис
     */
    @Override
    protected void deleteEntity(FuelDelivery delivery) {
        service.deleteDelivery(delivery.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування надходження палива:
     * договір підбирається за резервуаром і датою.
     */
    private static final class FuelDeliveryDialog extends EntityDialog<FuelDelivery> {

        private final FuelOperationService service;
        private final FuelDelivery existing;
        private final List<SupplyContract> allContracts;

        private final JComboBox<FuelTank> tankBox;
        private final JComboBox<SupplyContract> contractBox;

        private final JTextField invoiceField = new JTextField(18);
        private final JTextField invoiceDateField;
        private final JTextField receivedDateField;
        private final JTextField receivedTimeField = new JTextField(18);
        private final JTextField quantityField = new JTextField(18);
        private final JLabel totalLabel = new JLabel("—");

        /**
         * Готує форму надходження з вибором договору та резервуара.
         * @param owner батьківське вікно діалогу
         * @param service сервіс руху палива
         * @param contracts договори постачання для вибору
         * @param tanks резервуари для вибору
         * @param existing попередні дані для редагування або {@code null} для нового запису
         */
        public FuelDeliveryDialog(
                Window owner,
                FuelOperationService service,
                List<SupplyContract> contracts,
                List<FuelTank> tanks,
                FuelDelivery existing
        ) {
            super(
                    owner,
                    existing == null ? "Нове надходження палива" : "Редагування надходження палива",
                    new Dimension(560, 460),
                    existing != null
            );

            this.service = service;
            this.existing = existing;
            this.allContracts = contracts;

            tankBox = comboOf(tanks, FuelTank::getName);
            contractBox = comboOf(List.of(), c -> c.getNumber() + " — " + c.getSupplier().getName()
                    + " (" + String.format("%.2f", c.getPrice()) + " грн)");

            invoiceDateField = dateField(existing == null ? LocalDate.now() : existing.getInvoiceDate());
            receivedDateField = dateField(existing == null ? LocalDate.now() : existing.getReceivedAt().toLocalDate());

            if (existing != null) {
                invoiceField.setText(existing.getInvoiceNumber());
                receivedTimeField.setText(existing.getReceivedAt().toLocalTime().toString());
                quantityField.setText(String.valueOf(existing.getQuantity()));
                selectById(tankBox, FuelTank::getId, existing.getTank().getId());
            } else {
                receivedTimeField.setText("08:00");
            }

            reloadContracts(existing == null ? -1 : existing.getContract().getId());

            tankBox.addActionListener(_ -> {
                reloadContracts(-1);
                updateTotal();
            });
            contractBox.addActionListener(_ -> updateTotal());
            InputFilters.onTextChange(receivedDateField, () -> reloadContracts(selectedContractId()));
            InputFilters.onTextChange(quantityField, this::updateTotal);
            updateTotal();

            initDialog();
        }

        /**
         * Додає до форми поля надходження палива.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            invoiceField.setToolTipText("Номер накладної (до 10 символів) у форматі BILL-00001");
            contractBox.setToolTipText("Договори на паливо цього резервуара, що діють на дату надходження");
            totalLabel.setToolTipText("Кількість × ціна за договором. Ціна фіксується на момент надходження");

            InputFilters.format(invoiceField, InputValidator.FormatType.BILL_NUMBER);
            InputFilters.time(receivedTimeField);
            InputFilters.decimal(quantityField, 6, false);

            addRow(form, 0, "Номер накладної:", invoiceField);
            addRow(form, 1, "Дата накладної:", invoiceDateField);
            addRow(form, 2, "Дата надходження:", receivedDateField);
            addRow(form, 3, "Час надходження:", receivedTimeField);
            addRow(form, 4, "Резервуар:", tankBox);
            addRow(form, 5, "Договір:", contractBox);
            addRow(form, 6, "Кількість палива:", quantityField);
            addRow(form, 7, "Загальна вартість:", totalLabel);
        }

        /**
         * Повертає ключ обраного договору або 0.
         * @return ідентифікатор договору або {@code -1}, якщо вибір порожній
         */
        private int selectedContractId() {
            SupplyContract c = (SupplyContract) contractBox.getSelectedItem();
            return c == null ? -1 : c.getId();
        }

        /**
         * Перелічує договори на паливо обраного резервуара, що діють на дату надходження, і зберігає вибір.
         * @param keepId ідентифікатор договору, вибір якого слід зберегти
         */
        private void reloadContracts(int keepId) {
            FuelTank tank = (FuelTank) tankBox.getSelectedItem();
            LocalDate date;
            try {
                date = InputValidator.parseDate(receivedDateField.getText(), "Дата надходження");
            } catch (RuntimeException e) {
                date = null;
            }
            final LocalDate day = date;
            List<SupplyContract> filtered = allContracts.stream()
                    .filter(c -> tank != null && c.getFuel().getId() == tank.getFuel().getId())
                    .filter(c -> day == null || c.isValidOn(day))
                    .toList();
            contractBox.setModel(new DefaultComboBoxModel<>(new Vector<>(filtered)));
            if (keepId > 0) {
                selectById(contractBox, SupplyContract::getId, keepId);
            }
            updateTotal();
        }

        /**
         * Показує вартість надходження за обраним договором.
         */
        private void updateTotal() {
            SupplyContract contract = (SupplyContract) contractBox.getSelectedItem();
            if (contract == null) {
                totalLabel.setText("Наразі пусте поле)");
                return;
            }
            double price = existing != null && existing.getContract().getId() == contract.getId()
                    ? existing.getUnitPrice() : contract.getPrice();
            try {
                double quantity = InputValidator.parseDouble(quantityField.getText(), "Кількість палива");
                double total = Math.round(quantity * price * 100.0) / 100.0;
                totalLabel.setText(String.format("%.2f грн  (%.2f грн за одиницю)", total, price));
            } catch (RuntimeException e) {
                totalLabel.setText(String.format("— (ціна за договором: %.2f грн)", price));
            }
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected FuelDelivery readEntity() {
            String invoice = invoiceField.getText().trim();
            InputValidator.requireNotBlank(invoice, "Номер");
            InputValidator.requireBillNumber(invoice);

            LocalDate invoiceDate = InputValidator.parseDate(invoiceDateField.getText(), "Дата накладної");
            LocalDate receivedDate = InputValidator.parseDate(receivedDateField.getText(), "Дата надходження");
            LocalTime receivedTime = InputValidator.parseTime(receivedTimeField.getText(), "Час надходження");

            FuelTank tank = (FuelTank) tankBox.getSelectedItem();

            SupplyContract contract = (SupplyContract) contractBox.getSelectedItem();
            InputValidator.requireNotNull(tank, "Резервуар");
            InputValidator.requireNotNull(contract, "Договір постачання");

            double quantity = InputValidator.parsePositive(
                    quantityField.getText(),
                    "Кількість палива",
                    tank.getFuel().getUnit().getMaxDeliveryQuantity(),
                    tank.getFuel().getUnit().getLabel());

            return new FuelDelivery(
                    existing == null ? 0 : existing.getId(),
                    invoice,
                    invoiceDate,
                    LocalDateTime.of(receivedDate, receivedTime),
                    contract,
                    tank,
                    quantity,
                    contract.getPrice()
            );
        }

        /**
         * Зберігає надходження через сервіс: створює новий запис або оновлює наявний.
         * @param delivery запис
         */
        @Override
        protected void persist(FuelDelivery delivery) {
            persist(delivery, service::addDelivery, service::updateDelivery);
        }
    }
}