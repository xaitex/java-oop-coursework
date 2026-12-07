package ua.edu.sumdu.j2se.hr.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import ua.edu.sumdu.j2se.hr.dao.ImportDao;
import ua.edu.sumdu.j2se.hr.db.Database;
import ua.edu.sumdu.j2se.hr.json.HrSnapshot;
import ua.edu.sumdu.j2se.hr.service.HrService;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;

/**
 * Головне вікно: меню «Файл» (експорт та імпорт JSON), вкладки «Працівники» і «Підрозділи», рядок стану.
 */
public class MainWindow {

    private final Stage stage;
    private final HrService service;
    private final Database database;
    private final Label status = new Label();

    private EmployeesPane employeesPane;
    private DepartmentsPane departmentsPane;
    private TabPane tabs;
    private Tab employeesTab;

    public MainWindow(Stage stage, HrService service, Database database) {
        this.stage = stage;
        this.service = service;
        this.database = database;
    }

    public void show() {
        employeesPane = new EmployeesPane(service, this::setStatus);
        departmentsPane = new DepartmentsPane(service, this::setStatus, this::showEmployeesOf);
        employeesTab = new Tab("Працівники", employeesPane);
        Tab departmentsTab = new Tab("Підрозділи", departmentsPane);
        tabs = new TabPane(employeesTab, departmentsTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> refreshAll());

        BorderPane root = new BorderPane(tabs);
        root.setTop(createMenu());
        status.setPadding(new Insets(4, 8, 4, 8));
        root.setBottom(status);
        setStatus("Підключено: " + database.getUser() + " @ " + database.getUrl());

        stage.setTitle("HR Desktop - облік працівників і підрозділів (Варіант 2)");
        stage.setScene(new Scene(root, 1180, 680));
        stage.setMinWidth(900);
        stage.setMinHeight(520);
        stage.centerOnScreen();
        refreshAll();
    }

    private MenuBar createMenu() {
        MenuItem export = new MenuItem("Експорт у JSON...");
        export.setOnAction(e -> exportJson());
        MenuItem importItem = new MenuItem("Імпорт з JSON...");
        importItem.setOnAction(e -> importJson());
        MenuItem exit = new MenuItem("Вихід");
        exit.setOnAction(e -> stage.close());
        Menu file = new Menu("Файл", null, export, importItem, new SeparatorMenuItem(), exit);

        MenuItem refresh = new MenuItem("Оновити дані");
        refresh.setOnAction(e -> refreshAll());
        Menu view = new Menu("Вигляд", null, refresh);

        MenuItem about = new MenuItem("Про програму");
        about.setOnAction(e -> Ui.showInfo(stage, "Про програму", "HR Desktop",
                "Курсова робота з дисципліни «Об'єктно-орієнтоване програмування на мові Java», Варіант 2.\n"
                        + "Java 21, JavaFX, JDBC (PostgreSQL), Jackson."));
        Menu help = new Menu("Довідка", null, about);
        return new MenuBar(file, view, help);
    }

    private void refreshAll() {
        employeesPane.reload();
        departmentsPane.reload();
    }

    private void showEmployeesOf(Integer deptno) {
        tabs.getSelectionModel().select(employeesTab);
        employeesPane.filterByDepartment(deptno);
    }

    private void setStatus(String text) {
        status.setText(text);
    }

    private void exportJson() {
        FileChooser chooser = jsonChooser("Експорт у JSON");
        chooser.setInitialFileName("hr-export-" + LocalDate.now() + ".json");
        File file = chooser.showSaveDialog(stage);
        if (file != null) {
            exportTo(file);
        }
    }

    /**
     * Експортує дані у вказаний файл і показує результат.
     *
     * @param file файл JSON
     */
    public void exportTo(File file) {
        try {
            HrSnapshot snapshot = service.exportJson(file.toPath());
            setStatus("Експортовано у " + file.getName() + ": підрозділів " + snapshot.departments().size()
                    + ", працівників " + snapshot.employees().size() + ".");
            Ui.showInfo(stage, "Експорт", "Дані збережено у файл",
                    file.getAbsolutePath() + "\nПідрозділів: " + snapshot.departments().size()
                            + ", працівників: " + snapshot.employees().size() + ".");
        } catch (IOException e) {
            Ui.showError(stage, "Експорт", new RuntimeException("Не вдалося записати файл: " + e.getMessage()));
        } catch (RuntimeException e) {
            Ui.showError(stage, "Експорт", e);
        }
    }

    private void importJson() {
        File file = jsonChooser("Імпорт з JSON").showOpenDialog(stage);
        if (file != null) {
            importFrom(file);
        }
    }

    /**
     * Імпортує дані з вказаного файлу, оновлює таблиці та показує результат.
     *
     * @param file файл JSON
     */
    public void importFrom(File file) {
        try {
            ImportDao.Result result = service.importJson(file.toPath());
            refreshAll();
            setStatus("Імпортовано з " + file.getName() + ". " + result);
            Ui.showInfo(stage, "Імпорт", "Дані імпортовано з файлу " + file.getName(), result.toString());
        } catch (RuntimeException e) {
            Ui.showError(stage, "Імпорт", e);
        }
    }

    private static FileChooser jsonChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON (*.json)", "*.json"));
        File home = new File(System.getProperty("user.dir"));
        if (home.isDirectory()) {
            chooser.setInitialDirectory(home);
        }
        return chooser;
    }
}
