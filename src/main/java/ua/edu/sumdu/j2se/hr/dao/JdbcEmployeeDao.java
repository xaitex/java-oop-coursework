package ua.edu.sumdu.j2se.hr.dao;

import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.db.Database;
import ua.edu.sumdu.j2se.hr.db.SqlErrors;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Реалізація {@link EmployeeDao} засобами JDBC. Усі запити з параметрами - через {@link PreparedStatement}.
 */
public class JdbcEmployeeDao implements EmployeeDao {

    /** Працівник разом з назвою підрозділу та ім'ям керівника. */
    private static final String SELECT = "SELECT e.empno, e.ename, e.job, e.mgr, e.hiredate, e.sal, e.comm, "
            + "e.deptno, d.dname, m.ename AS mgr_name FROM emp e "
            + "LEFT JOIN dept d ON d.deptno = e.deptno LEFT JOIN emp m ON m.empno = e.mgr ";

    private final Database database;

    public JdbcEmployeeDao(Database database) {
        this.database = database;
    }

    @Override
    public List<Employee> find(EmployeeFilter filter) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (!filter.jobFragment().isEmpty()) {
            sql.append("AND e.job ILIKE ? ESCAPE '\\' ");
            params.add("%" + escapeLike(filter.jobFragment()) + "%");
        }
        if (filter.deptno() != null) {
            sql.append("AND e.deptno = ? ");
            params.add(filter.deptno());
        }
        String direction = filter.hireDateSort() == EmployeeFilter.HireDateSort.NEWEST_FIRST ? "DESC" : "ASC";
        sql.append("ORDER BY e.hiredate ").append(direction).append(" NULLS LAST, e.empno");
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return list(ps);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Читання працівників", e);
        }
    }

    /**
     * Екранує символи шаблону LIKE, щоб «%» і «_» у запиті шукались як звичайні символи.
     *
     * @param text текст пошуку
     * @return текст з екранованими спецсимволами
     */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @Override
    public Optional<Employee> findById(int empno) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE e.empno = ?")) {
            ps.setInt(1, empno);
            List<Employee> found = list(ps);
            return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
        } catch (SQLException e) {
            throw SqlErrors.wrap("Пошук працівника", e);
        }
    }

    @Override
    public List<String> findJobs() {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT DISTINCT job FROM emp WHERE job IS NOT NULL ORDER BY job");
             ResultSet rs = ps.executeQuery()) {
            List<String> jobs = new ArrayList<>();
            while (rs.next()) {
                jobs.add(rs.getString(1));
            }
            return jobs;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Читання посад", e);
        }
    }

    @Override
    public int nextEmpno() {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COALESCE(MAX(empno), 0) + 1 FROM emp");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Визначення номера працівника", e);
        }
    }

    @Override
    public void insert(Employee employee) {
        String sql = "INSERT INTO emp (empno, ename, job, mgr, hiredate, sal, comm, deptno) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, employee.getEmpno());
            bindData(ps, employee, 2);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.wrap("Додавання працівника", e);
        }
    }

    @Override
    public boolean update(Employee employee) {
        String sql = "UPDATE emp SET ename = ?, job = ?, mgr = ?, hiredate = ?, sal = ?, comm = ?, deptno = ? "
                + "WHERE empno = ?";
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindData(ps, employee, 1);
            ps.setInt(8, employee.getEmpno());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Редагування працівника", e);
        }
    }

    /** Заповнює параметри ename, job, mgr, hiredate, sal, comm, deptno починаючи з позиції {@code from}. */
    private static void bindData(PreparedStatement ps, Employee e, int from) throws SQLException {
        ps.setString(from, e.getEname());
        ps.setString(from + 1, e.getJob());
        setInteger(ps, from + 2, e.getMgr());
        if (e.getHiredate() == null) {
            ps.setNull(from + 3, Types.DATE);
        } else {
            ps.setDate(from + 3, Date.valueOf(e.getHiredate()));
        }
        ps.setBigDecimal(from + 4, e.getSal());
        ps.setBigDecimal(from + 5, e.getComm());
        setInteger(ps, from + 6, e.getDeptno());
    }

    private static void setInteger(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.NUMERIC);
        } else {
            ps.setInt(index, value);
        }
    }

    @Override
    public int delete(int empno) {
        try (Connection c = database.getConnection()) {
            c.setAutoCommit(false);
            try {
                Integer managerOfDeleted;
                try (PreparedStatement ps = c.prepareStatement("SELECT mgr FROM emp WHERE empno = ? FOR UPDATE")) {
                    ps.setInt(1, empno);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new DataAccessException("Працівника з номером " + empno
                                    + " не знайдено (можливо, його вже видалено).");
                        }
                        managerOfDeleted = getInteger(rs, "mgr");
                    }
                }
                int reassigned;
                try (PreparedStatement ps = c.prepareStatement("UPDATE emp SET mgr = ? WHERE mgr = ?")) {
                    setInteger(ps, 1, managerOfDeleted);
                    ps.setInt(2, empno);
                    reassigned = ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM emp WHERE empno = ?")) {
                    ps.setInt(1, empno);
                    ps.executeUpdate();
                }
                c.commit();
                return reassigned;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Видалення працівника", e);
        }
    }

    @Override
    public int countSubordinates(int empno) {
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM emp WHERE mgr = ?")) {
            ps.setInt(1, empno);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Підрахунок підлеглих", e);
        }
    }

    @Override
    public List<Employee> findHiredOnOrBefore(LocalDate date, Integer deptno) {
        String sql = SELECT + "WHERE e.hiredate <= ? AND e.sal IS NOT NULL"
                + (deptno == null ? "" : " AND e.deptno = ?") + " ORDER BY e.hiredate, e.empno";
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            if (deptno != null) {
                ps.setInt(2, deptno);
            }
            return list(ps);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Пошук працівників за стажем", e);
        }
    }

    @Override
    public int raiseSalary(LocalDate date, Integer deptno, BigDecimal percent) {
        String sql = "UPDATE emp SET sal = ROUND(sal * (100 + ?) / 100, 2) WHERE hiredate <= ? AND sal IS NOT NULL"
                + (deptno == null ? "" : " AND deptno = ?");
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, percent);
            ps.setDate(2, Date.valueOf(date));
            if (deptno != null) {
                ps.setInt(3, deptno);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.wrap("Підвищення заробітної плати", e);
        }
    }

    @Override
    public List<Employee> findLongestTenure(int deptno) {
        String sql = SELECT + "WHERE e.deptno = ? AND e.hiredate = "
                + "(SELECT MIN(hiredate) FROM emp WHERE deptno = ?) ORDER BY e.empno";
        try (Connection c = database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, deptno);
            ps.setInt(2, deptno);
            return list(ps);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Пошук працівника з найбільшим стажем", e);
        }
    }

    private static List<Employee> list(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Employee> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        }
    }

    private static Employee map(ResultSet rs) throws SQLException {
        Date hiredate = rs.getDate("hiredate");
        Employee e = new Employee(rs.getInt("empno"), rs.getString("ename"), rs.getString("job"),
                getInteger(rs, "mgr"), hiredate == null ? null : hiredate.toLocalDate(),
                rs.getBigDecimal("sal"), rs.getBigDecimal("comm"), getInteger(rs, "deptno"));
        e.setDepartmentName(rs.getString("dname"));
        e.setManagerName(rs.getString("mgr_name"));
        return e;
    }

    private static Integer getInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
