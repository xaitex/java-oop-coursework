package ua.edu.sumdu.j2se.hr.dao;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.db.Database;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Інтеграційні тести JDBC-класів на окремій тестовій базі PostgreSQL. Перед кожним тестом база
 * заново створюється скриптом {@code db/pg_init_script.sql}.
 * <p>
 * Запуск: задати змінні середовища HR_TEST_DB_URL, HR_TEST_DB_USER, HR_TEST_DB_PASSWORD
 * (наприклад, jdbc:postgresql://localhost:5432/kursova_test). Без них тести пропускаються.
 */
class JdbcDaoIntegrationTest {

    private static Database database;
    private JdbcEmployeeDao employees;
    private JdbcDepartmentDao departments;
    private JdbcImportDao importDao;

    @BeforeAll
    static void connect() {
        String url = System.getenv("HR_TEST_DB_URL");
        assumeTrue(url != null && !url.isBlank(), "HR_TEST_DB_URL не задано - інтеграційні тести пропущено");
        database = new Database(url, System.getenv("HR_TEST_DB_USER"), System.getenv("HR_TEST_DB_PASSWORD"));
    }

    @BeforeEach
    void recreateTables() throws Exception {
        String script = Files.readString(Path.of("db", "pg_init_script.sql"), StandardCharsets.UTF_8);
        try (Connection c = database.getConnection(); Statement st = c.createStatement()) {
            for (String sql : script.split(";")) {
                String clean = sql.replaceAll("(?m)--[^'\\n]*$", "").trim();
                if (!clean.isEmpty() && !clean.equalsIgnoreCase("commit")) {
                    st.execute(clean);
                }
            }
        }
        employees = new JdbcEmployeeDao(database);
        departments = new JdbcDepartmentDao(database);
        importDao = new JdbcImportDao(database);
    }

    @Test
    void scriptDataIsLoaded() {
        assertEquals(18, employees.find(EmployeeFilter.all()).size());
        assertEquals(7, departments.findAll().size());
    }

    @Test
    void searchByJobIsCaseInsensitiveAndEscapesWildcards() {
        List<Employee> managers = employees.find(new EmployeeFilter("manag", null,
                EmployeeFilter.HireDateSort.OLDEST_FIRST));
        assertEquals(3, managers.size());
        assertTrue(managers.stream().allMatch(e -> e.getJob().equals("MANAGER")));
        assertTrue(employees.find(new EmployeeFilter("%", null, EmployeeFilter.HireDateSort.OLDEST_FIRST))
                .isEmpty());
    }

    @Test
    void filterAndSortByHireDate() {
        List<Employee> sales = employees.find(new EmployeeFilter(null, 30,
                EmployeeFilter.HireDateSort.NEWEST_FIRST));
        assertEquals(6, sales.size());
        for (int i = 1; i < sales.size(); i++) {
            assertFalse(sales.get(i).getHiredate().isAfter(sales.get(i - 1).getHiredate()));
        }
        assertEquals("SALES", sales.get(0).getDepartmentName());
    }

    @Test
    void insertUpdateDelete() {
        Employee e = new Employee(8100, "BONDAR", "CLERK", 7839, LocalDate.of(2024, 5, 2),
                new BigDecimal("900.50"), null, 40);
        employees.insert(e);
        assertEquals("BONDAR", employees.findById(8100).orElseThrow().getEname());
        e.setJob("ANALYST");
        assertTrue(employees.update(e));
        assertEquals("ANALYST", employees.findById(8100).orElseThrow().getJob());
        assertEquals(0, employees.delete(8100));
        assertTrue(employees.findById(8100).isEmpty());
    }

    @Test
    void deletingManagerKeepsSubordinates() {
        int before = employees.find(EmployeeFilter.all()).size();
        int moved = employees.countSubordinates(7698);
        assertEquals(moved, employees.delete(7698));
        assertEquals(before - 1, employees.find(EmployeeFilter.all()).size());
        assertEquals(7839, employees.findById(7499).orElseThrow().getMgr());
    }

    @Test
    void duplicateKeyGivesReadableMessage() {
        DataAccessException e = assertThrows(DataAccessException.class,
                () -> departments.insert(new Department(10, "OTHER", null)));
        assertTrue(e.getMessage().contains("уже існує"), e.getMessage());
    }

    @Test
    void raiseSalaryUpdatesOnlySelectedRows() {
        LocalDate date = LocalDate.of(2011, 3, 1);
        List<Employee> selected = employees.findHiredOnOrBefore(date, null);
        int updated = employees.raiseSalary(date, null, new BigDecimal("10"));
        assertEquals(selected.size(), updated);
        Employee smith = employees.findById(7369).orElseThrow();
        assertEquals(0, new BigDecimal("880.00").compareTo(smith.getSal()));
        Employee adams = employees.findById(7876).orElseThrow();
        assertEquals(0, new BigDecimal("1100.00").compareTo(adams.getSal()));
    }

    @Test
    void longestTenure() {
        List<Employee> found = employees.findLongestTenure(20);
        assertEquals(1, found.size());
        assertEquals(7369, found.get(0).getEmpno());
        assertTrue(employees.findLongestTenure(40).isEmpty());
    }

    @Test
    void importInsertsAndUpdatesInOneTransaction() {
        ImportDao.Result r = importDao.importAll(
                List.of(new Department(70, "IT", "SUMY"), new Department(10, "ACCOUNTING", "KYIV")),
                List.of(new Employee(8101, "MELNYK", "CLERK", 8102, LocalDate.of(2023, 1, 9),
                                new BigDecimal("1000"), null, 70),
                        new Employee(8102, "SHEVCHUK", "MANAGER", null, LocalDate.of(2022, 2, 1),
                                new BigDecimal("2000"), null, 70)));
        assertEquals(new ImportDao.Result(1, 1, 2, 0), r);
        assertEquals("KYIV", departments.findById(10).orElseThrow().getLoc());
        assertEquals(8102, employees.findById(8101).orElseThrow().getMgr());
    }

    @Test
    void failedImportIsRolledBack() {
        assertThrows(DataAccessException.class, () -> importDao.importAll(
                List.of(new Department(70, "IT", "SUMY")),
                List.of(new Employee(8101, "MELNYK", "CLERK", null, LocalDate.of(2023, 1, 9),
                        new BigDecimal("1000"), null, 99))));
        assertTrue(departments.findById(70).isEmpty());
        assertTrue(employees.findById(8101).isEmpty());
    }
}
