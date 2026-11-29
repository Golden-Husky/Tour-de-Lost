package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FlowLayout;
import java.io.Serial;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import tourdelost.world.Graph;

/** โครงหน้าเล่นเกมที่ใช้กราฟตัวอย่างและไม่เปลี่ยนสถานะเกมจริง */
final class GameplayShellPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private final JLabel titleLabel;
    private final JLabel statusLabel;
    private final GraphMapPanel graphMapPanel;
    private final UiButton walkButton;

    GameplayShellPanel(
        Graph graph,
        String currentNodeId,
        Runnable lessonAction,
        Runnable backAction
    ) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(currentNodeId, "currentNodeId");
        Objects.requireNonNull(lessonAction, "lessonAction");
        Objects.requireNonNull(backAction, "backAction");
        setLayout(new BorderLayout(20, 20));
        setBorder(BorderFactory.createEmptyBorder(24, 30, 26, 30));

        titleLabel = new JLabel("หน้าเล่นเกมตัวอย่าง", SwingConstants.CENTER);
        titleLabel.setForeground(new Color(11, 40, 67));
        titleLabel.setFont(UiFonts.create(Font.BOLD, 34));

        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า");
        backButton.addActionListener(event -> backAction.run());

        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        header.add(titleLabel, BorderLayout.CENTER);
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(backButton.getPreferredSize());
        header.add(spacer, BorderLayout.EAST);

        graphMapPanel = new GraphMapPanel(graph, currentNodeId, this::showSelectedNode);

        statusLabel = new JLabel(
            "โหนดสีเหลืองคือตำแหน่งปัจจุบัน • คลิกโหนดเพื่อทดสอบ callback",
            SwingConstants.CENTER
        );
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(UiFonts.create(Font.BOLD, 16));

        walkButton = UiButton.primary("ทดลองเดิน A → B", "ทดลอง animation เดินจาก A ไป B");
        walkButton.addActionListener(event -> startDemoWalk());
        UiButton cancelButton = UiButton.secondary("ยกเลิก", "ยกเลิก animation ตัวละคร");
        cancelButton.addActionListener(event -> cancelDemoWalk());
        UiButton lessonButton = UiButton.secondary(
            "ดูบทเรียนตัวอย่าง",
            "เปิดหน้าบทเรียนตัวอย่าง"
        );
        lessonButton.addActionListener(event -> lessonAction.run());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        controls.setOpaque(false);
        controls.add(walkButton);
        controls.add(cancelButton);
        controls.add(lessonButton);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);
        footer.add(statusLabel);
        footer.add(Box.createVerticalStrut(10));
        footer.add(controls);

        add(header, BorderLayout.NORTH);
        add(graphMapPanel, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    void updateContext(String title, String currentNodeId) {
        titleLabel.setText(Objects.requireNonNull(title, "title"));
        graphMapPanel.resetView(Objects.requireNonNull(currentNodeId, "currentNodeId"));
        walkButton.setEnabled(true);
        statusLabel.setText(
            "โหนดสีเหลืองคือตำแหน่งปัจจุบัน • คลิกโหนดเพื่อทดสอบ callback"
        );
    }

    void deactivate() {
        graphMapPanel.cancelCharacterAnimation();
        walkButton.setEnabled(true);
    }

    private void showSelectedNode(String nodeId) {
        statusLabel.setText(
            "เลือกโหนด " + nodeId + " แล้ว — UI ยังไม่ได้ส่งคำสั่งเดินหรือแก้สถานะเกม"
        );
    }

    private void startDemoWalk() {
        graphMapPanel.resetView("A");
        walkButton.setEnabled(false);
        statusLabel.setText("กำลังทดลอง animation A → B โดยยังไม่แก้ Player หรือทรัพยากร");
        graphMapPanel.animateCharacter("A", "B", this::finishDemoWalk);
    }

    private void finishDemoWalk() {
        graphMapPanel.resetView("B");
        walkButton.setEnabled(true);
        statusLabel.setText("animation จบแล้วและ callback ถูกเรียก • ตัวอย่างกลับมาเริ่มใหม่ได้");
    }

    private void cancelDemoWalk() {
        graphMapPanel.resetView("A");
        walkButton.setEnabled(true);
        statusLabel.setText("ยกเลิก animation แล้ว • ไม่มีการแก้ Player หรือทรัพยากร");
    }
}
