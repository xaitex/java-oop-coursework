package ua.edu.sumdu.j2se.hr.service;

import ua.edu.sumdu.j2se.hr.dao.DepartmentDao;
import ua.edu.sumdu.j2se.hr.dao.EmployeeDao;
import ua.edu.sumdu.j2se.hr.dao.ImportDao;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.json.HrSnapshot;
import ua.edu.sumdu.j2se.hr.json.JsonFiles;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;
import ua.edu.sumdu.j2se.hr.model.Tenure;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Прикладна логіка застосунку: перевірка даних, бізнес-правила та операції Варіанта 2.
 * Інтерфейс користувача звертається лише до цього класу, а він - до DAO.
 */
public class HrService {

    /** Найбільший допустимий стаж у запиті на підвищення (роки). */
    public static final int MAX_TENURE_YEARS = 70;
    /** Найбільший допустимий відсоток підвищення. */
    public static final BigDecimal MAX_RAISE_PERCENT = new BigDecimal("100");

    private final EmployeeDao employees;
    private final DepartmentDao departments;
    private final ImportDao importDao;
    private final Clock clock;

    public HrService(EmployeeDao employees, DepartmentDao departments, ImportDao importDao, Clock clock) {
        this.employees = employees;
        this.departments = departments;
        this.importDao = importDao;
        this.clock = clock;
    }

    /** @return поточна дата (з годинника, який можна підмінити в тестах) */
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    // ---------- Перегляд ----------

    public List<Employee> findEmployees(EmployeeFilter filter) {
        return employees.find(filter);
    }

    public List<Department> findDepartments() {
        return departments.findAll();
    }

    public List<String> findJobs() {
        return employees.findJobs();
    }

    public int suggestEmpno() {
        return employees.nextEmpno();
    }

    public int countSubordinates(int empno) {
        return employees.countSubordinates(empno);
    }

    // ---------- Працівники ----------

    /**
     * Додає працівника після перевірки даних і зв'язків.
     *
     * @param e новий працівник
     * @throws ValidationException якщо дані некоректні
     */
    public void addEmployee(Employee e) {
        List<String> errors = Validators.check(e, today());
        if (errors.isEmpty() && employees.findById(e.getEmpno()).isPresent()) {
            errors.add("Працівник з номером " + e.getEmpno() + " уже існує.");
        }
        checkReferences(e, errors);
        Validators.requireValid(errors);
        employees.insert(e);
    }

    /**
     * Зберігає зміни працівника.
     *
     * @param e працівник з новими даними (номер не змінюється)
     * @throws ValidationException якщо дані некоректні або керівник утворює цикл підпорядкування
     */
    public void updateEmployee(Employee e) {
        List<String> errors = Validators.check(e, today());
        checkReferences(e, errors);
        if (errors.isEmpty() && e.getMgr() != null && isSubordinate(e.getMgr(), e.getEmpno())) {
            errors.add("Не можна призначити керівником власного підлеглого (виникне цикл підпорядкування).");
        }
        Validators.requireValid(errors);
        if (!employees.update(e)) {
            throw new DataAccessException("Працівника " + e.getEmpno() + " не знайдено (можливо, його видалено).");
        }
    }

    /**
     * Видаляє працівника; його підлеглі переходять до його керівника.
     *
     * @param empno номер працівника
     * @return кількість підлеглих, які отримали нового керівника
     */
    public int deleteEmployee(int empno) {
        return employees.delete(empno);
    }

    private void checkReferences(Employee e, List<String> errors) {
        if (e.getMgr() != null && e.getMgr() != e.getEmpno() && employees.findById(e.getMgr()).isEmpty()) {
            errors.add("Керівника з номером " + e.getMgr() + " не знайдено.");
        }
        if (e.getDeptno() != null && departments.findById(e.getDeptno()).isEmpty()) {
            errors.add("Підрозділ з номером " + e.getDeptno() + " не знайдено.");
        }
    }

    /** Перевіряє, чи є {@code candidate} підлеглим (прямо чи через інших) працівника {@code boss}. */
    private boolean isSubordinate(int candidate, int boss) {
        Set<Integer> visited = new HashSet<>();
        Integer current = candidate;
        while (current != null && visited.add(current)) {
            if (current == boss) {
                return true;
            }
            Optional<Employee> next = employees.findById(current);
            current = next.isPresent() ? next.get().getMgr() : null;
        }
        return false;
    }

    // ---------- Підрозділи ----------

    public void addDepartment(Department d) {
        List<String> errors = Validators.check(d);
        if (errors.isEmpty() && departments.findById(d.getDeptno()).isPresent()) {
            errors.add("Підрозділ з номером " + d.getDeptno() + " уже існує.");
        }
        Validators.requireValid(errors);
        departments.insert(d);
    }

