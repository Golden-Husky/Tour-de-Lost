package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

final class HowToPlayArt {
    static final Color INK = new Color(13, 35, 53);
    private static final Color CREAM = new Color(255, 247, 229);
    private static final Color IVORY = new Color(255, 253, 245);
    private static final Color GOLD = new Color(255, 207, 52);
    private static final Color MINT = new Color(107, 229, 206);
    private static final Color GREY = new Color(157, 168, 179);
    private static final int ICON_COLUMNS = 4;
    private static final int ICON_ROWS = 2;

    private final BufferedImage backdrop = load("/images/maps/level-select-backdrop.png");
    private final BufferedImage wordmark = load("/images/guide/how-to-play-wordmark.png");
    private final BufferedImage icons = load("/images/guide/tutorial-icons.png");
    private final BufferedImage student = PlayerSpriteSet.load().frame(0);

    BufferedImage backdrop() {
        return backdrop;
    }

    void paint(Graphics2D canvas, int page) {
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        roundedPanel(canvas, CREAM, 58, 123, 1164, 558, 34, 5);
        roundedPanel(canvas, IVORY, 570, 599, 140, 54, 26, 3);
        drawWordmark(canvas);
        switch (page) {
            case 0 -> {
                drawStudent(canvas, 333, 534, 232);
                drawCard(canvas, Icon.TARGET, "เป้าหมาย", 640);
                drawCard(canvas, Icon.LIMITS, "ข้อจำกัด", 947);
            }
            case 1 -> drawRoute(canvas);
            case 2 -> {
                drawCard(canvas, Icon.PARCEL, "ส่งของ", 330);
                drawCard(canvas, Icon.POWER, "ต่อสายไฟ", 640);
                drawCard(canvas, Icon.ROUTE, "วางเส้นทาง", 950);
            }
            case 3 -> {
                drawStudent(canvas, 325, 535, 236);
                drawIcon(canvas, Icon.CHECK, 515, 299, 218);
                drawArrow(canvas);
                drawIcon(canvas, Icon.BOOK, 856, 299, 218);
            }
        }
    }

    private void drawWordmark(Graphics2D canvas) {
        double scale = Math.min(382.0 / wordmark.getWidth(), 119.0 / wordmark.getHeight());
        int width = (int) Math.round(wordmark.getWidth() * scale);
        int height = (int) Math.round(wordmark.getHeight() * scale);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        canvas.drawImage(wordmark, (1280 - width) / 2, (122 - height) / 2, width, height, null);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private void drawCard(Graphics2D canvas, Icon icon, String label, int centerX) {
        roundedPanel(canvas, IVORY, centerX - 117, 286, 234, 252, 30, 4);
        drawIcon(canvas, icon, centerX - 101, 294, 202);
        roundedPanel(canvas, GOLD, centerX - 92, 480, 184, 43, 24, 0);
        drawLabel(canvas, label, centerX, 501, 26);
    }

    private void drawRoute(Graphics2D canvas) {
        int y = 446;
        int start = 321;
        int middle = 640;
        int end = 959;
        canvas.setColor(INK);
        canvas.setStroke(new BasicStroke(26));
        canvas.drawLine(start, y, end, y);
        canvas.setStroke(new BasicStroke(18));
        canvas.setColor(MINT);
        canvas.drawLine(start, y, middle, y);
        canvas.setColor(GREY);
        canvas.drawLine(middle, y, end, y);
        canvas.setColor(IVORY);
        canvas.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10, new float[] {12, 10}, 0));
        canvas.drawLine(start, y, end, y);
        canvas.setColor(GOLD);
        canvas.fillOval(middle - 55, y - 55, 110, 110);
        drawNode(canvas, "A", MINT, start, y);
        drawNode(canvas, "B", CREAM, middle, y);
        drawNode(canvas, "C", MINT, end, y);
        drawStudent(canvas, start, y - 40, 151);
        drawIcon(canvas, Icon.POINTER, middle + 13, y + 2, 115);
    }

    private static void drawNode(Graphics2D canvas, String label, Color color, int x, int y) {
        roundedPanel(canvas, color, x - 43, y - 43, 86, 86, 86, 5);
        drawLabel(canvas, label, x, y, 48);
    }

    private static void drawArrow(Graphics2D canvas) {
        int[] x = {754, 792, 792, 830, 792, 792, 754};
        int[] y = {397, 397, 380, 411, 442, 425, 425};
        canvas.setColor(GOLD);
        canvas.fillPolygon(x, y, x.length);
        canvas.setColor(INK);
        canvas.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.drawPolygon(x, y, x.length);
    }

    private void drawStudent(Graphics2D canvas, int centerX, int bottom, int height) {
        int width = height * student.getWidth() / student.getHeight();
        canvas.drawImage(student, centerX - width / 2, bottom - height, width, height, null);
    }

    private void drawIcon(Graphics2D canvas, Icon icon, int x, int y, int size) {
        int index = icon.ordinal();
        int cellWidth = icons.getWidth() / ICON_COLUMNS;
        int cellHeight = icons.getHeight() / ICON_ROWS;
        int sourceX = index % ICON_COLUMNS * cellWidth;
        int sourceY = index / ICON_COLUMNS * cellHeight;
        canvas.drawImage(icons, x, y, x + size, y + size,
            sourceX, sourceY, sourceX + cellWidth, sourceY + cellHeight, null);
    }

    private static void roundedPanel(Graphics2D canvas, Color fill,
        int x, int y, int width, int height, int radius, int border) {
        canvas.setColor(fill);
        canvas.fillRoundRect(x, y, width, height, radius, radius);
        if (border > 0) {
            canvas.setColor(INK);
            canvas.setStroke(new BasicStroke(border));
            canvas.drawRoundRect(x, y, width, height, radius, radius);
        }
    }

    private static TextLayout text(Graphics2D canvas, String text, int fontSize) {
        return new TextLayout(text, UiFonts.create(Font.BOLD, fontSize), canvas.getFontRenderContext());
    }

    private static void drawLabel(Graphics2D canvas, String text, int x, int y, int fontSize) {
        TextLayout layout = text(canvas, text, fontSize);
        canvas.setColor(INK);
        layout.draw(canvas, x - (float) layout.getBounds().getCenterX(),
            y - (float) layout.getBounds().getCenterY());
    }

    private static BufferedImage load(String path) {
        try (InputStream stream = HowToPlayArt.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) {
                throw new IOException("ไม่พบหรืออ่านภาพไม่ได้: " + path);
            }
            return image;
        } catch (IOException failure) {
            throw new IllegalStateException("โหลดภาพวิธีเล่นไม่สำเร็จ: " + path, failure);
        }
    }

    private enum Icon {
        TARGET, LIMITS, PARCEL, POWER, ROUTE, CHECK, BOOK, POINTER
    }
}
