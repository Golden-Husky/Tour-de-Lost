package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.Map;

/** ฉากชายฝั่งหมอกของนอร์เวย์และชุมชนพลังงานใต้พิภพของไอซ์แลนด์ */
final class NordicMapArt {
    private static final Font LEGEND_FONT = UiFonts.create(Font.BOLD, 18);
    private NordicMapArt() {
    }

    static CanalMapArt norway() {
        var atlas = Norway.ATLAS;
        return new CanalMapArt(Map.of(
            "S", atlas.landmark(150, 523, 0),
            "A", atlas.landmark(510, 517, 1),
            "B", atlas.landmark(888, 537, 2),
            "C", atlas.landmark(465, 292, 3),
            "D", atlas.landmark(855, 303, 4),
            "E", atlas.landmark(448, 734, 5),
            "F", atlas.landmark(845, 786, 6)
        ), NordicMapArt::paintNorway, false);
    }

    static CanalMapArt iceland() {
        var atlas = Iceland.ATLAS;
        return new CanalMapArt(Map.of(
            "A", atlas.landmark(142, 358, 0),
            "B", atlas.landmark(470, 306, 1),
            "C", atlas.landmark(818, 343, 2),
            "D", atlas.landmark(177, 690, 3),
            "E", atlas.landmark(450, 623, 4),
            "F", atlas.landmark(718, 677, 5),
            "G", atlas.landmark(1000, 817, 6)
        ), NordicMapArt::paintIceland, false);
    }

    private static void paintNorway(Graphics2D scene) {
        paintSky(scene, 0xdce7ee, 0xf1eee5);
        scene.setColor(new Color(0xc3d7de));
        scene.fillOval(-180, 628, 550, 395);
        scene.fillOval(773, 705, 555, 315);
        scene.setColor(new Color(0xd8e4e6));
        scene.fillOval(-140, 695, 555, 335);
        scene.fillOval(730, 783, 560, 280);
        scene.setColor(new Color(0xf6f4eb));
        scene.fillOval(53, 216, 215, 17);
        scene.fillOval(630, 189, 169, 12);
        scene.fillOval(1000, 385, 126, 15);
        paintRocks(scene, 88, 663);
        paintRocks(scene, 1095, 605);
    }

    private static void paintIceland(Graphics2D scene) {
        paintSky(scene, 0xe1e7f3, 0xf4eee1);
        scene.setColor(new Color(0xd2dceb));
        Path2D ridge = new Path2D.Double();
        ridge.moveTo(0, 788);
        ridge.lineTo(155, 723);
        ridge.lineTo(265, 796);
        ridge.lineTo(405, 759);
        ridge.lineTo(563, 849);
        ridge.lineTo(820, 791);
        ridge.lineTo(1120, 833);
        ridge.lineTo(1672, 771);
        ridge.lineTo(1672, 941);
        ridge.lineTo(0, 941);
        ridge.closePath();
        scene.fill(ridge);
        paintPool(scene, 232, 843);
        paintPool(scene, 630, 835);
        paintRocks(scene, 1056, 510);
        paintRocks(scene, 50, 475);
        paintPowerLegend(scene);
    }

    private static void paintPowerLegend(Graphics2D scene) {
        scene.setColor(CanalMapArt.PAPER);
        scene.fillRoundRect(33, 151, 360, 40, 19, 19);
        scene.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        scene.setColor(new Color(0xd9b99b));
        scene.drawLine(48, 171, 76, 171);
        scene.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10, new float[] {7, 6}, 0));
        scene.setColor(new Color(0x9a5b26));
        scene.drawLine(190, 171, 217, 171);
        scene.setColor(CanalMapArt.INK);
        scene.setFont(LEGEND_FONT);
        scene.drawString("ทางเดินฟรี", 88, 177);
        scene.drawString("สายไฟใช้งบติดตั้ง", 230, 177);
    }

    private static void paintSky(Graphics2D scene, int top, int bottom) {
        scene.setPaint(new GradientPaint(0, 0, new Color(top), 0, CanalMapArt.HEIGHT, new Color(bottom)));
        scene.fillRect(0, 0, CanalMapArt.WIDTH, CanalMapArt.HEIGHT);
    }

    private static void paintRocks(Graphics2D scene, int x, int y) {
        scene.setColor(new Color(0xc4ccd2));
        scene.fillOval(x - 22, y, 44, 13);
        scene.setColor(new Color(0xa7b4c0));
        scene.fillRoundRect(x - 11, y - 9, 20, 16, 8, 8);
        scene.fillRoundRect(x + 8, y - 3, 16, 9, 5, 5);
    }

    private static void paintPool(Graphics2D scene, int x, int y) {
        scene.setColor(new Color(0xc4d2d4));
        scene.fillOval(x - 62, y - 16, 124, 37);
        scene.setColor(new Color(0xa3cdd1));
        scene.fillOval(x - 54, y - 12, 108, 28);
        scene.setColor(new Color(0xf1f5ec));
        scene.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        scene.drawLine(x - 18, y, x + 17, y);
        scene.drawLine(x - 10, y + 7, x + 25, y + 7);
    }

    private static final class Norway {
        private static final LandmarkAtlas ATLAS = new LandmarkAtlas("/images/maps/l03-landmarks.png");
    }

    private static final class Iceland {
        private static final LandmarkAtlas ATLAS = new LandmarkAtlas("/images/maps/l04-landmarks.png");
    }
}
