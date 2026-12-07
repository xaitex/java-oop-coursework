package ua.edu.sumdu.j2se.hr.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Window;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.service.HrService;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Вкладка «Підрозділи»: таблиця з кількістю працівників, додавання, редагування, видалення
 * та перехід до списку працівників підрозділу.
 */
public class DepartmentsPane extends BorderPane {

    private final HrService service;
    private final Consumer<String> status;
    private final Consumer<Integer> showEmployees;
    private final TableView<Department> table = new TableView<>();
    private final Label count = new Label();

    public DepartmentsPane(HrService service, Consumer<String> status, Consumer<Integer> showEmployees) {
        this.service = service;
        this.status = status;
        this.showEmployees = showEmployees;

        TableColumn<Department, Integer> deptno = new TableColumn<>("№");
        deptno.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getDeptno()));
        deptno.setPrefWidth(70);
        TableColumn<Department, String> dname = new TableColumn<>("Назва");
        dname.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDname()));
        dname.setPrefWidth(200);
        TableColumn<Department, String> loc = new TableColumn<>("Розташування");
        loc.setCellValueFactory(c -> new ReadOnlyStringWrapper(Ui.text(c.getValue().getLoc())));
        loc.setPrefWidth(180);
        TableColumn<Department, Integer> employees = new TableColumn<>("Працівників");
        employees.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEmployeeCount()));
        employees.setPrefWidth(110);
        table.getColumns().add(deptno);
        table.getColumns().add(dname);
        table.getColumns().add(loc);
        table.getColumns().add(employees);
        table.setPlaceholder(new Label("Підрозділів немає"));
        table.setRowFactory(tv -> {
            TableRow<Department> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !row.isEmpty()) {
                    editSelected();
                }
            });
            return row;
        });

        Button add = new Button("Додати");
        add.setOnAction(e -> addDepartment());
        Button edit = new Button("Редагувати");
        edit.setOnAction(e -> editSelected());
        Button delete = new Button("Видалити");
        delete.setOnAction(e -> deleteSelected());
        Button show = new Button("Показати працівників");
        show.setOnAction(e -> {
            Department d = table.getSelectionModel().getSelectedItem();
            if (d != null) {
                showEmployees.accept(d.getDeptno());
            }
        });
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        show.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, add, edit, delete, show, spacer, count);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setPadding(new Insets(10, 10, 6, 10));
        setTop(actions);
        setCenter(table);
        BorderPane.setMargin(table, new Insets(0, 10, 10, 10));
    }

    public void reload() {
        Department selected = table.getSelectionModel().getSelectedItem();
        try {
            List<Department> all = service.findDepartments();
            table.getItems().setAll(all);
            count.setText("Підрозділів: " + all.size());
            if (selected != null) {
                for (Department d : all) {
                    if (d.getDeptno() == selected.getDeptno()) {
                        table.getSelectionModel().select(d);
                    }
                }
            }
        } catch (RuntimeException e) {
            Ui.showError(window(), "Підрозділи", e);
        }
    }

    private void addDepartment() {
        DepartmentDialog dialog = new DepartmentDialog(window(), "Новий підрозділ", new Department(), true,
                service::addDepartment);
        Optional<Department> saved = dialog.showAndWait();
        if (saved.isPresent()) {
            reload();
            status.accept("Додано підрозділ " + saved.get() + ".");
        }
    }

    private void editSelected() {
        Department selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        DepartmentDialog dialog = new DepartmentDialog(window(), "Редагування підрозділу", selected.copy(), false,
                service::updateDepartment);
        Optional<Department> saved = dialog.showAndWait();
        if (saved.isPresent()) {
            reload();
            status.accept("Збережено зміни підрозділу " + saved.get() + ".");
        }
    }

    private void deleteSelected() {
        Department selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if (!Ui.confirm(window(), "Видалення підрозділу", "Видалити підрозділ " + selected + "?",
                "Підрозділ буде видалено з бази даних.")) {
            return;
        }
        try {
            service.deleteDepartment(selected.getDeptno());
            reload();
            status.accept("Видалено підрозділ " + selected + ".");
        } catch (RuntimeException e) {
            Ui.showError(window(), "Видалення підрозділу", e);
        }
    }

    private Window window() {
        return getScene() == null ? null : getScene().getWindow();
    }
}
