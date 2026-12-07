package ua.edu.sumdu.j2se.hr.dao;

import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.model.EmployeeFilter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Доступ до таблиці працівників {@code Emp}.
 */
public interface EmployeeDao {

    /**
     * Повертає працівників за умовами пошуку, фільтрації та сортування.
     *
     * @param filter посада (фрагмент), підрозділ, порядок сортування за датою прийняття
     * @return список працівників з назвою підрозділу та ім'ям керівника
     */
    List<Employee> find(EmployeeFilter filter);

    /**
     * @param empno номер працівника
     * @return працівник або порожній результат
     */
    Optional<Employee> findById(int empno);

    /**
     * @return різні посади, що є в таблиці, за абеткою (підказки для пошуку)
     */
    List<String> findJobs();

    /**
     * @return найменший вільний номер, більший за всі наявні (підказка для нового працівника)
     */
    int nextEmpno();

    /**
     * Додає працівника.
     *
     * @param employee новий працівник
     */
    void insert(Employee employee);

    /**
     * Оновлює дані працівника (номер - ключ, не змінюється).
     *
     * @param employee працівник з новими даними
     * @return {@code true}, якщо рядок знайдено й оновлено
     */
    boolean update(Employee employee);

    /**
     * Видаляє працівника в одній транзакції. Його підлеглі переходять до його керівника, тому
     * каскадне видалення {@code ON DELETE CASCADE} зовнішнього ключа {@code fk_Self} не зачіпає інших працівників.
     *
     * @param empno номер працівника
     * @return кількість підлеглих, переданих іншому керівнику
     * @throws ua.edu.sumdu.j2se.hr.db.DataAccessException якщо працівника не знайдено
     */
    int delete(int empno);

    /**
     * @param empno номер працівника
     * @return кількість його безпосередніх підлеглих
     */
    int countSubordinates(int empno);

    /**
     * Повертає працівників, прийнятих на роботу не пізніше заданої дати (тобто зі стажем не менше заданого).
     *
     * @param date   крайня дата прийняття
     * @param deptno підрозділ або null - усі підрозділи
     * @return працівники, у яких задано заробітну плату
     */
    List<Employee> findHiredOnOrBefore(LocalDate date, Integer deptno);

    /**
     * Підвищує заробітну плату на відсоток одним запитом UPDATE.
     *
     * @param date    крайня дата прийняття
     * @param deptno  підрозділ або null - усі підрозділи
     * @param percent відсоток підвищення
     * @return кількість оновлених рядків
     */
    int raiseSalary(LocalDate date, Integer deptno, BigDecimal percent);

    /**
     * Повертає працівника (або кількох з однаковою датою) з найбільшим стажем у підрозділі.
     *
     * @param deptno номер підрозділу
     * @return працівники з найранішою датою прийняття; порожній список, якщо в підрозділі нікого немає
     */
    List<Employee> findLongestTenure(int deptno);
}
