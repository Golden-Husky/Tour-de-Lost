package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.io.Serial;
import java.text.BreakIterator;
import java.util.Collection;
import java.util.List;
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
    private static final int TYPING_INTERVAL_MS = 36;
    private static final String SKIP_LABEL = "ข้ามแอนิเมชัน";

    private final JLabel mapTitle = label(Font.BOLD, 15, TEAL);
    private final JLabel missionTitle = label(Font.BOLD, 28, NAVY);
    private final JLabel pageTitle = label(Font.BOLD, 21, TEAL);
    private final JTextPane copy = new JTextPane();
    private final UiButton advance = UiButton.success(SKIP_LABEL, SKIP_LABEL);
    private final transient BreakIterator characters = BreakIterator.getCharacterInstance(THAI);
    private final transient Timer typing = new Timer(TYPING_INTERVAL_MS, event -> typeNext());
    private final transient Collection<String> placeNames;
    private transient MissionCopy objective = MissionCopy.of("", List.of());
    private transient MissionCopy pageCopy = objective;
    private boolean showingObjective;
    private int shown;

    MissionBriefing(Runnable startMission, Runnable back, Collection<String> placeNames) {
        super(new GridBagLayout());
        this.placeNames = List.copyOf(placeNames);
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
        scroll.setPreferredSize(new Dimension(580, 155));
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
        advance.setPreferredSize(advance.getPreferredSize());
        advance.addActionListener(event -> {
            if (typing.isRunning()) {
                append(pageCopy.text().length());
                finishTyping();
            } else if (showingObjective) {
                startMission.run();
            } else {
                showingObjective = true;
                showPage("เป้าหมายภารกิจ", objective);
            }
        });
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(backButton, BorderLayout.WEST);
        footer.add(advance, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card);
    }

    void open(GameplayViewState state) {
        String[] task = state.objective().split("\\R", 2);
        objective = MissionCopy.of(state.objectiveInstructions(), placeNames);
        mapTitle.setText(state.levelTitle());
        missionTitle.setText(task[0]);
        showingObjective = false;
        setVisible(true);
        showPage("เรื่องราว", MissionCopy.of(state.story(), placeNames));
        SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                advance.requestFocusInWindow();
            }
        });
    }

    void dismiss() {
        typing.stop();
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
        int end = characters.next();
        if (end == BreakIterator.DONE) {
            end = pageCopy.text().length();
        }
        append(end);
        if (end == pageCopy.text().length()) {
            finishTyping();
        }
    }

    private void showPage(String title, MissionCopy copyPage) {
        setAdvanceLabel(SKIP_LABEL);
        pageTitle.setText(title);
        pageCopy = copyPage;
        copy.setText("");
        SimpleAttributeSet alignment = new SimpleAttributeSet();
        StyleConstants.setAlignment(alignment, StyleConstants.ALIGN_CENTER);
        copy.setParagraphAttributes(alignment, false);
        characters.setText(pageCopy.text());
        shown = characters.first();
        typing.restart();
    }

    private void append(int end) {
        pageCopy.append(copy, shown, end);
        shown = end;
    }

    private void finishTyping() {
        typing.stop();
        copy.setCaretPosition(0);
        setAdvanceLabel(showingObjective ? "เริ่มเกม" : "ต่อไป");
    }

    private void setAdvanceLabel(String label) {
        advance.setText(label);
        advance.getAccessibleContext().setAccessibleName(label);
    }

    private static JLabel label(int weight, int size, Color color) {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setFont(UiFonts.create(weight, size));
        label.setForeground(color);
        return label;
    }
}
