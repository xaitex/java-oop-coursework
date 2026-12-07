package ua.edu.sumdu.j2se.hr.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.service.HrService;
import ua.edu.sumdu.j2se.hr.service.InputParser;
import ua.edu.sumdu.j2se.hr.service.Validators;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Варіант 2: підвищення заробітної плати працівникам із заданим стажем на заданий відсоток.
 * Спочатку показується попередній перегляд (кого зачепить і нові суми), зміни в базі - лише після підтвердження.
 */
public class RaiseSalaryDialog extends Dialog<Void> {

    private final HrService service;
    private final TextField years = new TextField("10");
    private final TextField percent = new TextField("5");
    private final ComboBox<Department> dept;
    private final TableView<HrService.RaiseLine> table = new TableView<>();
    private final Label summary = new Label();
    private final Label errors = Ui.errorLabel();
    private final Button apply = new Button("Застосувати підвищення");
    private HrService.RaisePreview preview;

    public RaiseSalaryDialog(Window owner, HrService service, List<Department> departments) {
        this.service = service;
        initOwner(owner);
        setTitle("Підвищення заробітної плати за стажем");
        setHeaderText("Працівники зі стажем не менше заданого отримають підвищення на заданий відсоток");
        dept = Ui.nullableCombo(departments, "усі підрозділи", Department::toString);
        years.setPrefColumnCount(4);
        percent.setPrefColumnCount(5);

        Button show = new Button("Переглянути");
        show.setDefaultButton(true);
        show.setOnAction(e -> showPreview());
        apply.setDisable(true);
        apply.setOnAction(e -> applyRaise());
        years.textProperty().addListener((o, a, b) -> apply.setDisable(true));
        percent.textProperty().addListener((o, a, b) -> apply.setDisable(true));
        dept.valueProperty().addListener((o, a, b) -> apply.setDisable(true));

        HBox params = new HBox(8, new Label("Стаж не менше (повних років):"), years, new Label("Відсоток:"),
                percent, new Label("Підрозділ:"), dept, show);
        params.setAlignment(Pos.CENTER_LEFT);

        table.getColumns().add(column("№", 55, l -> String.valueOf(l.employee().getEmpno())));
        table.getColumns().add(column("Ім'я", 120, l -> l.employee().getEname()));
        table.getColumns().add(column("Посада", 95, l -> l.employee().getJob()));
        table.getColumns().add(column("Підрозділ", 120, l -> l.employee().getDeptno() == null ? "-"
                : l.employee().getDeptno() + " " + Ui.text(l.employee().getDepartmentName())));
        table.getColumns().add(column("Дата прийняття", 105, l -> Ui.date(l.employee().getHiredate())));
        table.getColumns().add(column("Стаж", 130, l -> l.tenure().toString()));
        table.getColumns().add(column("Було", 90, l -> Ui.money(l.oldSalary())));
        table.getColumns().add(column("Стане", 90, l -> Ui.money(l.newSalary())));
        table.setPlaceholder(new Label("Натисніть «Переглянути»"));
        table.setPrefSize(860, 320);

        HBox bottom = new HBox(12, summary, apply);
        bottom.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10, params, Ui.hint("Стаж рахується на сьогодні; зарплата округлюється до копійок. "
                + "Нова сума не може перевищувати " + Validators.MAX_MONEY + "."), table, bottom, errors);
        content.setPadding(new Insets(10));
        getDialogPane().setContent(content);
        getDialogPane().getButtonTypes().add(new ButtonType("Закрити", ButtonBar.ButtonData.CANCEL_CLOSE));
    }

    private static TableColumn<HrService.RaiseLine, String> column(String title, double width,
                                                                   Function<HrService.RaiseLine, String> value) {
        TableColumn<HrService.RaiseLine, String> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private void showPreview() {
        errors.setText("");
        preview = null;
        apply.setDisable(true);
        try {
            List<String> problems = new ArrayList<>();
            int minYears = InputParser.parseInt(years.getText(), "Стаж", problems);
            BigDecimal p = InputParser.parseDecimal(percent.getText(), "Відсоток", true, problems);
            Validators.requireValid(problems);
            Department d = dept.getValue();
            preview = service.previewRaise(minYears, d == null ? null : d.getDeptno(), p);
            table.getItems().setAll(preview.lines());
            summary.setText("Працівників: " + preview.lines().size() + " (прийняті до " + Ui.date(preview.hiredOnOrBefore())
                    + " включно), загальне збільшення фонду: " + Ui.money(preview.totalIncrease()));
            apply.setDisable(preview.lines().isEmpty());
        } catch (RuntimeException e) {
            table.getItems().clear();
            summary.setText("");
            errors.setText(e.getMessage());
        }
    }

    private void applyRaise() {
        if (preview == null) {
            return;
        }
        if (!Ui.confirm(getOwner(), "Підвищення заробітної плати", "Підвищити заробітну плату на "
                        + preview.percent().stripTrailingZeros().toPlainString() + "% для " + preview.lines().size()
                        + " працівників?", "Зміни буде записано в базу даних.")) {
            return;
        }
        try {
            int updated = service.applyRaise(preview);
            Ui.showInfo(getOwner(), "Підвищення заробітної плати", "Готово",
                    "Оновлено записів у базі: " + updated + ".");
            showPreview();
            apply.setDisable(true);
        } catch (RuntimeException e) {
            errors.setText(e.getMessage());
        }
    }
}
