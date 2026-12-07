package ua.edu.sumdu.j2se.hr.json;

import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Вміст JSON-файлу експорту: підрозділи та працівники. Окремі записи (record) відділяють формат файлу
 * від класів моделі, тому службові поля моделі (назва підрозділу, ім'я керівника) у файл не потрапляють.
 *
 * @param format      ідентифікатор формату файлу
 * @param exportedAt  час експорту
 * @param departments підрозділи
 * @param employees   працівники
 */
public record HrSnapshot(String format, LocalDateTime exportedAt,
                         List<DepartmentJson> departments, List<EmployeeJson> employees) {

    /** Поточна версія формату файлу. */
    public static final String FORMAT = "hr-desktop/1";

    /** Підрозділ у файлі. */
    public record DepartmentJson(Integer deptno, String dname, String loc) {

        static DepartmentJson of(Department d) {
            return new DepartmentJson(d.getDeptno(), d.getDname(), d.getLoc());
        }

        Department toModel() {
            return new Department(deptno == null ? 0 : deptno, dname, loc);
        }
    }

    /** Працівник у файлі. */
    public record EmployeeJson(Integer empno, String ename, String job, Integer mgr, LocalDate hiredate,
                               BigDecimal sal, BigDecimal comm, Integer deptno) {

        static EmployeeJson of(Employee e) {
            return new EmployeeJson(e.getEmpno(), e.getEname(), e.getJob(), e.getMgr(), e.getHiredate(),
                    e.getSal(), e.getComm(), e.getDeptno());
        }

        Employee toModel() {
            return new Employee(empno == null ? 0 : empno, ename, job, mgr, hiredate, sal, comm, deptno);
        }
    }

    public HrSnapshot {
        departments = departments == null ? List.of() : List.copyOf(departments);
        employees = employees == null ? List.of() : List.copyOf(employees);
    }

    /**
     * Створює знімок з об'єктів моделі.
     *
     * @param departments підрозділи
     * @param employees   працівники
     * @param exportedAt  час експорту
     * @return знімок для запису у файл
     */
    public static HrSnapshot of(List<Department> departments, List<Employee> employees, LocalDateTime exportedAt) {
        List<DepartmentJson> d = new ArrayList<>();
        for (Department department : departments) {
            d.add(DepartmentJson.of(department));
        }
        List<EmployeeJson> e = new ArrayList<>();
        for (Employee employee : employees) {
            e.add(EmployeeJson.of(employee));
        }
        return new HrSnapshot(FORMAT, exportedAt, d, e);
    }

    /**
     * @return підрозділи як об'єкти моделі
     */
    public List<Department> departmentModels() {
        List<Department> result = new ArrayList<>();
        for (DepartmentJson d : departments) {
            result.add(d.toModel());
        }
        return result;
    }

    /**
     * @return працівники як об'єкти моделі
     */
    public List<Employee> employeeModels() {
        List<Employee> result = new ArrayList<>();
        for (EmployeeJson e : employees) {
            result.add(e.toModel());
        }
        return result;
    }
}
