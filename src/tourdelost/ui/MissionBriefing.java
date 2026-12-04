package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.io.Serial;
import java.text.BreakIterator;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

/** The briefing shown over the map before a mission begins. */
final class MissionBriefing extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color PAPER = new Color(255, 250, 237);
    private static final Color TEAL = new Color(28, 102, 78);
    private static final Locale THAI = Locale.forLanguageTag("th-TH");
    private static final int TYPING_INTERVAL_MS = 24;
    private static final int STORY_HOLD_MS = 1800;

    private final JLabel mapTitle = label(Font.BOLD, 15, TEAL);
    private final JLabel missionTitle = label(Font.BOLD, 28, NAVY);
    private final JLabel pageTitle = label(Font.BOLD, 21, TEAL);
    private final JTextPane copy = new JTextPane();
    private final UiButton skip = UiButton.secondary("ข้ามแอนิเมชัน", "ข้ามแอนิเมชัน");
    private final UiButton start = UiButton.success("เริ่มภารกิจ", "เริ่มภารกิจ");
    private final transient BreakIterator characters = BreakIterator.getCharacterInstance(THAI);
    private final transient Timer typing = new Timer(TYPING_INTERVAL_MS, event -> typeNext());
    private String objective = "";
    private String pageText = "";
    private boolean showingObjective;
    private int shown;

    MissionBriefing(Runnable startMission, Runnable back) {
        super(new GridBagLayout());
        setOpaque(false);
        setVisible(false);
        setFocusCycleRoot(true);
        setAlignmentX(CENTER_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);
        addMouseListener(new MouseAdapter() { });
        addMouseWheelListener(event -> event.consume());

        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setPreferredSize(new Dimension(680, 430));
        card.setBackground(PAPER);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(NAVY, 2, true),
            BorderFactory.createEmptyBorder(20, 26, 15, 26)
        ));
        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        titles.add(mapTitle, BorderLayout.NORTH);
        titles.add(missionTitle, BorderLayout.CENTER);
        card.add(titles, BorderLayout.NORTH);

        copy.setLocale(THAI);
        copy.setFont(UiFonts.create(Font.PLAIN, 19));
        copy.setForeground(NAVY);
        copy.setBackground(PAPER);
        copy.setEditable(false);
        copy.setBorder(BorderFactory.createEmptyBorder());
        copy.getAccessibleContext().setAccessibleName("รายละเอียดภารกิจ");
        JScrollPane scroll = new JScrollPane(copy);
        scroll.setPreferredSize(new Dimension(580, 118));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        page.add(pageTitle, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(page, new GridBagConstraints());
        card.add(center, BorderLayout.CENTER);

        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับจากคำแนะนำภารกิจ");
        backButton.addActionListener(event -> back.run());
        skip.addActionListener(event -> skipTyping());
        start.addActionListener(event -> startMission.run());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JPanel secondary = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        secondary.setOpaque(false);
        secondary.add(backButton);
        secondary.add(skip);
        footer.add(secondary, BorderLayout.WEST);
        footer.add(start, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card);
    }

    void open(GameplayViewState state) {
        String[] task = state.objective().split("\\R", 2);
        objective = task.length == 2 ? task[1] : task[0];
        mapTitle.setText(state.levelTitle());
        missionTitle.setText(task[0]);
        showingObjective = false;
        showPage("เรื่องราว", state.story());
        start.setVisible(false);
        setVisible(true);
        scheduleTyping(TYPING_INTERVAL_MS);
        SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                skip.requestFocusInWindow();
            }
        });
    }

    void dismiss() {
        typing.stop();
        start.setVisible(false);
        setVisible(false);
    }

    @Override
    public void removeNotify() {
        typing.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        graphics.setColor(new Color(11, 31, 48, 170));
        graphics.fillRect(0, 0, getWidth(), getHeight());
    }

    private void typeNext() {
        if (!showingObjective && shown == pageText.length()) {
            showObjective();
            scheduleTyping(TYPING_INTERVAL_MS);
            return;
        }
        int end = characters.next(2);
        if (end == BreakIterator.DONE) {
            end = pageText.length();
        }
        append(end);
        if (end == pageText.length()) {
            if (showingObjective) {
                finishTyping();
            } else {
                scheduleTyping(STORY_HOLD_MS);
            }
        }
    }

    private void showObjective() {
        showingObjective = true;
        showPage("เป้าหมายภารกิจ", objective);
    }

    private void showPage(String title, String text) {
        pageTitle.setText(title);
        pageText = text;
        copy.setText("");
        SimpleAttributeSet alignment = new SimpleAttributeSet();
        StyleConstants.setAlignment(alignment, StyleConstants.ALIGN_CENTER);
        copy.setParagraphAttributes(alignment, false);
        characters.setText(pageText);
        shown = characters.first();
    }

    private void append(int end) {
        var document = copy.getStyledDocument();
        try {
            document.insertString(document.getLength(), pageText.substring(shown, end), null);
        } catch (BadLocationException failure) {
            throw new IllegalStateException(failure);
        }
        shown = end;
    }

    private void skipTyping() {
        if (start.isVisible()) {
            return;
        }
        if (!showingObjective) {
            showObjective();
        }
        append(pageText.length());
        finishTyping();
    }

    private void scheduleTyping(int delay) {
        typing.setInitialDelay(delay);
        typing.restart();
    }

    private void finishTyping() {
        typing.stop();
        copy.setCaretPosition(0);
        start.setVisible(true);
    }

    private static JLabel label(int weight, int size, Color color) {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setFont(UiFonts.create(weight, size));
        label.setForeground(color);
        return label;
    }
}
