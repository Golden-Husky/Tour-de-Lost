package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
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
    private static final int NODE_RADIUS = 35;
    private static final Font COST_FONT = UiFonts.create(Font.BOLD, 29);
    private static final Font NODE_FONT = UiFonts.create(Font.BOLD, 43);
    private static final Map<String, Landmark> LANDMARKS = Map.of(
        "S", new Landmark(251, 356),
        "A", new Landmark(536, 356),
        "H", new Landmark(836, 356),
        "B", new Landmark(251, 541),
        "C", new Landmark(536, 541),
        "T", new Landmark(836, 541),
        "D", new Landmark(836, 701)
    );

    private final BufferedImage backdrop = loadBackdrop();

    void paintBackdrop(Graphics2D graphics, int width, int height) {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(backdrop, 0, 0, width, height, null);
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

    static void paintBoard(Graphics2D graphics, Graph graph, String current,
                           String hovered, List<MoveRecord> history) {
        Map<String, MoveRecord> latestByRoad = new HashMap<>();
        Set<String> visited = new HashSet<>();
        for (MoveRecord move : history) {
            latestByRoad.put(move.edgeId(), move);
            visited.add(move.fromNodeId());
            visited.add(move.toNodeId());
        }
        paintRoutes(graphics, graph, latestByRoad);
        paintDestinations(graphics, graph, current, hovered, visited);
    }

    private static void paintRoutes(Graphics2D graphics, Graph graph, Map<String, MoveRecord> latestByRoad) {
        graphics.setFont(COST_FONT);
        for (Edge edge : graph.edges()) {
            Landmark from = LANDMARKS.get(edge.fromNodeId());
            Landmark to = LANDMARKS.get(edge.toNodeId());
            Line2D road = new Line2D.Double(from.x(), from.y(), to.x(), to.y());
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(23.0f));
            graphics.draw(road);
            MoveRecord traveled = latestByRoad.get(edge.id());
            graphics.setColor(traveled == null ? ROAD : TRAIL);
            graphics.setStroke(new BasicStroke(17.0f));
            graphics.draw(road);
            if (traveled != null) {
                paintTravelDirection(graphics, LANDMARKS.get(traveled.fromNodeId()),
                    LANDMARKS.get(traveled.toNodeId()));
            }
        }
        for (Edge edge : graph.edges()) {
            Landmark from = LANDMARKS.get(edge.fromNodeId());
            Landmark to = LANDMARKS.get(edge.toNodeId());
            int x = (from.x() + to.x()) / 2;
            int y = (from.y() + to.y()) / 2;
            paintCard(graphics, x - 23, y - 21, 46, 42, PAPER);
            paintCentered(graphics, Integer.toString(edge.cost()), x, y);
        }
    }

    private static void paintTravelDirection(Graphics2D graphics, Landmark from, Landmark to) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        double length = Math.hypot(dx, dy);
        double ux = dx / length;
        double uy = dy / length;
        double headX = to.x() - ux * (NODE_RADIUS + 10);
        double headY = to.y() - uy * (NODE_RADIUS + 10);
        graphics.setColor(Color.WHITE);
        graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10.0f, new float[] {9.0f, 12.0f}, 0.0f));
        graphics.draw(new Line2D.Double(from.x(), from.y(), headX - ux * 11, headY - uy * 11));
        Path2D chevron = new Path2D.Double();
        chevron.moveTo(headX - ux * 10 - uy * 7, headY - uy * 10 + ux * 7);
        chevron.lineTo(headX, headY);
        chevron.lineTo(headX - ux * 10 + uy * 7, headY - uy * 10 - ux * 7);
        graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(chevron);
    }

    private static void paintDestinations(Graphics2D graphics, Graph graph, String current,
                                          String hovered, Set<String> visited) {
        graphics.setFont(NODE_FONT);
        for (Node node : graph.nodes()) {
            String id = node.id();
            Landmark place = LANDMARKS.get(id);
            boolean here = id.equals(current);
            int left = place.x() - NODE_RADIUS;
            int top = place.y() - NODE_RADIUS;
            int diameter = 2 * NODE_RADIUS;
            Color badge = here ? GOLD : visited.contains(id) ? TEAL : PAPER;
            if (here || id.equals(hovered)) {
                graphics.setColor(here ? GOLD : TEAL);
                graphics.fillOval(left - 6, top - 6, diameter + 12, diameter + 12);
            }
            graphics.setColor(badge);
            graphics.fillOval(left, top, diameter, diameter);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(4.0f));
            graphics.drawOval(left, top, diameter, diameter);
            paintCentered(graphics, id, place.x(), place.y());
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

    private record Landmark(int x, int y) {
        private boolean hit(double pointerX, double pointerY) {
            return Point2D.distanceSq(x, y, pointerX, pointerY) <= (NODE_RADIUS + 8) * (NODE_RADIUS + 8);
        }
    }
}
