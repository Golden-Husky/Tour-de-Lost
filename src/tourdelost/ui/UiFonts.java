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

    static Font previewBody() {
        Font font = new Font("Leelawadee UI", Font.PLAIN, 16);
        if (font.getFamily().equalsIgnoreCase("Leelawadee UI")
            && font.canDisplayUpTo("เริ่มใหม่ ต้นทุนรวม") == -1) {
            return font;
        }
        return create(Font.PLAIN, 16);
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
