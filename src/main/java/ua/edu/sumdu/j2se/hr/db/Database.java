package ua.edu.sumdu.j2se.hr.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Параметри підключення до PostgreSQL (адреса, логін, пароль) і створення з'єднань JDBC.
 * Пароль зберігається лише в пам'яті на час роботи програми.
 */
public class Database {

    private final String url;
    private final String user;
    private final String password;

    /**
     * @param url      JDBC URL, наприклад {@code jdbc:postgresql://localhost:5432/kursova}
     * @param user     логін користувача бази даних
     * @param password пароль
     */
    public Database(String url, String user, String password) {
        if (url == null || !url.startsWith("jdbc:postgresql://")) {
            throw new IllegalArgumentException("Адреса має починатися з jdbc:postgresql://");
        }
        if (user == null || user.isBlank()) {
            throw new IllegalArgumentException("Не вказано логін");
        }
        this.url = url;
        this.user = user.trim();
        this.password = password == null ? "" : password;
    }

    /**
     * Складає JDBC URL з частин.
     *
     * @param host     сервер
     * @param port     порт
     * @param database назва бази даних
     * @return JDBC URL
     */
    public static String url(String host, int port, String database) {
        return "jdbc:postgresql://" + host.trim() + ":" + port + "/" + database.trim();
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    /**
     * Відкриває нове з'єднання.
     *
     * @return з'єднання (закривати через try-with-resources)
     * @throws SQLException якщо підключитися не вдалося
     */
    public Connection getConnection() throws SQLException {
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", password);
        props.setProperty("connectTimeout", "5");
        props.setProperty("ApplicationName", "HR Desktop");
        return DriverManager.getConnection(url, props);
    }

    /**
     * Перевіряє підключення і наявність таблиць Dept та Emp.
     *
     * @throws DataAccessException з описом помилки, якщо підключення неможливе
     */
    public void checkConnection() {
        try (Connection c = getConnection();
             Statement st = c.createStatement()) {
            st.executeQuery("SELECT 1 FROM dept LIMIT 1").close();
            st.executeQuery("SELECT 1 FROM emp LIMIT 1").close();
        } catch (SQLException e) {
            throw SqlErrors.wrap("Помилка підключення", e);
        }
    }
}
