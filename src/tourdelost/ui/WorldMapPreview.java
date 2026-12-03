package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import tourdelost.world.Edge;
import tourdelost.world.MoveRecord;
import tourdelost.world.Player;
import tourdelost.world.WorldLevelMaps;

/** Standalone map and movement check for the world and UI teams. */
public final class WorldMapPreview {
    private static final String DEFAULT_LEVEL = "L01";
    private final JPanel content = new JPanel(new BorderLayout(0, 8));
    private final JLabel position = new JLabel();
    private final JLabel message = new JLabel();
    private WorldLevelMaps.LevelMap level;
    private Player player;
    private GraphMapPanel mapPanel;

    private WorldMapPreview() {
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        Font body = UiFonts.previewBody();
        String[] ids = WorldLevelMaps.all().stream()
            .map(WorldLevelMaps.LevelMap::levelId)
            .toArray(String[]::new);
        JComboBox<String> levels = new JComboBox<>(ids);
        levels.setFont(body);
        levels.setMaximumRowCount(ids.length);
        levels.setSelectedItem(DEFAULT_LEVEL);
        levels.addActionListener(event -> {
            String id = (String) levels.getSelectedItem();
            if (!level.levelId().equals(id)) {
                openLevel(id);
            }
        });
        JLabel levelLabel = new JLabel("ด่าน");
        levelLabel.setFont(body);
        levelLabel.setLabelFor(levels);
        controls.add(levelLabel);
        controls.add(levels);
        JButton reset = new JButton("เริ่มใหม่");
        reset.setFont(body);
        reset.addActionListener(event -> {
            player.reset();
            refresh("เริ่มเดินใหม่แล้ว");
        });
        controls.add(reset);
        position.setFont(body.deriveFont(17f));
        message.setFont(body);
        JPanel header = new JPanel(new BorderLayout());
        header.add(controls, BorderLayout.WEST);
        header.add(position, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);
        content.add(message, BorderLayout.SOUTH);
        openLevel(DEFAULT_LEVEL);
    }

    private void openLevel(String id) {
        level = WorldLevelMaps.find(id).orElseThrow();
        player = new Player(level.graph(), level.startNodeId());
        if (mapPanel != null) {
            content.remove(mapPanel);
        }
        mapPanel = GraphMapPanel.createPreviewMap(level.graph(), player.currentNodeId(), this::moveTo);
        content.add(mapPanel, BorderLayout.CENTER);
        refresh("คลิกจุดที่มีถนนเชื่อมเพื่อเดิน");
        content.revalidate();
        content.repaint();
    }

    private void moveTo(String to) {
        String from = player.currentNodeId();
        List<Edge> roads = level.graph().roadEdgesBetween(from, to);
        if (roads.isEmpty()) {
            message.setText("ไม่มีถนนตรงจาก " + from + " ไป " + to);
            return;
        }
        player.confirmMove(from, to, roads.getFirst().id()).ifPresentOrElse(
            move -> refresh(from + " → " + to + "  (" + move.edgeId() + ")"),
            () -> message.setText("เดินไป " + to + " ไม่สำเร็จ")
        );
    }

    private void refresh(String feedback) {
        mapPanel.resetView(player.currentNodeId());
        List<MoveRecord> history = player.history();
        long cost = history.stream().mapToLong(MoveRecord::cost).sum();
        position.setText("ตำแหน่ง " + player.currentNodeId() + "     ต้นทุนรวม " + cost
            + "     เดิน " + history.size() + " ครั้ง");
        message.setText(feedback);
    }

    static JPanel createContent() {
        return new WorldMapPreview().content;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Tour de Lost • World Map Preview");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setContentPane(createContent());
            window.pack();
            window.setMinimumSize(window.getSize());
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
