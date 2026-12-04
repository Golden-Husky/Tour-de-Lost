package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.Node;
import tourdelost.game.mission.Mission.EdgeNote;

/** วาดสถานที่ ป้าย และทางเดินจริงบนฉากของด่าน */
final class CanalMapArt {
    static final int WIDTH = 1672;
    static final int HEIGHT = 941;
    static final int MAP_WIDTH = 1200;
    static final Color INK = new Color(0x111c31);
    static final Color PAPER = new Color(0xfff5df);
    static final Color GOLD = new Color(0xffd24d);
    static final Color TEAL = new Color(0x8eedd8);
    private static final Color TRAIL = new Color(0x18bba2);
    private static final Color ROAD = new Color(0xd9b99b);
    private static final Color POWER = new Color(0x9a5b26);
    private static final Color LIVE_POWER = new Color(0xe09b2b);
    private static final int NODE_RADIUS = 24;
    private static final int PLATE_WIDTH = 198;
    private static final int PLATE_HALF_HEIGHT = 20;
    private static final Font COST_FONT = UiFonts.create(Font.BOLD, 23);
    private static final Font NODE_FONT = UiFonts.create(Font.BOLD, 30);
    private static final Font PLACE_FONT = UiFonts.create(Font.BOLD, 22);
    private static final double LANDMARK_SCALE = .60;
    private static final Map<String, Landmark> THAILAND_LANDMARKS = Map.of(
        "S", new Landmark(158, 376, -154, -153, loadIcon("S")),
        "A", new Landmark(482, 300, -152, -142, loadIcon("A")),
        "H", new Landmark(887, 326, -157, -146, loadIcon("H")),
        "B", new Landmark(215, 684, -157, -156, loadIcon("B")),
        "C", new Landmark(547, 621, -162, -125, loadIcon("C")),
        "T", new Landmark(884, 551, -167, -144, loadIcon("T")),
        "D", new Landmark(947, 813, -172, -129, loadIcon("D"))
    );
    private final Map<String, Landmark> landmarks;
    private final Consumer<Graphics2D> backdrop;
    private final boolean showWalkingTrail;

    CanalMapArt() {
        this(THAILAND_LANDMARKS, CanalMapArt::paintThailandBackdrop);
    }

    CanalMapArt(Map<String, Landmark> landmarks, Consumer<Graphics2D> backdrop) {
        this(landmarks, backdrop, true);
    }

    CanalMapArt(Map<String, Landmark> landmarks, Consumer<Graphics2D> backdrop, boolean showWalkingTrail) {
        this.landmarks = Map.copyOf(landmarks);
        this.backdrop = backdrop;
        this.showWalkingTrail = showWalkingTrail;
    }

    void paintBackdrop(Graphics2D graphics, int width, int height) {
        Graphics2D scene = (Graphics2D) graphics.create();
        try {
            scene.scale(width / (double) WIDTH, height / (double) HEIGHT);
            scene.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            backdrop.accept(scene);
        } finally {
            scene.dispose();
        }
    }

