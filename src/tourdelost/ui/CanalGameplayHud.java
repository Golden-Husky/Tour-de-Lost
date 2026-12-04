package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.Serial;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import tourdelost.world.MoveRecord;

import static tourdelost.ui.CanalMapArt.GOLD;
import static tourdelost.ui.CanalMapArt.INK;
import static tourdelost.ui.CanalMapArt.PAPER;
import static tourdelost.ui.CanalMapArt.TEAL;

/** หน้าภารกิจยาด่วนริมคลองหลังเริ่มเล่น โดยใช้ปุ่มและสถานะจากเกมจริง */
final class CanalGameplayHud extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color MUTED = new Color(0xe7ddc7);
    private static final Color DONE = new Color(0xb2e9cf);

    private final transient CanalMapArt art = new CanalMapArt();
    private final UiButton back = UiButton.outlinedSecondary("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า", INK);
    private final UiButton restart = UiButton.secondary("เริ่มใหม่", "ส่งคำสั่งเริ่มด่านใหม่");
    private final UiButton undoStep = UiButton.secondary("ย้อนขั้นก่อนหน้า", "ย้อนขั้นก่อนหน้า");
    private final UiButton inspect = UiButton.primary("ตรวจอุณหภูมิยา", "ตรวจอุณหภูมิยา");
    private final UiButton deliver = UiButton.primary("ส่งยา", "ส่งยา");
    private final UiButton lesson = UiButton.secondary("เปิดบทเรียน", "เปิดบทเรียนหลังผ่านด่าน");
    private final UiButton nextLevel = UiButton.success("ด่านถัดไป", "ด่านถัดไป");
    private final Card title = new Card(PAPER);
    private final Card energyCard = new Card(PAPER);
    private final Card mission = new Card(PAPER);
    private final Card firstStep = new Card(GOLD);
    private final Card secondStep = new Card(MUTED);
    private final JPanel footer = new JPanel(new GridBagLayout());
    private final Card routeChip = new Card(TEAL);
    private final JLabel level = label("", 15);
    private final JLabel levelName = label("", 27);
    private final JLabel energy = centered("", 19);
    private final JLabel heading = label("ภารกิจ", 25);
    private final JLabel position = label("", 15);
    private final JLabel inspection = centered("1  ตรวจอุณหภูมิยาที่ H", 16);
    private final JLabel delivery = centered("2  ส่งยาที่โรงพยาบาล T", 16);
    private final JTextArea status = new JTextArea();
    private final JLabel traveledRoute = centered("", 17);
    private final JLabel spentEnergy = centered("", 17);
    private final GraphMapPanel map;

    CanalGameplayHud(GraphMapPanel map, Consumer<String> action, Runnable restartAction,
                     Runnable lessonAction, Runnable nextLevelAction, Runnable backAction) {
        super(null);
        this.map = map;
        setOpaque(true);
        setAlignmentX(CENTER_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);

        title.setLayout(new BorderLayout());
        title.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 14));
        title.add(level, BorderLayout.NORTH);
        title.add(levelName, BorderLayout.CENTER);
        fillCard(energyCard, energy);
        energy.setIcon(HudIcon.ENERGY);
        fillCard(firstStep, inspection);
        fillCard(secondStep, delivery);
        inspection.setIcon(HudIcon.THERMOMETER);
        inspection.setHorizontalTextPosition(SwingConstants.LEFT);
        delivery.setHorizontalTextPosition(SwingConstants.LEFT);

        mission.add(heading);
        mission.add(position);
        mission.add(status);
        mission.add(firstStep);
        mission.add(secondStep);
        mission.add(inspect);
        mission.add(deliver);
        mission.add(lesson);
        mission.add(nextLevel);
        mission.add(restart);
        mission.add(undoStep);
        status.setOpaque(false);
        status.setEditable(false);
        status.setFocusable(false);
        status.setLocale(Locale.forLanguageTag("th-TH"));
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setFont(UiFonts.create(Font.PLAIN, 14));
        status.setForeground(INK);
        status.getAccessibleContext().setAccessibleName("สถานะภารกิจ");
        footer.setBackground(INK);
        footer.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, PAPER));
        fillCard(routeChip, traveledRoute);
        routeChip.setBorder(BorderFactory.createEmptyBorder(5, 16, 5, 16));
        routeChip.setMinimumSize(new java.awt.Dimension(0, 32));
        undoStep.setFont(UiFonts.create(Font.BOLD, 16));
        undoStep.setMargin(new Insets(4, 12, 4, 12));
        traveledRoute.getAccessibleContext().setAccessibleName("ประวัติการเดิน");
        spentEnergy.setForeground(PAPER);
        JLabel divider = centered("|", 18);
        divider.setForeground(PAPER);
        GridBagConstraints footerCell = new GridBagConstraints();
        footerCell.insets = new Insets(0, 10, 0, 10);
        footerCell.gridx = 0;
        footerCell.weightx = 1;
        footerCell.fill = GridBagConstraints.HORIZONTAL;
        footer.add(routeChip, footerCell);
        footerCell.weightx = 0;
        footerCell.fill = GridBagConstraints.NONE;
        footerCell.gridx = 1;
        footer.add(divider, footerCell);
        footerCell.gridx = 2;
        footer.add(spentEnergy, footerCell);
        add(back);
        add(title);
        add(energyCard);
        add(mission);
        add(footer);

        back.addActionListener(event -> backAction.run());
        restart.addActionListener(event -> restartAction.run());
        inspect.addActionListener(event -> action.accept("inspect"));
        deliver.addActionListener(event -> action.accept("deliver"));
        lesson.addActionListener(event -> lessonAction.run());
        nextLevel.addActionListener(event -> nextLevelAction.run());
        undoStep.addActionListener(event -> action.accept(tourdelost.game.GameSession.UNDO_ACTION_ID));
        undoStep.setToolTipText("คืนตำแหน่ง พลังงาน และสถานะก่อนขั้นล่าสุด");
    }

    void attachMap() {
        map.useCanalBoard(art);
        add(map);
    }

    void update(GameplayViewState state, Set<String> completedLocations, List<MoveRecord> travelHistory) {
        boolean inspected = completedLocations.contains("H");
        level.setText(state.levelTitle());
        levelName.setText(state.objective().lines().findFirst().orElseThrow());
        energy.setText(state.resources().stream().findFirst()
            .map(resource -> resource.label() + " " + resource.displayValue()).orElse(""));
        position.setText("ตำแหน่ง: " + state.currentNodeId());
        firstStep.setFill(inspected ? DONE : GOLD);
        secondStep.setFill(state.lessonAvailable() ? DONE : inspected ? GOLD : MUTED);
        inspection.setText(inspected ? "1  ตรวจอุณหภูมิยาแล้ว" : "1  ตรวจอุณหภูมิยาที่ H");
        delivery.setText(state.lessonAvailable() ? "2  ส่งยาสำเร็จ" : "2  ส่งยาที่โรงพยาบาล T");
        delivery.setIcon(inspected ? null : HudIcon.LOCK);
        inspect.setVisible(state.actions().stream().anyMatch(action -> action.id().equals("inspect")));
        deliver.setVisible(state.actions().stream().anyMatch(action -> action.id().equals("deliver")));
        lesson.setVisible(state.lessonAvailable());
        nextLevel.setVisible(state.nextLevelAvailable());
        undoStep.setEnabled(state.actions().stream().anyMatch(action ->
            action.id().equals(tourdelost.game.GameSession.UNDO_ACTION_ID)
                && action.availability() == GameplayViewState.ActionAvailability.AVAILABLE));
        showStatus(state.statusMessage());
        showTravelHistory(state.currentNodeId(), travelHistory);
    }

    private void showTravelHistory(String currentNode, List<MoveRecord> moves) {
        if (moves.isEmpty()) {
            traveledRoute.setText("เริ่มที่ " + currentNode);
        } else {
            StringJoiner route = new StringJoiner(" → ", "เดินแล้ว ", "");
            route.add(moves.getFirst().fromNodeId());
            for (MoveRecord move : moves) {
                route.add(move.toNodeId());
            }
            traveledRoute.setText(route.toString());
        }
        int spent = moves.stream().mapToInt(MoveRecord::cost).sum();
        traveledRoute.setToolTipText(traveledRoute.getText());
        spentEnergy.setText("ใช้พลังงาน " + spent + " หน่วย");
        map.showTravelHistory(moves);
    }

    void beginWalk(String node) {
        undoStep.setEnabled(false);
        inspect.setVisible(false);
        deliver.setVisible(false);
        showStatus("กำลังเดินไป " + node);
    }

    private void showStatus(String message) {
        status.setText(message);
        status.setToolTipText(message);
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        int pad = Math.max(12, width / 85);
        int mapWidth = (int) Math.round(width * (double) CanalMapArt.MAP_WIDTH / CanalMapArt.WIDTH);
        int right = width - pad;
        int headerHeight = Math.max(58, height / 9);
        int backWidth = 132;
        int energyWidth = Math.max(176, width / 6);
        back.setBounds(pad, pad + 2, backWidth, headerHeight);
        title.setBounds(2 * pad + backWidth, pad, right - backWidth - energyWidth - 3 * pad, headerHeight);
        energyCard.setBounds(right - energyWidth, pad, energyWidth, headerHeight);

        int footerHeight = Math.max(44, height * 83 / CanalMapArt.HEIGHT);
        int footerTop = height - footerHeight;
        int cardTop = pad + headerHeight + 8;
        int cardWidth = right - mapWidth;
        int cardHeight = Math.max(0, footerTop - pad - cardTop);
        mission.setBounds(mapWidth, cardTop, cardWidth, cardHeight);
        int inset = 14;
        int contentWidth = cardWidth - 2 * inset;
        heading.setBounds(inset, 10, contentWidth, 32);
        position.setBounds(inset, 43, contentWidth, 23);
        status.setBounds(inset, 68, contentWidth, 40);
        int stepHeight = Math.max(0, Math.min(100, (cardHeight - 226) / 2));
        firstStep.setBounds(inset, 110, contentWidth, stepHeight);
        secondStep.setBounds(inset, 118 + stepHeight, contentWidth, stepHeight);
        int actionY = cardHeight - 108;
        inspect.setBounds(inset, actionY, contentWidth, 48);
        deliver.setBounds(inset, actionY, contentWidth, 48);
        int buttonGap = 8;
        int lessonWidth = (contentWidth - buttonGap) / 2;
        lesson.setBounds(inset, actionY, lessonWidth, 48);
        nextLevel.setBounds(inset + lessonWidth + buttonGap, actionY, contentWidth - lessonWidth - buttonGap, 48);
        int controlWidth = (contentWidth - buttonGap) / 2;
        undoStep.setBounds(inset, cardHeight - 53, controlWidth, 44);
        restart.setBounds(inset + controlWidth + buttonGap, cardHeight - 53,
            contentWidth - controlWidth - buttonGap, 44);

        footer.setBounds(0, footerTop, width, footerHeight);
        map.setBounds(0, 0, mapWidth, height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            art.paintBackdrop(copy, getWidth(), getHeight());
        } finally {
            copy.dispose();
        }
    }

    private static void fillCard(Card card, JLabel label) {
        card.setLayout(new BorderLayout());
        card.add(label, BorderLayout.CENTER);
    }

    private static JLabel label(String text, int size) {
        JLabel label = new JLabel(text);
        label.setForeground(INK);
        label.setFont(UiFonts.create(Font.BOLD, size));
        return label;
    }

    private static JLabel centered(String text, int size) {
        JLabel label = label(text, size);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private enum HudIcon implements Icon {
        ENERGY, THERMOMETER, LOCK;

        @Override
        public int getIconWidth() {
            return 23;
        }

        @Override
        public int getIconHeight() {
            return 24;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.translate(x, y);
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                copy.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (this) {
                    case ENERGY -> paintBolt(copy);
                    case THERMOMETER -> paintThermometer(copy);
                    case LOCK -> paintLock(copy);
                }
            } finally {
                copy.dispose();
            }
        }

        private static void paintBolt(Graphics2D graphics) {
            int[] xs = {13, 4, 11, 8, 20, 13};
            int[] ys = {2, 14, 14, 22, 9, 9};
            graphics.setColor(GOLD);
            graphics.fillPolygon(xs, ys, xs.length);
            graphics.setColor(INK);
            graphics.drawPolygon(xs, ys, xs.length);
        }

        private static void paintThermometer(Graphics2D graphics) {
            graphics.setColor(PAPER);
            graphics.fillRoundRect(8, 2, 8, 19, 8, 8);
            graphics.setColor(INK);
            graphics.drawRoundRect(8, 2, 8, 19, 8, 8);
            graphics.setColor(new Color(0xe8493d));
            graphics.drawLine(12, 8, 12, 17);
            graphics.fillOval(9, 14, 6, 6);
        }

        private static void paintLock(Graphics2D graphics) {
            graphics.setColor(INK);
            graphics.drawRoundRect(7, 4, 9, 11, 8, 8);
            graphics.fillRoundRect(5, 10, 13, 11, 5, 5);
            graphics.setColor(PAPER);
            graphics.fillOval(10, 13, 3, 4);
        }
    }

    private static final class Card extends JPanel {
        @Serial
        private static final long serialVersionUID = 1L;
        private Color fill;

        private Card(Color fill) {
            super(null);
            this.fill = fill;
            setOpaque(false);
        }

        private void setFill(Color color) {
            fill = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                CanalMapArt.paintCard(copy, 2, 2, getWidth() - 5, getHeight() - 5, fill);
            } finally {
                copy.dispose();
            }
        }
    }
}
