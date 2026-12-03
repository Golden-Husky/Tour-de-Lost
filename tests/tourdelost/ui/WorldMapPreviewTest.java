package tourdelost.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps;

/** Exercise the actual Swing controls and mouse handler without opening a window. */
public final class WorldMapPreviewTest {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(WorldMapPreviewTest::checkPreview);
    }

    private static void checkPreview() {
        JPanel content = WorldMapPreview.createContent();
        JComboBox<?> levels = find(content, JComboBox.class);
        JButton reset = components(content).filter(JButton.class::isInstance).map(JButton.class::cast)
            .filter(button -> "เริ่มใหม่".equals(button.getText())).findFirst().orElseThrow();
        var maps = WorldLevelMaps.all();
        require(levels.getItemCount() == maps.size() && "L01".equals(levels.getSelectedItem()),
            "Unexpected level list or default");

        for (int i = 0; i < maps.size(); i++) {
            var map = maps.get(i);
            levels.setSelectedIndex(i);
            require(map.levelId().equals(levels.getSelectedItem()), "Wrong selection at " + i);
            String start = map.startNodeId();
            expect(content, start, 0, 0);
            GraphMapPanel panel = paintMap(content);
            Edge road = map.graph().outgoingEdges(start).stream()
                .filter(edge -> edge.type() == Edge.Type.ROAD).findFirst().orElseThrow();
            String next = start.equals(road.fromNodeId()) ? road.toNodeId() : road.fromNodeId();
            click(panel, next);
            expect(content, next, road.cost(), 1);
            click(panel, start);
            expect(content, start, 2 * road.cost(), 2);
            click(panel, next);
            reset.doClick(0);
            expect(content, start, 0, 0);
            click(panel, next);
            expect(content, next, road.cost(), 1); // Switch away with a non-empty history.
            System.out.println("PASS preview " + map.levelId());
        }

        levels.setSelectedItem("L13");
        GraphMapPanel panel = paintMap(content);
        click(panel, "F");
        expect(content, "F", 1, 1);
        click(panel, "G");
        expect(content, "F", 1, 1);
        levels.setSelectedItem("L01");
        expect(content, "S", 0, 0);
        System.out.println("PASS preview rejects unbuilt F-G and clears history on return");
    }

    private static GraphMapPanel paintMap(JPanel content) {
        GraphMapPanel panel = find(content, GraphMapPanel.class);
        panel.setSize(panel.getPreferredSize());
        var image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            panel.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return panel;
    }

    private static void click(GraphMapPanel panel, String node) {
        var point = panel.nodeCenter(node);
        require(panel.contains(point), "Node outside map: " + node);
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
            0, point.x, point.y, 1, false, MouseEvent.BUTTON1));
    }

    private static void expect(JPanel content, String node, int cost, int moves) {
        String expected = "ตำแหน่ง " + node + " ต้นทุนรวม " + cost + " เดิน " + moves + " ครั้ง";
        var labels = components(content).filter(JLabel.class::isInstance).map(JLabel.class::cast)
            .map(label -> label.getText().replaceAll("\\s+", " ")).toList();
        require(labels.contains(expected), "Expected " + expected + ", got " + labels);
    }

    private static Stream<Component> components(Component root) {
        if (root instanceof Container container) {
            return Stream.concat(Stream.of(root), Stream.of(container.getComponents())
                .flatMap(WorldMapPreviewTest::components));
        }
        return Stream.of(root);
    }

    private static <T> T find(Container root, Class<T> type) {
        return components(root).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
