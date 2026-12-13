package org.course.project.models;

import org.course.project.util.Rounding;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Клас призначений для обліку надходження палива до резервуара палива.
 * Зберігає ціну одиниці палива на момент надходження.
 */
public class FuelDelivery extends Entity {

    private final String invoiceNumber;
    private final LocalDate invoiceDate;
    private final LocalDateTime receivedAt;
    private SupplyContract contract;
    private final FuelTank tank;
    private final double quantity;
    private double unitPrice;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param invoiceNumber номер накладної
     * @param invoiceDate дата накладної
     * @param receivedAt дата й час отримання
     * @param contract договір постачання
     * @param tank резервуар палива
     * @param quantity отримана кількість
     * @param unitPrice ціна за одиницю на момент надходження
     */
    public FuelDelivery(
            int id,
            String invoiceNumber,
            LocalDate invoiceDate,
            LocalDateTime receivedAt,
            SupplyContract contract,
            FuelTank tank,
            double quantity,
            double unitPrice
    ) {
        super(id);
        this.invoiceNumber = invoiceNumber;
        this.invoiceDate = invoiceDate;
        this.receivedAt = receivedAt;
        this.contract = contract;
        this.tank = tank;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    /**
     * Повертає номер накладної.
     * @return номер накладної
     */
    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    /**
     * Повертає дату накладної.
     * @return дата накладної
     */
    public LocalDate getInvoiceDate() {
        return invoiceDate;
    }

    /**
     * Повертає дату й час отримання.
     * @return дата й час отримання
     */
    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    /**
     * Повертає договір на постачання.
     * @return договір на постачання
     */
    public SupplyContract getContract() {
        return contract;
    }

    /**
     * Повертає резервуар палива.
     * @return резервуар палива
     */
    public FuelTank getTank() {
        return tank;
    }

    /**
     * Повертає отриману кількість.
     * @return отримана кількість
     */
    public double getQuantity() {
        return quantity;
    }

    /**
     * Повертає ціну за одиницю відповідного палива на момент надходження.
     * @return ціна за одиницю відповідного палива на момент надходження
     */
    public double getUnitPrice() {
        return unitPrice;
    }

    /**
     * Повертає постачальника за договором.
     * @return постачальник за договором
     */
    public FuelSupplier getSupplier() {
        return contract.getSupplier();
    }

    /**
     * Прив'язує до надходження актуальний запис договору
     * та фіксує ціну за одиницю відповідного палива на момент надходження.
     * @param contract договір на постачання
     * @param unitPrice ціна за одиницю
     */
    public void bindContract(SupplyContract contract, double unitPrice) {
        this.contract = contract;
        this.unitPrice = unitPrice;
    }

    /**
     * Обчислює загальну вартість надходження.
     * @return кількість × ціна на момент надходження, округлена до двох знаків
     */
    public double getTotalCost() {
        return Rounding.round2(quantity * unitPrice);
    }
}