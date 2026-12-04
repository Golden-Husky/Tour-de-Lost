package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.Node;

/** วางป้ายและเส้นทางจริงของด่านแรกลงบนภาพชุมชนริมคลอง */
final class CanalMapArt {
    static final int WIDTH = 1672;
    static final int HEIGHT = 941;
    static final int MAP_WIDTH = 1200;
    static final Color INK = new Color(0x111c31);
    static final Color PAPER = new Color(0xfff5df);
    static final Color GOLD = new Color(0xffd24d);
    static final Color TEAL = new Color(0x8eedd8);
    private static final Color TRAIL = new Color(0x18bba2);
    private static final Color ROAD = new Color(0xb8b6ba);
    private static final int NODE_RADIUS = 32;
    private static final int PLATE_WIDTH = 260;
    private static final int PLATE_HALF_HEIGHT = 27;
    private static final Font COST_FONT = UiFonts.create(Font.BOLD, 29);
    private static final Font NODE_FONT = UiFonts.create(Font.BOLD, 43);
    private static final Font PLACE_FONT = UiFonts.create(Font.BOLD, 29);
    private static final double LANDMARK_SCALE = .84;
    private static final Polygon CANAL_BANK = outline(0, 121, 172, 121, 175, 144, 163, 174, 119, 205,
        120, 249, 96, 295, 189, 306, 177, 477, 97, 487, 70, 559, 0, 642);
    private static final Polygon LOWER_BANK = outline(0, 680, 180, 680, 193, 781, 428, 781,
        428, 857, 0, 857);
    private static final Map<String, Landmark> LANDMARKS = Map.of(
        "S", new Landmark(158, 376, 253, 299, outline(99, 281, 116, 254, 147, 250, 145, 221,
            127, 217, 125, 195, 251, 143, 377, 197, 378, 218, 351, 220, 353, 246, 383, 248,
            409, 269, 410, 303, 99, 303)),
        "A", new Landmark(482, 300, 626, 302, outline(474, 197, 541, 157, 657, 157, 685, 182,
            749, 182, 777, 209, 779, 277, 757, 290, 775, 294, 775, 306, 471, 306)),
        "H", new Landmark(887, 326, 1026, 300, outline(870, 280, 884, 251, 929, 244, 931, 219,
            910, 218, 908, 198, 1008, 154, 1024, 160, 1032, 154, 1071, 154, 1084, 176,
            1144, 197, 1144, 219, 1121, 221, 1121, 245, 1151, 250, 1172, 278, 1174, 306, 869, 306)),
        "B", new Landmark(215, 684, 256, 572, outline(99, 545, 144, 526, 153, 485, 195, 449,
            220, 453, 252, 416, 271, 416, 297, 454, 329, 449, 375, 480, 383, 526,
            413, 547, 413, 579, 99, 579)),
        "C", new Landmark(547, 621, 625, 573, outline(463, 448, 791, 448, 791, 580, 463, 580)),
        "T", new Landmark(884, 551, 1000, 573, outline(833, 542, 850, 520, 883, 513, 888, 477,
            912, 475, 915, 450, 952, 450, 956, 429, 1043, 429, 1054, 450, 1088, 450,
            1090, 475, 1115, 478, 1116, 507, 1169, 533, 1169, 582, 833, 582)),
        "D", new Landmark(947, 813, 992, 798, outline(820, 669, 1171, 669, 1171, 803, 820, 803))
    );

    private final BufferedImage backdrop = loadBackdrop();

    void paintBackdrop(Graphics2D graphics, int width, int height) {
        Graphics2D scene = (Graphics2D) graphics.create();
        try {
            scene.scale(width / (double) WIDTH, height / (double) HEIGHT);
            scene.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            scene.drawImage(backdrop, 0, 0, WIDTH, HEIGHT, 1255, 0, WIDTH, HEIGHT, null);
            paintClipped(scene, CANAL_BANK);
            paintClipped(scene, LOWER_BANK);
        } finally {
            scene.dispose();
        }
    }

    private void paintClipped(Graphics2D graphics, Polygon area) {
        Graphics2D clipped = (Graphics2D) graphics.create();
        try {
            clipped.clip(area);
            clipped.drawImage(backdrop, 0, 0, null);
        } finally {
            clipped.dispose();
        }
    }

    private static Polygon outline(int... coordinates) {
        Polygon polygon = new Polygon();
        for (int index = 0; index < coordinates.length; index += 2) {
            polygon.addPoint(coordinates[index], coordinates[index + 1]);
        }
        return polygon;
    }

    Point2D.Double center(String nodeId, int width, int height) {
        Landmark place = LANDMARKS.get(nodeId);
        return new Point2D.Double(place.x() * width / (double) MAP_WIDTH, place.y() * height / (double) HEIGHT);
    }

    Optional<String> findNodeAt(Point point, int width, int height) {
        if (width == 0 || height == 0) {
            return Optional.empty();
        }
        double x = point.x * (double) MAP_WIDTH / width;
        double y = point.y * (double) HEIGHT / height;
        return LANDMARKS.entrySet().stream()
            .filter(entry -> entry.getValue().hit(x, y))
            .map(Map.Entry::getKey)
            .findFirst();
    }

