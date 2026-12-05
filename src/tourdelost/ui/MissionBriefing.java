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
import java.util.ArrayList;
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
    private static final List<Page> NETHERLANDS_DETAILS = List.of(
        new Page("รายละเอียดเพิ่มเติม", """
            ที่จุดส่งต่อน้ำ ปริมาณน้ำที่ส่งออกต้องเท่ากับปริมาณน้ำที่รับเข้า

            ตัวอย่าง เมื่อโรงผลิตน้ำส่งน้ำไปปั๊มเหนือ 4 หน่วย ปั๊มเหนือก็ต้องส่งน้ำต่อให้ครบ 4 หน่วย"""),
        new Page("รายละเอียดเพิ่มเติม", """
            แบ่งน้ำไปหลายทางได้ตามความจุของแต่ละท่อ โดยยอดส่งออกรวมต้องเท่ากับยอดรับเข้า

            ตัวอย่าง สถานีแยกน้ำรับมา 4 หน่วย ส่งไปสถานีกรองเหนือ 2 หน่วย และส่งไปบ่อพักใต้ 2 หน่วย"""));

    private final JLabel mapTitle = label(Font.BOLD, 15, TEAL);
    private final JLabel missionTitle = label(Font.BOLD, 28, NAVY);
    private final JLabel pageTitle = label(Font.BOLD, 21, TEAL);
    private final JTextPane copy = new JTextPane();
    private final UiButton advance = UiButton.success(SKIP_LABEL, SKIP_LABEL);
    private final transient BreakIterator characters = BreakIterator.getCharacterInstance(THAI);
    private final transient Timer typing = new Timer(TYPING_INTERVAL_MS, event -> typeNext());
    private final transient Collection<String> placeNames;
    private final transient List<Page> additionalPages;
    private transient List<Page> pages = List.of();
    private transient MissionCopy pageCopy = MissionCopy.of("", List.of());
    private int pageIndex;
    private int shown;

    MissionBriefing(String levelId, Runnable startMission, Runnable back, Collection<String> placeNames) {
        super(new GridBagLayout());
        this.placeNames = List.copyOf(placeNames);
        additionalPages = "L06".equals(levelId) ? NETHERLANDS_DETAILS : List.of();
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
            } else if (onLastPage()) {
                startMission.run();
            } else {
                pageIndex++;
                showPage();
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
        var briefingPages = new ArrayList<>(List.of(
            new Page("เรื่องราว", state.story()),
            new Page("เป้าหมายภารกิจ", state.objectiveInstructions())));
        briefingPages.addAll(additionalPages);
        pages = List.copyOf(briefingPages);
        mapTitle.setText(state.levelTitle());
        missionTitle.setText(task[0]);
        pageIndex = 0;
        setVisible(true);
        showPage();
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

    private void showPage() {
        Page page = pages.get(pageIndex);
        setAdvanceLabel(SKIP_LABEL);
        pageTitle.setText(page.title());
        pageCopy = MissionCopy.of(page.text(), placeNames);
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
        setAdvanceLabel(onLastPage() ? "เริ่มเกม" : "ต่อไป");
    }

    private boolean onLastPage() {
        return pageIndex == pages.size() - 1;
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

    private record Page(String title, String text) {}
}
