package org.course.project.db.dao;

import org.course.project.db.DatabaseManager;
import org.course.project.models.Route;
import org.course.project.util.InputValidator;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Клас призначений для доступу до довідника маршрутів (таблиця {@code route}).
 */
public class RouteDAO extends BaseDAO<Route> {

    
    static final String ROUTE_COLUMNS = "r.id AS r_id, r.number AS r_number, r.start_point AS r_start_point, "
            + "r.end_point AS r_end_point, r.route_length AS r_route_length, r.planned_trips AS r_planned_trips, "
            + "r.active AS r_active";

    private static final String SELECT =
            "SELECT id, number, start_point, end_point, route_length, planned_trips, active FROM route";

    private static final RowMapper<Route> MAPPER = rs -> new Route(
            rs.getInt("id"),
            rs.getString("number"),
            rs.getString("start_point"),
            rs.getString("end_point"),
            rs.getDouble("route_length"),
            rs.getInt("planned_trips"),
            readFlag(rs, "active")
    );

    /**
     * Створює DAO маршрутів.
     * @param database менеджер бази даних
     */
    public RouteDAO(DatabaseManager database) {
        super(database, new Source<>("route", SELECT, "id", "number", MAPPER));
    }

    /**
     * Читає маршрут з приєднаних колонок {@link #ROUTE_COLUMNS}.
     * @param rs результат запиту
     * @return маршрут
     * @throws SQLException якщо колонку не вдалося прочитати
     */
    static Route readRoute(ResultSet rs) throws SQLException {
        return new Route(
                rs.getInt("r_id"),
                rs.getString("r_number"),
                rs.getString("r_start_point"),
                rs.getString("r_end_point"),
                rs.getDouble("r_route_length"),
                rs.getInt("r_planned_trips"),
                readFlag(rs, "r_active")
        );
    }

    /**
     * Повертає SQL-запит для додавання запису.
     * @return параметризований запит INSERT
     */
    @Override
    protected String insertSql() {
        return "INSERT INTO route (number, start_point, end_point, route_length, planned_trips, active) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
    }

    /**
     * Повертає SQL-запит для оновлення запису за ідентифікатором.
     * @return параметризований запит UPDATE
     */
    @Override
    protected String updateSql() {
        return "UPDATE route SET number = ?, start_point = ?, end_point = ?, "
                + "route_length = ?, planned_trips = ?, active = ? WHERE id = ?";
    }

    /**
     * Готує значення полів запису в порядку параметрів SQL-запиту.
     * @param r запис {@code Route} для збереження
     * @return значення полів у порядку підставлення в запит
     */
    @Override
    protected Object[] columnValues(Route r) {
        return new Object[]{
                r.getNumber(),
                r.getStartPoint(),
                r.getEndPoint(),
                r.getLength(),
                r.getPlannedTrips(),
                toFlag(r.isActive())
        };
    }

    /**
     * Перевіряє унікальність номера маршруту без урахування регістру.
     * @param route маршрут для перевірки
     * @throws org.course.project.exceptions.BusinessRuleException якщо номер маршруту вже використовується
     */
    @Override
    protected void validate(Route route) {
        requireNoDuplicate(
                "Маршрут із таким номером вже існує.",
                route.getId(),
                r -> InputValidator.sameText(r.getNumber(), route.getNumber())
        );
    }
}