    public void updateDepartment(Department d) {
        Validators.requireValid(Validators.check(d));
        if (!departments.update(d)) {
            throw new DataAccessException("Підрозділ " + d.getDeptno() + " не знайдено (можливо, його видалено).");
        }
    }

    /**
     * Видаляє порожній підрозділ.
     *
     * @param deptno номер підрозділу
     * @throws ValidationException якщо в підрозділі є працівники
     */
    public void deleteDepartment(int deptno) {
        int count = departments.countEmployees(deptno);
        if (count > 0) {
            throw new ValidationException("У підрозділі " + deptno + " є працівники (" + count
                    + "). Спочатку переведіть їх до іншого підрозділу або видаліть.");
        }
        if (!departments.delete(deptno)) {
            throw new DataAccessException("Підрозділ " + deptno + " не знайдено (можливо, його вже видалено).");
        }
    }

    // ---------- Варіант 2: підвищення заробітної плати за стажем ----------

    /** Рядок попереднього перегляду підвищення. */
    public record RaiseLine(Employee employee, Tenure tenure, BigDecimal oldSalary, BigDecimal newSalary) {
    }

    /** Попередній перегляд підвищення: кого зачепить і які будуть нові суми. */
    public record RaisePreview(int minYears, Integer deptno, BigDecimal percent, LocalDate hiredOnOrBefore,
                               List<RaiseLine> lines) {

        public BigDecimal totalIncrease() {
            BigDecimal sum = BigDecimal.ZERO;
            for (RaiseLine line : lines) {
                sum = sum.add(line.newSalary().subtract(line.oldSalary()));
            }
            return sum;
        }
    }

    /**
     * Обчислює, кого зачепить підвищення, без змін у базі.
     *
     * @param minYears мінімальний стаж у повних роках
     * @param deptno   підрозділ або null - усі
     * @param percent  відсоток підвищення
     * @return перелік працівників зі старою та новою заробітною платою
     * @throws ValidationException якщо параметри некоректні або нова сума перевищить допустиму
     */
    public RaisePreview previewRaise(int minYears, Integer deptno, BigDecimal percent) {
        List<String> errors = new ArrayList<>();
        if (minYears < 0 || minYears > MAX_TENURE_YEARS) {
            errors.add("Стаж має бути від 0 до " + MAX_TENURE_YEARS + " років.");
        }
        if (percent == null || percent.signum() <= 0 || percent.compareTo(MAX_RAISE_PERCENT) > 0) {
            errors.add("Відсоток підвищення має бути більшим за 0 і не більшим за " + MAX_RAISE_PERCENT + ".");
        } else if (percent.stripTrailingZeros().scale() > 2) {
            errors.add("Відсоток: допускається не більше 2 знаків після коми.");
        }
        Validators.requireValid(errors);
        LocalDate today = today();
        LocalDate date = today.minusYears(minYears);
        List<RaiseLine> lines = new ArrayList<>();
        for (Employee e : employees.findHiredOnOrBefore(date, deptno)) {
            BigDecimal newSalary = raised(e.getSal(), percent);
            if (newSalary.compareTo(Validators.MAX_MONEY) > 0) {
                errors.add(e.getEname() + ": нова заробітна плата " + newSalary + " перевищить "
                        + Validators.MAX_MONEY + " (обмеження поля emp.sal).");
            }
            lines.add(new RaiseLine(e, e.tenureOn(today), e.getSal(), newSalary));
        }
        Validators.requireValid(errors);
        return new RaisePreview(minYears, deptno, percent, date, lines);
    }

