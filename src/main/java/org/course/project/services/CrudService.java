package org.course.project.services;

import org.course.project.db.dao.BaseDAO;
import org.course.project.models.Entity;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Клас призначений для читання, додавання, зміни та видалення записів.
 * Використовує відповідний DAO та перевірку даних перед збереженням.
 * @param <T> тип сутності
 */
public class CrudService<T extends Entity> {

    private final BaseDAO<T> dao;
    private final Consumer<T> validator;
    private final Supplier<List<T>> activeLoader;

    /**
     * Створює сервіс.
     * @param dao DAO сутності
     * @param validator перевірка сутності перед створенням і зміною (показує виняток, якщо дані некоректні)
     * @param activeLoader завантаження лише чинних записів (або {@code null}, якщо в сутності немає ознаки діє)
     */
    public CrudService(BaseDAO<T> dao, Consumer<T> validator, Supplier<List<T>> activeLoader) {
        this.dao = dao;
        this.validator = validator;
        this.activeLoader = activeLoader;
    }

    /**
     * Створює сервіс без додаткових перевірок і без ознаки «діє».
     * @param <E> тип сутності
     * @param dao DAO сутності
     * @return сервіс, що напряму делегує DAO
     */
    public static <E extends Entity> CrudService<E> of(BaseDAO<E> dao) {
        return new CrudService<>(dao, _ -> { }, null);
    }

    /**
     * Повертає всі записи в порядку за замовчуванням.
     * @return усі записи в порядку за замовчуванням
     */
    public List<T> findAll() {
        return dao.findAll();
    }

    /**
     * Повертає лише чинні записи.
     * @return лише чинні записи
     * @throws UnsupportedOperationException якщо для сутності не задано ознаку «діє»
     */
    public List<T> findActive() {
        if (activeLoader == null) {
            throw new UnsupportedOperationException("Для цієї сутності немає ознаки «діє».");
        }
        return activeLoader.get();
    }

    /**
     * Перевіряє та створює запис.
     * @param entity новий запис
     */
    public void create(T entity) {
        validator.accept(entity);
        dao.insert(entity);
    }

    /**
     * Перевіряє та оновлює запис.
     * @param entity змінений запис
     */
    public void update(T entity) {
        validator.accept(entity);
        dao.update(entity);
    }

    /**
     * Видаляє запис.
     * @param id ідентифікатор запису
     */
    public void delete(int id) {
        dao.delete(id);
    }
}