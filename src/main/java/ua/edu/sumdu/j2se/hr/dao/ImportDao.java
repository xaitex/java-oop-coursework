package ua.edu.sumdu.j2se.hr.dao;

import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;

import java.util.List;

/**
 * Запис імпортованих даних у базу однією транзакцією.
 */
public interface ImportDao {

    /**
     * Результат імпорту: скільки записів додано і скільки оновлено.
     */
    record Result(int departmentsInserted, int departmentsUpdated, int employeesInserted, int employeesUpdated) {

        @Override
        public String toString() {
            return "Підрозділи: додано " + departmentsInserted + ", оновлено " + departmentsUpdated
                    + ". Працівники: додано " + employeesInserted + ", оновлено " + employeesUpdated + ".";
        }
    }

    /**
     * Додає нові або оновлює наявні (за ключем) підрозділи та працівників. Записи бази, яких немає у файлі,
     * не змінюються. Якщо хоч один запис не вдалося зберегти, вся транзакція відкочується.
     *
     * @param departments підрозділи
     * @param employees   працівники
     * @return кількість доданих і оновлених записів
     */
    Result importAll(List<Department> departments, List<Employee> employees);
}
