package ua.edu.sumdu.j2se.hr.service;

import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Перевірка даних підрозділів і працівників перед записом у базу. Обмеження відповідають
 * структурі таблиць зі скрипту pg_init_script.sql (довжини VARCHAR, точність NUMERIC).
 */
public final class Validators {

    /** emp.empno numeric(4). */
    public static final int MAX_EMPNO = 9999;
    /** dept.deptno numeric(3). */
    public static final int MAX_DEPTNO = 999;
    /** emp.deptno numeric(2): працівника можна призначити лише до підрозділу з номером до 99. */
    public static final int MAX_EMP_DEPTNO = 99;
    /** emp.sal і emp.comm numeric(7, 2). */
    public static final BigDecimal MAX_MONEY = new BigDecimal("99999.99");
    public static final int ENAME_LENGTH = 20;
    public static final int JOB_LENGTH = 9;
    public static final int DNAME_LENGTH = 14;
    public static final int LOC_LENGTH = 13;
    /** Найраніша допустима дата прийняття на роботу. */
    public static final LocalDate MIN_HIREDATE = LocalDate.of(1900, 1, 1);

    private Validators() {
    }

    /**
     * Перевіряє підрозділ.
     *
     * @param d підрозділ
     * @return список помилок (порожній, якщо дані коректні)
     */
    public static List<String> check(Department d) {
        List<String> errors = new ArrayList<>();
        if (d.getDeptno() < 1 || d.getDeptno() > MAX_DEPTNO) {
            errors.add("Номер підрозділу має бути від 1 до " + MAX_DEPTNO + ".");
        }
        if (isBlank(d.getDname())) {
            errors.add("Назву підрозділу не заповнено.");
        } else if (d.getDname().length() > DNAME_LENGTH) {
            errors.add("Назва підрозділу довша за " + DNAME_LENGTH + " символів.");
        }
        if (d.getLoc() != null && d.getLoc().length() > LOC_LENGTH) {
            errors.add("Розташування довше за " + LOC_LENGTH + " символів.");
        }
        return errors;
    }

    /**
     * Перевіряє працівника.
     *
     * @param e     працівник
     * @param today поточна дата (дата прийняття не може бути пізнішою)
     * @return список помилок (порожній, якщо дані коректні)
     */
    public static List<String> check(Employee e, LocalDate today) {
        List<String> errors = new ArrayList<>();
        if (e.getEmpno() < 1 || e.getEmpno() > MAX_EMPNO) {
            errors.add("Номер працівника має бути від 1 до " + MAX_EMPNO + ".");
        }
        if (isBlank(e.getEname())) {
            errors.add("Ім'я працівника не заповнено.");
        } else if (e.getEname().length() > ENAME_LENGTH) {
            errors.add("Ім'я працівника довше за " + ENAME_LENGTH + " символів.");
        }
        if (isBlank(e.getJob())) {
            errors.add("Посаду не заповнено.");
        } else if (e.getJob().length() > JOB_LENGTH) {
            errors.add("Посада довша за " + JOB_LENGTH + " символів.");
        }
        if (e.getHiredate() == null) {
            errors.add("Дату прийняття на роботу не вказано.");
        } else if (e.getHiredate().isAfter(today)) {
            errors.add("Дата прийняття на роботу не може бути в майбутньому.");
        } else if (e.getHiredate().isBefore(MIN_HIREDATE)) {
            errors.add("Дата прийняття на роботу не може бути раніше 01.01.1900.");
        }
        if (e.getSal() == null) {
            errors.add("Заробітну плату не вказано.");
        } else {
            checkMoney(e.getSal(), "Заробітна плата", errors);
        }
        if (e.getComm() != null) {
            checkMoney(e.getComm(), "Комісійні", errors);
        }
        if (e.getDeptno() != null && (e.getDeptno() < 1 || e.getDeptno() > MAX_EMP_DEPTNO)) {
            errors.add("Працівника можна призначити лише до підрозділу з номером від 1 до " + MAX_EMP_DEPTNO
                    + " (поле emp.deptno має тип numeric(2)).");
        }
        if (e.getMgr() != null && e.getMgr() == e.getEmpno()) {
            errors.add("Працівник не може бути керівником самого себе.");
        }
        return errors;
    }

    private static void checkMoney(BigDecimal value, String name, List<String> errors) {
        if (value.signum() < 0) {
            errors.add(name + " не може бути від'ємною.");
        } else if (value.compareTo(MAX_MONEY) > 0) {
            errors.add(name + " не може перевищувати " + MAX_MONEY + ".");
        } else if (value.stripTrailingZeros().scale() > 2) {
            errors.add(name + ": допускається не більше 2 знаків після коми.");
        }
    }

    /**
     * Кидає {@link ValidationException}, якщо список помилок не порожній.
     *
     * @param errors список помилок
     */
    public static void requireValid(List<String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
