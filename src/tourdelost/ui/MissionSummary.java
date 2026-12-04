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
import java.awt.geom.Path2D;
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

import static tourdelost.ui.GameplayViewState.MissionOutcome.IN_PROGRESS;

/** Result overlay displayed only once the current attempt has ended. */
final class MissionSummary extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color INK = new Color(0x0B2843);
    private static final Color PAPER = new Color(0xFFFAED);
    private static final Color GREEN = new Color(0x1C664E);
    private static final Color RED = new Color(0x8C392B);
    private static final Color SCRIM = new Color(11, 31, 48, 170);

    private final JLabel level = centered(15, INK);
    private final JLabel icon = centered(15, INK);
    private final JLabel heading = centered(34, INK);
    private final JTextPane detail = new JTextPane();
    private final UiButton lesson = UiButton.success("เปิดบทเรียน", "เปิดบทเรียนหลังผ่านด่าน");
    private final UiButton restart = UiButton.primary("เริ่มใหม่", "ส่งคำสั่งเริ่มด่านใหม่");

    MissionSummary(Runnable openLesson, Runnable retry, Runnable leave) {
        super(new GridBagLayout());
        setOpaque(false);
        setVisible(false);
        setFocusCycleRoot(true);
        setAlignmentX(CENTER_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);
        addMouseListener(new MouseAdapter() { });
        addMouseWheelListener(event -> event.consume());

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setPreferredSize(new Dimension(590, 360));
        card.setBackground(PAPER);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(INK, 2, true),
            BorderFactory.createEmptyBorder(22, 24, 16, 24)));

        JPanel contents = new JPanel(new BorderLayout(0, 4));
        contents.setOpaque(false);
        JPanel emblem = new JPanel(new GridBagLayout());
        emblem.setOpaque(false);
        var row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.weightx = 1.0;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.insets = new Insets(0, 0, 8, 0);
        emblem.add(level, row);
        row.gridy++;
        row.insets = new Insets(0, 0, 5, 0);
        emblem.add(icon, row);
        row.gridy++;
        emblem.add(heading, row);
        contents.add(emblem, BorderLayout.CENTER);
        detail.setFont(UiFonts.create(Font.PLAIN, 16));
        detail.setForeground(INK);
        detail.setOpaque(false);
        detail.setEditable(false);
        detail.setFocusable(false);
        detail.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        detail.setPreferredSize(new Dimension(500, 48));
        detail.getAccessibleContext().setAccessibleName("รายละเอียดผลภารกิจ");
        contents.add(detail, BorderLayout.SOUTH);
        card.add(contents, BorderLayout.CENTER);

        UiButton back = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า");
        back.addActionListener(event -> leave.run());
        restart.addActionListener(event -> retry.run());
        lesson.addActionListener(event -> openLesson.run());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        footer.setOpaque(false);
        footer.add(back);
        footer.add(restart);
        footer.add(lesson);
        card.add(footer, BorderLayout.SOUTH);
        add(card);
    }

    void update(GameplayViewState state) {
        if (state.outcome() == IN_PROGRESS) {
            setVisible(false);
            return;
        }
        boolean success = state.lessonAvailable();
        boolean opened = !isVisible();
        level.setText(state.levelTitle());
        heading.setText(success ? "ภารกิจสำเร็จ" : "ภารกิจไม่สำเร็จ");
        heading.setForeground(success ? GREEN : RED);
        icon.setIcon(success ? ResultIcon.SUCCESS : ResultIcon.FAILURE);
        detail.setText(state.statusMessage());
        var alignment = new SimpleAttributeSet();
        StyleConstants.setAlignment(alignment, StyleConstants.ALIGN_CENTER);
        detail.setParagraphAttributes(alignment, false);
        lesson.setVisible(success);
        setVisible(true);
        if (opened) {
            focusAction();
        }
    }

    void focusAction() {
        SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                (lesson.isVisible() ? lesson : restart).requestFocusInWindow();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        graphics.setColor(SCRIM);
        graphics.fillRect(0, 0, getWidth(), getHeight());
    }

    private static JLabel centered(int size, Color color) {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setAlignmentX(CENTER_ALIGNMENT);
        label.setForeground(color);
        label.setFont(UiFonts.create(Font.BOLD, size));
        return label;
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

        @Override public int getIconWidth() { return 114; }
        @Override public int getIconHeight() { return 116; }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(x, y);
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
