package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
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
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import tourdelost.world.MoveRecord;

import static tourdelost.ui.CanalMapArt.INK;
import static tourdelost.ui.CanalMapArt.PAPER;
import static tourdelost.ui.CanalMapArt.TEAL;
import static tourdelost.game.GameSession.WALK_HINT;

/** โครงหน้าภารกิจของด่านที่ใช้ฉากเต็มขอบ */
final class CanalGameplayHud extends JPanel {
    static final String SUBMIT_ACTION_ID = "submit";
    @Serial
    private static final long serialVersionUID = 1L;
    private final transient CanalMapArt art;
    private final String levelId;
    private final Color ribbonColor;
    private final Map<String, String> placeNames;
    private final UiButton back = UiButton.outlinedSecondary("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า", INK);
    private final UiButton help = UiButton.iconOnly(HintBulb.INSTANCE, "คำใบ้");
    private final UiButton restart = UiButton.secondary("เริ่มใหม่", "ส่งคำสั่งเริ่มด่านใหม่");
    private final UiButton undoStep = UiButton.secondary("ย้อนขั้นก่อนหน้า", "ย้อนขั้นก่อนหน้า");
    private final UiButton inspect = UiButton.primary("ตรวจอุณหภูมิยา", "ตรวจอุณหภูมิยา");
    private final UiButton deliver = UiButton.primary("ส่งยา", "ส่งยา");
    private final UiButton pinnedSubmit = UiButton.primary("", "");
    private final CountryWordmark countryLogo;
    private final ResourceHud resourceHud;
    private final Card mission = new Card(PAPER);
    private final MissionChecklist checklist = new MissionChecklist();
    private final MissionScrollPane checklistScroll = new MissionScrollPane(checklist);
    private final JPanel footer = new JPanel(new GridBagLayout());
    private final Card routeChip = new Card(TEAL);
    private final JLabel missionTitle = label("", 25);
    private final JLabel objectiveHeading = label("เป้าหมาย", 15);
    private final JLabel position = label("", 15);
    private final JTextPane objective = new JTextPane();
    private final JTextArea status = readOnlyText("สถานะภารกิจ");
    private final MapWarning warning = new MapWarning();
    private final JLabel traveledRoute = centered("", 17);
    private final JLabel spentEnergy = centered("", 17);
    private final GraphMapPanel map;
    private JScrollPane missionDetails;
    private int sceneryFrame;
    private final javax.swing.Timer sceneryTimer;

