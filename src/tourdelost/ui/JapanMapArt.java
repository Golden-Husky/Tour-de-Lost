package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import javax.imageio.ImageIO;

/** Festival-district art and presentation coordinates for L02 gameplay. */
final class JapanMapArt {
    private static final Color GROUND = CityTheme.forLevel("L02").map();
    static final Color ROAD_EDGE = new Color(0x8b645e);
    static final Color ROAD_FILL = new Color(0xe8c0a6);
    private static final Color INK = new Color(0x412c39);
    private static final Color PAPER = new Color(0xfff9e9);
    private static final Font PLACE_FONT = UiFonts.create(Font.BOLD, 13);
    private static final Map<String, Place> PLACES = Map.of(
        "S", new Place(.17, .31, 0),
        "A", new Place(.46, .25, 1),
        "B", new Place(.76, .32, 2),
        "C", new Place(.23, .67, 3),
        "D", new Place(.49, .57, 4),
        "T", new Place(.80, .67, 5),
        "E", new Place(.53, .88, 6)
    );

    private JapanMapArt() {
    }

    static Point2D.Double position(String id, int width, int height) {
        Place place = PLACES.get(id);
        return new Point2D.Double(place.x() * width, place.y() * height);
    }

    static int iconSize(int height) {
        return Math.clamp(height / 5, 51, 90);
    }

    static boolean hitsPlace(Point2D.Double center, java.awt.Point point, String name, int size) {
        int halfWidth = Math.max(size / 2, 22 + (name == null ? 0 : name.length() * 3));
        return Math.abs(point.x - center.x) <= halfWidth
            && point.y >= center.y - size && point.y <= center.y + 23;
    }

    static void paintGround(Graphics2D graphics, int width, int height) {
        Graphics2D map = (Graphics2D) graphics.create();
        try {
            map.clip(new RoundRectangle2D.Double(0, 0, width, height, 30, 30));
            map.scale(width / 1000.0, height / 500.0);
            map.setColor(GROUND);
            map.fillRect(0, 0, 1000, 500);

            Path2D hills = new Path2D.Double();
            hills.moveTo(0, 427);
            hills.curveTo(150, 411, 177, 470, 364, 469);
            hills.curveTo(520, 493, 704, 436, 1000, 466);
            hills.lineTo(1000, 500);
            hills.lineTo(0, 500);
            hills.closePath();
            map.setColor(new Color(0xe5e4c2));
            map.fill(hills);

            paintBlossoms(map, 66, 407, 1.0);
            paintBlossoms(map, 883, 85, 1.0);
            paintBlossoms(map, 922, 433, .76);
            paintBlossoms(map, 352, 410, .63);
            paintLanterns(map, 154, 52);
        } finally {
            map.dispose();
        }
    }

    private static void paintBlossoms(Graphics2D graphics, int x, int y, double scale) {
        Graphics2D flowers = (Graphics2D) graphics.create();
        try {
            flowers.translate(x, y);
            flowers.scale(scale, scale);
            flowers.setColor(new Color(0xcf9e91));
            flowers.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            flowers.drawLine(0, 17, -2, -13);
            flowers.drawLine(-2, 2, -18, -11);
            flowers.drawLine(0, 5, 17, -6);
            flowers.setColor(new Color(0xe9adbb));
            flowers.fillOval(-31, -20, 26, 20);
            flowers.fillOval(-16, -33, 29, 26);
            flowers.fillOval(7, -20, 24, 19);
            flowers.setColor(new Color(0xf7cbd0));
            flowers.fillOval(-28, -19, 16, 12);
            flowers.fillOval(-13, -31, 19, 14);
            flowers.fillOval(11, -18, 14, 11);
        } finally {
            flowers.dispose();
        }
    }

    private static void paintLanterns(Graphics2D map, int x, int y) {
        map.setColor(new Color(0xd1a3a4));
        map.setStroke(new BasicStroke(1.5f));
        map.draw(new java.awt.geom.QuadCurve2D.Double(x - 35, y - 5, x, y + 9, x + 35, y - 5));
        for (int offset : new int[] {-24, 0, 24}) {
            int top = y + (offset == 0 ? 2 : 0);
            map.setColor(new Color(0xeab1ad));
            map.fillRoundRect(x + offset - 5, top, 10, 13, 4, 4);
            map.setColor(new Color(0xb88083));
            map.drawLine(x + offset - 4, top + 12, x + offset + 4, top + 12);
        }
    }

    static void paintPlace(Graphics2D graphics, Point2D.Double point, String id, String name,
                           int size, boolean current, boolean hovered) {
        int x = (int) Math.round(point.x);
        int y = (int) Math.round(point.y);
        int index = PLACES.get(id).sprite();
        BufferedImage atlas = Sprites.ATLAS;
        int tileWidth = atlas.getWidth() / 4;
        int tileHeight = atlas.getHeight() / 2;
        int sourceX = index % 4 * tileWidth;
        int sourceY = index / 4 * tileHeight;
        int iconWidth = size;
        int iconHeight = Math.min(size, size * tileHeight / tileWidth);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setColor(new Color(124, 77, 80, 30));
        graphics.fillOval(x - size / 2, y - 12, size, 14);
        graphics.drawImage(atlas, x - iconWidth / 2, y - iconHeight, x - iconWidth / 2 + iconWidth, y,
            sourceX, sourceY, sourceX + tileWidth, sourceY + tileHeight, null);

        String label = name == null ? id : id + "  " + name;
        graphics.setFont(PLACE_FONT);
        int textWidth = graphics.getFontMetrics().stringWidth(label);
        int left = x - textWidth / 2 - 7;
        int plateWidth = textWidth + 14;
        graphics.setColor(current ? new Color(0xffd487) : hovered ? Color.WHITE : PAPER);
        graphics.fillRoundRect(left, y - 2, plateWidth, 22, 11, 11);
        graphics.setColor(hovered ? new Color(0xb04d5e) : ROAD_EDGE);
        graphics.setStroke(new BasicStroke(hovered ? 2 : 1));
        graphics.drawRoundRect(left, y - 2, plateWidth, 22, 11, 11);
        graphics.setColor(INK);
        graphics.drawString(label, x - textWidth / 2, y + 13);
    }

    private static final class Sprites {
        private static final BufferedImage ATLAS = load();

        private static BufferedImage load() {
            var resource = JapanMapArt.class.getResource("/images/maps/l02-landmarks.png");
            if (resource == null) {
                throw new IllegalStateException("Missing Japan landmark sprites.");
            }
            try {
                BufferedImage image = ImageIO.read(resource);
                if (image == null || !image.getColorModel().hasAlpha()) {
                    throw new IllegalStateException("Japan landmark sprites must be a transparent PNG.");
                }
                return image;
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }
    }

    private record Place(double x, double y, int sprite) {
    }
}
