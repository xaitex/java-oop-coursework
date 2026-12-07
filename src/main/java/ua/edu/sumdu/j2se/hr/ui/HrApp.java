package ua.edu.sumdu.j2se.hr.ui;

import javafx.application.Application;
import javafx.stage.Stage;
import ua.edu.sumdu.j2se.hr.dao.JdbcDepartmentDao;
import ua.edu.sumdu.j2se.hr.dao.JdbcEmployeeDao;
import ua.edu.sumdu.j2se.hr.dao.JdbcImportDao;
import ua.edu.sumdu.j2se.hr.db.Database;
import ua.edu.sumdu.j2se.hr.service.HrService;

import java.time.Clock;

/**
 * Точка входу JavaFX: спочатку вікно входу, після успішного підключення - головне вікно.
 * Тут же створюються та зв'язуються між собою об'єкти шарів застосунку.
 */
public class HrApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("HR Desktop - підключення до бази даних");
        LoginView login = new LoginView(stage, this::openMain);
        login.show();
    }

    private void openMain(Stage stage, Database database) {
        HrService service = new HrService(new JdbcEmployeeDao(database), new JdbcDepartmentDao(database),
                new JdbcImportDao(database), Clock.systemDefaultZone());
        MainWindow main = new MainWindow(stage, service, database);
        main.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
