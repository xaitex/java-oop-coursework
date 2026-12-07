package ua.edu.sumdu.j2se.hr.dao;

import ua.edu.sumdu.j2se.hr.db.Database;
import ua.edu.sumdu.j2se.hr.db.SqlErrors;
import ua.edu.sumdu.j2se.hr.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Реалізація {@link DepartmentDao} засобами JDBC. Усі запити з параметрами - через {@link PreparedStatement}.
 */
public class JdbcDepartmentDao implements DepartmentDao {

    private static final String SELECT = "SELECT d.deptno, d.dname, d.loc, "
            + "(SELECT COUNT(*) FROM emp e WHERE e.deptno = d.deptno) AS emp_count FROM dept d ";

    private final Database database;

    public JdbcDepartmentDao(Database database) {
        this.database = database;
    }

    @Override
    public List<Department> findAll() {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "ORDER BY d.deptno");
             ResultSet rs = ps.executeQuery()) {
            List<Department> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Читання підрозділів", e);
        }
    }

    @Override
    public Optional<Department> findById(int deptno) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE d.deptno = ?")) {
            ps.setInt(1, deptno);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Пошук підрозділу", e);
        }
    }

    @Override
    public void insert(Department department) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO dept (deptno, dname, loc) VALUES (?, ?, ?)")) {
            ps.setInt(1, department.getDeptno());
            ps.setString(2, department.getDname());
            ps.setString(3, department.getLoc());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.wrap("Додавання підрозділу", e);
        }
    }

    @Override
    public boolean update(Department department) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE dept SET dname = ?, loc = ? WHERE deptno = ?")) {
            ps.setString(1, department.getDname());
            ps.setString(2, department.getLoc());
            ps.setInt(3, department.getDeptno());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Редагування підрозділу", e);
        }
    }

    @Override
    public boolean delete(int deptno) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM dept WHERE deptno = ?")) {
            ps.setInt(1, deptno);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Видалення підрозділу", e);
        }
    }

    @Override
    public int countEmployees(int deptno) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM emp WHERE deptno = ?")) {
            ps.setInt(1, deptno);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Підрахунок працівників підрозділу", e);
        }
    }

    private static Department map(ResultSet rs) throws SQLException {
        Department d = new Department(rs.getInt("deptno"), rs.getString("dname"), rs.getString("loc"));
        d.setEmployeeCount(rs.getInt("emp_count"));
        return d;
    }
}
