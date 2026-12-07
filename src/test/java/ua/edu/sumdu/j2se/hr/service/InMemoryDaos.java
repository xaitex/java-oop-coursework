package ua.edu.sumdu.j2se.hr.service;

import ua.edu.sumdu.j2se.hr.dao.DepartmentDao;
import ua.edu.sumdu.j2se.hr.dao.EmployeeDao;
import ua.edu.sumdu.j2se.hr.dao.ImportDao;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Реалізації DAO в пам'яті для тестів сервісу без бази даних.
 */
final class InMemoryDaos {

    final Map<Integer, Department> departments = new TreeMap<>();
    final Map<Integer, Employee> employees = new TreeMap<>();
    final List<List<?>> imported = new ArrayList<>();

    final EmployeeDao employeeDao = new EmployeeDao() {
        @Override
        public List<Employee> find(EmployeeFilter filter) {
            List<Employee> result = new ArrayList<>();
            for (Employee e : employees.values()) {
                boolean jobOk = filter.jobFragment() == null
                        || e.getJob().toUpperCase().contains(filter.jobFragment().toUpperCase());
                boolean deptOk = filter.deptno() == null || filter.deptno().equals(e.getDeptno());
                if (jobOk && deptOk) {
                    result.add(e.copy());
                }
            }
            Comparator<Employee> byDate = Comparator.comparing(Employee::getHiredate);
            if (filter.hireDateSort() == EmployeeFilter.HireDateSort.NEWEST_FIRST) {
                byDate = byDate.reversed();
            }
            result.sort(byDate.thenComparing(Employee::getEmpno));
            return result;
        }

        @Override
        public Optional<Employee> findById(int empno) {
            Employee e = employees.get(empno);
            return e == null ? Optional.empty() : Optional.of(e.copy());
        }

        @Override
        public List<String> findJobs() {
            TreeSet<String> jobs = new TreeSet<>();
            for (Employee e : employees.values()) {
                jobs.add(e.getJob());
            }
            return new ArrayList<>(jobs);
        }

        @Override
        public int nextEmpno() {
            return employees.isEmpty() ? 1 : ((TreeMap<Integer, Employee>) employees).lastKey() + 1;
        }

        @Override
        public void insert(Employee employee) {
            employees.put(employee.getEmpno(), employee.copy());
        }

        @Override
        public boolean update(Employee employee) {
            if (!employees.containsKey(employee.getEmpno())) {
                return false;
            }
            employees.put(employee.getEmpno(), employee.copy());
            return true;
        }

        @Override
        public int delete(int empno) {
            Employee removed = employees.remove(empno);
            if (removed == null) {
                throw new DataAccessException("Працівника " + empno + " не знайдено.");
            }
            int moved = 0;
            for (Employee e : employees.values()) {
                if (Objects.equals(e.getMgr(), empno)) {
                    e.setMgr(removed.getMgr());
                    moved++;
                }
            }
            return moved;
        }

        @Override
        public int countSubordinates(int empno) {
            int count = 0;
            for (Employee e : employees.values()) {
                if (Objects.equals(e.getMgr(), empno)) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public List<Employee> findHiredOnOrBefore(LocalDate date, Integer deptno) {
            List<Employee> result = new ArrayList<>();
            for (Employee e : employees.values()) {
                if (e.getSal() != null && e.getHiredate() != null && !e.getHiredate().isAfter(date)
                        && (deptno == null || deptno.equals(e.getDeptno()))) {
                    result.add(e.copy());
                }
            }
            result.sort(Comparator.comparing(Employee::getHiredate).thenComparing(Employee::getEmpno));
            return result;
        }

        @Override
        public int raiseSalary(LocalDate date, Integer deptno, BigDecimal percent) {
            int count = 0;
            for (Employee e : findHiredOnOrBefore(date, deptno)) {
                employees.get(e.getEmpno()).setSal(HrService.raised(e.getSal(), percent));
                count++;
            }
            return count;
        }

        @Override
        public List<Employee> findLongestTenure(int deptno) {
            LocalDate min = null;
            for (Employee e : employees.values()) {
                if (Objects.equals(e.getDeptno(), deptno) && e.getHiredate() != null
                        && (min == null || e.getHiredate().isBefore(min))) {
                    min = e.getHiredate();
                }
            }
            List<Employee> result = new ArrayList<>();
            for (Employee e : employees.values()) {
                if (Objects.equals(e.getDeptno(), deptno) && Objects.equals(e.getHiredate(), min)) {
                    result.add(e.copy());
                }
            }
            return result;
        }
    };

    final DepartmentDao departmentDao = new DepartmentDao() {
        @Override
        public List<Department> findAll() {
            List<Department> result = new ArrayList<>();
            for (Department d : departments.values()) {
                Department copy = d.copy();
                copy.setEmployeeCount(countEmployees(d.getDeptno()));
                result.add(copy);
            }
            return result;
        }

        @Override
        public Optional<Department> findById(int deptno) {
            Department d = departments.get(deptno);
            return d == null ? Optional.empty() : Optional.of(d.copy());
        }

        @Override
        public void insert(Department department) {
            departments.put(department.getDeptno(), department.copy());
        }

        @Override
        public boolean update(Department department) {
            if (!departments.containsKey(department.getDeptno())) {
                return false;
            }
            departments.put(department.getDeptno(), department.copy());
            return true;
        }

        @Override
        public boolean delete(int deptno) {
            return departments.remove(deptno) != null;
        }

        @Override
        public int countEmployees(int deptno) {
            int count = 0;
            for (Employee e : employees.values()) {
                if (Objects.equals(e.getDeptno(), deptno)) {
                    count++;
                }
            }
            return count;
        }
    };

    final ImportDao importDao = (newDepartments, newEmployees) -> {
        imported.add(newDepartments);
        imported.add(newEmployees);
        return new ImportDao.Result(newDepartments.size(), 0, newEmployees.size(), 0);
    };

    void department(int deptno, String dname, String loc) {
        departments.put(deptno, new Department(deptno, dname, loc));
    }

    void employee(int empno, String ename, String job, Integer mgr, LocalDate hiredate, String sal, Integer deptno) {
        employees.put(empno, new Employee(empno, ename, job, mgr, hiredate,
                sal == null ? null : new BigDecimal(sal), null, deptno));
    }
}
