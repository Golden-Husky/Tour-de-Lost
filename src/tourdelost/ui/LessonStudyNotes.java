package tourdelost.ui;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Properties;

/** ข้อความเปิดและสรุปที่เขียนให้ตรงกับโจทย์ของแต่ละด่าน */
record LessonStudyNotes(String introduction, String takeaway) {
    static Optional<LessonStudyNotes> find(String levelId) {
        String path = "/lessons/" + levelId + ".properties";
        try (InputStream stream = LessonStudyNotes.class.getResourceAsStream(path)) {
            if (stream == null) {
                return Optional.empty();
            }
            Properties properties = new Properties();
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            return Optional.of(new LessonStudyNotes(read(properties, "introduction", path),
                read(properties, "takeaway", path)));
        } catch (IOException failure) {
            throw new IllegalStateException("อ่านคำอธิบายบทเรียนไม่ได้: " + path, failure);
        }
    }

    private static String read(Properties properties, String key, String path) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("ไม่พบ " + key + " ใน " + path);
        }
        return value;
    }
}
