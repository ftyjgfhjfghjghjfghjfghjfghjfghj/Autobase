package org.course.project.models;

/**
 * Клас призначений для опису маршруту з початковим і кінцевим пунктами, довжиною та плановою кількістю рейсів.
 */
public class Route extends Entity {

    private final String number;
    private final String startPoint;
    private final String endPoint;
    private final double length;
    private final int plannedTrips;
    private final boolean active;

    /**
     * Створює об'єкт із повним набором значень.
     * @param id ідентифікатор запису
     * @param number номер маршруту
     * @param startPoint початковий пункт
     * @param endPoint кінцевий пункт
     * @param length довжина маршруту, км
     * @param plannedTrips планова кількість рейсів
     * @param active ознака того, що маршрут діє
     */
    public Route(
            int id,
            String number,
            String startPoint,
            String endPoint,
            double length,
            int plannedTrips,
            boolean active
    ) {
        super(id);
        this.number = number;
        this.startPoint = startPoint;
        this.endPoint = endPoint;
        this.length = length;
        this.plannedTrips = plannedTrips;
        this.active = active;
    }

    /**
     * Повертає номер маршруту.
     * @return номер маршруту
     */
    public String getNumber() {
        return number;
    }

    /**
     * Повертає початковий пункт.
     * @return початковий пункт
     */
    public String getStartPoint() {
        return startPoint;
    }

    /**
     * Повертає кінцевий пункт.
     * @return кінцевий пункт
     */
    public String getEndPoint() {
        return endPoint;
    }

    /**
     * Повертає довжину маршруту, км.
     * @return довжина маршруту, км
     */
    public double getLength() {
        return length;
    }

    /**
     * Повертає планову кількість рейсів.
     * @return планова кількість рейсів
     */
    public int getPlannedTrips() {
        return plannedTrips;
    }

    /**
     * Повертає ознаку чинності маршруту.
     * @return ознака чинності маршруту
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Формує текст для відображення у списках.
     * @return номер маршруту та його кінцеві пункти
     */
    @Override
    public String toString() {
        return number + ": " + startPoint + " - " + endPoint;
    }
}