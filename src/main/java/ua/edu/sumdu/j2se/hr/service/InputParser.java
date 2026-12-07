package ua.edu.sumdu.j2se.hr.service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Перетворення тексту з полів форми на числа. Помилки збираються у список, щоб показати їх разом.
 */
public final class InputParser {

    private InputParser() {
    }

    /**
     * Розбирає обов'язкове ціле число.
     *
     * @param text   текст поля
     * @param name   назва поля для повідомлення
     * @param errors список, куди додається помилка
     * @return число або 0, якщо текст некоректний
     */
    public static int parseInt(String text, String name, List<String> errors) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            errors.add(name + ": поле не заповнено.");
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            errors.add(name + ": потрібне ціле число, введено «" + value + "».");
            return 0;
        }
    }

    /**
     * Розбирає грошову суму або відсоток; десятковий роздільник - крапка або кома.
     *
     * @param text     текст поля
     * @param name     назва поля для повідомлення
     * @param required чи обов'язкове поле
     * @param errors   список, куди додається помилка
     * @return число або null (порожнє необов'язкове поле чи некоректний текст)
     */
    public static BigDecimal parseDecimal(String text, String name, boolean required, List<String> errors) {
        String value = text == null ? "" : text.trim().replace(',', '.').replace(" ", "");
        if (value.isEmpty()) {
            if (required) {
                errors.add(name + ": поле не заповнено.");
            }
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            errors.add(name + ": потрібне число, введено «" + text.trim() + "».");
            return null;
        }
    }

    /**
     * @param text текст поля
     * @return обрізаний текст або null, якщо поле порожнє
     */
    public static String trimToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }
}
