package ua.edu.sumdu.j2se.hr.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;
import ua.edu.sumdu.j2se.hr.model.Tenure;
import ua.edu.sumdu.j2se.hr.service.HrService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Вкладка «Працівники»: таблиця, пошук за посадою, фільтр за підрозділом, сортування за датою прийняття,
 * додавання, редагування, видалення та операції Варіанта 2.
 */
public class EmployeesPane extends BorderPane {

    private final HrService service;
    private final Consumer<String> status;

    private final TableView<Employee> table = new TableView<>();
    private final TextField jobSearch = new TextField();
    private final ComboBox<Department> departmentFilter = Ui.nullableCombo(List.of(), "Усі підрозділи",
            Department::toString);
    private final ComboBox<EmployeeFilter.HireDateSort> sort =
            new ComboBox<>(FXCollections.observableArrayList(EmployeeFilter.HireDateSort.values()));
    private final Label count = new Label();
    private boolean updatingFilters;

    public EmployeesPane(HrService service, Consumer<String> status) {
        this.service = service;
        this.status = status;
        buildTable();

        jobSearch.setPromptText("посада або її частина, напр. MAN");
        jobSearch.setPrefColumnCount(16);
        jobSearch.textProperty().addListener((obs, old, text) -> reloadEmployees());
        departmentFilter.setPrefWidth(230);
        departmentFilter.valueProperty().addListener((obs, old, value) -> reloadEmployees());
        sort.getSelectionModel().selectFirst();
        sort.valueProperty().addListener((obs, old, value) -> reloadEmployees());
        Button reset = new Button("Скинути");
        reset.setOnAction(e -> {
            updatingFilters = true;
            jobSearch.clear();
            departmentFilter.getSelectionModel().selectFirst();
            sort.getSelectionModel().selectFirst();
            updatingFilters = false;
            reloadEmployees();
        });
        HBox filters = new HBox(8, new Label("Пошук за посадою:"), jobSearch, new Label("Підрозділ:"),
                departmentFilter, new Label("Сортування:"), sort, reset);
        filters.setAlignment(Pos.CENTER_LEFT);

        Button add = new Button("Додати");
        add.setOnAction(e -> addEmployee());
        Button edit = new Button("Редагувати");
        edit.setOnAction(e -> editSelected());
        Button delete = new Button("Видалити");
        delete.setOnAction(e -> deleteSelected());
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        Button raise = new Button("Підвищити ЗП за стажем...");
        raise.setOnAction(e -> {
            new RaiseSalaryDialog(window(), service, departments()).showAndWait();
            reload();
        });
        Button longest = new Button("Найбільший стаж у підрозділі...");
        longest.setOnAction(e -> new LongestTenureDialog(window(), service, departments(),
                departmentFilter.getValue()).showAndWait());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, add, edit, delete, new Separator(javafx.geometry.Orientation.VERTICAL),
                raise, longest, spacer, count);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox top = new VBox(8, filters, actions);
        top.setPadding(new Insets(10, 10, 6, 10));
        setTop(top);
        setCenter(table);
        BorderPane.setMargin(table, new Insets(0, 10, 10, 10));
    }

    private void buildTable() {
        TableColumn<Employee, Integer> empno = new TableColumn<>("№");
        empno.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEmpno()));
        empno.setPrefWidth(60);
        TableColumn<Employee, String> ename = column("Ім'я", 140, e -> e.getEname());
        TableColumn<Employee, String> job = column("Посада", 100, e -> e.getJob());
        TableColumn<Employee, String> dept = column("Підрозділ", 150,
                e -> e.getDeptno() == null ? "-" : e.getDeptno() + " " + Ui.text(e.getDepartmentName()));
        TableColumn<Employee, String> mgr = column("Керівник", 130,
                e -> e.getMgr() == null ? "-" : e.getMgr() + " " + Ui.text(e.getManagerName()));
        TableColumn<Employee, LocalDate> hired = new TableColumn<>("Дата прийняття");
        hired.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getHiredate()));
        hired.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : Ui.date(item));
            }
        });
        hired.setPrefWidth(115);
        TableColumn<Employee, Tenure> tenure = new TableColumn<>("Стаж");
        tenure.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().tenureOn(service.today())));
        tenure.setPrefWidth(135);
        TableColumn<Employee, BigDecimal> sal = moneyColumn("Заробітна плата", Employee::getSal);
        TableColumn<Employee, BigDecimal> comm = moneyColumn("Комісійні", Employee::getComm);
        table.getColumns().add(empno);
        table.getColumns().add(ename);
        table.getColumns().add(job);
        table.getColumns().add(dept);
        table.getColumns().add(mgr);
        table.getColumns().add(hired);
        table.getColumns().add(tenure);
        table.getColumns().add(sal);
        table.getColumns().add(comm);
        table.setPlaceholder(new Label("Немає працівників, що відповідають умовам пошуку"));
        table.setRowFactory(tv -> {
            TableRow<Employee> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !row.isEmpty()) {
                    editSelected();
                }
            });
            return row;
        });
    }

    private static TableColumn<Employee, String> column(String title, double width,
                                                        java.util.function.Function<Employee, String> value) {
        TableColumn<Employee, String> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private static TableColumn<Employee, BigDecimal> moneyColumn(String title,
                                                                 java.util.function.Function<Employee, BigDecimal> value) {
        TableColumn<Employee, BigDecimal> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(value.apply(c.getValue())));
        column.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : Ui.money(item));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        column.setPrefWidth(115);
        return column;
    }

    /** Оновлює список підрозділів у фільтрі та таблицю працівників (умови пошуку зберігаються). */
    public void reload() {
        Department selected = departmentFilter.getValue();
        Integer deptno = selected == null ? null : selected.getDeptno();
        try {
            updatingFilters = true;
            List<Department> all = service.findDepartments();
            departmentFilter.getItems().setAll(FXCollections.observableArrayList());
            departmentFilter.getItems().add(null);
            departmentFilter.getItems().addAll(all);
            selectDepartment(deptno);
        } catch (RuntimeException e) {
            Ui.showError(window(), "Підрозділи", e);
        } finally {
            updatingFilters = false;
        }
        reloadEmployees();
    }

    /**
     * Показує працівників вибраного підрозділу (перехід з вкладки «Підрозділи»).
     *
     * @param deptno номер підрозділу
     */
    public void filterByDepartment(Integer deptno) {
        updatingFilters = true;
        jobSearch.clear();
        selectDepartment(deptno);
        updatingFilters = false;
        reloadEmployees();
    }

    private void selectDepartment(Integer deptno) {
        departmentFilter.getSelectionModel().selectFirst();
        if (deptno == null) {
            return;
        }
        for (Department d : departmentFilter.getItems()) {
            if (d != null && d.getDeptno() == deptno) {
                departmentFilter.getSelectionModel().select(d);
            }
        }
    }

    private void reloadEmployees() {
        if (updatingFilters) {
            return;
        }
        Department d = departmentFilter.getValue();
        EmployeeFilter filter = new EmployeeFilter(jobSearch.getText(), d == null ? null : d.getDeptno(),
                sort.getValue());
        Employee selected = table.getSelectionModel().getSelectedItem();
        try {
            List<Employee> found = service.findEmployees(filter);
            table.getItems().setAll(found);
            count.setText("Показано працівників: " + found.size());
            if (selected != null) {
                for (Employee e : found) {
                    if (e.getEmpno() == selected.getEmpno()) {
                        table.getSelectionModel().select(e);
                    }
                }
            }
        } catch (RuntimeException e) {
            table.getItems().clear();
            count.setText("");
            Ui.showError(window(), "Працівники", e);
        }
    }

    private List<Department> departments() {
        List<Department> result = new java.util.ArrayList<>();
        for (Department d : departmentFilter.getItems()) {
            if (d != null) {
                result.add(d);
            }
        }
        return result;
    }

    private List<Employee> allEmployees() {
        return service.findEmployees(EmployeeFilter.all());
    }

    private void addEmployee() {
        try {
            Employee draft = new Employee();
            draft.setEmpno(service.suggestEmpno());
            draft.setHiredate(service.today());
            Department d = departmentFilter.getValue();
            if (d != null) {
                draft.setDeptno(d.getDeptno());
            }
            EmployeeDialog dialog = new EmployeeDialog(window(), "Новий працівник", draft, true,
                    allEmployees(), departments(), service.findJobs(), service.today(), service::addEmployee);
            Optional<Employee> saved = dialog.showAndWait();
            if (saved.isPresent()) {
                reload();
                status.accept("Додано працівника " + saved.get().getEmpno() + " " + saved.get().getEname() + ".");
            }
        } catch (RuntimeException e) {
            Ui.showError(window(), "Додавання працівника", e);
        }
    }

    private void editSelected() {
        Employee selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            EmployeeDialog dialog = new EmployeeDialog(window(), "Редагування працівника " + selected.getEmpno(),
                    selected.copy(), false, allEmployees(), departments(), service.findJobs(), service.today(),
                    service::updateEmployee);
            Optional<Employee> saved = dialog.showAndWait();
            if (saved.isPresent()) {
                reload();
                status.accept("Збережено зміни працівника " + saved.get().getEmpno() + " "
                        + saved.get().getEname() + ".");
            }
        } catch (RuntimeException e) {
            Ui.showError(window(), "Редагування працівника", e);
        }
    }

    private void deleteSelected() {
        Employee selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            int subordinates = service.countSubordinates(selected.getEmpno());
            String text = "Працівника буде видалено з бази даних.";
            if (subordinates > 0) {
                text += "\nУ нього є підлеглі (" + subordinates + "): вони перейдуть до "
                        + (selected.getMgr() == null ? "стану «без керівника»"
                        : "його керівника " + selected.getMgr() + " " + Ui.text(selected.getManagerName())) + ".";
            }
            if (!Ui.confirm(window(), "Видалення працівника", "Видалити " + selected.getEmpno() + " "
                    + selected.getEname() + "?", text)) {
                return;
            }
            int reassigned = service.deleteEmployee(selected.getEmpno());
            reload();
            status.accept("Видалено працівника " + selected.getEmpno() + " " + selected.getEname()
                    + (reassigned > 0 ? "; підлеглих передано іншому керівнику: " + reassigned : "") + ".");
        } catch (RuntimeException e) {
            Ui.showError(window(), "Видалення працівника", e);
            reload();
        }
    }

    private Window window() {
        return getScene() == null ? null : getScene().getWindow();
    }
}
