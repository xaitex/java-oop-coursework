package ua.edu.sumdu.j2se.hr.dao;

import ua.edu.sumdu.j2se.hr.db.Database;
import ua.edu.sumdu.j2se.hr.db.SqlErrors;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

/**
 * Реалізація {@link ImportDao}: INSERT ... ON CONFLICT DO UPDATE в одній транзакції.
 * Працівники записуються у два проходи: спочатку без керівника, потім встановлюється {@code mgr},
 * тому порядок працівників у файлі не важливий (керівник може йти після підлеглого).
 */
public class JdbcImportDao implements ImportDao {

    private static final String UPSERT_DEPT = "INSERT INTO dept (deptno, dname, loc) VALUES (?, ?, ?) "
            + "ON CONFLICT (deptno) DO UPDATE SET dname = EXCLUDED.dname, loc = EXCLUDED.loc "
            + "RETURNING (xmax = 0) AS inserted";
    private static final String UPSERT_EMP = "INSERT INTO emp (empno, ename, job, mgr, hiredate, sal, comm, deptno) "
            + "VALUES (?, ?, ?, NULL, ?, ?, ?, ?) ON CONFLICT (empno) DO UPDATE SET ename = EXCLUDED.ename, "
            + "job = EXCLUDED.job, mgr = NULL, hiredate = EXCLUDED.hiredate, sal = EXCLUDED.sal, "
            + "comm = EXCLUDED.comm, deptno = EXCLUDED.deptno RETURNING (xmax = 0) AS inserted";

    private final Database database;

    public JdbcImportDao(Database database) {
        this.database = database;
    }

    @Override
    public Result importAll(List<Department> departments, List<Employee> employees) {
        try (Connection c = database.getConnection()) {
            c.setAutoCommit(false);
            try {
                int[] dept = upsertDepartments(c, departments);
                int[] emp = upsertEmployees(c, employees);
                setManagers(c, employees);
                c.commit();
                return new Result(dept[0], dept[1], emp[0], emp[1]);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Імпорт відкочено, база не змінилась", e);
        }
    }

    private static int[] upsertDepartments(Connection c, List<Department> departments) throws SQLException {
        int[] counts = new int[2];
        try (PreparedStatement ps = c.prepareStatement(UPSERT_DEPT)) {
            for (Department d : departments) {
                ps.setInt(1, d.getDeptno());
                ps.setString(2, d.getDname());
                ps.setString(3, d.getLoc());
                count(ps, counts);
            }
        }
        return counts;
    }

    private static int[] upsertEmployees(Connection c, List<Employee> employees) throws SQLException {
        int[] counts = new int[2];
        try (PreparedStatement ps = c.prepareStatement(UPSERT_EMP)) {
            for (Employee e : employees) {
                ps.setInt(1, e.getEmpno());
                ps.setString(2, e.getEname());
                ps.setString(3, e.getJob());
                if (e.getHiredate() == null) {
                    ps.setNull(4, Types.DATE);
                } else {
                    ps.setDate(4, Date.valueOf(e.getHiredate()));
                }
                ps.setBigDecimal(5, e.getSal());
                ps.setBigDecimal(6, e.getComm());
                if (e.getDeptno() == null) {
                    ps.setNull(7, Types.NUMERIC);
                } else {
                    ps.setInt(7, e.getDeptno());
                }
                count(ps, counts);
            }
        }
        return counts;
    }

    private static void setManagers(Connection c, List<Employee> employees) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE emp SET mgr = ? WHERE empno = ?")) {
            for (Employee e : employees) {
                if (e.getMgr() != null) {
                    ps.setInt(1, e.getMgr());
                    ps.setInt(2, e.getEmpno());
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }

    /** Виконує upsert і збільшує лічильник доданих (counts[0]) або оновлених (counts[1]) записів. */
    private static void count(PreparedStatement ps, int[] counts) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            counts[rs.getBoolean("inserted") ? 0 : 1]++;
        }
    }
}
