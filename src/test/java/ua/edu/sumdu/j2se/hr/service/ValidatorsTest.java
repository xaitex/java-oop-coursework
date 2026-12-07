package ua.edu.sumdu.j2se.hr.service;

import org.junit.jupiter.api.Test;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorsTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private static Employee valid() {
        return new Employee(8004, "PETRENKO", "CLERK", 7839, LocalDate.of(2020, 3, 1),
                new BigDecimal("1200.00"), null, 10);
    }

    @Test
    void validEmployeeHasNoErrors() {
        assertTrue(Validators.check(valid(), TODAY).isEmpty());
    }

    @Test
    void requiredFieldsAreReported() {
        Employee e = new Employee();
        e.setEmpno(1);
        List<String> errors = Validators.check(e, TODAY);
        assertEquals(4, errors.size(), errors.toString());
        assertTrue(errors.contains("Ім'я працівника не заповнено."));
        assertTrue(errors.contains("Посаду не заповнено."));
        assertTrue(errors.contains("Дату прийняття на роботу не вказано."));
        assertTrue(errors.contains("Заробітну плату не вказано."));
    }

    @Test
    void lengthsFollowTableColumns() {
        Employee e = valid();
        e.setEname("OLEKSANDR KOVALENKO-PETRENKO");
        e.setJob("PROGRAMMER");
        List<String> errors = Validators.check(e, TODAY);
        assertTrue(errors.contains("Ім'я працівника довше за 20 символів."));
        assertTrue(errors.contains("Посада довша за 9 символів."));
    }

    @Test
    void empnoMustFitNumeric4() {
        Employee e = valid();
        e.setEmpno(10000);
        assertEquals(List.of("Номер працівника має бути від 1 до 9999."), Validators.check(e, TODAY));
    }

    @Test
    void hireDateCannotBeInFutureOrTooOld() {
        Employee e = valid();
        e.setHiredate(TODAY.plusDays(1));
        assertEquals(List.of("Дата прийняття на роботу не може бути в майбутньому."), Validators.check(e, TODAY));
        e.setHiredate(LocalDate.of(1899, 12, 31));
        assertEquals(List.of("Дата прийняття на роботу не може бути раніше 01.01.1900."),
                Validators.check(e, TODAY));
        e.setHiredate(TODAY);
        assertTrue(Validators.check(e, TODAY).isEmpty());
    }

    @Test
    void moneyChecks() {
        Employee e = valid();
        e.setSal(new BigDecimal("-1"));
        e.setComm(new BigDecimal("100000"));
        List<String> errors = Validators.check(e, TODAY);
        assertTrue(errors.contains("Заробітна плата не може бути від'ємною."));
        assertTrue(errors.contains("Комісійні не може перевищувати 99999.99."));
        e.setSal(new BigDecimal("10.555"));
        e.setComm(new BigDecimal("99999.99"));
        assertEquals(List.of("Заробітна плата: допускається не більше 2 знаків після коми."),
                Validators.check(e, TODAY));
    }

    @Test
    void employeeDepartmentMustFitNumeric2() {
        Employee e = valid();
        e.setDeptno(100);
        assertEquals(1, Validators.check(e, TODAY).size());
        e.setDeptno(null);
        assertTrue(Validators.check(e, TODAY).isEmpty());
    }

    @Test
    void employeeCannotManageHimself() {
        Employee e = valid();
        e.setMgr(e.getEmpno());
        assertEquals(List.of("Працівник не може бути керівником самого себе."), Validators.check(e, TODAY));
    }

    @Test
    void departmentChecks() {
        assertTrue(Validators.check(new Department(70, "IT", "SUMY")).isEmpty());
        assertTrue(Validators.check(new Department(70, "IT", null)).isEmpty());
        List<String> errors = Validators.check(new Department(1000, " ", "VERY LONG LOCATION"));
        assertEquals(3, errors.size(), errors.toString());
        assertEquals(List.of("Назва підрозділу довша за 14 символів."),
                Validators.check(new Department(70, "DEVELOPMENT DEPT", null)));
    }

    @Test
    void requireValidThrowsWithAllErrors() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> Validators.requireValid(List.of("перша", "друга")));
        assertEquals(List.of("перша", "друга"), e.getErrors());
        assertEquals("перша\nдруга", e.getMessage());
    }
}
