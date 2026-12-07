package ua.edu.sumdu.j2se.hr.json;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.edu.sumdu.j2se.hr.model.Department;
import ua.edu.sumdu.j2se.hr.model.Employee;
import ua.edu.sumdu.j2se.hr.service.ValidationException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonFilesTest {

    private static HrSnapshot sample() {
        List<Department> departments = List.of(new Department(10, "ACCOUNTING", "NEW_YORK"),
                new Department(70, "IT", null));
        List<Employee> employees = List.of(
                new Employee(7839, "KING", "PRESIDENT", null, LocalDate.of(2011, 11, 17),
                        new BigDecimal("5000.00"), null, 10),
                new Employee(7934, "MILLER", "CLERK", 7839, LocalDate.of(2012, 1, 23),
                        new BigDecimal("1300.00"), new BigDecimal("0.00"), null));
        return HrSnapshot.of(departments, employees, LocalDateTime.of(2026, 12, 7, 10, 30));
    }

    @Test
    void writeAndReadGiveSameData(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("hr.json");
        JsonFiles.write(sample(), file);
        HrSnapshot back = JsonFiles.read(file);
        assertEquals(sample(), back);
        assertEquals(sample().departmentModels(), back.departmentModels());
        assertEquals(sample().employeeModels(), back.employeeModels());
    }

    @Test
    void datesAreWrittenAsIsoText() {
        String json = JsonFiles.toJson(sample());
        assertTrue(json.contains("\"hiredate\" : \"2011-11-17\""), json);
        assertTrue(json.contains("\"format\" : \"hr-desktop/1\""), json);
        assertTrue(json.contains("\"exportedAt\" : \"2026-12-07T10:30:00\""), json);
    }

    @Test
    void nullFieldsSurvive() {
        HrSnapshot back = JsonFiles.fromJson(JsonFiles.toJson(sample()));
        assertNull(back.employeeModels().get(0).getMgr());
        assertNull(back.employeeModels().get(1).getDeptno());
        assertNull(back.departmentModels().get(1).getLoc());
    }

    @Test
    void brokenJsonReportsLine() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> JsonFiles.fromJson("{\n  \"format\": \"hr-desktop/1\",\n  \"departments\": [ {\"deptno\": 10,, } ]\n}"));
        assertTrue(e.getMessage().contains("рядок 3"), e.getMessage());
    }

    @Test
    void unknownFormatIsRejected() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> JsonFiles.fromJson("{\"format\": \"other/2\", \"departments\": [], \"employees\": []}"));
        assertTrue(e.getMessage().startsWith("Невідомий формат файлу «other/2»"), e.getMessage());
    }

    @Test
    void unknownFieldIsRejected() {
        assertThrows(ValidationException.class, () -> JsonFiles.fromJson(
                "{\"format\": \"hr-desktop/1\", \"departments\": [{\"deptno\": 1, \"name\": \"X\"}]}"));
    }

    @Test
    void wrongTypeIsRejected() {
        assertThrows(ValidationException.class, () -> JsonFiles.fromJson(
                "{\"format\": \"hr-desktop/1\", \"employees\": [{\"empno\": \"abc\"}]}"));
    }

    @Test
    void missingFileIsReported(@TempDir Path dir) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> JsonFiles.read(dir.resolve("none.json")));
        assertTrue(e.getMessage().startsWith("Файл не знайдено"), e.getMessage());
    }

    @Test
    void missingListsBecomeEmpty() {
        HrSnapshot s = JsonFiles.fromJson("{\"format\": \"hr-desktop/1\"}");
        assertTrue(s.departments().isEmpty());
        assertTrue(s.employees().isEmpty());
    }
}
