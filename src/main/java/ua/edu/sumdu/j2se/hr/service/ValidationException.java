package ua.edu.sumdu.j2se.hr.service;

import java.util.List;

/**
 * Помилка перевірки даних, введених користувачем або прочитаних з файлу.
 * Містить усі знайдені помилки, щоб користувач міг виправити їх за один раз.
 */
public class ValidationException extends RuntimeException {

    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = List.copyOf(errors);
    }

    public ValidationException(String error) {
        this(List.of(error));
    }

    /**
     * @return список повідомлень про помилки
     */
    public List<String> getErrors() {
        return errors;
    }
}
