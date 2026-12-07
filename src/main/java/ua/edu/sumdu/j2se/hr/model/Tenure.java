package ua.edu.sumdu.j2se.hr.model;

import java.time.LocalDate;
import java.time.Period;

/**
 * Стаж роботи: повні роки, місяці та дні між датою прийняття на роботу і заданою датою.
 *
 * @param years  повні роки
 * @param months повні місяці понад роки
 * @param days   дні понад місяці
 */
public record Tenure(int years, int months, int days) implements Comparable<Tenure> {

    /**
     * Обчислює стаж.
     *
     * @param hiredate дата прийняття на роботу
     * @param date     дата, на яку рахується стаж
     * @return стаж (нульовий, якщо дата прийняття пізніша за {@code date})
     */
    public static Tenure between(LocalDate hiredate, LocalDate date) {
        if (hiredate.isAfter(date)) {
            return new Tenure(0, 0, 0);
        }
        Period period = Period.between(hiredate, date);
        return new Tenure(period.getYears(), period.getMonths(), period.getDays());
    }

    @Override
    public int compareTo(Tenure other) {
        if (years != other.years) {
            return Integer.compare(years, other.years);
        }
        if (months != other.months) {
            return Integer.compare(months, other.months);
        }
        return Integer.compare(days, other.days);
    }

    /** Текст українською: «15 р. 0 міс. 20 дн.». */
    @Override
    public String toString() {
        return years + " р. " + months + " міс. " + days + " дн.";
    }
}
