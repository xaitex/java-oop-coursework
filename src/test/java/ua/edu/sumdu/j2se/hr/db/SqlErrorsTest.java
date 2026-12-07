package ua.edu.sumdu.j2se.hr.db;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlErrorsTest {

    @Test
    void knownStatesGetUkrainianText() {
        assertTrue(SqlErrors.describe(new SQLException("dup", "23505")).startsWith("запис з таким ключем"));
        assertTrue(SqlErrors.describe(new SQLException("fk", "23503")).startsWith("порушено зв'язок"));
        assertEquals("невірний логін або пароль.", SqlErrors.describe(new SQLException("auth", "28P01")));
        assertEquals("базу даних не знайдено.", SqlErrors.describe(new SQLException("db", "3D000")));
    }

    @Test
    void connectionStatesAreGrouped() {
        assertTrue(SqlErrors.describe(new SQLException("refused", "08001")).startsWith("немає з'єднання"));
        assertTrue(SqlErrors.describe(new SQLException("lost", "08006")).startsWith("немає з'єднання"));
    }

    @Test
    void unknownStateKeepsDriverMessage() {
        assertEquals("something odd", SqlErrors.describe(new SQLException("something odd", "XX000")));
        assertEquals("something odd", SqlErrors.describe(new SQLException("something odd")));
    }

    @Test
    void wrapAddsActionAndCause() {
        SQLException cause = new SQLException("too long", "22001");
        DataAccessException e = SqlErrors.wrap("Додавання працівника", cause);
        assertEquals("Додавання працівника: значення задовге для поля таблиці.", e.getMessage());
        assertSame(cause, e.getCause());
    }
}
