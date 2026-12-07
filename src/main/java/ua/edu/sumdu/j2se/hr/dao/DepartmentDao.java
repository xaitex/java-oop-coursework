package ua.edu.sumdu.j2se.hr.dao;

import ua.edu.sumdu.j2se.hr.model.Department;

import java.util.List;
import java.util.Optional;

/**
 * Доступ до таблиці підрозділів {@code Dept}.
 */
public interface DepartmentDao {

    /**
     * @return усі підрозділи за зростанням номера, з кількістю працівників у кожному
     */
    List<Department> findAll();

    /**
     * @param deptno номер підрозділу
     * @return підрозділ або порожній результат
     */
    Optional<Department> findById(int deptno);

    /**
     * Додає підрозділ.
     *
     * @param department новий підрозділ
     */
    void insert(Department department);

    /**
     * Оновлює назву та розташування підрозділу (номер - ключ, не змінюється).
     *
     * @param department підрозділ з новими даними
     * @return {@code true}, якщо рядок знайдено й оновлено
     */
    boolean update(Department department);

    /**
     * Видаляє підрозділ.
     *
     * @param deptno номер підрозділу
     * @return {@code true}, якщо рядок знайдено й видалено
     */
    boolean delete(int deptno);

    /**
     * @param deptno номер підрозділу
     * @return кількість працівників підрозділу
     */
    int countEmployees(int deptno);
}