    void paintBoard(Graphics2D graphics, Graph graph, Map<String, String> places, String current,
                           String hovered, List<MoveRecord> history) {
        Map<String, MoveRecord> latestByRoad = new HashMap<>();
        Set<String> visited = new HashSet<>();
        for (MoveRecord move : history) {
            latestByRoad.put(move.edgeId(), move);
            visited.add(move.fromNodeId());
            visited.add(move.toNodeId());
        }
        paintRoutes(graphics, graph, latestByRoad);
        for (Node node : graph.nodes()) {
            Landmark place = LANDMARKS.get(node.id());
            Graphics2D sprite = (Graphics2D) graphics.create();
            try {
                sprite.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                sprite.translate(place.roadX(), place.y() - PLATE_HALF_HEIGHT);
                sprite.scale(LANDMARK_SCALE, LANDMARK_SCALE);
                sprite.translate(-place.sourceX(), -place.sourceY());
                paintClipped(sprite, place.sprite());
            } finally {
                sprite.dispose();
            }
        }
        paintDestinations(graphics, graph, places, current, hovered, visited);
    }

    private static void paintRoutes(Graphics2D graphics, Graph graph, Map<String, MoveRecord> latestByRoad) {
        graphics.setFont(COST_FONT);
        for (Edge edge : graph.edges()) {
            Landmark from = LANDMARKS.get(edge.fromNodeId());
            Landmark to = LANDMARKS.get(edge.toNodeId());
            Line2D.Double road = roadSegment(from, to);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(23.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            graphics.draw(road);
            MoveRecord traveled = latestByRoad.get(edge.id());
            graphics.setColor(traveled == null ? ROAD : TRAIL);
            graphics.setStroke(new BasicStroke(17.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            graphics.draw(road);
            if (traveled != null) {
                paintTravelDirection(graphics,
                    roadSegment(LANDMARKS.get(traveled.fromNodeId()), LANDMARKS.get(traveled.toNodeId())));
            }
        }
        for (Edge edge : graph.edges()) {
            Line2D.Double road = roadSegment(LANDMARKS.get(edge.fromNodeId()), LANDMARKS.get(edge.toNodeId()));
            int x = (int) Math.round((road.x1 + road.x2) / 2.0);
            int y = (int) Math.round((road.y1 + road.y2) / 2.0);
            paintCard(graphics, x - 23, y - 21, 46, 42, PAPER);
            paintCentered(graphics, Integer.toString(edge.cost()), x, y);
        }
    }

    private static Line2D.Double roadSegment(Landmark from, Landmark to) {
        if (Math.abs(from.x() - to.x()) > Math.abs(from.y() - to.y())) {
            return from.x() < to.x()
                ? new Line2D.Double(from.right(), from.y(), to.left(), to.y())
                : new Line2D.Double(from.left(), from.y(), to.right(), to.y());
        }
        // วาดส่วนถนนที่เห็นจากฐานป้ายไปถึงขอบหลังคาของสถานที่แถวล่าง
        return from.y() < to.y()
            ? new Line2D.Double(from.roadX(), from.y() + PLATE_HALF_HEIGHT, to.roadX(), to.roofY())
            : new Line2D.Double(from.roadX(), from.roofY(), to.roadX(), to.y() + PLATE_HALF_HEIGHT);
    }

    Point2D.Double walkPosition(String fromId, String toId, double progress, int width, int height) {
        Landmark from = LANDMARKS.get(fromId);
        Landmark to = LANDMARKS.get(toId);
        Line2D.Double road = roadSegment(from, to);
        final double entrance = .18;
        Point2D.Double position;
        if (progress < entrance) {
            position = between(from.x(), from.y(), road.x1, road.y1, progress / entrance);
        } else if (progress > 1 - entrance) {
            position = between(road.x2, road.y2, to.x(), to.y(), (progress - 1 + entrance) / entrance);
        } else {
            position = between(road.x1, road.y1, road.x2, road.y2, (progress - entrance) / (1 - 2 * entrance));
        }
        return new Point2D.Double(position.x * width / MAP_WIDTH, position.y * height / HEIGHT);
    }

    private static Point2D.Double between(double x1, double y1, double x2, double y2, double progress) {
        return new Point2D.Double(x1 + (x2 - x1) * progress, y1 + (y2 - y1) * progress);
    }

    private static void paintTravelDirection(Graphics2D graphics, Line2D.Double road) {
        double dx = road.x2 - road.x1;
        double dy = road.y2 - road.y1;
        double length = Math.hypot(dx, dy);
        double ux = dx / length;
        double uy = dy / length;
        double headX = road.x2 - ux * 10.0;
        double headY = road.y2 - uy * 10.0;
        graphics.setColor(Color.WHITE);
        graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10.0f, new float[] {9.0f, 12.0f}, 0.0f));
        graphics.draw(new Line2D.Double(road.x1, road.y1, headX - ux * 11, headY - uy * 11));
        Path2D chevron = new Path2D.Double();
        chevron.moveTo(headX - ux * 10 - uy * 7, headY - uy * 10 + ux * 7);
        chevron.lineTo(headX, headY);
        chevron.lineTo(headX - ux * 10 + uy * 7, headY - uy * 10 - ux * 7);
        graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(chevron);
    }

    private static void paintDestinations(Graphics2D graphics, Graph graph, Map<String, String> places, String current,
                                          String hovered, Set<String> visited) {
        for (Node node : graph.nodes()) {
            String id = node.id();
            Landmark place = LANDMARKS.get(id);
            boolean here = id.equals(current);
            int left = place.left();
            int top = place.y() - NODE_RADIUS;
            int diameter = 2 * NODE_RADIUS;
            Color badge = here ? GOLD : visited.contains(id) ? TEAL : PAPER;
            graphics.setColor(id.equals(hovered) ? Color.WHITE : PAPER);
            graphics.fillRoundRect(left, place.y() - PLATE_HALF_HEIGHT, PLATE_WIDTH, 2 * PLATE_HALF_HEIGHT,
                2 * PLATE_HALF_HEIGHT, 2 * PLATE_HALF_HEIGHT);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(4.0f));
            graphics.drawRoundRect(left, place.y() - PLATE_HALF_HEIGHT, PLATE_WIDTH, 2 * PLATE_HALF_HEIGHT,
                2 * PLATE_HALF_HEIGHT, 2 * PLATE_HALF_HEIGHT);
            if (here || id.equals(hovered)) {
                graphics.setColor(here ? GOLD : TEAL);
                graphics.fillOval(left - 6, top - 6, diameter + 12, diameter + 12);
            }
            graphics.setColor(badge);
            graphics.fillOval(left, top, diameter, diameter);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(4.0f));
            graphics.drawOval(left, top, diameter, diameter);
            graphics.setFont(NODE_FONT);
            paintCentered(graphics, id, place.x(), place.y());
            String name = places.get(id);
            if (name != null) {
                graphics.setFont(PLACE_FONT);
                int available = PLATE_WIDTH - diameter - 20;
                int textWidth = graphics.getFontMetrics().stringWidth(name);
                if (textWidth > available) {
                    graphics.setFont(PLACE_FONT.deriveFont(PLACE_FONT.getSize2D() * available / textWidth));
                }
                paintCentered(graphics, name, (place.x() + NODE_RADIUS + place.right()) / 2, place.y());
            }
        }
    }

    static void paintCard(Graphics2D graphics, int x, int y, int width, int height, Color color) {
        graphics.setColor(color);
        graphics.fillRoundRect(x, y, width, height, 22, 22);
        graphics.setColor(INK);
        graphics.setStroke(new BasicStroke(3.0f));
        graphics.drawRoundRect(x, y, width, height, 22, 22);
    }

    private static void paintCentered(Graphics2D graphics, String text, int x, int y) {
        FontMetrics metrics = graphics.getFontMetrics();
        graphics.setColor(INK);
        graphics.drawString(text, x - metrics.stringWidth(text) / 2, y + (metrics.getAscent() - metrics.getDescent()) / 2);
    }

    private static BufferedImage loadBackdrop() {
        URL resource = CanalMapArt.class.getResource("/images/maps/l01-canal-gameplay.png");
        if (resource == null) {
            throw new IllegalStateException("ไม่พบภาพฉากชุมชนริมคลองของ L01");
        }
        try {
            BufferedImage image = ImageIO.read(resource);
            if (image == null) {
                throw new IllegalStateException("อ่านรูปแบบภาพฉาก L01 ไม่ได้");
            }
            return image;
        } catch (IOException exception) {
            throw new UncheckedIOException("โหลดภาพฉาก L01 ไม่สำเร็จ", exception);
        }
    }

    private record Landmark(int x, int y, int sourceX, int sourceY, Polygon sprite) {
        private int left() {
            return x - NODE_RADIUS;
        }

        private int right() {
            return left() + PLATE_WIDTH;
        }

        private int roadX() {
            return left() + PLATE_WIDTH / 2;
        }

        private double roofY() {
            return y - PLATE_HALF_HEIGHT + (sprite.getBounds().y - sourceY) * LANDMARK_SCALE + 8;
        }

        private boolean hit(double pointerX, double pointerY) {
            double spriteX = sourceX + (pointerX - roadX()) / LANDMARK_SCALE;
            double spriteY = sourceY + (pointerY - y + PLATE_HALF_HEIGHT) / LANDMARK_SCALE;
            return new RoundRectangle2D.Double(left(), y - PLATE_HALF_HEIGHT, PLATE_WIDTH, 2 * PLATE_HALF_HEIGHT,
                2 * PLATE_HALF_HEIGHT, 2 * PLATE_HALF_HEIGHT).contains(pointerX, pointerY)
                || Point2D.distanceSq(x, y, pointerX, pointerY) <= (NODE_RADIUS + 8) * (NODE_RADIUS + 8)
                || sprite.contains(spriteX, spriteY);
        }
    }
}