    /**
     * Нова заробітна плата: sal * (100 + percent) / 100 з округленням до копійок (як ROUND у SQL).
     *
     * @param salary  поточна заробітна плата
     * @param percent відсоток підвищення
     * @return нова заробітна плата
     */
    public static BigDecimal raised(BigDecimal salary, BigDecimal percent) {
        return salary.multiply(BigDecimal.valueOf(100).add(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /**
     * Виконує підвищення, переглянуте раніше. Умови повторно перевіряються, оновлення - одним запитом UPDATE.
     *
     * @param preview результат {@link #previewRaise}
     * @return кількість оновлених записів
     */
    public int applyRaise(RaisePreview preview) {
        RaisePreview fresh = previewRaise(preview.minYears(), preview.deptno(), preview.percent());
        return employees.raiseSalary(fresh.hiredOnOrBefore(), fresh.deptno(), fresh.percent());
    }

    // ---------- Варіант 2: найбільший стаж у підрозділі ----------

    /** Працівник і його стаж. */
    public record TenureInfo(Employee employee, Tenure tenure) {
    }

    /**
     * Визначає працівника з найбільшим стажем у підрозділі (кількох - якщо дати прийняття однакові).
     *
     * @param deptno номер підрозділу
     * @return список (порожній, якщо в підрозділі немає працівників з датою прийняття)
     */
    public List<TenureInfo> longestTenure(int deptno) {
        LocalDate today = today();
        List<TenureInfo> result = new ArrayList<>();
        for (Employee e : employees.findLongestTenure(deptno)) {
            result.add(new TenureInfo(e, e.tenureOn(today)));
        }
        return result;
    }

    // ---------- Експорт та імпорт JSON ----------

    /**
     * Експортує всі підрозділи та працівників у файл JSON.
     *
     * @param file файл
     * @return записані дані
     * @throws IOException якщо файл не вдалося записати
     */
    public HrSnapshot exportJson(Path file) throws IOException {
        HrSnapshot snapshot = HrSnapshot.of(departments.findAll(), employees.find(EmployeeFilter.all()),
                LocalDateTime.now(clock).withNano(0));
        JsonFiles.write(snapshot, file);
        return snapshot;
    }

    /**
     * Імпортує підрозділи та працівників з файлу JSON. Спочатку перевіряються всі записи; якщо є помилки,
     * база не змінюється.
     *
     * @param file файл
     * @return кількість доданих і оновлених записів
     * @throws ValidationException якщо файл або дані в ньому некоректні
     */
    public ImportDao.Result importJson(Path file) {
        HrSnapshot snapshot = JsonFiles.read(file);
        List<Department> newDepartments = snapshot.departmentModels();
        List<Employee> newEmployees = snapshot.employeeModels();
        Validators.requireValid(checkImport(newDepartments, newEmployees));
        return importDao.importAll(newDepartments, newEmployees);
    }

    /**
     * Перевіряє дані імпорту: коректність полів, повтори ключів і посилання на підрозділи та керівників
     * (вони мають бути у файлі або вже в базі).
     *
     * @param newDepartments підрозділи з файлу
     * @param newEmployees   працівники з файлу
     * @return список помилок (не більше 30)
     */
    List<String> checkImport(List<Department> newDepartments, List<Employee> newEmployees) {
        List<String> errors = new ArrayList<>();
        Set<Integer> deptnos = new HashSet<>();
        Set<String> dnames = new HashSet<>();
        for (int i = 0; i < newDepartments.size(); i++) {
            Department d = newDepartments.get(i);
            String prefix = "Підрозділ №" + (i + 1) + " (" + d.getDeptno() + "): ";
            for (String error : Validators.check(d)) {
                errors.add(prefix + error);
            }
            if (!deptnos.add(d.getDeptno())) {
                errors.add(prefix + "номер повторюється у файлі.");
            }
            if (d.getDname() != null && !dnames.add(d.getDname())) {
                errors.add(prefix + "назва повторюється у файлі.");
            }
        }
        Set<Integer> empnos = new HashSet<>();
        for (Employee e : newEmployees) {
            empnos.add(e.getEmpno());
        }
        Set<Integer> seen = new HashSet<>();
        LocalDate today = today();
        for (int i = 0; i < newEmployees.size(); i++) {
            Employee e = newEmployees.get(i);
            String name = e.getEname() == null || e.getEname().isBlank() ? "" : " " + e.getEname().trim();
            String prefix = "Працівник №" + (i + 1) + " (" + e.getEmpno() + name + "): ";
            for (String error : Validators.check(e, today)) {
                errors.add(prefix + error);
            }
            if (!seen.add(e.getEmpno())) {
                errors.add(prefix + "номер повторюється у файлі.");
            }
            if (e.getDeptno() != null && !deptnos.contains(e.getDeptno())
                    && departments.findById(e.getDeptno()).isEmpty()) {
                errors.add(prefix + "підрозділу " + e.getDeptno() + " немає ні у файлі, ні в базі.");
            }
            if (e.getMgr() != null && !empnos.contains(e.getMgr()) && employees.findById(e.getMgr()).isEmpty()) {
                errors.add(prefix + "керівника " + e.getMgr() + " немає ні у файлі, ні в базі.");
            }
            if (errors.size() >= 30) {
                errors.add("... перевірку зупинено після 30 помилок.");
                break;
            }
        }
        if (newDepartments.isEmpty() && newEmployees.isEmpty()) {
            errors.add("У файлі немає ні підрозділів, ні працівників.");
        }
        return errors;
    }
}
