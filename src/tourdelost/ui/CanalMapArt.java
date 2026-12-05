package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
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

    private final String levelId;

    CanalMapArt() {
        this("L01", THAILAND_LANDMARKS, scene -> PixelMapBackdrop.paint(scene, "L01", THAILAND_LANDMARKS), true);
    }

    private CanalMapArt(String levelId, Map<String, Landmark> landmarks, Consumer<Graphics2D> backdrop,
                        boolean showWalkingTrail) {
        this.levelId = levelId;
        this.landmarks = Map.copyOf(landmarks);
        this.backdrop = backdrop;
        this.showWalkingTrail = showWalkingTrail;
    }

    static CanalMapArt country(String levelId, Map<String, Landmark> landmarks, boolean showWalkingTrail) {
        return new CanalMapArt(levelId, landmarks, scene -> PixelMapBackdrop.paint(scene, levelId, landmarks), showWalkingTrail);
    }

    static CanalMapArt forLevel(String levelId) {
        return switch (levelId) {
            case "L01" -> new CanalMapArt();
            case "L02" -> JapanMapArt.createBoard();
            case "L03" -> NordicMapArt.norway();
            case "L04" -> NordicMapArt.iceland();
            default -> CountryMapArt.createBoard(levelId);
        };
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
        for (Node node : graph.nodes()) {
            paintBuildingFoundation(graphics, landmarks.get(node.id()));
        }
        paintCandidates(graphics, candidates);
        paintRoutes(graphics, graph, latestByRoad, markedEdges, markedNodes);
        paintMissionConnections(graphics, graph, markedEdges, notes);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        boolean powerGrid = graph.edges().stream().anyMatch(edge -> edge.type() == Edge.Type.POWER_LINE);
        for (Node node : graph.nodes()) {
            Landmark place = landmarks.get(node.id());
            AffineTransform transform = AffineTransform.getTranslateInstance(place.iconLeft(), place.iconTop());
            transform.scale(place.scale(), place.scale());
            graphics.drawImage(place.icon(), transform, null);
            if (markedNodes.contains(node.id())) {
                String icon = switch (levelId) {
                    case "L09", "L10" -> "checklist";
                    case "L12" -> "checkpoint";
                    case "L14", "L15" -> "connection";
                    default -> null;
                };
                if (icon != null) paintEquipment(graphics,icon,place.right()-12,place.y()-34);
            }
            if (powerGrid) paintLamp(graphics, place.right()-12, place.y()-22, markedNodes.contains(node.id()));
        }
        paintDestinations(graphics, graph, places, current, hovered, visited);
    }

    private static void paintBuildingFoundation(Graphics2D graphics, Landmark place) {
        double width = place.icon().getWidth() * place.scale();
        double bottom = place.iconTop() + place.icon().getHeight() * place.scale();
        double left = place.iconLeft();
        double apronWidth = Math.max(width + 22,PLATE_WIDTH + 22);
        double apronLeft = place.roadX() - apronWidth / 2;
        double apronTop = bottom - 7;
        double apronHeight = place.y() + 35 - apronTop;
        graphics.setColor(new Color(103,98,73,22));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(apronLeft-5,apronTop,apronWidth+10,apronHeight+4));
        graphics.setColor(new Color(192,177,139,54));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(apronLeft,apronTop+3,apronWidth,apronHeight-3));
        graphics.setColor(new Color(37,46,35,24));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(apronLeft+9,place.y()+16,apronWidth-18,15));
        // Feather the soil into the surrounding terrain instead of placing a hard rectangular lot.
        graphics.setColor(new Color(115,104,75,25));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(left-9,bottom-17,width+18,34));
        graphics.setColor(new Color(160,144,106,42));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(left-4,bottom-12,width+8,24));
        // Broad ambient shadow followed by a narrow contact shadow at the sprite's actual feet.
        graphics.setColor(new Color(30,42,34,28));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(left+3,bottom-11,width+8,22));
        graphics.setColor(new Color(27,36,30,45));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(left+width*.08,bottom-7,width*.86,13));
        graphics.setColor(new Color(24,32,28,63));
        graphics.fill(new java.awt.geom.Ellipse2D.Double(left+width*.18,bottom-4,width*.66,7));
        // Small stones and worn edges tie the smooth landmark sprites to the finer pixel ground.
        for (int index = 0; index < 10; index++) {
            double x = left + width * (index + .5) / 10;
            double y = place.y() + 27 + (index % 3 - 1) * 3;
            graphics.setColor(new Color(index % 2 == 0 ? 137 : 188,145,112,95));
            graphics.fillRect((int) x,(int) y,index % 3 == 0 ? 4 : 2,2);
        }
    }

    private void paintRoutes(Graphics2D graphics, Graph graph, Map<String, MoveRecord> latestByRoad,
                             Set<String> markedEdges, Set<String> poweredNodes) {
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
            graphics.draw(walkway(road, 1));
            MoveRecord traveled = latestByRoad.get(edge.id());
            graphics.setColor(traveled != null || markedEdges.contains(edge.id()) ? TRAIL : ROAD);
            graphics.setStroke(new BasicStroke(13, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(walkway(road, 1));
            if (levelId.equals("L13") && markedEdges.contains(edge.id())) {
                var verge = walkwayPoint(road,.3);
                paintEquipment(graphics,"toolbox",verge.x,verge.y-12);
            }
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
                road = besideRoad(road,15);
                boolean powered = poweredNodes.contains(edge.fromNodeId()) && poweredNodes.contains(edge.toNodeId());
                paintPowerLine(graphics, road, markedEdges.contains(edge.id()), powered);
            } else if (edge.cost() == 0) {
                continue;
            }
            var middle = walkwayPoint(road,.5);
            int x = (int)Math.round(middle.x);
            int y = (int)Math.round(middle.y);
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
            Line2D.Double line = missionLine(graph,edge);
            EdgeNote note = notes.get(edge.id());
            boolean inactive = note != null && note.inactive();
            Color color = inactive ? new Color(0x8a9094) : marked.contains(edge.id()) ? new Color(0xe39b36)
                : switch (edge.type()) {
                    case PIPE -> new Color(0x328fa9);
                    case DEPENDENCY -> new Color(0xc87954);
                    default -> new Color(0x8a67a5);
                };
            if (edge.type() == Edge.Type.PIPE) {
                paintPipe(graphics,line,note,color);
            } else {
                graphics.setColor(new Color(255, 255, 255, 170));
                graphics.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                graphics.draw(walkway(line,1));
                graphics.setColor(color);
                graphics.setStroke(inactive
                    ? new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[] {6, 7}, 0)
                    : new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                graphics.draw(walkway(line,1));
                if (levelId.equals("L11") && marked.contains(edge.id())) {
                    var socket = walkwayPoint(line,.45);
                    paintEquipment(graphics,"fuse",socket.x,socket.y);
                }
                if (edge.type() == Edge.Type.DATA_LINK) {
                    var jack = walkwayPoint(line,.25);
                    graphics.setColor(INK);
                    graphics.fillRoundRect((int)jack.x-6,(int)jack.y-5,12,10,3,3);
                    graphics.setColor(color.brighter());
                    graphics.fillRect((int)jack.x-3,(int)jack.y-2,6,3);
                }
            }
            graphics.setColor(color);
            if (edge.direction() == Edge.Direction.DIRECTED && !inactive) {
                var tip = walkwayPoint(line,.91);
                var behind = walkwayPoint(line,.87);
                double dx = tip.x - behind.x;
                double dy = tip.y - behind.y;
                double length = Math.max(1, Math.hypot(dx, dy));
                double ux = dx / length;
                double uy = dy / length;
                double x = tip.x;
                double y = tip.y;
                Path2D arrow = new Path2D.Double();
                arrow.moveTo(x, y);
                arrow.lineTo(x - ux * 12 - uy * 7, y - uy * 12 + ux * 7);
                arrow.lineTo(x - ux * 12 + uy * 7, y - uy * 12 - ux * 7);
                arrow.closePath();
                graphics.fill(arrow);
            }
            String label = note == null ? edge.capacity().isPresent() ? Integer.toString(edge.capacity().getAsInt()) : "" : note.label();
            if (!label.isEmpty()) {
                var middle = walkwayPoint(line,.5);
                int x = (int) middle.x;
                int y = (int) middle.y;
                int width = graphics.getFontMetrics().stringWidth(label) + 18;
                paintCard(graphics, x - width / 2, y - 18, width, 36, inactive ? new Color(0xe2e2db) : PAPER);
                paintCentered(graphics, label, x, y);
            }
        }
    }

    private Line2D.Double missionLine(Graph graph, Edge edge) {
        var road = roadSegment(landmarks.get(edge.fromNodeId()),landmarks.get(edge.toNodeId()));
        if (edge.type() == Edge.Type.POWER_LINE) return besideRoad(road,15);
        return graph.roadEdgesBetween(edge.fromNodeId(),edge.toNodeId()).isEmpty() ? road : besideRoad(road,22);
    }

    private static Line2D.Double besideRoad(Line2D.Double road,double distance) {
        double dx = road.x2-road.x1, dy = road.y2-road.y1;
        double scale = distance / Math.max(1,Math.hypot(dx,dy));
        return new Line2D.Double(road.x1-dy*scale,road.y1+dx*scale,road.x2-dy*scale,road.y2+dx*scale);
    }

    void paintConnectionFeedback(Graphics2D g, Graph graph, List<Edge> changed, Map<String,EdgeNote> notes,
                                 double progress) {
        for (var edge : changed) {
            boolean power = edge.type() == Edge.Type.POWER_LINE;
            var line = missionLine(graph,edge);
            var point = walkwayPoint(line,power ? .09 + .82*progress : .26);
            double y = point.y - (power ? 29 - 9*Math.sin(Math.PI*progress) : 5);
            Color color = power ? new Color(0xffdf68) : notes.containsKey(edge.id()) && notes.get(edge.id()).inactive()
                ? new Color(0xff825d) : new Color(0x7eeaff);
            int radius = power ? 7 : (int)(12+15*progress);
            int x = (int)Math.round(point.x), cy = (int)Math.round(y);
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float)Math.min(1,3*(1-progress))));
            g.setStroke(new BasicStroke(5));
            g.setColor(INK);
            g.drawOval(x-radius,cy-radius,2*radius,2*radius);
            g.setStroke(new BasicStroke(3));
            g.setColor(color);
            g.drawOval(x-radius,cy-radius,2*radius,2*radius);
            if (power) {
                g.setColor(Color.WHITE);
                g.fillRect(x-3,cy-3,7,7);
            }
        }
    }

    private static void paintPowerLine(Graphics2D graphics, Line2D.Double cable, boolean installed, boolean powered) {
        boolean energized = installed && powered;
        int lift = 29;
        for (int strand : new int[]{-7,7}) {
            var wire = new Path2D.Double();
            for (int i = 0; i <= 24; i++) {
                double progress = i / 24.0;
                var point = walkwayPoint(cable,.09 + .82 * progress);
                double x = point.x + strand;
                double y = point.y - lift + 9 * Math.sin(Math.PI * progress);
                if (i == 0) wire.moveTo(x,y);
                else wire.lineTo(x,y);
            }
            if (energized) {
                graphics.setColor(new Color(255,192,42,90));
                graphics.setStroke(new BasicStroke(12,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                graphics.draw(wire);
            }
            graphics.setColor(installed ? INK : POWER);
            graphics.setStroke(installed ? new BasicStroke(6) :
                new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,10,new float[]{5,7},0));
            graphics.draw(wire);
            if (installed) {
                graphics.setColor(energized ? new Color(0xffe575) : new Color(0xa6d5d1));
                graphics.setStroke(new BasicStroke(3));
                graphics.draw(wire);
            }
        }
        for (double t : new double[]{.09,.91}) {
            var foot = walkwayPoint(cable,t);
            int x = (int)foot.x, y = (int)foot.y;
            graphics.setColor(new Color(38,36,30,90));
            graphics.fillOval(x-5,y-3,20,7);
            graphics.setColor(INK);
            graphics.fillRect(x-4,y-lift,9,lift+1);
            graphics.fillRect(x-12,y-lift-1,25,6);
            graphics.setColor(new Color(0xc89050));
            graphics.fillRect(x-2,y-lift+5,4,lift-6);
            graphics.fillRect(x-10,y-lift+1,21,2);
            for (int strand : new int[]{-7,7}) {
                graphics.setColor(INK);
                graphics.fillRect(x+strand-3,y-lift-6,7,7);
                graphics.setColor(energized ? new Color(0xffef89) : new Color(0xb8ede4));
                graphics.fillRect(x+strand-2,y-lift-5,5,3);
            }
        }

    }

    private static final Map<String,BufferedImage> EQUIPMENT = new java.util.concurrent.ConcurrentHashMap<>();

    private static void paintEquipment(Graphics2D g,String name,double x,double y) {
        var icon = EQUIPMENT.computeIfAbsent(name,key -> {
            try {
                return ImageIO.read(CanalMapArt.class.getResource("/images/hud/" + key + ".png"));
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        });
        g.drawImage(icon,(int)x-13,(int)y-13,26,26,null);
    }

    private static void paintLamp(Graphics2D g,int x,int y,boolean lit) {
        g.setColor(INK);
        g.fillRect(x-2,y-19,4,19);
        if (lit) {
            g.setColor(new Color(255,211,96,95));
            g.fillOval(x-13,y-34,26,26);
        }
        g.setColor(INK);
        g.fillRoundRect(x-6,y-28,12,13,4,4);
        g.setColor(lit ? new Color(0xffdf78) : new Color(0x86959a));
        g.fillRect(x-4,y-25,8,7);
        g.setColor(lit ? Color.WHITE : new Color(0xb0bfbb));
        g.fillRect(x-3,y-24,3,3);
    }

    private static void paintPipe(Graphics2D g,Line2D.Double line,EdgeNote note,Color color) {
        boolean closed = note != null && note.inactive();
        var body = walkway(line,1);
        g.translate(2,4);
        strokePipe(g,body,21,new Color(31,46,49,92));
        g.translate(-2,-4);
        strokePipe(g,body,20,new Color(0x253c46));
        strokePipe(g,body,16,new Color(0x819da5));
        Color bore = closed || (note != null && note.flow()==0) ? new Color(0x59757e) : color.brighter();
        strokePipe(g,body,10,bore);
        g.translate(-1,-2);
        strokePipe(g,body,2,new Color(0xc9e7df));
        g.translate(1,2);
        for (double t : new double[]{.17,.78}) {
            var collar = walkwayPoint(line,t);
            var ahead = walkwayPoint(line,t+.02);
            Graphics2D joint = (Graphics2D)g.create();
            joint.translate(collar.x,collar.y);
            joint.rotate(Math.atan2(ahead.y-collar.y,ahead.x-collar.x));
            joint.setColor(INK);
            joint.fillRoundRect(-5,-12,10,24,3,3);
            joint.setColor(new Color(0xacc3c3));
            joint.fillRect(-3,-10,5,20);
            joint.setColor(Color.WHITE);
            joint.fillRect(-2,-8,3,3);
            joint.dispose();
        }
        var valve = walkwayPoint(line,.26);
        int x=(int)valve.x,y=(int)valve.y-5;
        g.setColor(INK);
        g.fillOval(x-12,y-12,24,24);
        g.setColor(closed ? new Color(0xf56c4e) : new Color(0xffc363));
        g.setStroke(new BasicStroke(3));
        g.drawOval(x-9,y-9,18,18);
        g.drawLine(x-8,y,x+8,y);
        if (!closed) g.drawLine(x,y-8,x,y+8);
        g.setColor(Color.WHITE);
        g.fillRect(x-2,y-2,4,4);
    }

    private static void strokePipe(Graphics2D g,Path2D path,int width,Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(path);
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
            position = walkwayPoint(road, (progress - entrance) / (1 - 2 * entrance));
        }
        return new Point2D.Double(position.x * width / MAP_WIDTH, position.y * height / HEIGHT);
    }

    private static Point2D.Double between(double x1, double y1, double x2, double y2, double progress) {
        return new Point2D.Double(x1 + (x2 - x1) * progress, y1 + (y2 - y1) * progress);
    }

    // A symmetric bend keeps both travel directions on the same track.
    private static Point2D.Double walkwayPoint(Line2D.Double road, double t) {
        double dx = road.x2-road.x1, dy = road.y2-road.y1;
        double length = Math.max(1,Math.hypot(dx,dy));
        int orientation = dx < 0 || (dx == 0 && dy < 0) ? -1 : 1;
        double bend = orientation * Math.min(14,length*.14) * Math.sin(Math.PI*t);
        return new Point2D.Double(road.x1+t*dx-bend*dy/length, road.y1+t*dy+bend*dx/length);
    }

    private static Path2D walkway(Line2D.Double road, double end) {
        var path = new Path2D.Double();
        path.moveTo(road.x1,road.y1);
        for (int i=1; i<=16; i++) {
            var point = walkwayPoint(road,end*i/16);
            path.lineTo(point.x,point.y);
        }
        return path;
    }

    private static void paintTravelDirection(Graphics2D graphics, Line2D.Double road) {
        var head = walkwayPoint(road,.91);
        var tail = walkwayPoint(road,.84);
        double length = Math.max(1,head.distance(tail));
        double ux = (head.x-tail.x)/length, uy = (head.y-tail.y)/length;
        double headX = head.x, headY = head.y;
        graphics.setColor(Color.WHITE);
        graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10.0f, new float[] {9.0f, 12.0f}, 0.0f));
        graphics.draw(walkway(road,.84));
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

        int roadX() {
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
