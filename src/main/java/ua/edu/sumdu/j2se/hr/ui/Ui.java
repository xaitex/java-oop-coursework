package ua.edu.sumdu.j2se.hr.ui;

import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextArea;
import javafx.stage.Window;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.service.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Допоміжні методи інтерфейсу: повідомлення, підтвердження, форматування значень і списки вибору з «порожнім» пунктом.
 */
public final class Ui {

    /** Формат дати дд.мм.рррр; STRICT не дає «виправити» неіснуючу дату (31.02 -> 28.02). */
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private Ui() {
    }

    /**
     * Показує повідомлення про помилку. Для помилок перевірки - перелік усіх проблем,
     * для помилок бази - зрозумілий опис з {@link DataAccessException}.
     *
     * @param owner вікно-власник
     * @param title заголовок
     * @param e     виняток
     */
    public static void showError(Window owner, String title, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle(title);
        if (e instanceof ValidationException ve) {
            alert.setHeaderText("Перевірте введені дані");
            alert.setContentText(String.join("\n", ve.getErrors()));
        } else if (e instanceof DataAccessException) {
            alert.setHeaderText("Помилка бази даних");
            alert.setContentText(e.getMessage());
        } else {
            alert.setHeaderText("Непередбачена помилка");
            alert.setContentText(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        alert.getDialogPane().setMinWidth(480);
        alert.showAndWait();
    }

    public static void showInfo(Window owner, String title, String header, String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(header);
        if (text != null && text.length() > 400) {
            TextArea area = new TextArea(text);
            area.setEditable(false);
            area.setWrapText(true);
            alert.getDialogPane().setContent(area);
        } else {
            alert.setContentText(text);
        }
        alert.showAndWait();
    }

    /**
     * Запитує підтвердження дії.
     *
     * @return {@code true}, якщо користувач натиснув «Так»
     */
    public static boolean confirm(Window owner, String title, String header, String text) {
        ButtonType yes = new ButtonType("Так", javafx.scene.control.ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("Ні", javafx.scene.control.ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, yes, no);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(header);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == yes;
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String money(BigDecimal value) {
        return value == null ? "" : value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    public static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    /**
     * Створює список вибору, перший пункт якого - null з підписом {@code nullText}
     * (наприклад, «усі підрозділи» або «без керівника»).
     *
     * @param items    пункти
     * @param nullText підпис для null
     * @param toText   текст пункту
     * @param <T>      тип пунктів
     * @return список вибору
     */
    public static <T> ComboBox<T> nullableCombo(List<T> items, String nullText, Function<T, String> toText) {
        List<T> all = new ArrayList<>();
        all.add(null);
        all.addAll(items);
        ComboBox<T> combo = new ComboBox<>(FXCollections.observableArrayList(all));
        combo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : item == null ? nullText : toText.apply(item));
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? nullText : toText.apply(item));
            }
        });
        combo.getSelectionModel().selectFirst();
        return combo;
    }

    /**
     * @param text текст підказки під полем
     * @return напис сірим дрібним шрифтом
     */
    public static Label hint(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #666; -fx-font-size: 11px;");
        return label;
    }

    /**
     * @return напис для повідомлень про помилки у формі (червоний, з переносом)
     */
    public static Label errorLabel() {
        Label label = new Label();
        label.setStyle("-fx-text-fill: #b00020;");
        label.setWrapText(true);
        label.setMaxWidth(460);
        return label;
    }
}
