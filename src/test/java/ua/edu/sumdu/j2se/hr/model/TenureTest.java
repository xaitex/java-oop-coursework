package ua.edu.sumdu.j2se.hr.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenureTest {

    @Test
    void countsFullYearsMonthsAndDays() {
        Tenure t = Tenure.between(LocalDate.of(2011, 11, 17), LocalDate.of(2026, 12, 7));
        assertEquals(new Tenure(15, 0, 20), t);
        assertEquals("15 р. 0 міс. 20 дн.", t.toString());
    }

    @Test
    void yearIsNotCompleteOneDayBeforeAnniversary() {
        assertEquals(new Tenure(9, 11, 29), Tenure.between(LocalDate.of(2016, 12, 8), LocalDate.of(2026, 12, 7)));
        assertEquals(new Tenure(10, 0, 0), Tenure.between(LocalDate.of(2016, 12, 7), LocalDate.of(2026, 12, 7)));
    }

    @Test
    void futureHireDateGivesZero() {
        assertEquals(new Tenure(0, 0, 0), Tenure.between(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 7)));
    }

    @Test
    void comparesByYearsThenMonthsThenDays() {
        assertTrue(new Tenure(5, 0, 0).compareTo(new Tenure(4, 11, 30)) > 0);
        assertTrue(new Tenure(5, 1, 0).compareTo(new Tenure(5, 0, 30)) > 0);
        assertTrue(new Tenure(5, 1, 2).compareTo(new Tenure(5, 1, 3)) < 0);
        assertEquals(0, new Tenure(1, 2, 3).compareTo(new Tenure(1, 2, 3)));
    }
}
