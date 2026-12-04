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
import java.awt.Dimension;
import java.awt.Rectangle;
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
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import tourdelost.game.Levels;
import tourdelost.world.MoveRecord;

import static tourdelost.ui.CanalMapArt.GOLD;
import static tourdelost.ui.CanalMapArt.INK;
import static tourdelost.ui.CanalMapArt.PAPER;
import static tourdelost.ui.CanalMapArt.TEAL;

/** Shared mission HUD. Each level supplies its own map, resources, progress, and activities. */
final class CanalGameplayHud extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color MUTED = new Color(0xe7ddc7);
    private static final Color DONE = new Color(0xb2e9cf);

    private final transient CanalMapArt art;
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
    private final PixelHearts resourceHearts = new PixelHearts();

    private final JPanel resourceRows = new JPanel(new java.awt.GridLayout(0, 1, 0, 2));
    private final JLabel heading = label("ภารกิจ", 25);
    private final JLabel position = label("", 17);
    private final JLabel inspection = centered("1  ตรวจอุณหภูมิยาที่ H", 18);
    private final JLabel delivery = centered("2  ส่งยาที่โรงพยาบาล T", 18);
    private final JTextArea status = new JTextArea();
    private final JLabel traveledRoute = centered("", 17);
    private final JLabel spentEnergy = centered("", 17);
    private final GraphMapPanel map;
    private final String levelId;
    private final CityTheme theme;
    private final Consumer<String> activityAction;
    private final JPanel missionContent = new MissionList();
    private final JScrollPane missionScroll = new JScrollPane(missionContent);
    private String displayedNode;

    CanalGameplayHud(String levelId, CityTheme theme, GraphMapPanel map, Consumer<String> action, Runnable restartAction,
                     Runnable lessonAction, Runnable nextLevelAction, Runnable backAction) {
        super(null);
        this.map = map;
        this.levelId = levelId;
        this.art = levelId.equals("L01") ? new CanalMapArt() : null;
        this.theme = theme;
        this.activityAction = action;
        setOpaque(true);
        setAlignmentX(CENTER_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);

        title.setLayout(new BorderLayout());
        title.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 14));
        title.add(level, BorderLayout.NORTH);
        title.add(levelName, BorderLayout.CENTER);
        energyCard.setLayout(new BorderLayout(0, 4));
        energyCard.setBorder(BorderFactory.createEmptyBorder(8, 8, 10, 8));
        resourceRows.setOpaque(false);
        energyCard.add(resourceRows, BorderLayout.CENTER);
        energyCard.add(resourceHearts, BorderLayout.SOUTH);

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
        missionContent.setOpaque(false);
        missionScroll.setBorder(BorderFactory.createEmptyBorder());
        missionScroll.setOpaque(false);
        missionScroll.getViewport().setOpaque(false);
        missionScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        missionScroll.getVerticalScrollBar().setUnitIncrement(24);
        missionScroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        missionScroll.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = new Color(188, 167, 126);
                trackColor = PAPER;
            }
            @Override protected javax.swing.JButton createDecreaseButton(int direction) {
                return scrollEnd();
            }
            @Override protected javax.swing.JButton createIncreaseButton(int direction) {
                return scrollEnd();
            }
            private javax.swing.JButton scrollEnd() {
                var button = new javax.swing.JButton();
                button.setPreferredSize(new Dimension(0, 0));
                return button;
            }
        });
        mission.add(missionScroll);
        missionScroll.setVisible(!levelId.equals("L01"));
        firstStep.setVisible(levelId.equals("L01"));
        secondStep.setVisible(levelId.equals("L01"));
        inspect.setVisible(levelId.equals("L01"));
        deliver.setVisible(levelId.equals("L01"));
        status.setOpaque(false);
        status.setEditable(false);
        status.setFocusable(false);
        status.setLocale(Locale.forLanguageTag("th-TH"));
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setFont(UiFonts.create(Font.PLAIN, 16));
        status.setForeground(INK);
        status.getAccessibleContext().setAccessibleName("สถานะภารกิจ");
        footer.setBackground(INK);
        footer.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, PAPER));
        fillCard(routeChip, traveledRoute);
        routeChip.setBorder(BorderFactory.createEmptyBorder(5, 16, 5, 16));
        routeChip.setMinimumSize(new java.awt.Dimension(0, 32));
        undoStep.setFont(UiFonts.create(Font.BOLD, 16));
        undoStep.setMargin(new Insets(4, 12, 4, 12));
        for (UiButton button : List.of(restart, lesson, nextLevel)) {
            button.setFont(UiFonts.create(Font.BOLD, 16));
            button.setMargin(new Insets(4, 8, 4, 8));
        }
        lesson.getAccessibleContext().setAccessibleName("เปิดบทเรียน");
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
        if (levelId.equals("L01")) {
            map.useCanalBoard(art);
        } else {
            map.useStandardBoard();
        }
        add(map);
    }

    void update(GameplayViewState state, Set<String> completedLocations, List<MoveRecord> travelHistory) {
        boolean inspected = completedLocations.contains("H");
        level.setText(state.levelTitle());
        levelName.setText(state.objective().lines().findFirst().orElseThrow());
        levelName.setToolTipText(levelName.getText());
        resourceRows.removeAll();
        for (var resource : state.resources()) {
            resourceRows.add(centered(resource.label() + " " + resource.displayValue(), 17));
        }
        if (state.resources().isEmpty()) resourceRows.add(centered("เดินได้อิสระ", 17));
        state.resources().stream().findFirst().ifPresentOrElse(
            resource -> resourceHearts.setResource(resource.label(), resource.displayValue()),
            () -> resourceHearts.setVisible(false));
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
        if (!levelId.equals("L01")) {
            updateMissionContent(state);
        }
        showStatus(state.statusMessage());
        showTravelHistory(state.currentNodeId(), travelHistory);
    }

    private void updateMissionContent(GameplayViewState state) {
        position.setText("ตำแหน่ง: " + state.currentNodeId() + " · "
            + Levels.find(levelId).orElseThrow().places().getOrDefault(state.currentNodeId(), ""));
        position.setToolTipText(position.getText());
        int scrollPosition = state.currentNodeId().equals(displayedNode)
            ? missionScroll.getVerticalScrollBar().getValue() : 0;
        displayedNode = state.currentNodeId();
        missionContent.removeAll();
        JTextArea objective = missionText(state.objective().lines().skip(1)
            .collect(java.util.stream.Collectors.joining("\n")));
        missionContent.add(objective);
        for (var item : state.actions()) {
            if (item.id().equals(tourdelost.game.GameSession.UNDO_ACTION_ID)) continue;
            boolean available = item.availability() == GameplayViewState.ActionAvailability.AVAILABLE;
            UiButton button = available ? UiButton.primary(item.label(), item.label())
                : UiButton.secondary(item.label(), item.label());
            button.setEnabled(available);
            button.setToolTipText(item.label());
            button.setFont(UiFonts.create(Font.BOLD, 18));
            button.setAlignmentX(LEFT_ALIGNMENT);
            button.setMargin(new Insets(6, 10, 6, 10));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            button.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent event) {
                    button.scrollRectToVisible(new Rectangle(button.getSize()));
                }
            });
            button.addActionListener(event -> activityAction.accept(item.id()));
            missionContent.add(button);
            missionContent.add(javax.swing.Box.createVerticalStrut(10));
        }
        for (var item : state.missions()) {
            JTextArea progress = missionText(item.description());
            Card progressCard = new Card(state.lessonAvailable() ? DONE : GOLD);
            progressCard.setLayout(new BorderLayout());
            progressCard.add(progress, BorderLayout.CENTER);
            missionContent.add(progressCard);
            missionContent.add(javax.swing.Box.createVerticalStrut(14));
        }
        inspect.setVisible(false);
        deliver.setVisible(false);
        missionContent.revalidate();
        missionContent.repaint();
        missionScroll.getVerticalScrollBar().setValue(scrollPosition);
    }

    private JTextArea missionText(String text) {
        JTextArea area = new JTextArea(text) {
            @Override public Dimension getPreferredSize() {
                int width = Math.max(120, missionScroll.getViewport().getWidth());
                Insets padding = getInsets();
                var view = getUI().getRootView(this);
                view.setSize(width - padding.left - padding.right, Integer.MAX_VALUE);
                return new Dimension(width, (int) Math.ceil(view.getPreferredSpan(javax.swing.text.View.Y_AXIS))
                    + padding.top + padding.bottom);
            }
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(INK);
        area.setFont(UiFonts.create(Font.PLAIN, 20));
        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));
        area.setAlignmentX(LEFT_ALIGNMENT);
        return area;
    }

    private static final class MissionList extends JPanel implements Scrollable {
        MissionList() { super(null); }
        private static int itemHeight(Component component) {
            return component instanceof javax.swing.AbstractButton ? 48 : component.getPreferredSize().height;
        }
        @Override public Dimension getPreferredSize() {
            int height = 0;
            for (Component child : getComponents()) height += itemHeight(child);
            return new Dimension(280, height);
        }
        @Override public void doLayout() {
            int top = 0;
            for (Component child : getComponents()) {
                int height = itemHeight(child);
                child.setBounds(0, top, getWidth(), height);
                top += height;
            }
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(280, 400); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int direction, int sign) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int direction, int sign) {
            return Math.max(24, visible.height - 24);
        }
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
        if (!levelId.equals("L01")) {
            spentEnergy.setText("เดินแล้ว " + moves.size() + " ช่วง");
        }
    }

    void beginWalk(String node) {
        undoStep.setEnabled(false);
        inspect.setVisible(false);
        deliver.setVisible(false);
        showStatus("กำลังเดินไป " + node);
        for (Component control : missionContent.getComponents()) {
            control.setEnabled(false);
        }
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
        int backWidth = 132;
        int energyWidth = Math.max(190, width / 6);
        resourceHearts.setAvailableWidth(energyWidth - 16);
        int heartHeight = resourceHearts.isVisible() ? resourceHearts.getPreferredSize().height : 0;
        int headerHeight = Math.max(Math.max(76, height / 9), heartHeight + 48);
        back.setBounds(pad, pad + 2, backWidth, headerHeight);
        title.setBounds(2 * pad + backWidth, pad, right - backWidth - energyWidth - 3 * pad, headerHeight);
        int titleSize = 27;
        int titleWidth = Math.max(1, title.getWidth() - 28);
        while (titleSize > 17 && levelName.getFontMetrics(UiFonts.create(Font.BOLD, titleSize))
                .stringWidth(levelName.getText()) > titleWidth) {
            titleSize--;
        }
        levelName.setFont(UiFonts.create(Font.BOLD, titleSize));
        energyCard.setBounds(right - energyWidth, pad, energyWidth, headerHeight);

        int footerHeight = Math.max(44, height * 83 / CanalMapArt.HEIGHT);
        int footerTop = height - footerHeight;
        int cardTop = pad + headerHeight + 8;
        int cardWidth = right - mapWidth;
        int cardHeight = Math.max(0, footerTop - pad - cardTop);
        mission.setBounds(mapWidth, cardTop, cardWidth, cardHeight);
        int inset = 14;
        int contentWidth = cardWidth - 2 * inset;
        undoStep.setText(contentWidth < 280 ? "ย้อนขั้น" : "ย้อนขั้นก่อนหน้า");
        lesson.setText(contentWidth < 280 ? "บทเรียน" : "เปิดบทเรียน");
        undoStep.setToolTipText("ย้อนขั้นก่อนหน้า · คืนตำแหน่ง พลังงาน และสถานะก่อนขั้นล่าสุด");
        heading.setBounds(inset, 10, contentWidth, 32);
        position.setBounds(inset, 45, contentWidth, 27);
        status.setBounds(inset, 77, contentWidth, 52);
        int stepHeight = Math.max(0, Math.min(100, (cardHeight - 264) / 2));
        firstStep.setBounds(inset, 140, contentWidth, stepHeight);
        secondStep.setBounds(inset, 148 + stepHeight, contentWidth, stepHeight);
        int actionY = cardHeight - 108;
        int scrollBottom = lesson.isVisible() || nextLevel.isVisible() ? actionY : cardHeight - 62;
        missionScroll.setBounds(inset, 140, contentWidth, Math.max(0, scrollBottom - 148));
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
        if (levelId.equals("L01")) {
            map.setBounds(0, 0, mapWidth, height);
        } else {
            map.setBounds(pad, cardTop, mapWidth - 2 * pad, Math.max(0, footerTop - cardTop - pad));
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            if (levelId.equals("L01")) {
                art.paintBackdrop(copy, getWidth(), getHeight());
            } else {
                copy.setPaint(new java.awt.GradientPaint(0, 0, theme.light(),
                    getWidth(), getHeight(), theme.sky()));
                copy.fillRect(0, 0, getWidth(), getHeight());
            }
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
        THERMOMETER, LOCK;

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
                    case THERMOMETER -> paintThermometer(copy);
                    case LOCK -> paintLock(copy);
                }
            } finally {
                copy.dispose();
            }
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
