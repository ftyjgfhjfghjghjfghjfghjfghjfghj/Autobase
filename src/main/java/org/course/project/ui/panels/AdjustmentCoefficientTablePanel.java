package org.course.project.ui.panels;

import org.course.project.exceptions.ValidationException;
import org.course.project.models.AdjustmentCoefficient;
import org.course.project.services.CrudService;
import org.course.project.ui.InputFilters;
import org.course.project.ui.Screen;
import org.course.project.ui.dialogs.EntityDialog;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;
import org.course.project.util.Limits;

import javax.swing.*;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Клас призначений для відображення довідника коригуючих коефіцієнтів норми витрати палива:
 * таблиця та керування записами.
 */
public class AdjustmentCoefficientTablePanel extends EntityTablePanel<AdjustmentCoefficient> {

    private final CrudService<AdjustmentCoefficient> service;

    /**
     * Створює екран.
     * @param navigator навігація до головного меню
     * @param service сервіс коефіцієнтів
     */
    public AdjustmentCoefficientTablePanel(Screen.Navigator navigator, CrudService<AdjustmentCoefficient> service) {
        super(navigator, Screen.COEFFICIENTS.getTitle(), List.of("ID", "Назва", "Коригування", "Діє з", "Діє до"));
        this.service = service;
        showUnit(2, _ -> "%");
    }

    /**
     * Завантажує коефіцієнти для таблиці.
     * @return завантажені записи
     */
    @Override
    protected List<AdjustmentCoefficient> loadEntities() {
        return service.findAll();
    }

    /**
     * Перетворює коефіцієнт на рядок таблиці.
     * @param c запис
     * @return значення за стовпцями таблиці
     */
    @Override
    protected Object[] toRow(AdjustmentCoefficient c) {
        return new Object[]{c.getId(), c.getName(), c.getPercent(), c.getValidFrom(), c.getValidTo()};
    }

    /**
     * Відкриває діалог редагування коефіцієнта.
     * @param c запис
     * @return {@code true}, якщо запис змінено
     */
    @Override
    protected boolean openEditDialog(AdjustmentCoefficient c) {
        return new AdjustmentCoefficientDialog(owner(), service, c).showDialog();
    }

    /**
     * Видаляє коефіцієнт через сервіс.
     * @param c запис
     */
    @Override
    protected void deleteEntity(AdjustmentCoefficient c) {
        service.delete(c.getId());
    }

    /**
     * Клас призначений для показу діалогу створення й редагування коригувального коефіцієнта.
     */
    private static final class AdjustmentCoefficientDialog extends EntityDialog<AdjustmentCoefficient> {

        private static final double MAX_PERCENT = 100;
        private static final double MIN_PERCENT_EXCLUSIVE = -100;

        private final CrudService<AdjustmentCoefficient> service;
        private final AdjustmentCoefficient existing;
        private final JTextField nameField = new JTextField(20);
        private final JTextField percentField = new JTextField(20);
        private final JTextField fromField;
        private final JTextField toField;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         * @param service сервіс
         * @param existing запис для редагування або {@code null} для створення
         */
        public AdjustmentCoefficientDialog(
                Window owner,
                CrudService<AdjustmentCoefficient> service,
                AdjustmentCoefficient existing
        ) {
            super(
                    owner,
                    existing == null ? "Новий коефіцієнт" : "Редагування даних коефіцієнта",
                    new Dimension(480, 330),
                    existing != null
            );
            this.service = service;
            this.existing = existing;

            fromField = dateField(existing == null ? LocalDate.now() : existing.getValidFrom());
            toField = dateField(existing == null ? null : existing.getValidTo());

            if (existing != null) {
                nameField.setText(existing.getName());
                percentField.setText(String.valueOf(existing.getPercent()));
            }
            initDialog();
        }

        /**
         * Додає до форми поля коефіцієнта.
         * @param form панель форми
         */
        @Override
        protected void buildForm(JPanel form) {
            nameField.setToolTipText("Назва, наприклад: Зима, Кондиціонер (до 60 символів)");
            percentField.setToolTipText("Зміна норми, %: додатне значення — надбавка, "
                    + "від'ємне (наприклад, -5) — зниження. "
                    + "Від -100 (не включно) до 100, нуль не допускається"
            );
            toField.setToolTipText("Дата завершення дії (обов'язково). Термін дії не може бути довшим за "
                    + Limits.COEFFICIENT_MAX_YEARS
                    + " років з дня створення запису"
            );

            InputFilters.text(nameField, TextType.DESCRIPTION, 60);
            InputFilters.decimal(percentField, 3, Limits.MAX_DECIMALS, true);

            addRow(form, 0, "Назва:", nameField);
            addRow(form, 1, "Коригування норми, %:", percentField);
            addRow(form, 2, "Діє з:", fromField);
            addRow(form, 3, "Діє до:", toField);
        }

        /**
         * Зчитує й перевіряє значення полів форми.
         * @return запис із даними форми
         * @throws ValidationException якщо поля заповнено некоректно або відсоток коригування дорівнює нулю
         */
        @Override
        protected AdjustmentCoefficient readEntity() {

            String name = nameField.getText().trim();
            InputValidator.requireText(name, TextType.DESCRIPTION, 60, "Назва");

            double percent = InputValidator.parseDouble(percentField.getText(), "Коригування норми");

            if (percent == 0) {
                throw new ValidationException("Поле 'Коригування норми' не може дорівнювати 0.");
            }

            percent = InputValidator.parseInRange(
                    percentField.getText(),
                    "Коригування норми",
                    MIN_PERCENT_EXCLUSIVE + 0.01,
                    MAX_PERCENT,
                    "%"
            );

            LocalDate from = InputValidator.parseDate(fromField.getText(), "Діє з");
            LocalDate to = InputValidator.parseOptionalDate(toField.getText(), "Діє до");
            LocalDate createdAt = existing == null || existing.getCreatedAt() == null
                    ? LocalDate.now() : existing.getCreatedAt();

            InputValidator.requireValidityTerm(from, to, createdAt, Limits.COEFFICIENT_MAX_YEARS, "коефіцієнта");

            return new AdjustmentCoefficient(existing == null ? 0 : existing.getId(), name, percent, from, to);
        }

        /**
         * Зберігає коефіцієнт через сервіс: створює новий запис або оновлює наявний.
         * @param entity запис
         */
        @Override
        protected void persist(AdjustmentCoefficient entity) {
            persist(entity, service::create, service::update);
        }
    }
}