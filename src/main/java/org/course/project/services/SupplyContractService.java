package org.course.project.services;

import org.course.project.db.dao.SupplyContractDAO;
import org.course.project.exceptions.BusinessRuleException;
import org.course.project.models.SupplyContract;
import org.course.project.util.InputValidator;
import org.course.project.util.Limits;

import java.time.LocalDate;
import java.util.List;

/**
 * Клас призначений для керування договорами постачання та перевірки ціни й періодів дії договорів.
 */
public class SupplyContractService {

    private final SupplyContractDAO dao;

    /**
     * Створює сервіс договорів.
     * @param dao DAO договорів
     */
    public SupplyContractService(SupplyContractDAO dao) {
        this.dao = dao;
    }

    /**
     * Повертає всі договори, за спаданням від найновіших.
     * @return усі договори, за спаданням від найновіших
     */
    public List<SupplyContract> findAll() {
        return dao.findAll();
    }

    /**
     * Створює договір; день створення встановлюється поточним, номер присвоює шар даних.
     * @param contract новий договір
     * @throws BusinessRuleException якщо договір порушує бізнес-правила
     */
    public void create(SupplyContract contract) {
        contract.setCreatedAt(LocalDate.now());
        validate(contract);
        try {
            dao.insert(contract);
        } catch (RuntimeException e) {
            contract.setId(0);
            throw e;
        }
    }

    /**
     * Змінює договір. Номер і день створення не змінюються;
     * якщо за договором є надходження, не можна змінити постачальника чи паливо або звузити період так,
     * щоб надходження опинилися поза ним.
     * @param contract змінений договір
     * @throws BusinessRuleException якщо договір порушує бізнес-правила
     */
    public void update(SupplyContract contract) {
        SupplyContract old = dao.findById(contract.getId())
                .orElseThrow(() -> new BusinessRuleException("Договір не знайдено."));

        contract.setCreatedAt(old.getCreatedAt() == null ? LocalDate.now() : old.getCreatedAt());
        contract.setNumber(old.getNumber());

        validate(contract);

        if (dao.hasDeliveries(old.getId())) {
            boolean identityChanged = old.getSupplier().getId() != contract.getSupplier().getId()
                    || old.getFuel().getId() != contract.getFuel().getId();

            if (identityChanged) {
                throw new BusinessRuleException(
                        "Не можна змінити постачальника або паливо договору, за яким уже є надходження."
                );
            }

            if (dao.hasDeliveriesOutside(old.getId(), contract.getValidFrom(), contract.getValidTo())) {
                throw new BusinessRuleException(
                        "Є надходження за цим договором із датами поза новим періодом його дії."
                );
            }
        }
        dao.update(contract);
    }

    /**
     * Видаляє договір, за яким немає надходжень.
     * @param id ідентифікатор договору
     * @throws BusinessRuleException якщо за договором є надходження
     */
    public void delete(int id) {
        if (dao.hasDeliveries(id)) {
            throw new BusinessRuleException("За договором є надходження палива — видалити його не можна.");
        }
        dao.delete(id);
    }

    /**
     * Перевіряє обов'язкові поля, ціну, період дії й відсутність перетину з іншим договором.
     * @param c договір для перевірки
     * @throws org.course.project.exceptions.ValidationException
     * якщо реквізити, дати або ціна не відповідають обмеженням
     * @throws BusinessRuleException якщо період перетинається
     * з періодом іншого договору цього постачальника для того самого виду палива
     */
    private void validate(SupplyContract c) {
        InputValidator.requireNotNull(c.getSupplier(), "Постачальник");
        InputValidator.requireNotNull(c.getFuel(), "Паливо");
        InputValidator.requireNotNull(c.getValidFrom(), "Діє з");
        InputValidator.requirePositive(c.getPrice(), "Ціна");
        InputValidator.requireAtMost(c.getPrice(), Limits.MAX_PRICE_UAH, "Ціна", "грн");

        LocalDate to = c.getValidTo();
        InputValidator.requireValidityTerm(
                c.getValidFrom(),
                to,
                c.getCreatedAt(),
                Limits.CONTRACT_MAX_YEARS,
                "договору"
        );

        if (dao.existsOverlapping(c.getSupplier().getId(), c.getFuel().getId(), c.getValidFrom(), to, c.getId())) {
            throw new BusinessRuleException(String.format(
                    "У постачальника «%s» на паливо «%s» уже є договір, що діє в цей період.",
                    c.getSupplier().getName(),
                    c.getFuel().getName()
            ));
        }
    }
}
