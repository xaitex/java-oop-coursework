package ua.edu.sumdu.j2se.hr.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Працівник (рядок таблиці {@code Emp}). Поля {@code mgr}, {@code hiredate}, {@code sal},
 * {@code comm} і {@code deptno} у таблиці можуть бути NULL, тому мають об'єктні типи.
 * Назва підрозділу та ім'я керівника - лише для відображення (DAO отримує їх через LEFT JOIN).
 */
public class Employee {

    private int empno;
    private String ename;
    private String job;
    private Integer mgr;
    private LocalDate hiredate;
    private BigDecimal sal;
    private BigDecimal comm;
    private Integer deptno;

    private String departmentName;
    private String managerName;

    public Employee() {
    }

    public Employee(int empno, String ename, String job, Integer mgr, LocalDate hiredate,
                    BigDecimal sal, BigDecimal comm, Integer deptno) {
        this.empno = empno;
        this.ename = ename;
        this.job = job;
        this.mgr = mgr;
        this.hiredate = hiredate;
        this.sal = sal;
        this.comm = comm;
        this.deptno = deptno;
    }

    public int getEmpno() {
        return empno;
    }

    public void setEmpno(int empno) {
        this.empno = empno;
    }

    public String getEname() {
        return ename;
    }

    public void setEname(String ename) {
        this.ename = ename;
    }

    public String getJob() {
        return job;
    }

    public void setJob(String job) {
        this.job = job;
    }

    public Integer getMgr() {
        return mgr;
    }

    public void setMgr(Integer mgr) {
        this.mgr = mgr;
    }

    public LocalDate getHiredate() {
        return hiredate;
    }

    public void setHiredate(LocalDate hiredate) {
        this.hiredate = hiredate;
    }

    public BigDecimal getSal() {
        return sal;
    }

    public void setSal(BigDecimal sal) {
        this.sal = sal;
    }

    public BigDecimal getComm() {
        return comm;
    }

    public void setComm(BigDecimal comm) {
        this.comm = comm;
    }

    public Integer getDeptno() {
        return deptno;
    }

    public void setDeptno(Integer deptno) {
        this.deptno = deptno;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getManagerName() {
        return managerName;
    }

    public void setManagerName(String managerName) {
        this.managerName = managerName;
    }

    /**
     * Повертає стаж роботи на задану дату.
     *
     * @param date дата, на яку рахується стаж
     * @return стаж або {@code null}, якщо дата прийняття невідома
     */
    public Tenure tenureOn(LocalDate date) {
        return hiredate == null ? null : Tenure.between(hiredate, date);
    }

    /**
     * Повертає копію працівника (для редагування у формі без зміни рядка таблиці).
     *
     * @return новий об'єкт з тими самими значеннями
     */
    public Employee copy() {
        Employee copy = new Employee(empno, ename, job, mgr, hiredate, sal, comm, deptno);
        copy.departmentName = departmentName;
        copy.managerName = managerName;
        return copy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Employee other)) {
            return false;
        }
        return empno == other.empno && Objects.equals(ename, other.ename) && Objects.equals(job, other.job)
                && Objects.equals(mgr, other.mgr) && Objects.equals(hiredate, other.hiredate)
                && compare(sal, other.sal) && compare(comm, other.comm) && Objects.equals(deptno, other.deptno);
    }

    private static boolean compare(BigDecimal a, BigDecimal b) {
        return a == null ? b == null : b != null && a.compareTo(b) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(empno, ename, job, mgr, hiredate, deptno);
    }

    /** Текст для списків вибору: «7839 - KING (PRESIDENT)». */
    @Override
    public String toString() {
        return empno + " - " + ename + (job == null || job.isEmpty() ? "" : " (" + job + ")");
    }
}
