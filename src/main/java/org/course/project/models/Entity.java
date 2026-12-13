package org.course.project.models;

/**
 * Клас призначений для представлення базової сутності предметної області з ідентифікатором.
 */
public abstract class Entity {

    private int id;

    /**
     * Створює сутність із заданим ідентифікатором.
     * @param id ідентифікатор запису або 0, якщо запис ще не збережено
     */
    protected Entity(int id) {
        this.id = id;
    }

    /**
     * Повертає ідентифікатор сутності.
     * @return ідентифікатор запису
     */
    public final int getId() {
        return id;
    }

    /**
     * Встановлює ідентифікатор сутності.
     * @param id новий ідентифікатор запису
     */
    public final void setId(int id) {
        this.id = id;
    }
}