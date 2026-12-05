package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.io.Serial;
import java.util.Objects;
import javax.swing.Icon;

/** ปุ่มข้อความที่ใช้ร่วมกันในหน้าจอเมนูรอง */
final class UiButton extends GameButton {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int ARC_SIZE = 26;

    private final transient ButtonPalette palette;

    private UiButton(String text, String accessibleName, ButtonPalette palette) {
        super(Objects.requireNonNull(text, "text"));
        this.palette = Objects.requireNonNull(palette, "palette");
        Objects.requireNonNull(accessibleName, "accessibleName");
        getAccessibleContext().setAccessibleName(accessibleName);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setForeground(palette.text());
        setFont(UiFonts.create(java.awt.Font.BOLD, 18));
        setMargin(new Insets(12, 22, 12, 22));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);
    }

    static UiButton primary(String text, String accessibleName) {
        return goldButton(text, accessibleName, new Color(232, 170, 20), 1.0f);
    }

    static UiButton outlinedPrimary(String text, String accessibleName, Color outline) {
        return goldButton(text, accessibleName, outline, 3.0f);
    }

    private static UiButton goldButton(String text, String accessibleName, Color outline, float borderWidth) {
        return new UiButton(
            text,
            accessibleName,
            new ButtonPalette(
                new Color(255, 207, 52),
                new Color(255, 221, 91),
                outline,
                new Color(11, 40, 67),
                new Color(11, 40, 67),
                borderWidth
            )
        );
    }

    static UiButton success(String text, String accessibleName) {
        return new UiButton(text, accessibleName, new ButtonPalette(
            new Color(28, 102, 78), new Color(34, 121, 92), new Color(19, 77, 58),
            Color.WHITE, Color.WHITE, 1.0f
        ));
    }

    static UiButton secondary(String text, String accessibleName) {
        return creamButton(text, accessibleName, new Color(219, 205, 179), 1.0f);
    }

    static UiButton groupedAction(String text, String accessibleName) {
        return creamButton(text, accessibleName, new Color(219, 205, 179), 1.0f, new Color(118, 115, 107));
    }

    static UiButton quiet(String text, String accessibleName) {
        Color transparent = new Color(0, 0, 0, 0);
        return new UiButton(text, accessibleName, new ButtonPalette(
            transparent, new Color(0xF1EADB), transparent, new Color(0x415464), new Color(0x6B7378), 0.0f
        ));
    }

    static UiButton iconOnly(Icon icon, String accessibleName) {
        Color transparent = new Color(0, 0, 0, 0);
        Color ink = new Color(11, 40, 67);
        UiButton button = new UiButton("", accessibleName,
            new ButtonPalette(transparent, transparent, transparent, ink, ink, 0.0f));
        button.setIcon(Objects.requireNonNull(icon, "icon"));
        return button;
    }

    static UiButton outlinedSecondary(String text, String accessibleName, Color outline) {
        return creamButton(text, accessibleName, outline, 3.0f);
    }

    private static UiButton creamButton(String text, String accessibleName, Color outline, float borderWidth) {
        return creamButton(text, accessibleName, outline, borderWidth, new Color(11, 40, 67));
    }

    private static UiButton creamButton(String text, String accessibleName, Color outline, float borderWidth,
                                        Color disabledText) {
        return new UiButton(
            text,
            accessibleName,
            new ButtonPalette(
                new Color(255, 248, 231),
                Color.WHITE,
                outline,
                new Color(11, 40, 67),
                disabledText,
                borderWidth
            )
        );
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension preferredSize = super.getPreferredSize();
        if (isPreferredSizeSet()) {
            return preferredSize;
        }
        return new Dimension(
            Math.max(150, preferredSize.width),
            Math.max(54, preferredSize.height)
        );
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int pressOffset = getModel().isPressed() ? 2 : 0;
            Color fill = getModel().isRollover() ? palette.hover() : palette.fill();
            boolean framed = palette.borderWidth() > 0;
            if (framed) {
                copy.setColor(new Color(17, 31, 45, 65));
                copy.fillRoundRect(2, 5 + pressOffset, getWidth() - 4, getHeight() - 7,
                    ARC_SIZE, ARC_SIZE);
            }
            copy.setColor(fill);
            copy.fillRoundRect(1, 1 + pressOffset, getWidth() - 3, getHeight() - 7,
                ARC_SIZE, ARC_SIZE);
            if (framed) {
                copy.setColor(palette.border());
                copy.setStroke(new BasicStroke(palette.borderWidth()));
                int borderInset = Math.round(palette.borderWidth() / 2.0f);
                copy.drawRoundRect(borderInset, borderInset + pressOffset,
                    getWidth() - 1 - 2 * borderInset, getHeight() - 5 - 2 * borderInset,
                    ARC_SIZE, ARC_SIZE);
            }
            if (isFocusPainted() && hasFocus()) {
                copy.setColor(palette.text());
                copy.setStroke(new BasicStroke(2.0f));
                copy.drawRoundRect(4, 4 + pressOffset, getWidth() - 9, getHeight() - 13,
                    ARC_SIZE - 6, ARC_SIZE - 6);
            }
            var icon = getIcon();
            if (icon != null && Objects.toString(getText(), "").isEmpty()) {
                icon.paintIcon(this, copy, (getWidth() - icon.getIconWidth()) / 2,
                    (getHeight() - icon.getIconHeight()) / 2 - 2 + pressOffset);
            } else {
                paintText(copy, pressOffset);
            }
        } finally {
            copy.dispose();
        }
    }

    private void paintText(Graphics2D graphics, int pressOffset) {
        String text = getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        graphics.setColor(isEnabled() ? palette.text() : palette.disabledText());
        String[] lines = text.split("\\R", -1);
        TextLayout[] layouts = new TextLayout[lines.length];
        float totalHeight = 0.0f;
        for (int index = 0; index < lines.length; index++) {
            float size = index == 0
                ? getFont().getSize2D()
                : Math.max(13.0f, getFont().getSize2D() - 4.0f);
            layouts[index] = new TextLayout(
                lines[index],
                getFont().deriveFont(size),
                graphics.getFontRenderContext()
            );
            totalHeight += layouts[index].getAscent() + layouts[index].getDescent();
            if (index > 0) {
                totalHeight += 4.0f;
            }
        }

        float y = ((getHeight() - totalHeight) / 2.0f) + pressOffset - 2.0f;
        for (TextLayout layout : layouts) {
            y += layout.getAscent();
            float x = Math.max(8.0f, (getWidth() - layout.getAdvance()) / 2.0f);
            layout.draw(graphics, x, y);
            y += layout.getDescent() + 4.0f;
        }
    }

    private record ButtonPalette(
        Color fill,
        Color hover,
        Color border,
        Color text,
        Color disabledText,
        float borderWidth
    ) {
        ButtonPalette {
            Objects.requireNonNull(fill, "fill");
            Objects.requireNonNull(hover, "hover");
            Objects.requireNonNull(border, "border");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(disabledText, "disabledText");
        }
    }
}
