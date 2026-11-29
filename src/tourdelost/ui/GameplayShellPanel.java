package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import tourdelost.world.Graph;

/** โครง HUD ที่รับข้อมูลมาแสดงโดยไม่เปลี่ยนสถานะหรือกติกาเกม */
final class GameplayShellPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color CREAM = new Color(255, 250, 237);
    private static final Color GREEN = new Color(28, 102, 78);

    private final transient Consumer<String> nodeSelectedAction;
    private final transient Consumer<String> activitySelectedAction;
    private final transient Runnable restartAction;
    private final JLabel titleLabel;
    private final JLabel currentNodeLabel;
    private final JLabel statusLabel;
    private final JTextArea objectiveArea;
    private final JPanel resourceListPanel;
    private final JPanel missionListPanel;
    private final JPanel actionListPanel;
    private final GraphMapPanel graphMapPanel;
    private final UiButton walkButton;

    GameplayShellPanel(
        Graph graph,
        GameplayViewState initialState,
        Consumer<String> nodeSelectedAction,
        Consumer<String> activitySelectedAction,
        Runnable restartAction,
        Runnable lessonAction,
        Runnable backAction
    ) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(initialState, "initialState");
        this.nodeSelectedAction = Objects.requireNonNull(
            nodeSelectedAction,
            "nodeSelectedAction"
        );
        this.activitySelectedAction = Objects.requireNonNull(
            activitySelectedAction,
            "activitySelectedAction"
        );
        this.restartAction = Objects.requireNonNull(restartAction, "restartAction");
        Objects.requireNonNull(lessonAction, "lessonAction");
        Objects.requireNonNull(backAction, "backAction");

        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));

        titleLabel = createTitleLabel();
        currentNodeLabel = createCurrentNodeLabel();
        add(createHeader(backAction), BorderLayout.NORTH);

        graphMapPanel = new GraphMapPanel(
            graph,
            initialState.currentNodeId(),
            this::handleNodeSelected
        );
        walkButton = UiButton.primary("ทดลองเดิน A → B", "ทดลอง animation เดินจาก A ไป B");
        walkButton.addActionListener(event -> startDemoWalk());

        objectiveArea = createObjectiveArea();
        resourceListPanel = createVerticalListPanel();
        missionListPanel = createVerticalListPanel();
        actionListPanel = createVerticalListPanel();

        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        content.add(createMapColumn(lessonAction), BorderLayout.CENTER);
        content.add(createHudSidebar(), BorderLayout.EAST);
        add(content, BorderLayout.CENTER);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(11, 40, 67, 225));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(UiFonts.create(Font.BOLD, 15));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        add(statusLabel, BorderLayout.SOUTH);

        updateView(initialState);
    }

    void updateView(GameplayViewState state) {
        Objects.requireNonNull(state, "state");
        titleLabel.setText(state.levelTitle());
        currentNodeLabel.setText("ตำแหน่ง: " + state.currentNodeId());
        objectiveArea.setText(state.objective());
        objectiveArea.setCaretPosition(0);
        graphMapPanel.resetView(state.currentNodeId());
        walkButton.setEnabled(true);
        populateResources(state.resources());
        populateMissions(state.missions());
        populateActions(state.actions());
        statusLabel.setText(state.statusMessage());
    }

    void deactivate() {
        graphMapPanel.cancelCharacterAnimation();
        walkButton.setEnabled(true);
    }

    private static JLabel createTitleLabel() {
        JLabel label = new JLabel("หน้าเล่นเกม", SwingConstants.CENTER);
        label.setForeground(NAVY);
        label.setFont(UiFonts.create(Font.BOLD, 32));
        return label;
    }

    private static JLabel createCurrentNodeLabel() {
        JLabel label = new JLabel("ตำแหน่ง: -", SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(new Color(255, 250, 237, 230));
        label.setForeground(NAVY);
        label.setFont(UiFonts.create(Font.BOLD, 16));
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(NAVY, 2, true),
            BorderFactory.createEmptyBorder(9, 14, 9, 14)
        ));
        return label;
    }

    private JPanel createHeader(Runnable backAction) {
        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า");
        backButton.addActionListener(event -> backAction.run());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        header.add(titleLabel, BorderLayout.CENTER);
        header.add(currentNodeLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel createMapColumn(Runnable lessonAction) {
        UiButton cancelButton = UiButton.secondary("ยกเลิก", "ยกเลิก animation ตัวละคร");
        cancelButton.addActionListener(event -> cancelDemoWalk());
        UiButton lessonButton = UiButton.secondary(
            "ดูบทเรียนตัวอย่าง",
            "เปิดหน้าบทเรียนตัวอย่าง"
        );
        lessonButton.addActionListener(event -> lessonAction.run());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        controls.setOpaque(false);
        controls.add(walkButton);
        controls.add(cancelButton);
        controls.add(lessonButton);

        JPanel mapColumn = new JPanel(new BorderLayout(0, 8));
        mapColumn.setOpaque(false);
        mapColumn.add(graphMapPanel, BorderLayout.CENTER);
        mapColumn.add(controls, BorderLayout.SOUTH);
        return mapColumn;
    }

    private JScrollPane createHudSidebar() {
        JPanel sidebar = new HudSidebarPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(255, 250, 237, 238));
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        sidebar.add(createSectionTitle("เป้าหมาย"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(objectiveArea);
        sidebar.add(Box.createVerticalStrut(18));
        sidebar.add(createSectionTitle("ทรัพยากร"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(resourceListPanel);
        sidebar.add(Box.createVerticalStrut(18));
        sidebar.add(createSectionTitle("ภารกิจ"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(missionListPanel);
        sidebar.add(Box.createVerticalStrut(18));
        sidebar.add(createSectionTitle("กิจกรรม"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(actionListPanel);
        sidebar.add(Box.createVerticalStrut(16));

        UiButton restartButton = UiButton.secondary("เริ่มใหม่", "ส่งคำสั่งเริ่มด่านใหม่");
        restartButton.setAlignmentX(CENTER_ALIGNMENT);
        restartButton.addActionListener(event -> handleRestart());
        sidebar.add(restartButton);

        JScrollPane scrollPane = new JScrollPane(sidebar);
        scrollPane.setPreferredSize(new Dimension(310, 480));
        scrollPane.setMinimumSize(new Dimension(280, 320));
        scrollPane.setBorder(BorderFactory.createLineBorder(NAVY, 3, true));
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private static JTextArea createObjectiveArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setForeground(new Color(49, 61, 70));
        area.setFont(UiFonts.create(Font.PLAIN, 16));
        area.setRows(3);
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        return area;
    }

    private static JPanel createVerticalListPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(NAVY);
        label.setFont(UiFonts.create(Font.BOLD, 19));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private void populateResources(List<GameplayViewState.ResourceItem> resources) {
        resourceListPanel.removeAll();
        for (GameplayViewState.ResourceItem resource : resources) {
            JPanel row = new JPanel(new GridLayout(1, 2, 8, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
            JLabel label = createBodyLabel(resource.label(), SwingConstants.LEFT);
            JLabel value = createBodyLabel(resource.displayValue(), SwingConstants.RIGHT);
            value.setForeground(GREEN);
            row.add(label);
            row.add(value);
            row.setAlignmentX(LEFT_ALIGNMENT);
            resourceListPanel.add(row);
        }
        refreshList(resourceListPanel);
    }

    private void populateMissions(List<GameplayViewState.MissionItem> missions) {
        missionListPanel.removeAll();
        for (GameplayViewState.MissionItem mission : missions) {
            String prefix = missionPrefix(mission.status());
            JTextArea row = new JTextArea(prefix + "  " + mission.description());
            row.setEditable(false);
            row.setFocusable(false);
            row.setOpaque(false);
            row.setLineWrap(true);
            row.setWrapStyleWord(true);
            row.setRows(2);
            row.setFont(UiFonts.create(Font.BOLD, 15));
            row.setForeground(missionColor(mission.status()));
            row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
            missionListPanel.add(row);
        }
        refreshList(missionListPanel);
    }

    private void populateActions(List<GameplayViewState.ActionItem> actions) {
        actionListPanel.removeAll();
        for (GameplayViewState.ActionItem action : actions) {
            if (action.availability() == GameplayViewState.ActionAvailability.DISABLED) {
                actionListPanel.add(createDisabledActionLabel(action.label()));
                actionListPanel.add(Box.createVerticalStrut(8));
                continue;
            }
            UiButton button = UiButton.primary(action.label(), action.label());
            button.setAlignmentX(LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
            button.addActionListener(event -> handleActivitySelected(action.id(), action.label()));
            actionListPanel.add(button);
            actionListPanel.add(Box.createVerticalStrut(8));
        }
        refreshList(actionListPanel);
    }

    private static JLabel createDisabledActionLabel(String label) {
        JLabel disabledLabel = new JLabel(label + " • ยังใช้ไม่ได้", SwingConstants.CENTER);
        disabledLabel.setOpaque(true);
        disabledLabel.setBackground(new Color(229, 225, 214));
        disabledLabel.setForeground(new Color(105, 109, 112));
        disabledLabel.setFont(UiFonts.create(Font.BOLD, 15));
        disabledLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(178, 173, 162), 1, true),
            BorderFactory.createEmptyBorder(12, 8, 12, 8)
        ));
        disabledLabel.setAlignmentX(LEFT_ALIGNMENT);
        disabledLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        return disabledLabel;
    }

    private static JLabel createBodyLabel(String text, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setForeground(new Color(49, 61, 70));
        label.setFont(UiFonts.create(Font.BOLD, 15));
        return label;
    }

    private static String missionPrefix(GameplayViewState.MissionStatus status) {
        return switch (status) {
            case PENDING -> "[รอ]";
            case ACTIVE -> "[กำลังทำ]";
            case COMPLETED -> "[สำเร็จ]";
        };
    }

    private static Color missionColor(GameplayViewState.MissionStatus status) {
        return switch (status) {
            case PENDING -> new Color(101, 109, 115);
            case ACTIVE -> new Color(219, 126, 33);
            case COMPLETED -> GREEN;
        };
    }

    private static void refreshList(JPanel panel) {
        panel.revalidate();
        panel.repaint();
    }

    private void handleNodeSelected(String nodeId) {
        statusLabel.setText(
            "เลือกโหนด " + nodeId + " แล้ว • UI ส่งเฉพาะ nodeId และยังไม่แก้สถานะเกม"
        );
        nodeSelectedAction.accept(nodeId);
    }

    private void handleActivitySelected(String actionId, String actionLabel) {
        statusLabel.setText("ส่งคำสั่งกิจกรรม: " + actionLabel);
        activitySelectedAction.accept(actionId);
    }

    private void handleRestart() {
        statusLabel.setText("ส่งคำสั่งเริ่มใหม่แล้ว • รอสถานะใหม่จาก GameSession");
        restartAction.run();
    }

    private void startDemoWalk() {
        graphMapPanel.resetView("A");
        currentNodeLabel.setText("ตำแหน่งจำลอง: A");
        walkButton.setEnabled(false);
        statusLabel.setText("กำลังทดลอง animation A → B โดยยังไม่แก้ Player หรือทรัพยากร");
        graphMapPanel.animateCharacter("A", "B", this::finishDemoWalk);
    }

    private void finishDemoWalk() {
        graphMapPanel.resetView("B");
        currentNodeLabel.setText("ตำแหน่งจำลอง: B");
        walkButton.setEnabled(true);
        statusLabel.setText("animation จบแล้วและ callback ถูกเรียก • ตัวอย่างเริ่มใหม่ได้");
    }

    private void cancelDemoWalk() {
        graphMapPanel.resetView("A");
        currentNodeLabel.setText("ตำแหน่งจำลอง: A");
        walkButton.setEnabled(true);
        statusLabel.setText("ยกเลิก animation แล้ว • ไม่มีการแก้ Player หรือทรัพยากร");
    }

    private static final class HudSidebarPanel extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(300, 480);
        }

        @Override
        public int getScrollableUnitIncrement(
            Rectangle visibleRectangle,
            int orientation,
            int direction
        ) {
            Objects.requireNonNull(visibleRectangle, "visibleRectangle");
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(
            Rectangle visibleRectangle,
            int orientation,
            int direction
        ) {
            Objects.requireNonNull(visibleRectangle, "visibleRectangle");
            return Math.max(16, visibleRectangle.height - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
