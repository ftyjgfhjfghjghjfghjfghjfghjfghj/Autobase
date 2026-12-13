package org.course.project.models;

/**
 * Клас призначений для зберігання назви та банківських реквізитів постачальника палива.
 */
public class FuelSupplier extends Entity {

    private final String name;
    private final String edrpou;
    private final String iban;
    private final String phone;
    private final boolean active;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param name назва постачальника
     * @param edrpou код ЄДРПОУ
     * @param iban номер рахунку IBAN
     * @param phone контактний телефон
     * @param active ознака того, що постачальник діє
     */
    public FuelSupplier(int id, String name, String edrpou, String iban, String phone, boolean active) {
        super(id);
        this.name = name;
        this.edrpou = edrpou;
        this.iban = iban;
        this.phone = phone;
        this.active = active;
    }

    /**
     * Повертає назву постачальника.
     * @return назва постачальника
     */
    public String getName() {
        return name;
    }

    /**
     * Повертає код ЄДРПОУ.
     * @return код ЄДРПОУ
     */
    public String getEdrpou() {
        return edrpou;
    }

    /**
     * Повертає номер рахунку IBAN.
     * @return номер рахунку IBAN
     */
    public String getIban() {
        return iban;
    }

    /**
     * Повертає контактний телефон.
     * @return контактний телефон
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Повертає ознаку чинності статусу постачальника.
     * @return ознака чинності статусу постачальника
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Формує текст для відображення у списках.
     * @return назва постачальника
     */
    @Override
    public String toString() {
        return name;
    }
}