package ua.edu.sumdu.j2se.hr.model;

/**
 * Умови вибірки списку працівників: пошук за посадою, фільтр за підрозділом і сортування
 * за датою прийняття на роботу.
 *
 * @param jobFragment  посада або її фрагмент (без урахування регістру); порожній рядок або null - без пошуку
 * @param deptno       номер підрозділу; null - усі підрозділи
 * @param hireDateSort порядок сортування за датою прийняття на роботу
 */
public record EmployeeFilter(String jobFragment, Integer deptno, HireDateSort hireDateSort) {

    /** Порядок сортування за датою прийняття на роботу. */
    public enum HireDateSort {
        /** Спочатку ті, хто працює найдовше. */
        OLDEST_FIRST("Дата прийняття: від найдавнішої"),
        /** Спочатку нові працівники. */
        NEWEST_FIRST("Дата прийняття: від найновішої");

        private final String label;

        HireDateSort(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public EmployeeFilter {
        jobFragment = jobFragment == null ? "" : jobFragment.trim();
        if (hireDateSort == null) {
            hireDateSort = HireDateSort.OLDEST_FIRST;
        }
    }

    /** Фільтр без умов: усі працівники, від найдавнішої дати прийняття. */
    public static EmployeeFilter all() {
        return new EmployeeFilter("", null, HireDateSort.OLDEST_FIRST);
    }
}