    private static void paintThailandBackdrop(Graphics2D scene) {
        scene.setPaint(new GradientPaint(0, 0, new Color(0xf9dccb), 0, HEIGHT, new Color(0xfff1df)));
        scene.fillRect(0, 0, WIDTH, HEIGHT);
        Path2D canal = new Path2D.Double();
        canal.moveTo(-85, 604);
        canal.curveTo(80, 624, 70, 825, 302, 840);
        canal.curveTo(471, 858, 551, 784, 690, 804);
        canal.curveTo(883, 835, 881, 951, 1144, 901);
        canal.curveTo(1390, 867, 1500, 764, 1740, 790);
        scene.setStroke(new BasicStroke(96, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        scene.setColor(new Color(0xd2e0c8));
        scene.draw(canal);
        scene.setStroke(new BasicStroke(70, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        scene.setColor(new Color(0xa9d5ce));
        scene.draw(canal);
        scene.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10, new float[] {28, 37}, 0));
        scene.setColor(new Color(0xd5eae0));
        scene.draw(canal);
        paintCanalDetails(scene);
    }

    private static void paintCanalDetails(Graphics2D scene) {
        paintBankPlants(scene, 85, 565, 1.15);
        paintBankPlants(scene, 618, 743, .85);
        paintBankPlants(scene, 1143, 500, .93);
        paintPier(scene);
        paintLotus(scene, 300, 844, 1.0);
        paintLotus(scene, 655, 807, .78);
    }

    private static void paintBankPlants(Graphics2D scene, double x, double y, double scale) {
        Graphics2D plants = (Graphics2D) scene.create();
        try {
            plants.translate(x, y);
            plants.scale(scale, scale);
            plants.setColor(new Color(0xe3d9b4));
            plants.fillOval(-44, 1, 88, 18);
            plants.setColor(new Color(0xa8b882));
            plants.fillOval(-37, -9, 31, 21);
            plants.fillOval(10, -14, 29, 24);
            plants.setColor(new Color(0xc1c998));
            plants.fillOval(-25, -11, 31, 19);
            plants.fillOval(22, -6, 20, 16);

            Path2D leaves = new Path2D.Double();
            leaves.moveTo(-2, 7);
            leaves.quadTo(-26, -3, -25, -25);
            leaves.quadTo(-9, -19, 0, 2);
            leaves.quadTo(-10, -18, -5, -36);
            leaves.quadTo(8, -22, 5, 2);
            leaves.quadTo(10, -21, 22, -25);
            leaves.quadTo(23, -7, 8, 7);
            leaves.closePath();
            plants.setColor(new Color(0x879e72));
            plants.fill(leaves);
        } finally {
            plants.dispose();
        }
    }

    private static void paintPier(Graphics2D scene) {
        Graphics2D pier = (Graphics2D) scene.create();
        try {
            pier.translate(88, 666);
            pier.rotate(Math.toRadians(22));
            pier.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            pier.setColor(new Color(0xa88b6f));
            pier.fillRoundRect(-12, -21, 24, 48, 7, 7);
            pier.setColor(new Color(0xd3b796));
            pier.fillRoundRect(-10, -23, 20, 47, 5, 5);
            pier.setColor(new Color(0xad9175));
            for (int y = -15; y < 22; y += 8) {
                pier.drawLine(-9, y, 9, y);
            }
            pier.fillOval(-15, 17, 7, 12);
            pier.fillOval(8, 17, 7, 12);
        } finally {
            pier.dispose();
        }
    }

    private static void paintLotus(Graphics2D scene, double x, double y, double scale) {
        Graphics2D lotus = (Graphics2D) scene.create();
        try {
            lotus.translate(x, y);
            lotus.scale(scale, scale);
            lotus.setColor(new Color(0xc2e1d5));
            lotus.fillOval(-28, -2, 56, 18);
            lotus.setColor(new Color(0x80ac91));
            lotus.fillArc(-24, -2, 26, 14, 18, 327);
            lotus.fillArc(6, 2, 20, 11, 45, 320);
            lotus.setColor(new Color(0xc2878c));
            lotus.fillOval(-4, -10, 11, 11);
            lotus.setColor(new Color(0xe4adb1));
            lotus.fillOval(-9, -7, 10, 9);
            lotus.fillOval(2, -7, 10, 9);
        } finally {
            lotus.dispose();
        }
    }

    Point2D.Double center(String nodeId, int width, int height) {
        Landmark place = landmarks.get(nodeId);
        return new Point2D.Double(place.x() * width / (double) MAP_WIDTH, place.y() * height / (double) HEIGHT);
    }

    Optional<String> findNodeAt(Point point, int width, int height, Graph visibleGraph) {
        if (width == 0 || height == 0) {
            return Optional.empty();
        }
        double x = point.x * (double) MAP_WIDTH / width;
        double y = point.y * (double) HEIGHT / height;
        return landmarks.entrySet().stream()
            .filter(entry -> visibleGraph.findNode(entry.getKey()).isPresent())
            .filter(entry -> entry.getValue().hit(x, y))
            .map(Map.Entry::getKey)
            .findFirst();
    }

    void paintBoard(Graphics2D graphics, Graph graph, Map<String, String> places, String current,
                    String hovered, List<MoveRecord> history, Set<String> markedNodes, Set<String> markedEdges) {
        paintBoard(graphics, graph, places, current, hovered, history, markedNodes, markedEdges, List.of(), Map.of());
    }

    void paintBoard(Graphics2D graphics, Graph graph, Map<String, String> places, String current,
                    String hovered, List<MoveRecord> history, Set<String> markedNodes, Set<String> markedEdges,
                    List<Edge> candidates, Map<String, EdgeNote> notes) {
        Map<String, MoveRecord> latestByRoad = new HashMap<>();
        Set<String> visited = new HashSet<>(markedNodes);
        if (showWalkingTrail) {
            for (MoveRecord move : history) {
                latestByRoad.put(move.edgeId(), move);
                visited.add(move.fromNodeId());
                visited.add(move.toNodeId());
            }
        }
        paintCandidates(graphics, candidates);
        paintRoutes(graphics, graph, latestByRoad, markedEdges);
        paintMissionConnections(graphics, graph, markedEdges, notes);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (Node node : graph.nodes()) {
            Landmark place = landmarks.get(node.id());
            AffineTransform transform = AffineTransform.getTranslateInstance(place.iconLeft(), place.iconTop());
            transform.scale(place.scale(), place.scale());
            graphics.drawImage(place.icon(), transform, null);
        }
        paintDestinations(graphics, graph, places, current, hovered, visited);
    }

    private void paintRoutes(Graphics2D graphics, Graph graph, Map<String, MoveRecord> latestByRoad,
                             Set<String> markedEdges) {
        graphics.setFont(COST_FONT);
        for (Edge edge : graph.edges()) {
            if (edge.type() != Edge.Type.ROAD) {
                continue;
            }
            Landmark from = landmarks.get(edge.fromNodeId());
            Landmark to = landmarks.get(edge.toNodeId());
            Line2D.Double road = roadSegment(from, to);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(17, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(road);
            MoveRecord traveled = latestByRoad.get(edge.id());
            graphics.setColor(traveled != null || markedEdges.contains(edge.id()) ? TRAIL : ROAD);
            graphics.setStroke(new BasicStroke(13, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(road);
            if (traveled != null) {
                paintTravelDirection(graphics,
                    roadSegment(landmarks.get(traveled.fromNodeId()), landmarks.get(traveled.toNodeId())));
            }
        }
        for (Edge edge : graph.edges()) {
            if (edge.type() != Edge.Type.ROAD && edge.type() != Edge.Type.POWER_LINE) {
                continue;
            }
            Line2D.Double road = roadSegment(landmarks.get(edge.fromNodeId()), landmarks.get(edge.toNodeId()));
            if (edge.type() == Edge.Type.POWER_LINE) {
                road = paintPowerLine(graphics, road, markedEdges.contains(edge.id()));
            } else if (edge.cost() == 0) {
                continue;
            }
            int x = (int) Math.round((road.x1 + road.x2) / 2.0);
            int y = (int) Math.round((road.y1 + road.y2) / 2.0);
            paintCard(graphics, x - 20, y - 17, 40, 34, PAPER);
            paintCentered(graphics, Integer.toString(edge.cost()), x, y);
        }
    }

    private void paintCandidates(Graphics2D graphics, List<Edge> candidates) {
        graphics.setColor(new Color(0x985d9a));
        graphics.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10, new float[] {10, 9}, 0));
        for (Edge edge : candidates) {
            graphics.draw(roadSegment(landmarks.get(edge.fromNodeId()), landmarks.get(edge.toNodeId())));
        }
    }

    /** Mission connections run beside walking roads, with their own direction and live labels. */
    private void paintMissionConnections(Graphics2D graphics, Graph graph, Set<String> marked,
                                         Map<String, EdgeNote> notes) {
        graphics.setFont(COST_FONT);
        for (Edge edge : graph.edges()) {
            if (edge.type() == Edge.Type.ROAD || edge.type() == Edge.Type.POWER_LINE) {
                continue;
            }
            Line2D.Double line = roadSegment(landmarks.get(edge.fromNodeId()), landmarks.get(edge.toNodeId()));
            if (!graph.roadEdgesBetween(edge.fromNodeId(), edge.toNodeId()).isEmpty()) {
                double length = Math.max(1, Math.hypot(line.x2 - line.x1, line.y2 - line.y1));
                double nx = -(line.y2 - line.y1) / length * 22;
                double ny = (line.x2 - line.x1) / length * 22;
                line = new Line2D.Double(line.x1 + nx, line.y1 + ny, line.x2 + nx, line.y2 + ny);
            }
            EdgeNote note = notes.get(edge.id());
            boolean inactive = note != null && note.inactive();
            Color color = inactive ? new Color(0x8a9094) : marked.contains(edge.id()) ? new Color(0xe39b36)
                : switch (edge.type()) {
                    case PIPE -> new Color(0x328fa9);
                    case DEPENDENCY -> new Color(0xc87954);
                    default -> new Color(0x8a67a5);
                };
            graphics.setColor(new Color(255, 255, 255, 170));
            graphics.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(line);
            graphics.setColor(color);
            graphics.setStroke(inactive
                ? new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[] {6, 7}, 0)
                : new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(line);
            if (edge.direction() == Edge.Direction.DIRECTED && !inactive) {
                double dx = line.x2 - line.x1;
                double dy = line.y2 - line.y1;
                double length = Math.max(1, Math.hypot(dx, dy));
                double ux = dx / length;
                double uy = dy / length;
                double x = line.x1 + dx * .96;
                double y = line.y1 + dy * .96;
                Path2D arrow = new Path2D.Double();
                arrow.moveTo(x, y);
                arrow.lineTo(x - ux * 12 - uy * 7, y - uy * 12 + ux * 7);
                arrow.lineTo(x - ux * 12 + uy * 7, y - uy * 12 - ux * 7);
                arrow.closePath();
                graphics.fill(arrow);
            }
            String label = note == null ? edge.capacity().isPresent() ? Integer.toString(edge.capacity().getAsInt()) : "" : note.label();
            if (!label.isEmpty()) {
                int x = (int) ((line.x1 + line.x2) / 2);
                int y = (int) ((line.y1 + line.y2) / 2);
                int width = graphics.getFontMetrics().stringWidth(label) + 18;
                paintCard(graphics, x - width / 2, y - 18, width, 36, inactive ? new Color(0xe2e2db) : PAPER);
                paintCentered(graphics, label, x, y);
            }
        }
    }

    private static Line2D.Double paintPowerLine(Graphics2D graphics, Line2D.Double road, boolean live) {
        double dx = road.x2 - road.x1;
        double dy = road.y2 - road.y1;
        double length = Math.max(1, Math.hypot(dx, dy));
        double offsetX = -dy / length * 15;
        double offsetY = dx / length * 15;
        var cable = new Line2D.Double(road.x1 + offsetX, road.y1 + offsetY, road.x2 + offsetX, road.y2 + offsetY);
        graphics.setColor(live ? LIVE_POWER : POWER);
        graphics.setStroke(live
            ? new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            : new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[] {9, 7}, 0));
        graphics.draw(cable);
        return cable;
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
        Landmark from = landmarks.get(fromId);
        Landmark to = landmarks.get(toId);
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

    private void paintDestinations(Graphics2D graphics, Graph graph, Map<String, String> places, String current,
                                          String hovered, Set<String> visited) {
        for (Node node : graph.nodes()) {
            String id = node.id();
            Landmark place = landmarks.get(id);
            boolean here = id.equals(current);
            int left = place.left();
            int top = place.y() - NODE_RADIUS;
            int diameter = 2 * NODE_RADIUS;
            Color badge = here ? GOLD : visited.contains(id) ? TEAL : PAPER;
            graphics.setColor(id.equals(hovered) ? Color.WHITE : PAPER);
            graphics.fillRoundRect(left, place.y() - PLATE_HALF_HEIGHT, PLATE_WIDTH, 2 * PLATE_HALF_HEIGHT,
                2 * PLATE_HALF_HEIGHT, 2 * PLATE_HALF_HEIGHT);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(3.0f));
            graphics.drawRoundRect(left, place.y() - PLATE_HALF_HEIGHT, PLATE_WIDTH, 2 * PLATE_HALF_HEIGHT,
                2 * PLATE_HALF_HEIGHT, 2 * PLATE_HALF_HEIGHT);
            if (here || id.equals(hovered)) {
                graphics.setColor(here ? GOLD : TEAL);
                graphics.fillOval(left - 6, top - 6, diameter + 12, diameter + 12);
            }
            graphics.setColor(badge);
            graphics.fillOval(left, top, diameter, diameter);
            graphics.setColor(INK);
            graphics.setStroke(new BasicStroke(3.0f));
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

    private static BufferedImage loadIcon(String id) {
        URL resource = CanalMapArt.class.getResource("/images/maps/l01-landmarks/"
            + id.toLowerCase(Locale.ROOT) + ".png");
        if (resource == null) {
            throw new IllegalStateException("ไม่พบไอคอนสถานที่ในด่าน L01: " + id);
        }
        try {
            BufferedImage image = ImageIO.read(resource);
            if (image == null || !image.getColorModel().hasAlpha()) {
                throw new IllegalStateException("ไอคอนสถานที่ในด่าน L01 ต้องเป็นภาพโปร่งใส: " + id);
            }
            return image;
        } catch (IOException exception) {
            throw new UncheckedIOException("โหลดไอคอนสถานที่ในด่าน L01 ไม่สำเร็จ: " + id, exception);
        }
    }

    record Landmark(int x, int y, int offsetX, int offsetY, BufferedImage icon, double scale) {
        Landmark(int x, int y, int offsetX, int offsetY, BufferedImage icon) {
            this(x, y, offsetX, offsetY, icon, LANDMARK_SCALE);
        }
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
            return iconTop() + 8;
        }

        private double iconLeft() {
            return roadX() + offsetX * scale;
        }

        private double iconTop() {
            return y - PLATE_HALF_HEIGHT - 5 + offsetY * scale;
        }

        private boolean hit(double pointerX, double pointerY) {
            int iconX = (int) Math.floor((pointerX - iconLeft()) / scale);
            int iconY = (int) Math.floor((pointerY - iconTop()) / scale);
            return new RoundRectangle2D.Double(left() - 8, y - PLATE_HALF_HEIGHT - 8, PLATE_WIDTH + 16,
                2 * PLATE_HALF_HEIGHT + 16, 2 * PLATE_HALF_HEIGHT, 2 * PLATE_HALF_HEIGHT).contains(pointerX, pointerY)
                || Point2D.distanceSq(x, y, pointerX, pointerY) <= (NODE_RADIUS + 8) * (NODE_RADIUS + 8)
                || (iconX >= 0 && iconY >= 0 && iconX < icon.getWidth() && iconY < icon.getHeight()
                    && (icon.getRGB(iconX, iconY) >>> 24) >= 32);
        }
    }
}
