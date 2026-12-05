package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.View;

import static tourdelost.game.GameSession.UNDO_ACTION_ID;
import static tourdelost.ui.GameplayViewState.MissionOutcome.IN_PROGRESS;

/** Result overlay displayed only once the current attempt has ended. */
final class MissionSummary extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color INK = new Color(0x0B2843);
    private static final Color PAPER = new Color(0xFFFAED);
    private static final Color GREEN = new Color(0x227554);
    private static final Color RED = new Color(0xAC4038);
    private static final Color DIVIDER = new Color(0xE4D9C1);
    private static final Color SCRIM = new Color(11, 31, 48, 170);
    private static final int CARD_WIDTH = 634;
    private static final int CARD_PADDING = 26;
    private static final int BODY_INSET = 36;
    private static final int BASE_CARD_HEIGHT = 376;
    private static final String RESTART_LABEL = "เริ่มใหม่";
    private static final String RESTART_ACTION_NAME = "ส่งคำสั่งเริ่มด่านใหม่";

    private final JPanel card = new ResultCard();
    private final JLabel icon = new JLabel("", SwingConstants.CENTER);
    private final JLabel heading = new CurvedHeading();
    private final JTextPane detail = new JTextPane();
    private final MissionChecklist checklist = new MissionChecklist();
    private final UiButton primary = UiButton.primary(RESTART_LABEL, RESTART_ACTION_NAME);
    private final UiButton lesson = UiButton.secondary("เปิดบทเรียน", "เปิดบทเรียนหลังผ่านด่าน");
    private final UiButton restart = UiButton.quiet(RESTART_LABEL, RESTART_ACTION_NAME);
    private final UiButton back = UiButton.quiet("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า");
    private final UiButton undo = UiButton.quiet("ย้อนขั้น", "ย้อนขั้นก่อนหน้า");
    private final Runnable openLesson;
    private final Runnable nextLevel;
    private final Runnable retry;
    private Runnable primaryAction;

    MissionSummary(Runnable openLesson, Runnable nextLevel, Runnable retry, Runnable leave, Runnable undoStep) {
        super(new GridBagLayout());
        this.openLesson = openLesson;
        this.nextLevel = nextLevel;
        this.retry = retry;
        primaryAction = retry;
        setOpaque(false);
        setVisible(false);
        setFocusCycleRoot(true);
        setAlignmentX(CENTER_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);
        addMouseListener(new MouseAdapter() { });
        addMouseWheelListener(event -> event.consume());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        icon.setPreferredSize(new Dimension(70, 90));
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(icon.getPreferredSize());
        header.add(spacer, BorderLayout.WEST);
        header.add(heading, BorderLayout.CENTER);
        header.add(icon, BorderLayout.EAST);
        JPanel contents = new JPanel(new BorderLayout(0, 9));
        contents.setOpaque(false);
        contents.add(header, BorderLayout.NORTH);
        detail.setFont(UiFonts.create(Font.PLAIN, 19));
        detail.setForeground(INK);
        detail.setOpaque(false);
        detail.setEditable(false);
        detail.setFocusable(false);
        detail.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 24));
        detail.getAccessibleContext().setAccessibleName("รายละเอียดผลภารกิจ");
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(detail, BorderLayout.NORTH);
        JPanel resultTasks = new JPanel(new GridBagLayout());
        resultTasks.setOpaque(false);
        resultTasks.setBorder(BorderFactory.createEmptyBorder(0, BODY_INSET, 0, BODY_INSET));
        var taskSlot = new GridBagConstraints();
        taskSlot.weightx = 1;
        taskSlot.fill = GridBagConstraints.HORIZONTAL;
        resultTasks.add(checklist, taskSlot);
        body.add(resultTasks, BorderLayout.CENTER);
        contents.add(body, BorderLayout.CENTER);
        card.add(contents, BorderLayout.CENTER);

        back.addActionListener(event -> leave.run());
        undo.addActionListener(event -> undoStep.run());
        restart.addActionListener(event -> retry.run());
        lesson.addActionListener(event -> openLesson.run());
        primary.addActionListener(event -> primaryAction.run());
        JPanel mainActions = new JPanel(new GridBagLayout());
        mainActions.setOpaque(false);
        primary.setPreferredSize(new Dimension(150, 52));
        lesson.setPreferredSize(primary.getPreferredSize());
        var slot = new GridBagConstraints();
        slot.fill = GridBagConstraints.HORIZONTAL;
        slot.weightx = 1;
        slot.gridx = 0;
        slot.insets = new Insets(0, 0, 0, 10);
        mainActions.add(lesson, slot);
        slot.gridx = 1;
        slot.insets = new Insets(0, 0, 0, 0);
        mainActions.add(primary, slot);

        JPanel utilityActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        utilityActions.setOpaque(false);
        utilityActions.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, DIVIDER),
            BorderFactory.createEmptyBorder(5, 0, 0, 0)));
        for (UiButton action : new UiButton[] {back, undo, restart}) {
            action.setPreferredSize(new Dimension(112, 35));
            action.setFont(UiFonts.create(Font.BOLD, 15));
            utilityActions.add(action);
        }
        for (UiButton action : new UiButton[] {primary, lesson, back, undo, restart}) {
            action.setFocusPainted(true);
        }
        JPanel controls = new JPanel(new BorderLayout(0, 10));
        controls.setOpaque(false);
        controls.setBorder(BorderFactory.createEmptyBorder(0, BODY_INSET, 0, BODY_INSET));
        controls.add(mainActions, BorderLayout.CENTER);
        controls.add(utilityActions, BorderLayout.SOUTH);
        card.add(controls, BorderLayout.SOUTH);
        add(card);
    }

    void update(GameplayViewState state) {
        if (state.outcome() == IN_PROGRESS) {
            setVisible(false);
            return;
        }
        boolean success = state.lessonAvailable();
        boolean opened = !isVisible();
        checklist.update(state.missions());
        checklist.setSize(CARD_WIDTH - 2 * (CARD_PADDING + BODY_INSET), checklist.getHeight());
        card.setPreferredSize(new Dimension(CARD_WIDTH, BASE_CARD_HEIGHT + checklist.getPreferredSize().height + 9));
        heading.setText(success ? "Success" : "Fail");
        heading.setForeground(success ? GREEN : RED);
        icon.setIcon(success ? ResultIcon.SUCCESS : ResultIcon.FAILURE);
        detail.setText(state.statusMessage().replaceFirst("^(?:ไม่)?สำเร็จ · ", ""));
        var alignment = new SimpleAttributeSet();
        StyleConstants.setAlignment(alignment, StyleConstants.ALIGN_CENTER);
        detail.setParagraphAttributes(alignment, false);
        int detailWidth = CARD_WIDTH - 2 * CARD_PADDING;
        var detailInsets = detail.getInsets();
        var detailView = detail.getUI().getRootView(detail);
        detailView.setSize(detailWidth - detailInsets.left - detailInsets.right, Integer.MAX_VALUE);
        int detailHeight = (int) Math.ceil(detailView.getPreferredSpan(View.Y_AXIS));
        detail.setPreferredSize(new Dimension(detailWidth, detailHeight + detailInsets.top + detailInsets.bottom + 1));
        boolean hasNext = success && state.nextLevelAvailable();
        lesson.setVisible(hasNext);
        restart.setVisible(success);
        undo.setVisible(state.actions().stream().anyMatch(action -> action.id().equals(UNDO_ACTION_ID)
            && action.availability() == GameplayViewState.ActionAvailability.AVAILABLE));
        if (hasNext) {
            setPrimary("ด่านถัดไป", "ด่านถัดไป", nextLevel);
        } else if (success) {
            setPrimary(lesson.getText(), lesson.getAccessibleContext().getAccessibleName(), openLesson);
        } else {
            setPrimary(RESTART_LABEL, RESTART_ACTION_NAME, retry);
        }
        setVisible(true);
        if (opened) {
            focusAction();
        }
    }

    private void setPrimary(String label, String accessibleName, Runnable action) {
        primary.setText(label);
        primary.getAccessibleContext().setAccessibleName(accessibleName);
        primaryAction = action;
    }

    void focusAction() {
        SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                primary.requestFocusInWindow();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        graphics.setColor(SCRIM);
        graphics.fillRect(0, 0, getWidth(), getHeight());
    }

    private static final class ResultCard extends JPanel {
        @Serial
        private static final long serialVersionUID = 1L;

        private ResultCard() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(22, CARD_PADDING, 23, CARD_PADDING));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                var frame = new RoundRectangle2D.Double(1.5, 1.5, getWidth() - 3, getHeight() - 9, 32, 32);
                g.setColor(INK);
                g.fill(new RoundRectangle2D.Double(1.5, 7.5, getWidth() - 3, getHeight() - 9, 32, 32));
                g.setColor(PAPER);
                g.fill(frame);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.5f));
                g.draw(frame);
            } finally {
                g.dispose();
            }
        }
    }

    private static final class CurvedHeading extends JLabel {
        @Serial
        private static final long serialVersionUID = 1L;

        private CurvedHeading() {
            super("", SwingConstants.CENTER);
            setFont(MapCard.DISPLAY_FONT.deriveFont(78f));
            setPreferredSize(new Dimension(400, 108));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (getText().isEmpty()) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                var glyphs = getFont().createGlyphVector(g.getFontRenderContext(), getText());
                var bounds = glyphs.getVisualBounds();
                double left = getWidth() / 2.0 - bounds.getCenterX();
                double baseline = getHeight() / 2.0 - bounds.getCenterY() - 5;
                double halfWidth = bounds.getWidth() / 2.0;
                var letters = new Path2D.Double();
                for (int index = 0; index < glyphs.getNumGlyphs(); index++) {
                    double center = (glyphs.getGlyphPosition(index).getX()
                        + glyphs.getGlyphPosition(index + 1).getX()) / 2.0;
                    double distance = (center - bounds.getCenterX()) / halfWidth;
                    var transform = AffineTransform.getTranslateInstance(left + center,
                        baseline + 11.0 * distance * distance);
                    transform.rotate(Math.atan(22.0 * distance / halfWidth));
                    transform.translate(-center, 0);
                    letters.append(transform.createTransformedShape(glyphs.getGlyphOutline(index)), false);
                }
                g.setColor(getForeground().darker());
                g.fill(AffineTransform.getTranslateInstance(0, 2.5).createTransformedShape(letters));
                g.setColor(getForeground());
                g.fill(letters);
            } finally {
                g.dispose();
            }
        }
    }

    private enum ResultIcon implements Icon {
        SUCCESS(GREEN, new Color(0xFFD36A), new Color(0xFFF0C5)),
        FAILURE(RED, new Color(0xE79179), new Color(0xFCE0D5));

        private final Color face;
        private final Color trim;
        private final Color halo;

        ResultIcon(Color face, Color trim, Color halo) {
            this.face = face;
            this.trim = trim;
            this.halo = halo;
        }

        @Override public int getIconWidth() { return 68; }
        @Override public int getIconHeight() { return 70; }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(x, y);
                g.scale(.59, .59);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(halo);
                g.fillOval(4, 0, 106, 106);
                if (this == SUCCESS) {
                    g.setColor(INK);
                    g.fillPolygon(new int[] {39, 27, 45, 57, 69, 87, 75},
                        new int[] {72, 111, 105, 115, 105, 111, 72}, 7);
                    g.setColor(trim);
                    g.fillPolygon(new int[] {41, 31, 46, 57, 68, 83, 73},
                        new int[] {74, 107, 101, 111, 101, 107, 74}, 7);
                }
                g.setColor(INK);
                g.fillOval(16, 16, 82, 82);
                g.setColor(trim);
                g.fillOval(19, 14, 76, 76);
                g.setColor(face);
                g.fillOval(27, 22, 60, 60);
                g.setColor(PAPER);
                g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (this == SUCCESS) {
                    var check = new Path2D.Double();
                    check.moveTo(42, 53);
                    check.lineTo(52, 63);
                    check.lineTo(73, 42);
                    g.draw(check);
                } else {
                    g.drawLine(46, 41, 68, 63);
                    g.drawLine(68, 41, 46, 63);
                }
            } finally {
                g.dispose();
            }
        }
    }
}
