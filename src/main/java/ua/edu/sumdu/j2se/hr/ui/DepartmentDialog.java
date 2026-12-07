package ua.edu.sumdu.j2se.hr.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import ua.edu.sumdu.j2se.hr.db.DataAccessException;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.service.InputParser;
import ua.edu.sumdu.j2se.hr.service.ValidationException;
import ua.edu.sumdu.j2se.hr.service.Validators;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Форма додавання та редагування підрозділу.
 */
public class DepartmentDialog extends Dialog<Department> {

    private final TextField deptno = new TextField();
    private final TextField dname = new TextField();
    private final TextField loc = new TextField();
    private final Label errors = Ui.errorLabel();
    private Department saved;

    public DepartmentDialog(Window owner, String title, Department draft, boolean isNew, Consumer<Department> saver) {
        initOwner(owner);
        setTitle(title);
        setHeaderText(isNew ? "Введіть дані нового підрозділу" : draft.toString());
        deptno.setText(isNew && draft.getDeptno() == 0 ? "" : String.valueOf(draft.getDeptno()));
        deptno.setDisable(!isNew);
        dname.setText(Ui.text(draft.getDname()));
        loc.setText(Ui.text(draft.getLoc()));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(6);
        form.addRow(0, new Label("Номер (deptno):"), deptno);
        form.add(Ui.hint("від 1 до " + Validators.MAX_DEPTNO + "; працівників можна призначити лише до номерів до "
                + Validators.MAX_EMP_DEPTNO), 1, 1);
        form.addRow(2, new Label("Назва (dname):"), dname);
        form.add(Ui.hint("до " + Validators.DNAME_LENGTH + " символів, унікальна"), 1, 3);
        form.addRow(4, new Label("Розташування (loc):"), loc);
        form.add(Ui.hint("до " + Validators.LOC_LENGTH + " символів, необов'язково"), 1, 5);
        for (TextField field : List.of(deptno, dname, loc)) {
            field.textProperty().addListener((obs, old, now) -> errors.setText(""));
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
                List<String> problems = new ArrayList<>();
                int number = InputParser.parseInt(deptno.getText(), "Номер", problems);
                Validators.requireValid(problems);
                Department result = new Department(number, InputParser.trimToNull(dname.getText()),
                        InputParser.trimToNull(loc.getText()));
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
}
