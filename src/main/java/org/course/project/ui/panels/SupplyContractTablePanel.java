package org.course.project.ui.panels;

import org.course.project.models.FuelSupplier;
import org.course.project.models.FuelType;
import org.course.project.models.SupplyContract;
import org.course.project.services.CrudService;
import org.course.project.services.SupplyContractService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;

import javax.swing.*;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Клас призначений для відображення договорів на постачання палива: таблиця та керування записами; номер договору присвоюється автоматично.
 */
public class SupplyContractTablePanel extends EntityTablePanel<SupplyContract> {

    private final SupplyContractService service;
    private final CrudService<FuelSupplier> suppliers;
    private final CrudService<FuelType> fuels;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс договорів
     * @param suppliers сервіс постачальників
     * @param fuels сервіс видів палива
     */
    public SupplyContractTablePanel(
            Screen.Navigator navigator,
            SupplyContractService service,
            CrudService<FuelSupplier> suppliers,
            CrudService<FuelType> fuels
    ) {
        super(
                navigator,
                Screen.SUPPLY_CONTRACTS.getTitle(),
                List.of("ID", "Номер договору", "Постачальник", "Паливо", "Ціна", "Діє з", "Діє до")
        );
        this.service = service;
        this.suppliers = suppliers;
        this.fuels = fuels;
        showUnit(4, contract -> "грн/" + contract.getFuel().getUnit().getLabel());
    }

    /**
     * Завантажує договори для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<SupplyContract> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює договір на рядок таблиці.
     * @param c запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(SupplyContract c) {
        return new Object[]{
                c.getId(),
                c.getNumber(),
                c.getSupplier().getName(),
                c.getFuel().getName(),
                c.getPrice(),
                c.getValidFrom(),
                c.getValidTo()
        };
    }

    /**
     * Відкриває діалог створення договору.
     * @return {@code true}, якщо запис створено
     */
    @Override
    protected boolean openCreateDialog() {
        return new SupplyContractDialog(owner(), service, suppliers.findActive(), fuels.findAll(), null)
                .showDialog();
    }

    /**
     * Відкриває діалог редагування договору.
     * @param c запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(SupplyContract c) {
        return new SupplyContractDialog(owner(), service, suppliers.findAll(), fuels.findAll(), c).showDialog();
    }

    /**
     * Видаляє договір через сервіс.
     * @param c запис
     */
    @Override
    protected void deleteEntity(SupplyContract c) {
        service.delete(c.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування договору постачання.
     */
    private static final class SupplyContractDialog extends EntityDialog<SupplyContract> {

        private final SupplyContractService service;
        private final SupplyContract existing;
        private final JLabel numberLabel = new JLabel();
        private final JComboBox<FuelSupplier> supplierBox;
        private final JComboBox<FuelType> fuelBox;
        private final JTextField priceField = new JTextField(20);
        private final JTextField fromField;
        private final JTextField toField;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс договорів
         * @param suppliers постачальники для вибору
         * @param fuels види палива для вибору
         * @param existing договір для редагування або {@code null} для створення
         */
        public SupplyContractDialog(
                Window owner,
                SupplyContractService service,
                List<FuelSupplier> suppliers,
                List<FuelType> fuels,
                SupplyContract existing
        ) {
            super(
                    owner,
                    existing == null ? "Новий договір на постачання" : "Редагування договору на постачання",
                    new Dimension(500, 400), existing != null
            );
            this.service = service;
            this.existing = existing;

            supplierBox = comboOf(suppliers, FuelSupplier::getName);
            fuelBox = comboOf(fuels);

            fromField = dateField(existing == null ? LocalDate.now() : existing.getValidFrom());
            toField = dateField(existing == null ? null : existing.getValidTo());

            if (existing != null) {
                priceField.setText(String.valueOf(existing.getPrice()));
                selectById(supplierBox, FuelSupplier::getId, existing.getSupplier().getId());
                selectById(fuelBox, FuelType::getId, existing.getFuel().getId());
            }

            numberLabel.setText(existing == null ? "присвоюється автоматично (DOC-XXXX)" : existing.getNumber());

            initDialog();
        }

        /**
         * Додає до форми поля договору.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            numberLabel.setToolTipText("Номер формується автоматично з ключа запису у форматі DOC-0001");
            priceField.setToolTipText("Ціна за одиницю виміру палива, грн (до 1 000). "
                    + "Саме вона підставляється в надходження"
            );
            toField.setToolTipText("Дата завершення дії (обов'язково). Термін дії не може бути довшим за "
                    + Limits.CONTRACT_MAX_YEARS
                    + " років з дня створення запису"
            );

            InputFilters.decimal(priceField, 4, Limits.MAX_DECIMALS, false);

            addRow(form, 0, "Номер договору:", numberLabel);
            addRow(form, 1, "Постачальник:", supplierBox);
            addRow(form, 2, "Паливо:", fuelBox);
            addRow(form, 3, "Ціна, грн:", priceField);
            addRow(form, 4, "Діє з:", fromField);
            addRow(form, 5, "Діє до:", toField);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         */
        @Override
        protected SupplyContract readEntity() {
            FuelSupplier supplier = (FuelSupplier) supplierBox.getSelectedItem();

            FuelType fuel = (FuelType) fuelBox.getSelectedItem();
            InputValidator.requireNotNull(supplier, "Постачальник");
            InputValidator.requireNotNull(fuel, "Паливо");

            double price = InputValidator.parsePositive(priceField.getText(),
                    "Ціна", Limits.MAX_PRICE_UAH, "грн");

            LocalDate from = InputValidator.parseDate(fromField.getText(), "Діє з");
            LocalDate to = InputValidator.parseOptionalDate(toField.getText(), "Діє до");

            return new SupplyContract(
                    existing == null ? 0 : existing.getId(),
                    existing == null ? "" : existing.getNumber(),
                    supplier,
                    fuel,
                    price,
                    from,
                    to
            );
        }

        /**
         * Зберігає договір через сервіс: створює новий запис або оновлює наявний.
         * @param contract запис
         */
        @Override
        protected void persist(SupplyContract contract) {
            persist(contract, service::create, service::update);
        }
    }
}