package ua.edu.sumdu.j2se.hr.db;

/**
 * Помилка роботи з базою даних. Повідомлення зрозуміле користувачу (див. {@link SqlErrors}),
 * а вихідний {@link java.sql.SQLException} зберігається як причина.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
