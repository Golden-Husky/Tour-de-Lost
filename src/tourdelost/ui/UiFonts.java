package tourdelost.ui;

import java.awt.Font;

/** เลือกฟอนต์ที่แสดงภาษาไทยได้สำหรับทุกหน้าจอ */
public final class UiFonts {
    private static final String THAI_SAMPLE = "ภาษาไทย";
    private static final String[] CANDIDATES = {
        "Tahoma",
        "Leelawadee UI",
        "Noto Sans Thai",
        Font.SANS_SERIF
    };

    private UiFonts() {
    }

    public static Font create(int style, int size) {
        for (String candidate : CANDIDATES) {
            Font font = new Font(candidate, style, size);
            if (font.canDisplayUpTo(THAI_SAMPLE) == -1) {
                return font;
            }
        }
        throw new IllegalStateException("No installed font can display Thai text.");
    }
}
