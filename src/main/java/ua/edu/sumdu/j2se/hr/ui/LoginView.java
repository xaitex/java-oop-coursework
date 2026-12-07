package ua.edu.sumdu.j2se.hr.ui;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ua.edu.sumdu.j2se.hr.db.Database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Вікно входу: сервер, порт, база даних, логін і пароль. Підключення перевіряється у фоновому потоці,
 * щоб вікно не «зависало», поки сервер не відповідає.
 */
public class LoginView {

    private static final Pattern URL = Pattern.compile("jdbc:postgresql://([^:/]+)(?::(\\d+))?/(.+)");

    private final Stage stage;
    private final BiConsumer<Stage, Database> onConnected;

    private final TextField host = new TextField("localhost");
    private final TextField port = new TextField("5432");
    private final TextField database = new TextField("kursova");
    private final TextField user = new TextField();
    private final PasswordField password = new PasswordField();
    private final Label message = Ui.errorLabel();
    private final Button connect = new Button("Підключитися");
    private final ProgressIndicator progress = new ProgressIndicator();

    public LoginView(Stage stage, BiConsumer<Stage, Database> onConnected) {
        this.stage = stage;
        this.onConnected = onConnected;
        loadDefaults(Path.of("db.properties"));
    }

    /** Підставляє адресу й логін з db.properties (пароль у файлі не зберігається, його вводять щоразу). */
    private void loadDefaults(Path file) {
        if (!Files.exists(file)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException e) {
            return;
        }
        Matcher m = URL.matcher(props.getProperty("db.url", ""));
        if (m.matches()) {
            host.setText(m.group(1));
            if (m.group(2) != null) {
                port.setText(m.group(2));
            }
            database.setText(m.group(3));
        }
        user.setText(props.getProperty("db.user", ""));
    }

    public void show() {
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.addRow(0, new Label("Сервер:"), host);
        form.addRow(1, new Label("Порт:"), port);
        form.addRow(2, new Label("База даних:"), database);
        form.addRow(3, new Label("Логін:"), user);
        form.addRow(4, new Label("Пароль:"), password);
        host.setPrefColumnCount(18);

        progress.setVisible(false);
        progress.setPrefSize(22, 22);
        connect.setDefaultButton(true);
        connect.setOnAction(e -> tryConnect());
        for (TextField field : new TextField[] {host, port, database, user, password}) {
            field.textProperty().addListener((obs, old, value) -> message.setText(""));
        }
        HBox buttons = new HBox(10, connect, progress);
        buttons.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Облік працівників і підрозділів");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        VBox root = new VBox(14, title, Ui.hint("Підключення до бази даних PostgreSQL"), form, buttons, message);
        root.setPadding(new Insets(20));
        root.setPrefWidth(420);

        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.show();
        (user.getText().isEmpty() ? user : password).requestFocus();
    }

    private void tryConnect() {
        message.setText("");
        int portNumber;
        try {
            portNumber = Integer.parseInt(port.getText().trim());
            if (portNumber < 1 || portNumber > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            message.setText("Порт має бути числом від 1 до 65535.");
            return;
        }
        if (host.getText().isBlank() || database.getText().isBlank() || user.getText().isBlank()) {
            message.setText("Заповніть сервер, базу даних і логін.");
            return;
        }
        Database db = new Database(Database.url(host.getText(), portNumber, database.getText()),
                user.getText(), password.getText());
        Task<Void> check = new Task<>() {
            @Override
            protected Void call() {
                db.checkConnection();
                return null;
            }
        };
        check.setOnSucceeded(e -> {
            setBusy(false);
            stage.setResizable(true);
            onConnected.accept(stage, db);
        });
        check.setOnFailed(e -> {
            setBusy(false);
            Throwable error = check.getException();
            message.setText(error.getMessage());
        });
        setBusy(true);
        Thread thread = new Thread(check, "db-connect");
        thread.setDaemon(true);
        thread.start();
    }

    private void setBusy(boolean busy) {
        connect.setDisable(busy);
        progress.setVisible(busy);
    }
}
