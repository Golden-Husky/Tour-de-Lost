package tourdelost.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Small silhouettes tied to the setting of each map. */
final class CityLandmarks {
    private CityLandmarks() { }

    static void paint(Graphics2D parent, CityTheme theme, int x, int y, double scale) {
        if (theme.motif() == CityTheme.Motif.NONE) {
            return;
        }
        var scene = (Graphics2D) parent.create();
        try {
            scene.translate(x, y);
            scene.scale(scale, scale);
            scene.setComposite(AlphaComposite.SrcOver.derive(0.4f));
            scene.setColor(theme.ground());
            scene.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(scene, theme.motif());
        } finally {
            scene.dispose();
        }
    }

    private static void draw(Graphics2D scene, CityTheme.Motif motif) {
        switch (motif) {
            case NONE -> { }
            case CANAL -> {
                house(scene, 4, 47, 29, 22);
                house(scene, 39, 38, 38, 31);
                water(scene, 74);
            }
            case GATE -> {
                scene.fillRect(18, 29, 6, 41);
                scene.fillRect(55, 29, 6, 41);
                scene.fillRect(10, 38, 59, 5);
                polygon(scene, 3, 22, 21, 26, 58, 26, 76, 22, 70, 32, 9, 32);
                scene.drawLine(7, 72, 74, 72);
            }
            case LIGHTHOUSE -> {
                polygon(scene, 34, 32, 50, 32, 56, 69, 28, 69);
                polygon(scene, 29, 29, 42, 17, 55, 29);
                scene.drawLine(13, 25, 2, 20);
                scene.drawLine(70, 25, 81, 20);
                water(scene, 74);
            }
            case GEOTHERMAL -> {
                polygon(scene, 0, 68, 26, 31, 42, 52, 58, 34, 82, 68);
                scene.drawArc(50, 12, 16, 15, -40, 220);
                scene.drawArc(62, 0, 14, 17, 120, 180);
            }
            case ROOFS -> {
                house(scene, 2, 41, 26, 29);
                house(scene, 28, 30, 24, 40);
                house(scene, 53, 43, 27, 27);
                scene.drawLine(1, 72, 82, 72);
            }
            case WINDMILL -> {
                polygon(scene, 34, 28, 52, 28, 58, 71, 28, 71);
                scene.drawLine(20, 14, 67, 56);
                scene.drawLine(64, 12, 21, 56);
                polygon(scene, 20, 12, 26, 12, 42, 30, 39, 33);
                polygon(scene, 64, 11, 65, 17, 47, 34, 44, 31);
                water(scene, 76);
            }
            case WELL -> {
                scene.drawOval(21, 50, 43, 16);
                scene.drawArc(21, 56, 43, 16, 180, 180);
                scene.drawLine(25, 55, 25, 32);
                scene.drawLine(60, 55, 60, 32);
                polygon(scene, 12, 34, 42, 17, 73, 34);
                scene.drawLine(42, 38, 42, 53);
            }
            case FIELDS -> {
                for (int row = 0; row < 3; row++) {
                    int y = 37 + 13 * row;
                    polygon(scene, 3, y + 4, 79, y, 79, y + 5, 3, y + 9);
                }
                scene.fillRect(58, 18, 16, 14);
                scene.drawLine(8, 78, 75, 74);
            }
            case HARBOR -> {
                polygon(scene, 4, 62, 80, 62, 68, 72, 16, 72);
                scene.drawLine(40, 23, 40, 59);
                polygon(scene, 37, 26, 37, 58, 11, 58);
                polygon(scene, 44, 34, 44, 58, 66, 58);
                water(scene, 76);
            }
            case FACTORY -> {
                polygon(scene, 4, 74, 4, 47, 29, 32, 29, 47, 52, 32, 52, 47, 81, 47, 81, 74);
                scene.fillRect(62, 17, 11, 30);
                scene.drawArc(60, 3, 22, 14, 80, 180);
            }
            case FESTIVAL -> {
                scene.drawArc(2, 14, 80, 23, 190, 157);
                for (int column = 0; column < 4; column++) {
                    int x = 14 + column * 14;
                    polygon(scene, x, 33, x + 10, 34, x + 6, 44);
                }
                polygon(scene, 8, 62, 22, 49, 37, 62);
                polygon(scene, 44, 62, 60, 49, 77, 62);
                scene.drawLine(16, 64, 16, 74);
                scene.drawLine(69, 64, 69, 74);
            }
            case BRIDGE -> {
                scene.drawLine(3, 54, 81, 54);
                scene.drawArc(12, 55, 59, 33, 0, 180);
                scene.drawLine(12, 43, 12, 68);
                scene.drawLine(72, 43, 72, 68);
                water(scene, 76);
            }
            case OBSERVATORY -> {
                polygon(scene, 1, 71, 25, 41, 40, 53, 58, 23, 82, 71);
                scene.drawLine(55, 23, 55, 9);
                scene.drawLine(48, 12, 63, 12);
                scene.drawArc(45, 0, 20, 11, 0, 170);
            }
            case SKYLINE -> {
                scene.fillRect(4, 47, 12, 24);
                scene.fillRect(20, 37, 12, 34);
                scene.fillRect(37, 25, 10, 46);
                scene.fillRect(51, 31, 10, 40);
                scene.fillRect(65, 42, 11, 29);
                scene.drawLine(31, 24, 67, 27);
                water(scene, 75);
            }
        }
    }

    private static void house(Graphics2D scene, int x, int y, int width, int height) {
        scene.fillRect(x + 3, y, width - 6, height);
        polygon(scene, x, y, x + width / 2, y - 14, x + width, y);
    }

    private static void water(Graphics2D scene, int y) {
        scene.drawLine(6, y, 34, y);
        scene.drawLine(44, y + 3, 73, y + 3);
    }

    private static void polygon(Graphics2D scene, int... coordinates) {
        var outline = new Path2D.Double();
        outline.moveTo(coordinates[0], coordinates[1]);
        for (int index = 2; index < coordinates.length; index += 2) {
            outline.lineTo(coordinates[index], coordinates[index + 1]);
        }
        outline.closePath();
        scene.fill(outline);
    }
}
