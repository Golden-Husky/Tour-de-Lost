package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.Map;

/** ฉากเทศกาลและภาพสถานที่ของด่าน L02 */
final class JapanMapArt {
    private JapanMapArt() {
    }

    static CanalMapArt createBoard() {
        return new CanalMapArt(Map.of(
            "S", Sprites.ATLAS.landmark(157, 365, 0),
            "A", Sprites.ATLAS.landmark(485, 312, 1),
            "B", Sprites.ATLAS.landmark(881, 351, 2),
            "C", Sprites.ATLAS.landmark(218, 674, 3),
            "D", Sprites.ATLAS.landmark(541, 604, 4),
            "T", Sprites.ATLAS.landmark(894, 649, 5),
            "E", Sprites.ATLAS.landmark(600, 825, 6)
        ), JapanMapArt::paintBackdrop);
    }

    private static void paintBackdrop(Graphics2D graphics) {
        Graphics2D map = (Graphics2D) graphics.create();
        try {
            map.scale(CanalMapArt.WIDTH / 1000.0, CanalMapArt.HEIGHT / 500.0);
            map.setPaint(new GradientPaint(0, 0, new Color(0xf5dce2), 0, 500, new Color(0xfff1df)));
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

            paintBlossoms(map, 56, 283, 1.0);
            paintBlossoms(map, 653, 122, .92);
            paintBlossoms(map, 672, 404, .76);
            paintBlossoms(map, 242, 414, .63);
            paintLanterns(map, 170, 100);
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

        private static final class Sprites {
        private static final LandmarkAtlas ATLAS = new LandmarkAtlas("/images/maps/l02-landmarks.png");
    }
}
