package ua.edu.sumdu.j2se.hr.ui;

/**
 * Запуск командою {@code java -cp ...} без параметрів модулів JavaFX
 * (клас, що успадковує Application, не можна запускати так безпосередньо).
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        HrApp.main(args);
    }
}
