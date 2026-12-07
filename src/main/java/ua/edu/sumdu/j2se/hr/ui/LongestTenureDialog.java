package ua.edu.sumdu.j2se.hr.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.service.HrService;

import java.util.List;

/**
 * Варіант 2: працівник з найбільшим стажем роботи у вибраному підрозділі.
 * Результат оновлюється одразу після вибору підрозділу.
 */
public class LongestTenureDialog extends Dialog<Void> {

    private final HrService service;
    private final ComboBox<Department> dept = new ComboBox<>();
    private final VBox result = new VBox(10);

    public LongestTenureDialog(Window owner, HrService service, List<Department> departments, Department initial) {
        this.service = service;
        initOwner(owner);
        setTitle("Найбільший стаж у підрозділі");
        setHeaderText("Оберіть підрозділ");
        dept.getItems().setAll(departments);
        dept.setPrefWidth(260);
        dept.valueProperty().addListener((obs, old, value) -> show(value));

        HBox choose = new HBox(8, new Label("Підрозділ:"), dept);
        choose.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(14, choose, result);
        content.setPadding(new Insets(10));
        content.setPrefWidth(460);
        content.setMinHeight(240);
        getDialogPane().setContent(content);
        getDialogPane().getButtonTypes().add(new ButtonType("Закрити", ButtonBar.ButtonData.CANCEL_CLOSE));

        if (initial != null) {
            for (Department d : departments) {
                if (d.getDeptno() == initial.getDeptno()) {
                    dept.setValue(d);
                }
            }
        } else if (!departments.isEmpty()) {
            dept.setValue(departments.get(0));
        }
    }

    private void show(Department d) {
        result.getChildren().clear();
        if (d == null) {
            return;
        }
        try {
            List<HrService.TenureInfo> found = service.longestTenure(d.getDeptno());
            if (found.isEmpty()) {
                result.getChildren().add(new Label("У підрозділі " + d.getDname() + " немає працівників."));
                return;
            }
            if (found.size() > 1) {
                result.getChildren().add(new Label("Однаковий найбільший стаж мають " + found.size()
                        + " " + employeesWord(found.size()) + ":"));
            }
            for (HrService.TenureInfo info : found) {
                result.getChildren().add(card(info));
            }
        } catch (RuntimeException e) {
            Label error = Ui.errorLabel();
            error.setText(e.getMessage());
            result.getChildren().add(error);
        }
        if (getDialogPane().getScene() != null) {
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    /** Форма слова «працівник» після числа: 2 працівники, 5 працівників, 21 працівник. */
    static String employeesWord(int n) {
        int lastTwo = n % 100;
        int last = n % 10;
        if (lastTwo >= 11 && lastTwo <= 14) {
            return "працівників";
        }
        if (last == 1) {
            return "працівник";
        }
        return last >= 2 && last <= 4 ? "працівники" : "працівників";
    }

    private static GridPane card(HrService.TenureInfo info) {
        Employee e = info.employee();
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(4);
        grid.setPadding(new Insets(10));
        grid.setStyle("-fx-border-color: #b0bec5; -fx-border-radius: 4; -fx-background-color: #f5f8fa;");
        Label name = new Label(e.getEmpno() + " " + e.getEname());
        name.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        grid.add(name, 0, 0, 2, 1);
        grid.addRow(1, new Label("Посада:"), new Label(Ui.text(e.getJob())));
        grid.addRow(2, new Label("Дата прийняття:"), new Label(Ui.date(e.getHiredate())));
        Label tenure = new Label(info.tenure().toString());
        tenure.setStyle("-fx-font-weight: bold;");
        grid.addRow(3, new Label("Стаж:"), tenure);
        grid.addRow(4, new Label("Заробітна плата:"), new Label(Ui.money(e.getSal())));
        grid.addRow(5, new Label("Керівник:"), new Label(e.getMgr() == null ? "-"
                : e.getMgr() + " " + Ui.text(e.getManagerName())));
        return grid;
    }
}
