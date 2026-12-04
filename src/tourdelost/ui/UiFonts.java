package tourdelost.ui;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;

/** ฟอนต์ Prompt ที่มากับเกมสำหรับข้อความไทยใน Swing */
public final class UiFonts {
    private static final Font REGULAR = load("Prompt-Regular.ttf");
    private static final Font BOLD = load("Prompt-Bold.ttf");

    private UiFonts() {
    }

    static Font previewBody() {
        return create(Font.PLAIN, 16);
    }

    public static Font create(int style, int size) {
        Font face = (style & Font.BOLD) == 0 ? REGULAR : BOLD;
        return (style & Font.ITALIC) == 0
            ? face.deriveFont((float) size)
            : face.deriveFont(Font.ITALIC, (float) size);
    }

    private static Font load(String name) {
        String path = "/fonts/prompt/" + name;
        try (var stream = UiFonts.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Missing font: " + path);
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, stream);
            // Swing styled documents resolve font families by name.
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (IOException | FontFormatException failure) {
            throw new IllegalStateException("Cannot load Thai font " + name, failure);
        }
    }
}
