package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.LinkedHashMap;
import java.util.Map;

/** Country scenery and landmark positions; the world graph remains the source of connections. */
final class CountryMapArt {
    private record Setting(int sky, int ground, int foliage, int water, String legend) { }

    private CountryMapArt() { }

    static CanalMapArt createBoard(String levelId) {
        int number = Integer.parseInt(levelId.substring(1));
        Setting setting = switch (number) {
            case 5 -> new Setting(0xe5eee0, 0xf7e5cf, 0x91b783, 0xb4d8d1, "ทางเดินฟรี  ·  สายไฟแสดงราคาติดตั้ง");
            case 6 -> new Setting(0xd8edf1, 0xf1edcf, 0x91bd91, 0x9ad5dd, "ทางเดินฟรี  ·  ลูกศรน้ำและความจุท่อ");
            case 7 -> new Setting(0xf6e4d7, 0xfaeed8, 0xacbd87, 0xa6d9d3, "ทางเดินฟรี  ·  ปิดท่อเพื่อตัดทางน้ำ");
            case 8 -> new Setting(0xf7e7cb, 0xf4dba9, 0xa9b883, 0x91cfd3, "ทางเดินฟรี  ·  ปริมาณน้ำ / ความจุท่อ");
            case 9 -> new Setting(0xe5edf2, 0xf6e4d5, 0x9bb58a, 0xa6d8df, "ทางเดินฟรี  ·  ลูกศรแสดงงานที่ต้องทำก่อน");
            case 10 -> new Setting(0xe5e3f1, 0xf2e7ed, 0xa5bea4, 0xb1d5dc, "ทางเดินฟรี  ·  บันทึกวงรอตามลูกศร");
            case 11 -> new Setting(0xe1edf0, 0xf2e9d8, 0x91b3a7, 0xa5cdd9, "ทางเดินฟรี  ·  ลูกศรแสดงเงื่อนไขงาน");
            case 12 -> new Setting(0xe0eed1, 0xf7e8c9, 0x87b876, 0xa5d9ce, "ถนนทุกเส้นต้องมีจุดตรวจที่ปลายอย่างน้อยหนึ่งด้าน");
            case 13 -> new Setting(0xe0ecdf, 0xeeeacb, 0x91b59a, 0xa5d6df, "เส้นประม่วง = แนวถนนที่อนุญาตให้สร้าง");
            case 14 -> new Setting(0xe3ecf4, 0xf0ece2, 0xa2b9a9, 0xb3d8e3, "ทางเดินฟรี  ·  เส้นสีม่วง = ช่องข้อมูล");
            case 15 -> new Setting(0xdeeee8, 0xf1e9da, 0x91b899, 0x9fd3d8, "ทางเดินฟรี  ·  เส้นสีม่วง = ช่องสื่อสาร");
            default -> throw new IllegalArgumentException("No country illustration for " + levelId);
        };
        var atlas = new LandmarkAtlas("/images/maps/" + levelId.toLowerCase(java.util.Locale.ROOT) + "-landmarks.png");
        String ids = number >= 6 && number <= 8 ? "SABCDET" : number == 9 || number == 10 ? "ABCDEFG" : "ABCDEFGH";
        int[][] positions = switch (number) {
            case 6, 7, 8 -> new int[][] {{100,550},{130,310},{150,800},{500,310},{510,780},{930,800},{930,340}};
            case 9, 10 -> new int[][] {{100,330},{440,320},{790,330},{110,740},{440,740},{790,740},{1000,560}};
            case 12 -> new int[][] {{100,330},{450,310},{310,570},{670,570},{850,310},{990,610},{310,820},{670,820}};
            case 13 -> new int[][] {{85,340},{365,310},{650,350},{940,310},{85,820},{365,650},{650,650},{940,820}};
            case 14 -> new int[][] {{100,310},{470,310},{860,310},{100,570},{470,570},{860,570},{100,815},{860,815}};
            default -> new int[][] {{85,340},{365,310},{650,350},{940,310},{85,760},{365,800},{650,750},{940,800}};
        };
        Map<String, CanalMapArt.Landmark> landmarks = new LinkedHashMap<>();
        for (int index = 0; index < ids.length(); index++) {
            landmarks.put(String.valueOf(ids.charAt(index)), atlas.landmark(positions[index][0], positions[index][1], index));
        }
        return new CanalMapArt(landmarks, scene -> paintCountry(scene, number, setting), number == 12 || number == 13);
    }

    private static void paintCountry(Graphics2D scene, int number, Setting setting) {
        scene.setPaint(new GradientPaint(0, 0, new Color(setting.sky), 0, 941, new Color(setting.ground)));
        scene.fillRect(0, 0, 1672, 941);
        // Keep scenery around the board perimeter so labels and route choices stay unobstructed.
        scene.setColor(new Color(setting.foliage, false));
        for (int index = 0; index < 9; index++) {
            int x = index * 165 - 100;
            scene.fillOval(x, 90 + index % 3 * 12, 245, 100);
        }
        if (number == 8 || number == 13 || number == 14) {
            paintMountains(scene, number == 8 ? 0xd5b47f : 0xbdcfc9, number == 14);
        }
        if (number == 6 || number == 8 || number == 9 || number == 12 || number == 15) {
            Path2D water = new Path2D.Double();
            water.moveTo(-50, 865);
            water.curveTo(260, 925, 540, 873, 760, 910);
            water.curveTo(990, 960, 1100, 870, 1230, 922);
            scene.setColor(new Color(setting.water));
            scene.setStroke(new BasicStroke(72, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            scene.draw(water);
            scene.setColor(new Color(255,255,255,100));
            scene.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[] {24, 35}, 0));
            scene.draw(water);
        }
        for (int index = 0; index < 9; index++) {
            int x = index % 2 == 0 ? 16 : 1170;
            int y = 245 + index / 2 * 150;
            paintTree(scene, x, y, setting.foliage);
        }
        scene.setColor(new Color(255,255,255,80));
        scene.fillRoundRect(25, 127, 700, 24, 12, 12);
        scene.setFont(UiFonts.create(Font.BOLD, 16));
        scene.setColor(CanalMapArt.INK);
        scene.drawString(setting.legend, 40, 145);
    }

    private static void paintMountains(Graphics2D scene, int color, boolean snowy) {
        scene.setColor(new Color(color));
        for (int index = 0; index < 5; index++) {
            int x = index * 260 - 50;
            scene.fillPolygon(new int[] {x, x + 130, x + 280}, new int[] {235, 120, 235}, 3);
            if (snowy) {
                scene.setColor(new Color(0xfaf9f0));
                scene.fillPolygon(new int[] {x+86,x+130,x+181,x+145,x+122}, new int[] {159,120,159,150,157}, 5);
                scene.setColor(new Color(color));
            }
        }
    }

    private static void paintTree(Graphics2D scene, int x, int y, int foliage) {
        scene.setColor(new Color(0x92745d));
        scene.fillRoundRect(x + 15, y + 20, 9, 30, 5, 5);
        scene.setColor(new Color(foliage).darker());
        scene.fillOval(x - 6, y - 6, 53, 44);
        scene.setColor(new Color(foliage));
        scene.fillOval(x - 10, y - 11, 34, 35);
        scene.fillOval(x + 14, y - 18, 33, 37);
    }
}
