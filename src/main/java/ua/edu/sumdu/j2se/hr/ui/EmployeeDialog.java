package ua.edu.sumdu.j2se.hr.ui;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.service.InputParser;
import ua.edu.sumdu.j2se.hr.service.ValidationException;
import ua.edu.sumdu.j2se.hr.service.Validators;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Форма додавання та редагування працівника. Значення перевіряються під час натискання «Зберегти»;
 * якщо є помилки, вони показуються у формі, і вікно не закривається.
 */
public class EmployeeDialog extends Dialog<Employee> {

    private final TextField empno = new TextField();
    private final TextField ename = new TextField();
    private final ComboBox<String> job = new ComboBox<>();
    private final ComboBox<Employee> mgr;
    private final DatePicker hiredate = new DatePicker();
    private final TextField sal = new TextField();
    private final TextField comm = new TextField();
    private final ComboBox<Department> dept;
    private final Label errors = Ui.errorLabel();
    private final LocalDate today;
    private Employee saved;

    /**
     * @param owner       вікно-власник
     * @param title       заголовок
     * @param draft       початкові значення (копія працівника або заготовка нового)
     * @param isNew       {@code true} - новий працівник (номер можна змінити)
     * @param employees   усі працівники (для вибору керівника)
     * @param departments підрозділи
     * @param jobs        наявні посади (підказки)
     * @param today       поточна дата
     * @param saver       збереження (сервіс); винятки показуються у формі
     */
    public EmployeeDialog(Window owner, String title, Employee draft, boolean isNew, List<Employee> employees,
                          List<Department> departments, List<String> jobs, LocalDate today,
                          Consumer<Employee> saver) {
        this.today = today;
        initOwner(owner);
        setTitle(title);
        setHeaderText(isNew ? "Введіть дані нового працівника" : draft.getEmpno() + " " + draft.getEname());

        List<Employee> managers = new ArrayList<>();
        for (Employee e : employees) {
            if (e.getEmpno() != draft.getEmpno()) {
                managers.add(e);
            }
        }
        mgr = Ui.nullableCombo(managers, "без керівника", Employee::toString);
        dept = Ui.nullableCombo(departments, "без підрозділу", Department::toString);
        job.setItems(FXCollections.observableArrayList(jobs));
        job.setEditable(true);

        empno.setText(String.valueOf(draft.getEmpno()));
        empno.setDisable(!isNew);
        ename.setText(Ui.text(draft.getEname()));
        job.setValue(draft.getJob());
        hiredate.setValue(draft.getHiredate());
        hiredate.setConverter(dateConverter());
        hiredate.setPromptText("дд.мм.рррр");
        sal.setText(Ui.money(draft.getSal()));
        comm.setText(Ui.money(draft.getComm()));
        select(mgr, draft.getMgr() == null ? -1 : draft.getMgr(), true);
        select(dept, draft.getDeptno() == null ? -1 : draft.getDeptno(), false);
        mgr.setPrefWidth(260);
        dept.setPrefWidth(260);
        job.setPrefWidth(260);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(6);
        int row = 0;
        form.addRow(row++, new Label("Номер (empno):"), empno);
        form.addRow(row++, new Label("Ім'я (ename):"), ename);
        form.add(Ui.hint("до " + Validators.ENAME_LENGTH + " символів"), 1, row++);
        form.addRow(row++, new Label("Посада (job):"), job);
        form.add(Ui.hint("до " + Validators.JOB_LENGTH + " символів, можна вибрати зі списку"), 1, row++);
        form.addRow(row++, new Label("Керівник (mgr):"), mgr);
        form.addRow(row++, new Label("Дата прийняття:"), hiredate);
        form.addRow(row++, new Label("Заробітна плата:"), sal);
        form.addRow(row++, new Label("Комісійні:"), comm);
        form.add(Ui.hint("необов'язково; суми до " + Validators.MAX_MONEY + ", роздільник - крапка або кома"),
                1, row++);
        form.addRow(row++, new Label("Підрозділ:"), dept);
        form.add(Ui.hint("працівника можна призначити лише до підрозділу з номером до "
                + Validators.MAX_EMP_DEPTNO), 1, row);

        // Повідомлення про помилку зникає, щойно користувач почав виправляти дані
        for (javafx.beans.value.ObservableValue<?> value : List.of(empno.textProperty(), ename.textProperty(),
                job.getEditor().textProperty(), mgr.valueProperty(), hiredate.getEditor().textProperty(),
                sal.textProperty(), comm.textProperty(), dept.valueProperty())) {
            value.addListener((obs, old, now) -> errors.setText(""));
        }

        VBox content = new VBox(10, form, errors);
        content.setPadding(new Insets(10));
        getDialogPane().setContent(content);

        ButtonType save = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(save, cancel);
        Node saveButton = getDialogPane().lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Employee result = read();
                saver.accept(result);
                saved = result;
            } catch (ValidationException | DataAccessException e) {
                errors.setText(e.getMessage());
                getDialogPane().getScene().getWindow().sizeToScene();
                event.consume();
            }
        });
        setResultConverter(button -> button == save ? saved : null);
    }

    /**
     * Зчитує значення полів. Помилки розбору чисел і дати та помилки перевірки {@link Validators}
     * збираються в один список, щоб користувач побачив усі проблеми форми одразу.
     */
    private Employee read() {
        List<String> problems = new ArrayList<>();
        int number = InputParser.parseInt(empno.getText(), "Номер", problems);
        BigDecimal salary = InputParser.parseDecimal(sal.getText(), "Заробітна плата", true, problems);
        BigDecimal commission = InputParser.parseDecimal(comm.getText(), "Комісійні", false, problems);
        LocalDate date = hiredate.getValue();
        String typedDate = hiredate.getEditor().getText();
        if (typedDate != null && !typedDate.isBlank()) {
            try {
                date = LocalDate.parse(typedDate.trim(), Ui.DATE);
            } catch (DateTimeParseException e) {
                date = null;
                problems.add("Дата прийняття: введіть існуючу дату у форматі дд.мм.рррр, введено «"
                        + typedDate.trim() + "».");
            }
        }
        boolean badSalary = salary == null && !sal.getText().isBlank();
        boolean badDate = date == null && typedDate != null && !typedDate.isBlank();
        Employee manager = mgr.getValue();
        Department department = dept.getValue();
        String jobText = job.getEditor().getText();
        Employee result = new Employee(number, InputParser.trimToNull(ename.getText()), InputParser.trimToNull(jobText),
                manager == null ? null : manager.getEmpno(), date, salary, commission,
                department == null ? null : department.getDeptno());
        for (String error : Validators.check(result, today)) {
            boolean repeatsParseError = (badSalary && error.startsWith("Заробітну плату не вказано"))
                    || (badDate && error.startsWith("Дату прийняття на роботу не вказано"))
                    || (number == 0 && error.startsWith("Номер працівника"));
            if (!repeatsParseError) {
                problems.add(error);
            }
        }
        Validators.requireValid(problems);
        return result;
    }

    private static <T> void select(ComboBox<T> combo, int key, boolean employee) {
        for (T item : combo.getItems()) {
            if (item instanceof Employee e && employee && e.getEmpno() == key) {
                combo.getSelectionModel().select(item);
            } else if (item instanceof Department d && !employee && d.getDeptno() == key) {
                combo.getSelectionModel().select(item);
            }
        }
    }

    private static StringConverter<LocalDate> dateConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return Ui.date(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), Ui.DATE);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        };
    }
}
