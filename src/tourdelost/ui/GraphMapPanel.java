package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.Serial;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.swing.JPanel;
import javax.swing.Timer;
import tourdelost.game.mission.Mission.EdgeNote;
import tourdelost.game.mission.Mission.MapMarks;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.Node;

/** วาดกราฟแบบอ่านอย่างเดียวและส่งรหัสโหนดเมื่อผู้ใช้คลิก */
final class GraphMapPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int MAP_HORIZONTAL_PADDING = 76;
    private static final double NODE_RADIUS = 25.0;
    private static final double NODE_HIT_RADIUS = 32.0;
    private static final long CHARACTER_MOVE_DURATION_NANOS = 1_350_000_000L;
    private static final long WALK_FRAME_DURATION_NANOS = 140_000_000L;
    private static final int CHARACTER_WIDTH = 118;
    private static final int CHARACTER_HEIGHT = 132;
    static final Color LESSON_ROUTE = new Color(7, 126, 104);
    static final Color LESSON_ALTERNATIVE = new Color(166, 102, 0);
    static final Color LESSON_MINT = new Color(209, 247, 233);
    static final Color LESSON_GOLD = new Color(255, 238, 182);

    private transient Graph graph;
    private transient CityTheme theme = CityTheme.MENU;
    private final transient Collection<Node> layoutNodes;
    private transient Map<String, String> places = Map.of();
    private final transient Consumer<String> nodeSelectedAction;
    private final DisplayMode displayMode;
    private final Font edgeFont;
    private final Font nodeFont;
    private final Font legendFont;
    private final transient Map<String, Point2D.Double> nodeCenters = new LinkedHashMap<>();
    private final transient PlayerSpriteSet playerSprites;
    private final transient Timer characterTimer;
    private final transient Timer feedbackTimer;
    private transient List<Edge> changedConnections = List.of();
    private long feedbackStart;
    private static final long FEEDBACK_DURATION = 1_100_000_000L;
    private String currentNodeId;
    private String characterNodeId;
    private String hoveredNodeId;
    private String selectedNodeId;
    private transient Set<String> markedNodeIds = Set.of();
    private transient Set<String> markedEdgeIds = Set.of();
    private transient Set<String> comparisonEdgeIds = Set.of();
    private String lessonMapCaption;
    private transient List<Edge> candidateRoads = List.of();
    private transient Map<String, EdgeNote> edgeNotes = Map.of();
    private transient CanalMapArt canalArt;
    private transient List<Point2D.Double> canalFootAnchors = List.of();
    private transient List<MoveRecord> travelHistory = List.of();
    private transient CharacterMotion characterMotion;
    private transient Runnable characterCompletion;

    GraphMapPanel(
        Graph graph,
        String currentNodeId,
        Consumer<String> nodeSelectedAction
    ) {
        this(graph, currentNodeId, nodeSelectedAction, DisplayMode.GAMEPLAY);
    }

    private GraphMapPanel(
        Graph graph,
        String currentNodeId,
        Consumer<String> nodeSelectedAction,
        DisplayMode displayMode
    ) {
        this.graph = Objects.requireNonNull(graph, "graph");
        layoutNodes = graph.nodes();
        this.nodeSelectedAction = Objects.requireNonNull(
            nodeSelectedAction,
            "nodeSelectedAction"
        );
        this.displayMode = Objects.requireNonNull(displayMode, "displayMode");
        boolean preview = displayMode == DisplayMode.PREVIEW;
        Font base = preview ? UiFonts.previewBody() : UiFonts.create(Font.BOLD, 14);
        edgeFont = base.deriveFont(preview ? 16f : 14f);
        nodeFont = base.deriveFont(Font.BOLD, preview ? 20f : 18f);
        legendFont = base.deriveFont(preview ? 15f : 13f);
        validateNodeId(currentNodeId);
        this.currentNodeId = currentNodeId;
        characterNodeId = currentNodeId;
        playerSprites = PlayerSpriteSet.load();
        characterTimer = new Timer(16, this::advanceCharacterAnimation);
        characterTimer.setCoalesce(true);
        feedbackTimer = new Timer(32, event -> {
            if (System.nanoTime() - feedbackStart >= FEEDBACK_DURATION) stopConnectionFeedback();
            repaint();
        });
        setOpaque(false);
        setPreferredSize(new Dimension(900, 500));
        setFocusable(true);
        getAccessibleContext().setAccessibleName("แผนที่กราฟของด่าน");
        if (displayMode != DisplayMode.LESSON) {
            installMouseInteraction();
        }
    }

    void useTheme(CityTheme theme) {
        this.theme = theme;
    }

    void useCanalBoard(CanalMapArt art) {
        canalArt = Objects.requireNonNull(art, "art");
        if (canalFootAnchors.isEmpty()) {
            canalFootAnchors = playerSprites.frames().stream().map(GraphMapPanel::findFootAnchor).toList();
        }
        nodeCenters.clear();
    }

    void showTravelHistory(List<MoveRecord> moves) {
        travelHistory = List.copyOf(moves);
        repaint();
    }

    static GraphMapPanel createPreviewMap(Graph graph, String nodeId, Consumer<String> onClick) {
        return new GraphMapPanel(graph, nodeId, onClick, DisplayMode.PREVIEW);
    }

    static GraphMapPanel createLessonMap(Graph graph) {
        Objects.requireNonNull(graph, "graph");
        String firstNodeId = graph.nodes().stream().findFirst().orElseThrow().id();
        return new GraphMapPanel(
            graph,
            firstNodeId,
            nodeId -> { },
            DisplayMode.LESSON
        );
    }

    void updateLessonDiagram(Graph diagram, Set<String> nodeIds, Set<String> edgeIds) {
        updateLessonDiagram(diagram, nodeIds, edgeIds, Set.of());
    }

    void useRouteLessonStyle(String levelId) {
        lessonMapCaption = "แผนที่ด่าน " + Integer.parseInt(levelId.substring(1));
    }

    void updateLessonDiagram(Graph diagram, Set<String> nodeIds, Set<String> edgeIds,
        Set<String> alternateIds) {
        if (displayMode != DisplayMode.LESSON) {
            throw new IllegalStateException("Lesson highlights require lesson display mode.");
        }
        Objects.requireNonNull(nodeIds, "nodeIds");
        Objects.requireNonNull(edgeIds, "edgeIds");
        Set<String> copiedNodeIds = Set.copyOf(nodeIds);
        Set<String> copiedEdgeIds = Set.copyOf(edgeIds);
        Set<String> copiedAlternateIds = Set.copyOf(alternateIds);
        for (String nodeId : copiedNodeIds) {
            if (diagram.findNode(nodeId).isEmpty()) {
                throw new IllegalArgumentException("Unknown node: " + nodeId);
            }
        }
        Stream.concat(copiedEdgeIds.stream(), copiedAlternateIds.stream()).forEach(edgeId -> {
            if (diagram.findEdge(edgeId).isEmpty()) {
                throw new IllegalArgumentException("Unknown edge: " + edgeId);
            }
        });
        graph = diagram;
        markedNodeIds = copiedNodeIds;
        markedEdgeIds = copiedEdgeIds;
        comparisonEdgeIds = copiedAlternateIds;
        repaint();
    }

    void updateMissionMarks(MapMarks marks) {
        if (isShowing() && canalArt != null) {
            var changed = graph.edges().stream().filter(edge -> switch (edge.type()) {
                case POWER_LINE -> marks.edges().contains(edge.id()) && !markedEdgeIds.contains(edge.id());
                case PIPE -> edgeNotes.containsKey(edge.id()) && marks.edgeNotes().containsKey(edge.id())
                    && !edgeNotes.get(edge.id()).equals(marks.edgeNotes().get(edge.id()));
                default -> false;
            }).toList();
            if (!changed.isEmpty()) {
                changedConnections = changed;
                feedbackStart = System.nanoTime();
                feedbackTimer.restart();
            }
        }
        markedNodeIds = marks.nodes();
        markedEdgeIds = marks.edges();
        candidateRoads = marks.candidates();
        edgeNotes = marks.edgeNotes();
        repaint();
    }

    void stopConnectionFeedback() {
        feedbackTimer.stop();
        changedConnections = List.of();
    }

    void resetView(String nodeId) {
        validateNodeId(nodeId);
        cancelCharacterAnimation();
        currentNodeId = nodeId;
        characterNodeId = nodeId;
        selectedNodeId = null;
        setHoveredNode(null);
        repaint();
    }

    void updateMap(Graph updatedGraph, String nodeId, Map<String, String> updatedPlaces) {
        if (graph != updatedGraph) {
            graph = Objects.requireNonNull(updatedGraph, "updatedGraph");
            nodeCenters.clear();
        }
        places = updatedPlaces;
        resetView(nodeId);
    }

    void animateCharacter(String fromNodeId, String toNodeId, Runnable completion) {
        validateNodeId(fromNodeId);
        validateNodeId(toNodeId);
        Objects.requireNonNull(completion, "completion");
        cancelCharacterAnimation();
        characterNodeId = fromNodeId;
        characterCompletion = completion;
        characterMotion = new CharacterMotion(
            fromNodeId,
            toNodeId,
            System.nanoTime(),
            CHARACTER_MOVE_DURATION_NANOS
        );
        characterTimer.start();
        repaint();
    }

    void cancelCharacterAnimation() {
        characterTimer.stop();
        characterMotion = null;
        characterCompletion = null;
        characterNodeId = currentNodeId;
        repaint();
    }

    @Override
    public void removeNotify() {
        cancelCharacterAnimation();
        stopConnectionFeedback();
        super.removeNotify();
    }

    private void validateNodeId(String nodeId) {
        if (graph.findNode(nodeId).isEmpty()) {
            throw new IllegalArgumentException("Unknown map node: " + nodeId);
        }
    }

    private void advanceCharacterAnimation(ActionEvent event) {
        Objects.requireNonNull(event, "event");
        CharacterMotion motion = characterMotion;
        if (motion == null) {
            characterTimer.stop();
            return;
        }
        long now = System.nanoTime();
        if (!motion.isFinished(now)) {
            repaint();
            return;
        }

        finishCharacterAnimation();
    }

    void finishCharacterAnimation() {
        if (characterMotion == null) {
            return;
        }
        characterTimer.stop();
        characterNodeId = characterMotion.toNodeId();
        characterMotion = null;
        Runnable completion = characterCompletion;
        characterCompletion = null;
        repaint();
        if (completion != null) {
            completion.run();
        }
    }

    private void installMouseInteraction() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                updateHoveredNode(event.getPoint());
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                setHoveredNode(null);
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                findNodeAt(event.getPoint()).ifPresent(nodeId -> {
                    selectedNodeId = nodeId;
                    nodeSelectedAction.accept(nodeId);
                    repaint();
                    requestFocusInWindow();
                });
            }
        });
    }

    private void updateHoveredNode(Point point) {
        setHoveredNode(findNodeAt(point).orElse(null));
    }

    private void setHoveredNode(String nodeId) {
        if (Objects.equals(hoveredNodeId, nodeId)) {
            return;
        }
        hoveredNodeId = nodeId;
        setToolTipText(nodeId == null || canalArt != null ? null : places.get(nodeId));
        setCursor(nodeId == null
            ? Cursor.getDefaultCursor()
            : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        repaint();
    }

    /** Panel coordinates from the last paint, suitable for a mouse click. */
    Point nodeCenter(String nodeId) {
        Point point = new Point();
        point.setLocation(requireNodeCenter(nodeId));
        return point;
    }

    private Optional<String> findNodeAt(Point point) {
        if (canalArt != null) {
            return canalArt.findNodeAt(point, getWidth(), getHeight(), graph);
        }
        return nodeCenters.entrySet().stream()
            .filter(entry -> entry.getValue().distance(point) <= NODE_HIT_RADIUS)
            .min(Comparator.comparingDouble(entry -> entry.getValue().distanceSq(point)))
            .map(Map.Entry::getKey);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (canalArt != null) {
                paintCanalBoard(copy);
                return;
            }
            paintMapBackground(copy);
            MapProjection projection = MapProjection.create(
                layoutNodes,
                getWidth(),
                getHeight(),
                MAP_HORIZONTAL_PADDING,
                lessonMapCaption != null ? 84 : mapTopPadding(getHeight()),
                lessonMapCaption != null ? 42 : mapBottomPadding(getHeight())
            );
            updateNodeCenters(projection);
            paintCandidateRoads(copy);
            paintEdges(copy);
            paintNodes(copy);
            if (displayMode == DisplayMode.GAMEPLAY) {
                paintCharacter(copy);
                paintLegend(copy);
            } else if (displayMode == DisplayMode.PREVIEW) {
                // Leave the node ID and the connections above the player visible for inspection.
                Point2D.Double center = requireNodeCenter(currentNodeId);
                copy.drawImage(playerSprites.frame(0), (int) center.x - 43, (int) center.y - 44,
                    36, 40, null);
                paintLegend(copy);
            }
        } finally {
            copy.dispose();
        }
    }

    private void paintCanalBoard(Graphics2D graphics) {
        nodeCenters.clear();
        graph.nodes().forEach(node ->
            nodeCenters.put(node.id(), canalArt.center(node.id(), getWidth(), getHeight())));
        Graphics2D artwork = (Graphics2D) graphics.create();
        try {
            artwork.scale(getWidth() / (double) CanalMapArt.MAP_WIDTH, getHeight() / (double) CanalMapArt.HEIGHT);
            canalArt.paintBoard(artwork, graph, places, currentNodeId, hoveredNodeId, travelHistory,
                markedNodeIds, markedEdgeIds, candidateRoads, edgeNotes);
            if (!changedConnections.isEmpty()) {
                double progress = Math.min(1, (System.nanoTime() - feedbackStart) / (double) FEEDBACK_DURATION);
                canalArt.paintConnectionFeedback(artwork,graph,changedConnections,edgeNotes,progress);
            }
        } finally {
            artwork.dispose();
        }
        paintCharacter(graphics);
    }

    private void paintMapBackground(Graphics2D graphics) {
        graphics.setColor(theme.map());
        graphics.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 34, 34);
        if (lessonMapCaption != null) {
            Graphics2D grid = (Graphics2D) graphics.create();
            try {
                grid.clip(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 34, 34));
                paintGrid(grid);
            } finally {
                grid.dispose();
            }
            paintMapBorder(graphics, new Color(11, 40, 67), 4.0f);
            paintLessonMapHeading(graphics);
        } else {
            paintMapBorder(graphics, new Color(11, 40, 67, 175), 3.0f);
            paintGrid(graphics);
            double scale = getHeight() < 330 ? 0.72 : 0.92;
            CityLandmarks.paint(graphics, theme, 16, getHeight() - (int) (94 * scale), scale);
        }
    }

    private void paintMapBorder(Graphics2D graphics, Color color, float width) {
        graphics.setColor(color);
        graphics.setStroke(new BasicStroke(width));
        graphics.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 34, 34);
    }

    private void paintLessonMapHeading(Graphics2D graphics) {
        String caption = lessonMapCaption;
        int center = getWidth() / 2;
        graphics.setFont(UiFonts.create(Font.BOLD, 18));
        FontMetrics metrics = graphics.getFontMetrics();
        int width = metrics.stringWidth(caption);
        graphics.setColor(LESSON_GOLD);
        graphics.fillRoundRect(center - width / 2 - 16, 15, width + 32, 37, 23, 23);
        graphics.setColor(LESSON_ALTERNATIVE);
        graphics.setStroke(new BasicStroke(2.0f));
        graphics.drawRoundRect(center - width / 2 - 16, 15, width + 32, 37, 23, 23);
        graphics.setColor(new Color(11, 40, 67));
        graphics.drawString(caption, center - width / 2, 34 + (metrics.getAscent() - metrics.getDescent()) / 2);
    }

    private void paintGrid(Graphics2D graphics) {
        graphics.setColor(new Color(11, 40, 67, 18));
        graphics.setStroke(new BasicStroke(1.0f));
        int gridSpacing = 42;
        for (int x = gridSpacing; x < getWidth(); x += gridSpacing) {
            graphics.drawLine(x, 0, x, getHeight());
        }
        for (int y = gridSpacing; y < getHeight(); y += gridSpacing) {
            graphics.drawLine(0, y, getWidth(), y);
        }
    }

    private static int mapTopPadding(int height) {
        return height < 330 ? 100 : Math.min(150, Math.max(100, height / 3));
    }

    private static int mapBottomPadding(int height) {
        return Math.min(85, Math.max(45, height / 6));
    }

    private void updateNodeCenters(MapProjection projection) {
        nodeCenters.clear();
        for (Node node : graph.nodes()) {
            nodeCenters.put(node.id(), projection.project(node));
        }
    }

    private void paintCandidateRoads(Graphics2D graphics) {
        graphics.setColor(new Color(141, 79, 137));
        graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            10.0f, new float[] {7.0f, 10.0f}, 0.0f));
        for (Edge road : candidateRoads) {
            graphics.draw(roadShape(requireNodeCenter(road.fromNodeId()), requireNodeCenter(road.toNodeId())));
        }
    }

    private void paintEdges(Graphics2D graphics) {
        graphics.setFont(edgeFont);
        boolean hasMissionEdges = graph.edges().stream().anyMatch(edge -> edge.type() != Edge.Type.ROAD);
        for (Edge edge : graph.edges()) {
            Point2D.Double from = requireNodeCenter(edge.fromNodeId());
            Point2D.Double to = requireNodeCenter(edge.toNodeId());
            boolean besideRoad = edge.type() != Edge.Type.ROAD
                && !graph.roadEdgesBetween(edge.fromNodeId(), edge.toNodeId()).isEmpty();
            if (besideRoad) {
                paintParallelEdge(graphics, edge, from, to);
            } else {
                String label = hasMissionEdges && edge.type() == Edge.Type.ROAD && edge.cost() == 0
                    ? "" : edgeLabel(edge.cost(), edge.capacity());
                paintEdge(graphics, edge, from, to, from, to, label);
            }
        }
    }

    /** Offset the mission edge and its label so the walking road stays visible. */
    private void paintParallelEdge(Graphics2D graphics, Edge edge, Point2D.Double from, Point2D.Double to) {
        double length = from.distance(to);
        if (length == 0) {
            return;
        }
        double normalX = (from.y - to.y) / length;
        double normalY = (to.x - from.x) / length;
        Point2D.Double labelFrom = shifted(from, normalX, normalY, 40);
        Point2D.Double labelTo = shifted(to, normalX, normalY, 40);
        if (edge.type() == Edge.Type.PIPE && from.x == to.x) {
            // Separate the label from the capacity on the neighboring horizontal pipe.
            labelFrom.y += 22;
            labelTo.y += 22;
        }
        paintEdge(graphics, edge, shifted(from, normalX, normalY, 15), shifted(to, normalX, normalY, 15),
            labelFrom, labelTo, Integer.toString(edge.capacity().orElse(edge.cost())));
    }

    private static Point2D.Double shifted(Point2D.Double point, double nx, double ny, double offset) {
        return new Point2D.Double(point.x + offset * nx, point.y + offset * ny);
    }

    private void paintEdge(Graphics2D graphics, Edge edge, Point2D.Double from, Point2D.Double to,
                           Point2D.Double labelFrom, Point2D.Double labelTo, String label) {
        Shape line = edge.type() == Edge.Type.ROAD ? roadShape(from, to) : new Line2D.Double(from, to);
        if (lessonMapCaption == null && markedEdgeIds.contains(edge.id())) {
            graphics.setColor(new Color(255, 151, 64, 185));
            graphics.setStroke(new BasicStroke(12.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(line);
        }
        EdgeStyle style = EdgeStyle.from(edge.type());
        EdgeNote note = edgeNotes.get(edge.id());
        boolean inactive = note != null && note.inactive();
        boolean quietServiceRoad = lessonMapCaption != null && edge.type() == Edge.Type.ROAD && edge.cost() == 0;
        Color color = style.color();
        if (quietServiceRoad) {
            color = new Color(139, 149, 158);
        } else if (lessonMapCaption != null && edge.type() != Edge.Type.ROAD) {
            color = new Color(84, 99, 114);
        } else if (inactive) {
            color = new Color(112, 119, 125);
        }
        graphics.setColor(color);
        graphics.setStroke(quietServiceRoad ? new BasicStroke(2.0f) : style.stroke());
        graphics.draw(line);
        if (lessonMapCaption != null) {
            paintLessonRoute(graphics, edge.id(), line);
        }
        if (edge.direction() == Edge.Direction.DIRECTED && !inactive) {
            Color arrowColor = lessonMapCaption != null && markedEdgeIds.contains(edge.id())
                ? LESSON_ROUTE : comparisonEdgeIds.contains(edge.id()) ? LESSON_ALTERNATIVE : color;
            paintArrowHead(graphics, from, to, arrowColor);
        }
        if (line instanceof QuadCurve2D curve) {
            double rise = (curve.getCtrlY() - from.y) / 2.0;
            labelFrom = shifted(from, 0, 1, rise);
            labelTo = shifted(to, 0, 1, rise);
        }
        String text = note == null ? label : note.label();
        if (!text.isEmpty()) {
            paintEdgeLabel(graphics, text, labelFrom, labelTo);
        }
    }

    private void paintLessonRoute(Graphics2D graphics, String edgeId, Shape line) {
        if (markedEdgeIds.contains(edgeId)) {
            graphics.setColor(LESSON_ROUTE);
            graphics.setStroke(new BasicStroke(8.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(line);
        } else if (comparisonEdgeIds.contains(edgeId)) {
            graphics.setColor(LESSON_GOLD);
            graphics.setStroke(new BasicStroke(9.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(line);
            graphics.setColor(LESSON_ALTERNATIVE);
            graphics.setStroke(new BasicStroke(7.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                10.0f, new float[] {9.0f, 6.0f}, 0.0f));
            graphics.draw(line);
        }
    }

    private Shape roadShape(Point2D.Double from, Point2D.Double to) {
        if (from.y == to.y && nodeCenters.values().stream().anyMatch(point -> point.y == from.y
            && point.x > Math.min(from.x, to.x) && point.x < Math.max(from.x, to.x))) {
            double rise = from.y < getHeight() / 2.0 ? -84.0 : 84.0;
            return new QuadCurve2D.Double(from.x, from.y, (from.x + to.x) / 2.0, from.y + rise, to.x, to.y);
        }
        return new Line2D.Double(from, to);
    }

    private Point2D.Double requireNodeCenter(String nodeId) {
        Point2D.Double center = nodeCenters.get(nodeId);
        if (center == null) {
            throw new IllegalStateException("Missing projected node: " + nodeId);
        }
        return center;
    }

    private static void paintArrowHead(
        Graphics2D graphics,
        Point2D.Double from,
        Point2D.Double to,
        Color color
    ) {
        double deltaX = to.x - from.x;
        double deltaY = to.y - from.y;
        double length = Math.hypot(deltaX, deltaY);
        if (length < 1.0) {
            return;
        }
        double directionX = deltaX / length;
        double directionY = deltaY / length;
        double centerX = from.x + (deltaX * 0.62);
        double centerY = from.y + (deltaY * 0.62);
        double arrowLength = 15.0;
        double arrowWidth = 8.0;
        double baseX = centerX - (directionX * arrowLength);
        double baseY = centerY - (directionY * arrowLength);
        double perpendicularX = -directionY;
        double perpendicularY = directionX;

        Path2D arrow = new Path2D.Double();
        arrow.moveTo(centerX, centerY);
        arrow.lineTo(
            baseX + (perpendicularX * arrowWidth),
            baseY + (perpendicularY * arrowWidth)
        );
        arrow.lineTo(
            baseX - (perpendicularX * arrowWidth),
            baseY - (perpendicularY * arrowWidth)
        );
        arrow.closePath();
        graphics.setColor(color);
        graphics.fill(arrow);
    }

    private void paintEdgeLabel(
        Graphics2D graphics,
        String text,
        Point2D.Double from,
        Point2D.Double to
    ) {
        FontMetrics metrics = graphics.getFontMetrics();
        int textWidth = metrics.stringWidth(text);
        int centerX = (int) Math.round((from.x + to.x) / 2.0);
        int centerY = (int) Math.round((from.y + to.y) / 2.0);
        int x = Math.clamp(centerX - textWidth / 2, 9, Math.max(9, getWidth() - textWidth - 9));
        int y = Math.clamp(centerY, 20, Math.max(20, getHeight() - 10));
        graphics.setColor(new Color(255, 250, 237, 235));
        graphics.fillRoundRect(x - 6, y - 16, textWidth + 12, 22, 12, 12);
        graphics.setColor(new Color(11, 40, 67));
        graphics.drawString(text, x, y);
    }

    private static String edgeLabel(int cost, OptionalInt capacity) {
        return capacity.isPresent()
            ? cost + " / " + capacity.getAsInt()
            : Integer.toString(cost);
    }

    private void paintNodes(Graphics2D graphics) {
        graphics.setFont(nodeFont);
        for (Node node : graph.nodes()) {
            Point2D.Double center = requireNodeCenter(node.id());
            paintNode(graphics, node, center);
        }
    }

    private void paintNode(Graphics2D graphics, Node node, Point2D.Double center) {
        boolean current = displayMode != DisplayMode.LESSON
            && node.id().equals(currentNodeId);
        boolean hovered = node.id().equals(hoveredNodeId);
        boolean selected = node.id().equals(selectedNodeId);
        boolean lessonHighlighted = markedNodeIds.contains(node.id());
        double radius = hovered ? NODE_RADIUS + 3.0 : NODE_RADIUS;
        Ellipse2D circle = new Ellipse2D.Double(
            center.x - radius,
            center.y - radius,
            radius * 2.0,
            radius * 2.0
        );

        graphics.setColor(new Color(11, 40, 67, 55));
        graphics.fill(new Ellipse2D.Double(
            circle.getX() + 3.0,
            circle.getY() + 5.0,
            circle.getWidth(),
            circle.getHeight()
        ));
        graphics.setColor(lessonMapCaption != null
            ? (lessonHighlighted ? LESSON_MINT : new Color(255, 250, 237))
            : nodeFillColor(current, selected, lessonHighlighted));
        graphics.fill(circle);
        graphics.setColor(hovered ? new Color(255, 151, 64) : new Color(11, 40, 67));
        graphics.setStroke(new BasicStroke(hovered ? 4.0f : 3.0f));
        graphics.draw(circle);

        FontMetrics metrics = graphics.getFontMetrics();
        int textWidth = metrics.stringWidth(node.id());
        int textX = (int) Math.round(center.x) - (textWidth / 2);
        int textY = (int) Math.round(center.y)
            + ((metrics.getAscent() - metrics.getDescent()) / 2);
        graphics.setColor(new Color(11, 40, 67));
        graphics.drawString(node.id(), textX, textY);

        if (!node.activityIds().isEmpty()) {
            graphics.setColor(new Color(230, 91, 128));
            graphics.fill(new Ellipse2D.Double(center.x + 15.0, center.y - 25.0, 12.0, 12.0));
        }
    }

    private static Color nodeFillColor(
        boolean current,
        boolean selected,
        boolean lessonHighlighted
    ) {
        if (current) {
            return new Color(255, 207, 52);
        }
        if (lessonHighlighted) {
            return new Color(255, 177, 197);
        }
        if (selected) {
            return new Color(255, 177, 197);
        }
        return new Color(255, 250, 237);
    }

    private void paintCharacter(Graphics2D graphics) {
        CharacterMotion motion = characterMotion;
        Point2D.Double position;
        CharacterPose pose;
        double bounce = 0.0;
        if (motion == null) {
            Point2D.Double center = requireNodeCenter(characterNodeId);
            position = canalArt == null ? new Point2D.Double(center.x - 28, center.y) : center;
            pose = new CharacterPose(0, false);
        } else {
            long now = System.nanoTime();
            double progress = motion.progress(now);
            double easedProgress = smootherStep(progress);
            Point2D.Double from = requireNodeCenter(motion.fromNodeId());
            Point2D.Double to = requireNodeCenter(motion.toNodeId());
            if (canalArt != null) {
                position = canalArt.walkPosition(motion.fromNodeId(), motion.toNodeId(),
                    easedProgress, getWidth(), getHeight());
            } else {
                double y = interpolate(from.y, to.y, easedProgress);
                if (roadShape(from, to) instanceof QuadCurve2D curve) {
                    y += 2.0 * easedProgress * (1.0 - easedProgress) * (curve.getCtrlY() - from.y);
                }
                position = new Point2D.Double(interpolate(from.x, to.x, easedProgress), y);
            }
            bounce = Math.sin(progress * Math.PI * 8.0) * 3.0;
            pose = walkingPose(from, to, motion.elapsedNanos(now));
        }
        if (canalArt == null) {
            paintCharacterShadow(graphics, position);
            paintCharacterSprite(graphics, position, pose, bounce);
        } else {
            paintCanalCharacter(graphics, position, pose);
        }
    }

    private void paintCanalCharacter(Graphics2D graphics, Point2D.Double position, CharacterPose pose) {
        BufferedImage image = playerSprites.frame(pose.frameIndex());
        Point2D.Double anchor = canalFootAnchors.get(pose.frameIndex());
        double scale = Math.min(getWidth() / 1000.0, getHeight() / 820.0) * .84;
        graphics.setColor(new Color(11, 40, 67, 68));
        graphics.fill(new Ellipse2D.Double(position.x - 22.0 * scale, position.y - 2.0 * scale,
            44.0 * scale, 9.0 * scale));
        double horizontalScale = CHARACTER_WIDTH * scale / image.getWidth();
        double verticalScale = CHARACTER_HEIGHT * scale / image.getHeight();
        AffineTransform transform = AffineTransform.getTranslateInstance(position.x, position.y);
        transform.scale(pose.flippedHorizontally() ? -horizontalScale : horizontalScale, verticalScale);
        transform.translate(-anchor.x, -anchor.y);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(image, transform, null);
    }

    private static Point2D.Double findFootAnchor(BufferedImage frame) {
        // ใช้ช่วงพื้นรองเท้าที่ทึบแทนขอบล่างของภาพซึ่งมีพื้นที่โปร่งใส
        int width = frame.getWidth();
        int height = frame.getHeight();
        int[] pixels = frame.getRGB(0, 0, width, height, null, 0, width);
        int bottom = -1;
        for (int y = height - 1; y >= 0 && bottom < 0; y--) {
            int opaque = 0;
            for (int x = 0; x < width; x++) {
                if ((pixels[y * width + x] >>> 24) >= 128) {
                    opaque++;
                }
            }
            if (opaque >= 6) {
                bottom = y;
            }
        }
        if (bottom < 0) {
            throw new IllegalStateException("ไม่พบจุดวางเท้าในภาพตัวละคร");
        }
        int left = width;
        int right = 0;
        for (int y = Math.max(0, bottom - 20); y <= bottom; y++) {
            for (int x = 0; x < width; x++) {
                if ((pixels[y * width + x] >>> 24) >= 128) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
            }
        }
        return new Point2D.Double((left + right) / 2.0, bottom + 1.0);
    }

    private static CharacterPose walkingPose(
        Point2D.Double from,
        Point2D.Double to,
        long elapsedNanos
    ) {
        int step = (int) ((elapsedNanos / WALK_FRAME_DURATION_NANOS) % 2L);
        double deltaX = to.x - from.x;
        double deltaY = to.y - from.y;
        if (Math.abs(deltaX) >= Math.abs(deltaY)) {
            return new CharacterPose(4 + step, deltaX < 0.0);
        }
        if (deltaY < 0.0) {
            return new CharacterPose(6 + step, false);
        }
        return new CharacterPose(step == 0 ? 0 : 2, false);
    }

    private static void paintCharacterShadow(Graphics2D graphics, Point2D.Double position) {
        graphics.setColor(new Color(11, 40, 67, 65));
        graphics.fill(new Ellipse2D.Double(
            position.x - 27.0,
            position.y + 10.0,
            54.0,
            14.0
        ));
    }

    private void paintCharacterSprite(
        Graphics2D graphics,
        Point2D.Double position,
        CharacterPose pose,
        double bounce
    ) {
        BufferedImage image = playerSprites.frame(pose.frameIndex());
        double scale = Math.min(1.0, getHeight() / 400.0);
        double spriteWidth = CHARACTER_WIDTH * scale;
        double spriteHeight = CHARACTER_HEIGHT * scale;
        double x = position.x - (spriteWidth / 2.0);
        double y = position.y - spriteHeight + 23.0 * scale + bounce;
        AffineTransform transform = new AffineTransform();
        if (pose.flippedHorizontally()) {
            transform.translate(x + spriteWidth, y);
            transform.scale(
                -spriteWidth / image.getWidth(),
                spriteHeight / image.getHeight()
            );
        } else {
            transform.translate(x, y);
            transform.scale(
                spriteWidth / image.getWidth(),
                spriteHeight / image.getHeight()
            );
        }
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
            RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(image, transform, null);
    }

    private static double interpolate(double start, double end, double progress) {
        return start + ((end - start) * progress);
    }

    private static double smootherStep(double progress) {
        double clamped = Math.max(0.0, Math.min(1.0, progress));
        return clamped * clamped * clamped
            * ((clamped * ((clamped * 6.0) - 15.0)) + 10.0);
    }

    private void paintLegend(Graphics2D graphics) {
        graphics.setFont(legendFont);
        int x = 24;
        int y = 22;
        for (Edge.Type type : Edge.Type.values()) {
            if (graph.edges().stream().noneMatch(edge -> edge.type() == type)) {
                continue;
            }
            EdgeStyle style = EdgeStyle.from(type);
            graphics.setColor(style.color());
            graphics.setStroke(style.stroke());
            graphics.drawLine(x, y, x + 28, y);
            graphics.setColor(new Color(11, 40, 67));
            String label = edgeTypeName(type);
            if (type == Edge.Type.ROAD && graph.edges().stream()
                .noneMatch(edge -> edge.type() == Edge.Type.ROAD && edge.cost() > 0)) {
                label += " (เดินฟรี)";
            } else if (displayMode == DisplayMode.PREVIEW) {
                label += type == Edge.Type.PIPE ? " (ความจุ)" : " (ต้นทุน)";
            }
            graphics.drawString(label, x + 38, y + 5);
            x += graphics.getFontMetrics().stringWidth(label) + 58;
        }
        if (!candidateRoads.isEmpty()) {
            graphics.setColor(new Color(141, 79, 137));
            graphics.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10.0f, new float[] {6.0f, 6.0f}, 0.0f));
            graphics.drawLine(x, y, x + 28, y);
            graphics.setColor(new Color(11, 40, 67));
            graphics.drawString("แนวก่อสร้าง", x + 38, y + 5);
        }
    }

    private static String edgeTypeName(Edge.Type type) {
        return switch (type) {
            case ROAD -> "ถนน";
            case POWER_LINE -> "สายไฟ";
            case PIPE -> "ท่อ";
            case DEPENDENCY -> "เงื่อนไขงาน";
            case DATA_LINK -> "สายข้อมูล";
        };
    }

    private record EdgeStyle(Color color, BasicStroke stroke) {
        EdgeStyle {
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(stroke, "stroke");
        }

        static EdgeStyle from(Edge.Type type) {
            return switch (Objects.requireNonNull(type, "type")) {
                case ROAD -> new EdgeStyle(
                    new Color(43, 64, 80),
                    new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                );
                case POWER_LINE -> new EdgeStyle(
                    new Color(225, 143, 31),
                    new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                );
                case PIPE -> new EdgeStyle(
                    new Color(27, 151, 190),
                    new BasicStroke(
                        3.5f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND,
                        10.0f,
                        new float[] {10.0f, 7.0f},
                        0.0f
                    )
                );
                case DEPENDENCY -> new EdgeStyle(
                    new Color(44, 104, 156),
                    new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                );
                case DATA_LINK -> new EdgeStyle(
                    new Color(125, 75, 157),
                    new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                );
            };
        }
    }

    private enum DisplayMode {
        GAMEPLAY,
        PREVIEW,
        LESSON
    }

    private record CharacterPose(int frameIndex, boolean flippedHorizontally) {
    }

    private record CharacterMotion(
        String fromNodeId,
        String toNodeId,
        long startedNanos,
        long durationNanos
    ) {
        CharacterMotion {
            Objects.requireNonNull(fromNodeId, "fromNodeId");
            Objects.requireNonNull(toNodeId, "toNodeId");
            if (durationNanos <= 0L) {
                throw new IllegalArgumentException("Character motion duration must be positive.");
            }
        }

        long elapsedNanos(long nowNanos) {
            return Math.max(0L, nowNanos - startedNanos);
        }

        double progress(long nowNanos) {
            return Math.min(1.0, elapsedNanos(nowNanos) / (double) durationNanos);
        }

        boolean isFinished(long nowNanos) {
            return elapsedNanos(nowNanos) >= durationNanos;
        }
    }

    private record MapProjection(
        double minimumX,
        double minimumY,
        double scale,
        double offsetX,
        double offsetY
    ) {
        static MapProjection create(
            Collection<Node> nodes,
            int width,
            int height,
            int horizontalPadding,
            int topPadding,
            int bottomPadding
        ) {
            if (nodes.isEmpty()) {
                throw new IllegalArgumentException("Cannot project an empty graph.");
            }
            int minimumX = nodes.stream().mapToInt(Node::x).min().orElseThrow();
            int maximumX = nodes.stream().mapToInt(Node::x).max().orElseThrow();
            int minimumY = nodes.stream().mapToInt(Node::y).min().orElseThrow();
            int maximumY = nodes.stream().mapToInt(Node::y).max().orElseThrow();
            double spanX = Math.max(1.0, maximumX - minimumX);
            double spanY = Math.max(1.0, maximumY - minimumY);
            double usableWidth = Math.max(1.0, width - (horizontalPadding * 2.0));
            double usableHeight = Math.max(1.0, height - topPadding - bottomPadding);
            double scale = Math.min(usableWidth / spanX, usableHeight / spanY);
            double projectedWidth = (maximumX - minimumX) * scale;
            double projectedHeight = (maximumY - minimumY) * scale;
            double offsetX = horizontalPadding + ((usableWidth - projectedWidth) / 2.0);
            double offsetY = topPadding + ((usableHeight - projectedHeight) / 2.0);
            return new MapProjection(minimumX, minimumY, scale, offsetX, offsetY);
        }

        Point2D.Double project(Node node) {
            return new Point2D.Double(
                offsetX + ((node.x() - minimumX) * scale),
                offsetY + ((node.y() - minimumY) * scale)
            );
        }
    }
}
