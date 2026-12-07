package ua.edu.sumdu.j2se.hr.json;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ua.edu.sumdu.j2se.hr.service.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

/**
 * Запис і читання {@link HrSnapshot} у форматі JSON за допомогою бібліотеки Jackson.
 * Дати записуються як рядки ISO-8601 (2011-11-17), суми - як числа.
 */
public final class JsonFiles {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);

    private JsonFiles() {
    }

    /**
     * Записує знімок у файл (UTF-8).
     *
     * @param snapshot дані
     * @param file     шлях до файлу
     * @throws IOException якщо файл не вдалося записати
     */
    public static void write(HrSnapshot snapshot, Path file) throws IOException {
        MAPPER.writeValue(file.toFile(), snapshot);
    }

    /**
     * @param snapshot дані
     * @return JSON-текст
     */
    public static String toJson(HrSnapshot snapshot) {
        try {
            return MAPPER.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Читає знімок з файлу.
     *
     * @param file шлях до файлу
     * @return дані з файлу
     * @throws ValidationException якщо файл не знайдено, він не є коректним JSON або має інший формат
     */
    public static HrSnapshot read(Path file) {
        try {
            return fromJson(Files.readString(file));
        } catch (NoSuchFileException e) {
            throw new ValidationException("Файл не знайдено: " + file);
        } catch (IOException e) {
            throw new ValidationException("Не вдалося прочитати файл " + file + ": " + e.getMessage());
        }
    }

    /**
     * Розбирає JSON-текст.
     *
     * @param json текст
     * @return дані
     * @throws ValidationException якщо текст не є коректним JSON потрібного формату
     */
    public static HrSnapshot fromJson(String json) {
        HrSnapshot snapshot;
        try {
            snapshot = MAPPER.readValue(json, HrSnapshot.class);
        } catch (JsonProcessingException e) {
            JsonLocation at = e.getLocation();
            String where = at == null ? "" : " (рядок " + at.getLineNr() + ", позиція " + at.getColumnNr() + ")";
            throw new ValidationException("Файл не відповідає формату JSON для імпорту" + where + ": "
                    + e.getOriginalMessage());
        }
        if (snapshot == null) {
            throw new ValidationException("Файл порожній.");
        }
        if (!HrSnapshot.FORMAT.equals(snapshot.format())) {
            throw new ValidationException("Невідомий формат файлу «" + snapshot.format() + "», очікується «"
                    + HrSnapshot.FORMAT + "».");
        }
        return snapshot;
    }
}
