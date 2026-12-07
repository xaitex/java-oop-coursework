package ua.edu.sumdu.j2se.hr.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.edu.sumdu.j2se.hr.dao.ImportDao;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.json.HrSnapshot;
import ua.edu.sumdu.j2se.hr.json.JsonFiles;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;
import ua.edu.sumdu.j2se.hr.model.Tenure;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HrServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private InMemoryDaos db;
    private HrService service;

    @BeforeEach
    void setUp() {
        db = new InMemoryDaos();
        db.department(10, "ACCOUNTING", "NEW_YORK");
        db.department(20, "RESEARCH", "DALLAS");
        db.department(40, "OPERATIONS", "BOSTON");
        db.employee(7839, "KING", "PRESIDENT", null, LocalDate.of(2011, 11, 17), "5000.00", 10);
        db.employee(7566, "JONES", "MANAGER", 7839, LocalDate.of(2011, 4, 2), "2975.00", 20);
        db.employee(7902, "FORD", "ANALYST", 7566, LocalDate.of(2011, 12, 3), "3000.00", 20);
        db.employee(7369, "SMITH", "CLERK", 7902, LocalDate.of(2010, 12, 17), "800.00", 20);
        db.employee(7934, "MILLER", "CLERK", 7839, LocalDate.of(2017, 1, 23), "1300.00", 10);
        db.employee(7900, "JAMES", "CLERK", 7839, LocalDate.of(2017, 1, 23), "950.00", 10);
        Clock clock = Clock.fixed(TODAY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));
        service = new HrService(db.employeeDao, db.departmentDao, db.importDao, clock);
    }

    // ---------- Додавання, редагування, видалення ----------

    @Test
    void addsValidEmployee() {
        service.addEmployee(new Employee(8004, "PETRENKO", "CLERK", 7839, LocalDate.of(2020, 3, 1),
                new BigDecimal("1200"), null, 40));
        assertEquals("PETRENKO", db.employees.get(8004).getEname());
    }

    @Test
    void duplicateEmpnoIsRejected() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.addEmployee(
                new Employee(7839, "OTHER", "CLERK", null, TODAY, new BigDecimal("100"), null, 10)));
        assertEquals(List.of("Працівник з номером 7839 уже існує."), e.getErrors());
    }

    @Test
    void unknownManagerAndDepartmentAreRejected() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.addEmployee(
                new Employee(8005, "NEW", "CLERK", 1111, TODAY, new BigDecimal("100"), null, 77)));
        assertEquals(List.of("Керівника з номером 1111 не знайдено.", "Підрозділ з номером 77 не знайдено."),
                e.getErrors());
        assertNull(db.employees.get(8005));
    }

    @Test
    void managerCycleIsRejected() {
        Employee king = db.employeeDao.findById(7839).orElseThrow();
        king.setMgr(7369);
        ValidationException e = assertThrows(ValidationException.class, () -> service.updateEmployee(king));
        assertTrue(e.getMessage().contains("цикл підпорядкування"), e.getMessage());
        assertNull(db.employees.get(7839).getMgr());
    }

    @Test
    void updateChangesData() {
        Employee smith = db.employeeDao.findById(7369).orElseThrow();
        smith.setJob("ANALYST");
        smith.setSal(new BigDecimal("1500"));
        service.updateEmployee(smith);
        assertEquals("ANALYST", db.employees.get(7369).getJob());
    }

    @Test
    void updateOfDeletedEmployeeFails() {
        Employee ghost = new Employee(9000, "GHOST", "CLERK", null, TODAY, new BigDecimal("1"), null, 10);
        assertThrows(DataAccessException.class, () -> service.updateEmployee(ghost));
    }

    @Test
    void deletingManagerMovesSubordinatesUp() {
        assertEquals(1, service.deleteEmployee(7902));
        assertEquals(7566, db.employees.get(7369).getMgr());
    }

    @Test
    void departmentWithEmployeesCannotBeDeleted() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.deleteDepartment(20));
        assertTrue(e.getMessage().startsWith("У підрозділі 20 є працівники (3)"), e.getMessage());
        service.deleteDepartment(40);
        assertTrue(db.departments.get(40) == null);
    }

    @Test
    void duplicateDepartmentIsRejected() {
        assertThrows(ValidationException.class, () -> service.addDepartment(new Department(10, "X", null)));
        service.addDepartment(new Department(50, "IT", "SUMY"));
        assertEquals("IT", db.departments.get(50).getDname());
    }

    // ---------- Пошук, фільтр, сортування ----------

    @Test
    void searchFilterAndSortTogether() {
        List<Employee> found = service.findEmployees(
                new EmployeeFilter("cle", 10, EmployeeFilter.HireDateSort.NEWEST_FIRST));
        assertEquals(List.of(7900, 7934), found.stream().map(Employee::getEmpno).toList());
        List<Employee> oldest = service.findEmployees(
                new EmployeeFilter(null, null, EmployeeFilter.HireDateSort.OLDEST_FIRST));
        assertEquals(7369, oldest.get(0).getEmpno());
    }

    // ---------- Підвищення заробітної плати ----------

    @Test
    void raiseRoundsHalfUpToCents() {
        assertEquals(new BigDecimal("880.00"), HrService.raised(new BigDecimal("800"), new BigDecimal("10")));
        assertEquals(new BigDecimal("1291.25"), HrService.raised(new BigDecimal("1250"), new BigDecimal("3.3")));
        assertEquals(new BigDecimal("338.33"), HrService.raised(new BigDecimal("333.33"), new BigDecimal("1.5")));
    }

    @Test
    void previewSelectsByFullYears() {
        HrService.RaisePreview p = service.previewRaise(15, null, new BigDecimal("10"));
        assertEquals(LocalDate.of(2011, 12, 7), p.hiredOnOrBefore());
        assertEquals(List.of(7369, 7566, 7839, 7902),
                p.lines().stream().map(l -> l.employee().getEmpno()).toList());
        assertEquals(new BigDecimal("1177.50"), p.totalIncrease());
        assertEquals(new BigDecimal("800.00"), db.employees.get(7369).getSal(), "перегляд не змінює дані");
    }

    @Test
    void previewCanBeLimitedToDepartment() {
        HrService.RaisePreview p = service.previewRaise(15, 10, new BigDecimal("10"));
        assertEquals(1, p.lines().size());
        assertEquals(new Tenure(15, 0, 20), p.lines().get(0).tenure());
    }

    @Test
    void applyRaiseUpdatesSalaries() {
        HrService.RaisePreview p = service.previewRaise(15, 20, new BigDecimal("5"));
        assertEquals(3, service.applyRaise(p));
        assertEquals(0, new BigDecimal("840.00").compareTo(db.employees.get(7369).getSal()));
        assertEquals(0, new BigDecimal("1300.00").compareTo(db.employees.get(7934).getSal()));
    }

    @Test
    void wrongRaiseParametersAreRejected() {
        assertThrows(ValidationException.class, () -> service.previewRaise(-1, null, BigDecimal.TEN));
        assertThrows(ValidationException.class, () -> service.previewRaise(71, null, BigDecimal.TEN));
        assertThrows(ValidationException.class, () -> service.previewRaise(5, null, BigDecimal.ZERO));
        assertThrows(ValidationException.class, () -> service.previewRaise(5, null, new BigDecimal("100.01")));
        assertThrows(ValidationException.class, () -> service.previewRaise(5, null, new BigDecimal("1.234")));
        assertThrows(ValidationException.class, () -> service.previewRaise(5, null, null));
    }

    @Test
    void raiseOverColumnLimitIsRejected() {
        db.employees.get(7839).setSal(new BigDecimal("99000"));
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.previewRaise(10, null, new BigDecimal("2")));
        assertTrue(e.getMessage().startsWith("KING: нова заробітна плата 100980.00"), e.getMessage());
    }

    // ---------- Найбільший стаж ----------

    @Test
    void longestTenureInDepartment() {
        List<HrService.TenureInfo> found = service.longestTenure(20);
        assertEquals(1, found.size());
        assertEquals("SMITH", found.get(0).employee().getEname());
        assertEquals(new Tenure(15, 11, 20), found.get(0).tenure());
    }

    @Test
    void longestTenureReturnsEveryoneWithSameDate() {
        db.employees.remove(7839);
        assertEquals(2, service.longestTenure(10).size());
    }

    @Test
    void longestTenureOfEmptyDepartmentIsEmpty() {
        assertTrue(service.longestTenure(40).isEmpty());
    }

    // ---------- Експорт та імпорт ----------

    @Test
    void exportThenImportPassesSameRecords(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("export.json");
        HrSnapshot written = service.exportJson(file);
        assertEquals(3, written.departments().size());
        assertEquals(6, written.employees().size());
        assertEquals(LocalDateTime.of(2026, 12, 7, 12, 0), written.exportedAt());

        ImportDao.Result result = service.importJson(file);
        assertEquals(new ImportDao.Result(3, 0, 6, 0), result);
        assertEquals(db.departmentDao.findAll(), db.imported.get(0));
    }

    @Test
    void importWithBadRecordsChangesNothing(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("bad.json");
        Files.writeString(file, """
                {
                  "format": "hr-desktop/1",
                  "departments": [ {"deptno": 50, "dname": "IT"}, {"deptno": 50, "dname": "IT"} ],
                  "employees": [ {"empno": 8100, "ename": "", "job": "CLERK", "mgr": 9999,
                                  "hiredate": "2030-01-01", "sal": 100, "deptno": 60} ]
                }
                """);
        ValidationException e = assertThrows(ValidationException.class, () -> service.importJson(file));
        assertEquals(List.of(
                "Підрозділ №2 (50): номер повторюється у файлі.",
                "Підрозділ №2 (50): назва повторюється у файлі.",
                "Працівник №1 (8100): Ім'я працівника не заповнено.",
                "Працівник №1 (8100): Дата прийняття на роботу не може бути в майбутньому.",
                "Працівник №1 (8100): підрозділу 60 немає ні у файлі, ні в базі.",
                "Працівник №1 (8100): керівника 9999 немає ні у файлі, ні в базі."), e.getErrors());
        assertTrue(db.imported.isEmpty());
    }

    @Test
    void importMayReferToRecordsAlreadyInDatabase(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("new.json");
        Files.writeString(file, """
                {"format": "hr-desktop/1",
                 "employees": [ {"empno": 8200, "ename": "BONDAR", "job": "CLERK", "mgr": 7839,
                                 "hiredate": "2024-05-02", "sal": 900.5, "deptno": 40} ]}
                """);
        assertEquals(new ImportDao.Result(0, 0, 1, 0), service.importJson(file));
    }

    @Test
    void emptyImportIsRejected() {
        assertEquals(List.of("У файлі немає ні підрозділів, ні працівників."),
                service.checkImport(List.of(), List.of()));
    }

    @Test
    void importStopsAfterThirtyErrors() {
        List<Employee> many = new java.util.ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            many.add(new Employee(8000 + i, null, "CLERK", null, TODAY, new BigDecimal("1"), null, null));
        }
        List<String> errors = service.checkImport(List.of(), many);
        assertEquals(31, errors.size());
        assertEquals("... перевірку зупинено після 30 помилок.", errors.get(30));
    }

    @Test
    void jsonRoundTripOfServiceData() {
        HrSnapshot s = HrSnapshot.of(service.findDepartments(), service.findEmployees(EmployeeFilter.all()),
                LocalDateTime.of(2026, 12, 7, 9, 0));
        assertEquals(s, JsonFiles.fromJson(JsonFiles.toJson(s)));
    }
}
