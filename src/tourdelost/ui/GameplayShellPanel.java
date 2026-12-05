package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serial;
import java.text.BreakIterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.OverlayLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import tourdelost.game.Levels;
import tourdelost.game.mission.Mission.ControlGroup;
import tourdelost.game.mission.Mission.MapMarks;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;

import static tourdelost.game.GameSession.START_ACTION_ID;
import static tourdelost.ui.CanalGameplayHud.SUBMIT_ACTION_ID;

/** โครง HUD ที่รับข้อมูลมาแสดงโดยไม่เปลี่ยนสถานะหรือกติกาเกม */
final class GameplayShellPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color CREAM = new Color(255, 250, 237);
    private static final int SIDEBAR_WIDTH = 332;
    private static final int SIDEBAR_PADDING = 12;
    private static final int SIDEBAR_TEXT_WIDTH = 270;
    private static final Color GREEN = new Color(28, 102, 78);

    private final transient Consumer<String> activitySelectedAction;
    private final transient Runnable restartAction;
    private final JLabel titleLabel;
    private final JLabel currentNodeLabel;
    private final JLabel statusLabel;
    private final JTextArea storyArea;
    private final JPanel storySection;
    private final JTextArea objectiveArea;
    private final JScrollPane hudSidebar;
    private final JPanel resourceListPanel;
    private final JPanel resourceSection;
    private final JPanel missionListPanel;
    private final MissionChecklist checklist = new MissionChecklist();
    private final JPanel actionListPanel;
    private final JPanel actionSection;
    private final GraphMapPanel graphMapPanel;
    private final UiButton restartButton = UiButton.secondary("เริ่มใหม่", "ส่งคำสั่งเริ่มด่านใหม่");
    private final MissionBriefing briefing;
    private final MissionHintPanel hintPanel;
    private final MissionSummary summary;
    private final CanalGameplayHud canalHud;
    private final boolean illustratedDetails;
    private final boolean groupedControls;
    private final Map<String, String> placeNames;

    GameplayShellPanel(
        String levelId,
        CityTheme theme,
        Graph graph,
        GameplayViewState initialState,
        Consumer<String> nodeSelectedAction,
        Consumer<String> activitySelectedAction,
        Runnable restartAction,
        Runnable lessonAction,
        Runnable nextLevelAction,
        Runnable backAction
    ) {
        super(theme);
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(initialState, "initialState");
        this.activitySelectedAction = Objects.requireNonNull(
            activitySelectedAction,
            "activitySelectedAction"
        );
        this.restartAction = Objects.requireNonNull(restartAction, "restartAction");
        Objects.requireNonNull(lessonAction, "lessonAction");
        Objects.requireNonNull(nextLevelAction, "nextLevelAction");
        Objects.requireNonNull(backAction, "backAction");

        setLayout(new OverlayLayout(this));
        placeNames = Levels.find(levelId).orElseThrow().places();
        groupedControls = switch (levelId) {
            case "L06", "L07", "L08", "L11", "L12" -> true;
            default -> false;
        };
        summary = new MissionSummary(lessonAction, nextLevelAction, restartAction, backAction,
            () -> activitySelectedAction.accept(tourdelost.game.GameSession.UNDO_ACTION_ID));
        add(summary);
        briefing = new MissionBriefing(
            levelId, () -> activitySelectedAction.accept(START_ACTION_ID), backAction, placeNames.values());
        add(briefing);
        hintPanel = new MissionHintPanel(MissionHints.forLevel(levelId), this::closeHint);
        add(hintPanel);

        JPanel standardHud = new JPanel(new BorderLayout(16, 16));
        standardHud.setOpaque(false);
        standardHud.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        standardHud.setAlignmentX(CENTER_ALIGNMENT);
        standardHud.setAlignmentY(CENTER_ALIGNMENT);

        titleLabel = createTitleLabel();
        currentNodeLabel = createCurrentNodeLabel();
        standardHud.add(createHeader(backAction), BorderLayout.NORTH);

        graphMapPanel = new GraphMapPanel(
            graph,
            initialState.currentNodeId(),
            nodeSelectedAction
        );
        graphMapPanel.useTheme(theme);
        illustratedDetails = !levelId.equals("L01") && !levelId.equals("L02");
        canalHud = new CanalGameplayHud(graphMapPanel, activitySelectedAction, restartAction, backAction,
            hintPanel::open, levelId, placeNames);

        storyArea = createTextArea("เรื่องราว");
        storySection = createVerticalListPanel();
        storySection.add(createSectionTitle("เรื่องราว"));
        storySection.add(Box.createVerticalStrut(8));
        storySection.add(storyArea);
        storySection.add(Box.createVerticalStrut(14));
        objectiveArea = createTextArea("เป้าหมาย");
        resourceListPanel = createVerticalListPanel();
        resourceSection = createVerticalListPanel();
        resourceSection.add(createSectionTitle("ทรัพยากร"));
        resourceSection.add(Box.createVerticalStrut(8));
        resourceSection.add(resourceListPanel);
        resourceSection.add(Box.createVerticalStrut(16));
        missionListPanel = createVerticalListPanel();
        actionListPanel = createVerticalListPanel();
        actionSection = createVerticalListPanel();
        actionSection.getAccessibleContext().setAccessibleName("กิจกรรม");
        actionSection.add(Box.createVerticalStrut(6));
        actionSection.add(actionListPanel);
        actionSection.add(Box.createVerticalStrut(9));

        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        content.add(createMapColumn(), BorderLayout.CENTER);
        hudSidebar = createHudSidebar(levelId);
        content.add(createHudColumn(), BorderLayout.EAST);
        if (illustratedDetails) {
            canalHud.showMissionDetails(hudSidebar);
        }
        standardHud.add(content, BorderLayout.CENTER);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(11, 40, 67, 225));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(UiFonts.create(Font.BOLD, 15));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        standardHud.add(statusLabel, BorderLayout.SOUTH);
        add(canalHud == null ? standardHud : canalHud);

        updateView(graph, initialState, Map.of(), MapMarks.NONE, List.of());
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    void updateView(Graph graph, GameplayViewState state, Map<String, String> places, MapMarks marks,
                    List<MoveRecord> travelHistory) {
        Objects.requireNonNull(state, "state");
        boolean sidebarAtTop = hudSidebar.getVerticalScrollBar().getValue()
            == hudSidebar.getVerticalScrollBar().getMinimum();
        titleLabel.setText(state.levelTitle());
        currentNodeLabel.setText("ตำแหน่ง: " + state.currentNodeId());
        storyArea.setText(wrapThaiText(storyArea, state.story()));
        storyArea.setCaretPosition(0);
        objectiveArea.setText(wrapThaiText(objectiveArea, state.objective()));
        objectiveArea.setCaretPosition(0);
        graphMapPanel.updateMap(graph, state.currentNodeId(), places);
        graphMapPanel.updateMissionMarks(marks);
        restartButton.setVisible(state.outcome() == GameplayViewState.MissionOutcome.IN_PROGRESS);
        resourceSection.setVisible(!illustratedDetails && !state.resources().isEmpty());
        populateResources(state.resources());
        checklist.update(state.missions());
        populateProgress(state.progress());
        updateActions(state);
        if (canalHud != null) {
            canalHud.update(state, travelHistory);
        }
        statusLabel.setText(state.hudStatusMessage());
        statusLabel.setToolTipText(state.hudStatusMessage());
        boolean resultWasVisible = summary.isVisible();
        summary.update(state);
        canalHud.showHintButton(!briefing.isVisible() && !summary.isVisible());
        if (resultWasVisible && !summary.isVisible()) {
            graphMapPanel.requestFocusInWindow();
        }
        if (sidebarAtTop) {
            javax.swing.SwingUtilities.invokeLater(this::resetSidebarScroll);
        }
    }

    void deactivate() {
        clearWarning();
        briefing.dismiss();
        hintPanel.setVisible(false);
        summary.setVisible(false);
        graphMapPanel.cancelCharacterAnimation();
        graphMapPanel.stopConnectionFeedback();
    }

    private void closeHint() {
        hintPanel.setVisible(false);
        canalHud.focusHintButton();
    }

    void warn(String message) {
        canalHud.warn(message);
    }

    void clearWarning() {
        canalHud.clearWarning();
    }

    void focusResult() {
        summary.focusAction();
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

    private JPanel createMapColumn() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        controls.setOpaque(false);
        restartButton.addActionListener(event -> restartAction.run());
        controls.add(restartButton);

        JPanel mapColumn = new JPanel(new BorderLayout(0, 8));
        mapColumn.setOpaque(false);
        if (canalHud == null) {
            mapColumn.add(graphMapPanel, BorderLayout.CENTER);
        }
        mapColumn.add(controls, BorderLayout.SOUTH);
        return mapColumn;
    }

    private JPanel createHudColumn() {
        JPanel objective = createVerticalListPanel();
        objective.setBorder(BorderFactory.createEmptyBorder(12, SIDEBAR_PADDING, 10, SIDEBAR_PADDING));
        objective.add(createSectionTitle("เป้าหมาย"));
        objective.add(Box.createVerticalStrut(8));
        objective.add(objectiveArea);

        JPanel column = new JPanel(new BorderLayout());
        column.setBackground(CREAM);
        column.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 480));
        column.setMinimumSize(new Dimension(280, 320));
        column.setBorder(BorderFactory.createLineBorder(NAVY, 3, true));
        column.add(objective, BorderLayout.NORTH);
        column.add(hudSidebar, BorderLayout.CENTER);
        return column;
    }

    private JScrollPane createHudSidebar(String levelId) {
        JPanel sidebar = new HudSidebarPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(CREAM);
        sidebar.setBorder(BorderFactory.createEmptyBorder(12, SIDEBAR_PADDING, 12, SIDEBAR_PADDING));

        sidebar.add(storySection);
        sidebar.add(resourceSection);
        if (!groupedControls) {
            sidebar.add(checklist);
        }
        sidebar.add(actionSection);
        if (groupedControls) {
            sidebar.add(checklist);
        }
        sidebar.add(Box.createVerticalStrut(14));
        String mapGuide = mapGuide(levelId);
        if (!mapGuide.isEmpty()) {
            sidebar.add(createSectionTitle("อ่านแผนที่"));
            sidebar.add(Box.createVerticalStrut(4));
            JTextArea guide = createTextArea("คำอธิบายแผนที่");
            guide.setFont(UiFonts.create(Font.PLAIN, 14));
            guide.setText(mapGuide);
            sidebar.add(guide);
            sidebar.add(Box.createVerticalStrut(12));
        }
        sidebar.add(createSectionTitle("ความคืบหน้า"));
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(missionListPanel);

        return new MissionScrollPane(sidebar);
    }

    private static String mapGuide(String levelId) {
        return switch (levelId) {
            case "L03" -> "หมอกจะบังอาคารที่ยังไม่ได้สำรวจ";
            case "L04", "L05" -> "เดินฟรีตามถนน เส้นประสีน้ำตาลคือสายไฟ ตัวเลขคือค่าติดตั้ง";
            case "L06", "L08" -> "ลูกศรสีน้ำเงินบอกทางน้ำ ตัวเลขคือปริมาณน้ำที่ตั้งไว้ / ความจุท่อ";
            case "L07" -> "ลูกศรสีน้ำเงินบอกว่าน้ำไหลไปทางไหน";
            case "L09", "L10", "L11" -> "เดินตามถนน ลูกศรสีส้มแสดงว่างานไหนต้องทำก่อน";
            case "L13" -> "สร้างถนนได้ตามแนวเส้นประสีม่วง";
            case "L14", "L15" -> "เส้นสีม่วงคือสายที่ใช้ส่งข้อมูล";
            default -> "";
        };
    }

    private static JTextArea createTextArea(String accessibleName) {
        JTextArea area = new SidebarText("");
        area.getAccessibleContext().setAccessibleName(accessibleName);
        area.setForeground(new Color(49, 61, 70));
        area.setFont(UiFonts.create(Font.PLAIN, 16));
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
        label.setFont(UiFonts.create(Font.BOLD, 16));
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

    private void populateProgress(List<String> progress) {
        missionListPanel.removeAll();
        for (String detail : progress) {
            JTextArea row = new SidebarText("");
            row.setFont(UiFonts.create(Font.PLAIN, 15));
            row.setText(wrapThaiText(row, detail));
            row.setForeground(new Color(49, 61, 70));
            row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
            row.setAlignmentX(LEFT_ALIGNMENT);
            missionListPanel.add(row);
        }
        refreshList(missionListPanel);
    }

    private void updateActions(GameplayViewState state) {
        var actions = state.actions();
        var startAction = actions.stream().filter(action -> action.id().equals(START_ACTION_ID)).findFirst();
        boolean awaitingStart = startAction.isPresent();
        if (briefing.isVisible() != awaitingStart) {
            hudSidebar.getViewport().setViewPosition(new Point());
            if (awaitingStart) {
                briefing.open(state);
            } else {
                briefing.dismiss();
                graphMapPanel.requestFocusInWindow();
            }
        }
        storySection.setVisible(awaitingStart && !state.story().isBlank());
        if (groupedControls) {
            canalHud.showPinnedSubmit(actions.stream().filter(action -> action.id().equals(SUBMIT_ACTION_ID))
                .findFirst().orElse(null));
            populateGroupedActions(actions);
        } else {
            populateActions(actions.stream().filter(action -> !action.id().equals(START_ACTION_ID)
                && !action.id().equals(tourdelost.game.GameSession.UNDO_ACTION_ID)).toList());
        }
    }

    private void populateGroupedActions(List<GameplayViewState.ActionItem> actions) {
        Map<ControlGroup, Map<String, GameplayViewState.ActionItem>> groups = new LinkedHashMap<>();
        for (var action : actions) {
            var control = action.control();
            if (control != null) {
                groups.computeIfAbsent(control.group(), group -> new LinkedHashMap<>()).put(control.button(), action);
            }
        }
        actionListPanel.removeAll();
        groups.forEach((group, choices) -> {
            String title = group.prefix() + placeNames.get(group.fromNode());
            if (!group.toNode().isEmpty()) {
                title += " ไป " + placeNames.get(group.toNode());
            }
            JTextArea heading = new SidebarText(title);
            heading.setFont(UiFonts.create(Font.BOLD, 16));
            heading.setForeground(NAVY);
            actionListPanel.add(heading);
            actionListPanel.add(Box.createVerticalStrut(3));

            JPanel buttons = new JPanel();
            buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
            buttons.setOpaque(false);
            buttons.setAlignmentX(LEFT_ALIGNMENT);
            buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            for (String label : group.buttons()) {
                if (buttons.getComponentCount() > 0) {
                    buttons.add(Box.createHorizontalStrut(8));
                }
                buttons.add(groupedActionButton(label, title, choices.get(label)));
            }
            actionListPanel.add(buttons);
            actionListPanel.add(Box.createVerticalStrut(10));
        });
        actionSection.setVisible(!groups.isEmpty());
        refreshList(actionListPanel);
    }

    private UiButton groupedActionButton(String text, String title, GameplayViewState.ActionItem action) {
        UiButton button = UiButton.groupedAction(text, title + " · " + text);
        button.setFont(UiFonts.create(Font.BOLD, 16));
        int width = Math.max(88, button.getFontMetrics(button.getFont()).stringWidth(text) + 20);
        Dimension size = new Dimension(width, 34);
        button.setMinimumSize(size);
        button.setPreferredSize(size);
        button.setMaximumSize(size);
        button.setMargin(new java.awt.Insets(0, 6, 0, 6));
        button.setFocusPainted(true);
        button.setEnabled(action != null && action.availability() == GameplayViewState.ActionAvailability.AVAILABLE);
        if (action != null) {
            button.addActionListener(event -> activitySelectedAction.accept(action.id()));
        }
        return button;
    }

    private void populateActions(List<GameplayViewState.ActionItem> actions) {
        actionSection.setVisible(!actions.isEmpty());
        actionListPanel.removeAll();
        for (GameplayViewState.ActionItem action : actions) {
            if (action.availability() == GameplayViewState.ActionAvailability.DISABLED) {
                actionListPanel.add(createDisabledActionLabel(action.label()));
                actionListPanel.add(Box.createVerticalStrut(4));
                continue;
            }
            UiButton button = UiButton.primary(action.label(), action.label().replace('\n', ' '));
            button.setAlignmentX(LEFT_ALIGNMENT);
            button.setFont(UiFonts.create(Font.BOLD, 18));
            button.setMargin(new java.awt.Insets(5, 12, 5, 12));
            int height = action.label().contains("\n") ? 54 : illustratedDetails ? 34 : 40;
            button.setPreferredSize(new Dimension(button.getPreferredSize().width, height));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            button.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent event) {
                    button.scrollRectToVisible(new Rectangle(button.getSize()));
                }
            });
            button.addActionListener(event -> activitySelectedAction.accept(action.id()));
            actionListPanel.add(button);
            actionListPanel.add(Box.createVerticalStrut(4));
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
            BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        disabledLabel.setAlignmentX(LEFT_ALIGNMENT);
        disabledLabel.setPreferredSize(new Dimension(disabledLabel.getPreferredSize().width, 40));
        disabledLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return disabledLabel;
    }

    private static JLabel createBodyLabel(String text, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setForeground(new Color(49, 61, 70));
        label.setFont(UiFonts.create(Font.BOLD, 15));
        return label;
    }

    private static void refreshList(JPanel panel) {
        panel.revalidate();
        panel.repaint();
    }

    static String wrapThaiText(JTextArea area, String text) {
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(text, "text");
        FontMetrics metrics = area.getFontMetrics(area.getFont());
        StringBuilder result = new StringBuilder(text.length());
        String[] paragraphs = text.split("\\R", -1);
        for (int paragraphIndex = 0; paragraphIndex < paragraphs.length; paragraphIndex++) {
            if (paragraphIndex > 0) {
                result.append('\n');
            }
            appendWrappedParagraph(result, paragraphs[paragraphIndex], metrics);
        }
        return result.toString();
    }

    private static void appendWrappedParagraph(
        StringBuilder result,
        String paragraph,
        FontMetrics metrics
    ) {
        BreakIterator iterator = BreakIterator.getLineInstance(Locale.forLanguageTag("th-TH"));
        iterator.setText(paragraph);
        StringBuilder line = new StringBuilder();
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            String segment = paragraph.substring(start, end);
            if (!line.isEmpty()
                && metrics.stringWidth(line.toString() + segment) > SIDEBAR_TEXT_WIDTH) {
                result.append(line.toString().stripTrailing()).append('\n');
                line.setLength(0);
                segment = segment.stripLeading();
            }
            line.append(segment);
        }
        result.append(line.toString().stripTrailing());
    }

    private void resetSidebarScroll() {
        hudSidebar.getViewport().setViewPosition(new Point(0, 0));
    }

    void animateMove(String from, String to, Runnable completion) {
        clearWarning();
        if (canalHud != null) {
            canalHud.beginWalk(to);
            if (groupedControls) {
                resetSidebarScroll();
            }
            populateActions(List.of());
        } else {
            populateActions(List.of());
            statusLabel.setText("กำลังเดินไป " + to);
        }
        graphMapPanel.animateCharacter(from, to, completion);
    }

    private static final class SidebarText extends JTextArea {
        @Serial
        private static final long serialVersionUID = 1L;

        private SidebarText(String text) {
            setLocale(Locale.forLanguageTag("th-TH"));
            setText(text);
            setEditable(false);
            setFocusable(false);
            setOpaque(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setAlignmentX(LEFT_ALIGNMENT);
        }

        @Override
        public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) {
                return super.getPreferredSize();
            }
            int scrollbar = javax.swing.UIManager.getInt("ScrollBar.width");
            int width = SIDEBAR_WIDTH - 2 * (SIDEBAR_PADDING + 3) - scrollbar;
            if (getParent() != null && getParent().getWidth() > 0) {
                var parentInsets = getParent().getInsets();
                width = Math.min(width, getParent().getWidth() - parentInsets.left - parentInsets.right);
            }
            var insets = getInsets();
            var view = getUI().getRootView(this);
            view.setSize(Math.max(1, width - insets.left - insets.right), Integer.MAX_VALUE);
            int height = (int) Math.ceil(view.getPreferredSpan(javax.swing.text.View.Y_AXIS));
            return new Dimension(width, height + insets.top + insets.bottom);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    private final class HudSidebarPanel extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public void doLayout() {
            if (groupedControls) {
                fitGroupedHeadings();
            }
            super.doLayout();
        }

        private void fitGroupedHeadings() {
            var padding = getInsets();
            int width = Math.max(1, getWidth() - padding.left - padding.right);
            boolean changed = false;
            for (var component : actionListPanel.getComponents()) {
                if (component instanceof SidebarText heading) {
                    var view = heading.getUI().getRootView(heading);
                    var insets = heading.getInsets();
                    view.setSize(Math.max(1, width - insets.left - insets.right), Integer.MAX_VALUE);
                    int height = (int) Math.ceil(view.getPreferredSpan(javax.swing.text.View.Y_AXIS))
                        + insets.top + insets.bottom;
                    Dimension size = new Dimension(width, height);
                    if (!heading.isPreferredSizeSet() || !size.equals(heading.getPreferredSize())) {
                        heading.setPreferredSize(size);
                        changed = true;
                    }
                }
            }
            if (changed) {
                ((BoxLayout) actionListPanel.getLayout()).invalidateLayout(actionListPanel);
                ((BoxLayout) actionSection.getLayout()).invalidateLayout(actionSection);
                ((BoxLayout) getLayout()).invalidateLayout(this);
                revalidate();
            }
        }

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