    CanalGameplayHud(GraphMapPanel map, Consumer<String> action, Runnable restartAction,
                     Runnable backAction, Runnable hintAction, String levelId, Map<String, String> placeNames) {
        super(null);
        this.map = map;
        this.levelId = levelId;
        ribbonColor = new Color(switch (levelId) {
            case "L01" -> 0x205750; // Thai canal jade
            case "L02" -> 0x683e55; // Sakura plum
            case "L03" -> 0x344f69; // Fjord blue
            case "L04" -> 0x454252; // Volcanic slate
            case "L05" -> 0x284956; // Original travel ribbon
            case "L06" -> 0x285572; // Delft blue
            case "L07" -> 0x795032; // Sandstone
            case "L08" -> 0x67552d; // Desert ochre
            case "L09" -> 0x733e35; // Harbour terracotta
            case "L10" -> 0x38435d; // Industrial steel
            case "L11" -> 0x405c50; // Birch woodland
            case "L12" -> 0x305d39; // Tropical green
            case "L13" -> 0x495b36; // Fern olive
            case "L14" -> 0x563e60; // Alpine dusk
            case "L15" -> 0x23545d; // Marina teal
            default -> 0x284956;
        });
        this.placeNames = placeNames;
        objective.setOpaque(false);
        objective.setEditable(false);
        objective.setFocusable(false);
        objective.setLocale(Locale.forLanguageTag("th-TH"));
        objective.setForeground(INK);
        objective.setBorder(BorderFactory.createEmptyBorder());
        objective.getAccessibleContext().setAccessibleName("เป้าหมาย");
        objectiveHeading.setForeground(new Color(0x24644F));
        position.setForeground(new Color(0x334A54));
        status.setForeground(new Color(0x4D6063));
        art = CanalMapArt.forLevel(levelId);
        sceneryTimer = new javax.swing.Timer(180, event -> {
            sceneryFrame = (sceneryFrame + 1) % 120;
            repaint(PixelMapBackdrop.activityBounds(levelId,getWidth(),getHeight()));
        });
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) sceneryTimer.start();
                else sceneryTimer.stop();
            }
        });
        setOpaque(true);
        setAlignmentX(CENTER_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);

        String country = tourdelost.game.Levels.find(levelId).orElseThrow().country();
        countryLogo = new CountryWordmark(country, CityTheme.forLevel(levelId));
        resourceHud = new ResourceHud(levelId);
        if (levelId.equals("L02")) {
            deliver.setText("ส่งอาหาร");
            deliver.getAccessibleContext().setAccessibleName("ส่งอาหาร");
        }

        mission.add(missionTitle);
        mission.add(help);
        mission.add(objectiveHeading);
        mission.add(objective);
        mission.add(position);
        mission.add(status);
        mission.add(undoStep);
        mission.add(checklistScroll);
        mission.add(inspect);
        mission.add(deliver);
        pinnedSubmit.setVisible(false);
        pinnedSubmit.setFocusPainted(true);
        mission.add(pinnedSubmit);
        pinnedSubmit.addActionListener(event -> action.accept(SUBMIT_ACTION_ID));
        mission.add(restart);
        footer.setBackground(INK);
        footer.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, PAPER));
        fillCard(routeChip, traveledRoute);
        routeChip.setBorder(BorderFactory.createEmptyBorder(5, 16, 5, 16));
        traveledRoute.getAccessibleContext().setAccessibleName("ประวัติการเดิน");
        spentEnergy.setForeground(PAPER);
        JLabel divider = centered("|", 18);
        divider.setForeground(PAPER);
        GridBagConstraints footerCell = new GridBagConstraints();
        footerCell.insets = new Insets(0, 10, 0, 10);
        footerCell.gridx = 0;
        footer.add(routeChip, footerCell);
        footerCell.gridx = 1;
        footer.add(divider, footerCell);
        footerCell.gridx = 2;
        footer.add(spentEnergy, footerCell);
        add(back);
        add(countryLogo);
        add(resourceHud);
        add(mission);
        add(footer);
        add(warning);
        map.useCanalBoard(art);
        add(map);

        back.addActionListener(event -> backAction.run());
        help.addActionListener(event -> hintAction.run());
        restart.addActionListener(event -> restartAction.run());
        undoStep.addActionListener(event -> action.accept(tourdelost.game.GameSession.UNDO_ACTION_ID));
        inspect.addActionListener(event -> action.accept("inspect"));
        deliver.addActionListener(event -> action.accept("deliver"));
    }

    void showMissionDetails(JScrollPane details) {
        missionDetails = details;
        checklistScroll.setVisible(false);
        details.getViewport().setBackground(PAPER);
        if (details.getViewport().getView() instanceof JPanel list) {
            list.setBackground(PAPER);
            list.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 5));
        }
        mission.add(details);
    }

    void update(GameplayViewState state, List<MoveRecord> travelHistory) {
        missionTitle.setText(state.objective().lines().findFirst().orElseThrow());
        String instructions = state.objectiveInstructions();
        if (!objective.getText().equals(instructions)) {
            objective.setText("");
            MissionCopy.of(instructions, placeNames.values()).append(objective, 0, instructions.length());
            mission.revalidate();
        }
        resourceHud.update(state);
        position.setText("ตำแหน่ง: " + state.currentNodeId() + " · "
            + placeNames.getOrDefault(state.currentNodeId(), ""));
        position.setToolTipText(position.getText());
        undoStep.setEnabled(state.actions().stream().anyMatch(item ->
            item.id().equals(tourdelost.game.GameSession.UNDO_ACTION_ID)
                && item.availability() == GameplayViewState.ActionAvailability.AVAILABLE));
        if (missionDetails == null) {
            checklist.update(state.missions());
        }
        inspect.setVisible(state.actions().stream().anyMatch(action -> action.id().equals("inspect")));
        deliver.setVisible(missionDetails == null
            && state.actions().stream().anyMatch(action -> action.id().equals("deliver")));
        restart.setVisible(state.outcome() == GameplayViewState.MissionOutcome.IN_PROGRESS);
        showStatus(state.hudStatusMessage());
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
        spentEnergy.setText(levelId.equals("L01") ? "ใช้พลังงาน " + spent + " หน่วย"
            : "เดิน " + moves.size() + " ช่วงถนน");
        map.showTravelHistory(moves);
    }

    void beginWalk(String node) {
        help.setEnabled(false);
        undoStep.setEnabled(false);
        inspect.setVisible(false);
        deliver.setVisible(false);
        pinnedSubmit.setEnabled(false);
        showStatus("กำลังเดินไป " + node);
    }

    void showPinnedSubmit(GameplayViewState.ActionItem action) {
        pinnedSubmit.setVisible(action != null);
        if (action != null) {
            pinnedSubmit.setText(action.label());
            pinnedSubmit.getAccessibleContext().setAccessibleName(action.label());
            pinnedSubmit.setEnabled(action.availability() == GameplayViewState.ActionAvailability.AVAILABLE);
        }
    }

    void showHintButton(boolean available) {
        help.setVisible(available);
        help.setEnabled(available);
    }

    void focusHintButton() {
        help.requestFocusInWindow();
    }

    private void showStatus(String message) {
        boolean visible = !message.isBlank();
        if (status.isVisible() != visible) {
            status.setVisible(visible);
            revalidate();
        }
        status.setText(message);
        status.setToolTipText(message);
    }

    void warn(String message) {
        warning.showMessage(message);
    }

    void clearWarning() {
        warning.clear();
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        int pad = Math.max(12, width / 85);
        int mapWidth = (int) Math.round(width * (double) CanalMapArt.MAP_WIDTH / CanalMapArt.WIDTH);
        int right = width - pad;
        int backWidth = 132;
        int headerHeight = Math.max(58, height / 9);
        int cardTop = pad + headerHeight + 8;
        back.setBounds(pad, (cardTop - headerHeight) / 2, backWidth, headerHeight);
        int logoInset = Math.max(width - mapWidth, back.getX() + backWidth + pad);
        countryLogo.setBounds(logoInset, (cardTop - headerHeight - 8) / 2,
            Math.max(0, width - 2 * logoInset), headerHeight + 8);
        int resourceTop = 4;
        int resourceSpace = cardTop - resourceTop - 6;
        int resourceHeight = Math.min(ResourceHud.MAX_HEIGHT, resourceSpace);
        int resourceInset = 5;
        resourceHud.setBounds(mapWidth + resourceInset, resourceTop + (resourceSpace - resourceHeight) / 2,
            Math.max(0, right - mapWidth - 2 * resourceInset), resourceHeight);

        int footerHeight = Math.max(44, height * 83 / CanalMapArt.HEIGHT);
        int footerTop = height - footerHeight;
        int cardWidth = right - mapWidth;
        int cardHeight = Math.max(0, footerTop - pad - cardTop);
        mission.setBounds(mapWidth, cardTop, cardWidth, cardHeight);
        int inset = 14;
        int contentWidth = cardWidth - 2 * inset;
        boolean compact = cardHeight < 415;
        boolean compactControls = compact && pinnedSubmit.isVisible();
        boolean compactObjective = compactControls || (compact && levelId.equals("L05"));
        int helpSize = compactObjective ? 32 : compact ? 36 : 42;
        int helpY = compactObjective ? 5 : compact ? 7 : 8;
        int titleWidth = Math.max(0, contentWidth - helpSize - 8);
        help.setBounds(cardWidth - inset - helpSize, helpY, helpSize, helpSize);
        objective.setFont(UiFonts.create(Font.PLAIN, contentWidth >= 290 && !compact ? 17 : 14));
        status.setFont(UiFonts.create(Font.PLAIN, compact ? 13 : 14));
        position.setFont(UiFonts.create(Font.BOLD, compact ? 14 : 15));
        var document = objective.getStyledDocument();
        float lineSpacing = compact ? .06f : .18f;
        if (StyleConstants.getLineSpacing(document.getParagraphElement(0).getAttributes()) != lineSpacing) {
            var spacing = new SimpleAttributeSet();
            StyleConstants.setLineSpacing(spacing, lineSpacing);
            document.setParagraphAttributes(0, document.getLength(), spacing, false);
        }
        int titleSize = compact ? 20 : 25;
        missionTitle.setFont(UiFonts.create(Font.BOLD, titleSize));
        while (titleSize > 1 && missionTitle.getPreferredSize().width > titleWidth) {
            missionTitle.setFont(UiFonts.create(Font.BOLD, --titleSize));
        }
        missionTitle.setBounds(inset, compact ? 6 : 10, titleWidth, 32);
        objectiveHeading.setVisible(!compactObjective);
        objectiveHeading.setBounds(inset, compact ? 36 : 43, titleWidth, 22);
        int objectiveY = compactObjective ? 38 : compact ? 56 : 71;
        var objectiveView = objective.getUI().getRootView(objective);
        var textInsets = objective.getInsets();
        objectiveView.setSize(Math.max(1, contentWidth - textInsets.left - textInsets.right), Integer.MAX_VALUE);
        int objectiveHeight = (int) Math.ceil(objectiveView.getPreferredSpan(javax.swing.text.View.Y_AXIS))
            + textInsets.top + textInsets.bottom + 2;
        objective.setBounds(inset, objectiveY, contentWidth, objectiveHeight);
        try {
            var lastCaret = objective.modelToView2D(objective.getDocument().getLength());
            if (lastCaret != null) {
                objectiveHeight = Math.max(objectiveHeight, (int) Math.ceil(lastCaret.getMaxY()) + textInsets.bottom);
                objective.setSize(contentWidth, objectiveHeight);
            }
        } catch (javax.swing.text.BadLocationException failure) {
            throw new IllegalStateException("Cannot measure mission objective", failure);
        }
        int positionY = objectiveY + objectiveHeight + (compact ? 5 : 12);
        position.setBounds(inset, positionY, contentWidth, 23);
        var statusView = status.getUI().getRootView(status);
        statusView.setSize(Math.max(1, contentWidth), Integer.MAX_VALUE);
        boolean actionVisible = inspect.isVisible() || deliver.isVisible();
        boolean compactWithLongObjective = compact && missionDetails != null && objectiveHeight > 115;
        boolean hideWalkHint = WALK_HINT.equals(status.getText())
            && (compactWithLongObjective || compactControls);
        int statusHeight = status.isVisible() && !hideWalkHint
            ? Math.clamp((int) Math.ceil(statusView.getPreferredSpan(javax.swing.text.View.Y_AXIS)),
                17, 36)
            : 0;
        int statusY = positionY + (compact ? 19 : 23);
        if (pinnedSubmit.isVisible()) {
            int submitHeight = compact ? 32 : 38;
            pinnedSubmit.setBounds(inset, statusY + 3, contentWidth, submitHeight);
            statusY += submitHeight + (compactControls ? 3 : 6);
        }
        status.setBounds(inset, statusY, contentWidth, statusHeight);
        int stepY = statusY + statusHeight + (compact ? 5 : 11);
        int restartY = cardHeight - (compact ? 50 : 53);
        int actionHeight = contentWidth < 290 || compact ? 32 : 44;
        int actionY = restartY - actionHeight - 6;
        if (missionDetails != null) {
            missionDetails.setBounds(inset, stepY, contentWidth, Math.max(0, restartY - 8 - stepY));
        } else {
            int checklistBottom = (actionVisible ? actionY : restartY) - 5;
            checklistScroll.setBounds(inset, stepY, contentWidth, Math.max(0, checklistBottom - stepY));
        }
        inspect.setBounds(inset, actionY, contentWidth, actionHeight);
        deliver.setBounds(inset, actionY, contentWidth, actionHeight);
        int controlWidth = (contentWidth - 8) / 2;
        undoStep.setText(contentWidth < 280 ? "ย้อนขั้น" : "ย้อนขั้นก่อนหน้า");
        int controlHeight = compact ? 40 : 44;
        undoStep.setBounds(inset, restartY, controlWidth, controlHeight);
        restart.setBounds(inset + controlWidth + 8, restartY, contentWidth - controlWidth - 8, controlHeight);

        footer.setBounds(0, footerTop, width, footerHeight);
        map.setBounds(0, 0, mapWidth, height);
        warning.place(mapWidth, cardTop + 10);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            art.paintBackdrop(copy, getWidth(), getHeight());
            paintRibbon(copy);
            copy.scale(getWidth() / (double) CanalMapArt.WIDTH, getHeight() / (double) CanalMapArt.HEIGHT);
            PixelMapBackdrop.paintActivity(copy, levelId, sceneryFrame);
        } finally {
            copy.dispose();
        }
    }

    private void paintRibbon(Graphics2D graphics) {
        int width = getWidth();
        int height = mission.getY();
        if (width <= 0 || height <= 0) return;
        Graphics2D band = (Graphics2D) graphics.create(0, 0, width, height);
        try {
            band.scale(width / 836.0, height / 68.0);
            band.setPaint(new java.awt.GradientPaint(0, 0, ribbonColor, 0, 68, ribbonColor.darker()));
            band.fillRect(0, 0, 836, 68);
            band.setColor(new Color(255, 255, 255, 15));
            for (int x = 0; x < 904; x += 8) band.drawLine(x, 0, x - 68, 68);
            band.setColor(new Color(0xc4ab7a));
            for (int x = 0; x < 836; x += 8) {
                band.fillRect(x, 3, 4, 1);
                band.fillRect(x, 62, 4, 1);
            }
            band.setColor(ribbonColor.darker().darker());
            band.fillRect(0, 65, 836, 3);
        } finally {
            band.dispose();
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

    private static JTextArea readOnlyText(String name) {
        JTextArea area = new JTextArea();
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLocale(Locale.forLanguageTag("th-TH"));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiFonts.create(Font.PLAIN, 14));
        area.setForeground(INK);
        area.getAccessibleContext().setAccessibleName(name);
        return area;
    }

    private static JLabel centered(String text, int size) {
        JLabel label = label(text, size);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private static final class Card extends JPanel {
        @Serial
        private static final long serialVersionUID = 1L;
        private final Color fill;

        private Card(Color fill) {
            super(null);
            this.fill = fill;
            setOpaque(false);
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
