package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.io.Serial;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.AttributeSet;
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
    private static final int SECTION_PAUSE_MS = 145;
    private static final AttributeSet MAP_STYLE = textStyle(Font.BOLD, 15, TEAL);
    private static final AttributeSet TITLE_STYLE = textStyle(Font.BOLD, 28, NAVY);
    private static final AttributeSet HEADING_STYLE = textStyle(Font.BOLD, 17, TEAL);
    private static final AttributeSet BODY_STYLE = textStyle(Font.PLAIN, 17, NAVY);
    private static final AttributeSet RESOURCES_STYLE = textStyle(Font.PLAIN, 15, NAVY);

    private final JTextPane copy = new JTextPane();
    private final UiButton skip = UiButton.secondary("ข้ามแอนิเมชัน", "ข้ามแอนิเมชัน");
    private final UiButton start = UiButton.success("เริ่มภารกิจ", "เริ่มภารกิจ");
    private final transient BreakIterator characters = BreakIterator.getCharacterInstance(THAI);
    private final transient Timer typing = new Timer(TYPING_INTERVAL_MS, event -> typeNext());
    private transient List<Passage> passages = List.of();
    private int passageIndex;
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
        copy.setLocale(THAI);
        copy.setBackground(PAPER);
        copy.setEditable(false);
        copy.setBorder(BorderFactory.createEmptyBorder());
        copy.getAccessibleContext().setAccessibleName("รายละเอียดภารกิจ");
        JScrollPane scroll = new JScrollPane(copy);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scroll, BorderLayout.CENTER);

        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับจากคำแนะนำภารกิจ");
        backButton.addActionListener(event -> back.run());
        skip.addActionListener(event -> revealAll());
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
        String[] objective = state.objective().split("\\R", 2);
        String task = objective.length == 2 ? objective[1] : objective[0];
        var content = new ArrayList<>(List.of(
            new Passage(state.levelTitle() + "\n", MAP_STYLE),
            new Passage(objective[0] + "\n\n", TITLE_STYLE),
            new Passage("เรื่องราว\n", HEADING_STYLE),
            new Passage(state.story() + "\n\n", BODY_STYLE),
            new Passage("เป้าหมาย\n", HEADING_STYLE),
            new Passage(task, BODY_STYLE)
        ));
        if (!state.resources().isEmpty()) {
            content.add(new Passage("\n\nทรัพยากรเริ่มต้น\n", HEADING_STYLE));
            content.add(new Passage(state.resources().stream()
                .map(resource -> resource.label() + "  " + resource.displayValue())
                .collect(Collectors.joining("\n")), RESOURCES_STYLE));
        }
        passages = content;
        copy.setText("");
        start.setVisible(false);
        setVisible(true);
        preparePassage(0);
        typing.setInitialDelay(TYPING_INTERVAL_MS);
        typing.restart();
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
        Passage passage = passages.get(passageIndex);
        int end = characters.next(2);
        if (end == BreakIterator.DONE) {
            end = passage.text().length();
        }
        append(passage, end);
        if (end == passage.text().length()) {
            if (passageIndex + 1 == passages.size()) {
                finishTyping();
            } else {
                preparePassage(passageIndex + 1);
                typing.setInitialDelay(SECTION_PAUSE_MS);
                typing.restart();
            }
        }
    }

    private void preparePassage(int index) {
        passageIndex = index;
        characters.setText(passages.get(index).text());
        shown = characters.first();
    }

    private void append(Passage passage, int end) {
        var document = copy.getStyledDocument();
        try {
            document.insertString(document.getLength(), passage.text().substring(shown, end), passage.style());
        } catch (BadLocationException failure) {
            throw new IllegalStateException(failure);
        }
        shown = end;
    }

    private void revealAll() {
        if (start.isVisible()) {
            return;
        }
        while (passageIndex < passages.size()) {
            Passage passage = passages.get(passageIndex);
            append(passage, passage.text().length());
            passageIndex++;
            shown = 0;
        }
        finishTyping();
    }

    private void finishTyping() {
        typing.stop();
        copy.setCaretPosition(0);
        start.setVisible(true);
    }

    private static AttributeSet textStyle(int weight, int size, Color color) {
        var attributes = new SimpleAttributeSet();
        StyleConstants.setFontFamily(attributes, UiFonts.create(weight, size).getFamily());
        StyleConstants.setFontSize(attributes, size);
        StyleConstants.setBold(attributes, weight == Font.BOLD);
        StyleConstants.setForeground(attributes, color);
        return attributes;
    }

    private record Passage(String text, AttributeSet style) {
    }
}
