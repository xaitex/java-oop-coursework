package ua.edu.sumdu.j2se.hr.db;

import java.sql.SQLException;

/**
 * Перетворює {@link SQLException} на повідомлення українською за кодом SQLSTATE PostgreSQL.
 */
public final class SqlErrors {

    private SqlErrors() {
    }

    /**
     * Описує помилку бази даних.
     *
     * @param action що виконувалось (наприклад, «Додавання працівника»)
     * @param e      виняток JDBC
     * @return виняток з повідомленням для користувача
     */
    public static DataAccessException wrap(String action, SQLException e) {
        return new DataAccessException(action + ": " + describe(e), e);
    }

    /**
     * Повертає зрозумілий опис помилки.
     *
     * @param e виняток JDBC
     * @return опис українською
     */
    public static String describe(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        switch (state) {
            case "23505":
                return "запис з таким ключем або унікальним значенням уже існує.";
            case "23503":
                return "порушено зв'язок між таблицями (запис посилається на відсутній запис "
                        + "або на цей запис посилаються інші).";
            case "23502":
                return "не заповнено обов'язкове поле.";
            case "22001":
                return "значення задовге для поля таблиці.";
            case "22003":
                return "числове значення виходить за межі, допустимі в таблиці.";
            case "28P01":
            case "28000":
                return "невірний логін або пароль.";
            case "3D000":
                return "базу даних не знайдено.";
            case "42P01":
                return "таблицю не знайдено - перевірте, що базу створено скриптом pg_init_script.sql.";
            case "42501":
                return "недостатньо прав для виконання операції.";
            default:
                if (state.startsWith("08")) {
                    return "немає з'єднання із сервером PostgreSQL (перевірте адресу, порт і що сервер запущено).";
                }
                return e.getMessage() == null ? "невідома помилка бази даних." : e.getMessage();
        }
    }
}
