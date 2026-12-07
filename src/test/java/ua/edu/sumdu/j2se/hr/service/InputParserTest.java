package ua.edu.sumdu.j2se.hr.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputParserTest {

    @Test
    void parsesIntegers() {
        List<String> errors = new ArrayList<>();
        assertEquals(7839, InputParser.parseInt(" 7839 ", "Номер", errors));
        assertTrue(errors.isEmpty());
    }

    @Test
    void reportsBadAndEmptyIntegers() {
        List<String> errors = new ArrayList<>();
        InputParser.parseInt("12a", "Номер", errors);
        InputParser.parseInt("", "Стаж", errors);
        assertEquals(List.of("Номер: потрібне ціле число, введено «12a».", "Стаж: поле не заповнено."), errors);
    }

    @Test
    void decimalAcceptsCommaAndSpaces() {
        List<String> errors = new ArrayList<>();
        assertEquals(new BigDecimal("1250.50"), InputParser.parseDecimal("1 250,50", "Сума", true, errors));
        assertTrue(errors.isEmpty());
    }

    @Test
    void optionalEmptyDecimalIsNull() {
        List<String> errors = new ArrayList<>();
        assertNull(InputParser.parseDecimal("  ", "Комісійні", false, errors));
        assertTrue(errors.isEmpty());
        assertNull(InputParser.parseDecimal("", "Заробітна плата", true, errors));
        assertEquals(List.of("Заробітна плата: поле не заповнено."), errors);
    }

    @Test
    void reportsBadDecimal() {
        List<String> errors = new ArrayList<>();
        assertNull(InputParser.parseDecimal("12,5,0", "Заробітна плата", true, errors));
        assertEquals(List.of("Заробітна плата: потрібне число, введено «12,5,0»."), errors);
    }

    @Test
    void trimToNull() {
        assertNull(InputParser.trimToNull("   "));
        assertNull(InputParser.trimToNull(null));
        assertEquals("SALES", InputParser.trimToNull(" SALES "));
    }
}
