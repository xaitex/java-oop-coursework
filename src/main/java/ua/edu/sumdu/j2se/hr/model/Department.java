package ua.edu.sumdu.j2se.hr.model;

import java.util.Objects;

/**
 * Підрозділ організації (рядок таблиці {@code Dept}).
 */
public class Department {

    private int deptno;
    private String dname;
    private String loc;
    /** Кількість працівників підрозділу (заповнює DAO під час читання, у таблиці не зберігається). */
    private int employeeCount;

    public Department() {
    }

    public Department(int deptno, String dname, String loc) {
        this.deptno = deptno;
        this.dname = dname;
        this.loc = loc;
    }

    public int getDeptno() {
        return deptno;
    }

    public void setDeptno(int deptno) {
        this.deptno = deptno;
    }

    public String getDname() {
        return dname;
    }

    public void setDname(String dname) {
        this.dname = dname;
    }

    public String getLoc() {
        return loc;
    }

    public void setLoc(String loc) {
        this.loc = loc;
    }

    public int getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(int employeeCount) {
        this.employeeCount = employeeCount;
    }

    /**
     * Повертає копію підрозділу (для редагування у формі без зміни рядка таблиці).
     *
     * @return новий об'єкт з тими самими значеннями
     */
    public Department copy() {
        Department copy = new Department(deptno, dname, loc);
        copy.employeeCount = employeeCount;
        return copy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Department other)) {
            return false;
        }
        return deptno == other.deptno && Objects.equals(dname, other.dname) && Objects.equals(loc, other.loc);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deptno, dname, loc);
    }

    /** Текст для списків вибору: «10 - ACCOUNTING (NEW_YORK)». */
    @Override
    public String toString() {
        return deptno + " - " + dname + (loc == null || loc.isEmpty() ? "" : " (" + loc + ")");
    }
}
