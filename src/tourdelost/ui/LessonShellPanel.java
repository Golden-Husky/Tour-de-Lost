package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.Locale;
import java.util.Objects;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.Position;
import javax.swing.text.View;
import tourdelost.world.Graph;

/** โครงหน้าบทเรียนที่แสดงขั้นตอนจากระบบภายนอกโดยไม่คำนวณคำตอบเอง */
final class LessonShellPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color GREEN = new Color(28, 102, 78);
    private static final Color PAPER = new Color(255, 250, 237);
    private static final Locale THAI = Locale.forLanguageTag("th-TH");

    private final transient IntConsumer stepChangedAction;
    private final String finishLabel;
    private final transient Runnable finishAction;
    private final JLabel levelTitleLabel;
    private final JTextArea algorithmArea;
    private final JLabel stepCounterLabel;
    private final JTextArea stepTitleArea;
    private final JLabel statusLabel;
    private final JTextArea overviewArea;
    private final Component overviewGap = Box.createVerticalStrut(16);
    private final JTextArea explanationArea;
    private final JTextArea calculationArea;
    private final JScrollPane lessonScroll;
    private final GraphMapPanel graphMapPanel;
    private final transient Graph defaultGraph;
    private final UiButton previousButton;
    private final UiButton nextButton;
    private transient LessonViewState lesson;
    private int currentStepIndex;

    LessonShellPanel(
        CityTheme theme,
        Graph graph,
        LessonViewState initialLesson,
        IntConsumer stepChangedAction,
        Runnable backAction,
        String finishLabel,
        Runnable finishAction
    ) {
        super(theme);
        defaultGraph = Objects.requireNonNull(graph, "graph");
        lesson = Objects.requireNonNull(initialLesson, "initialLesson");
        this.stepChangedAction = Objects.requireNonNull(
            stepChangedAction,
            "stepChangedAction"
        );
        Objects.requireNonNull(backAction, "backAction");
        this.finishLabel = Objects.requireNonNull(finishLabel, "finishLabel");
        this.finishAction = Objects.requireNonNull(finishAction, "finishAction");

        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));

        levelTitleLabel = createLabel("บทเรียน", Font.BOLD, 32, SwingConstants.CENTER);
        stepCounterLabel = createCounterLabel();
        add(createHeader(backAction), BorderLayout.NORTH);

        graphMapPanel = GraphMapPanel.createLessonMap(graph);
        graphMapPanel.useTheme(theme);
        algorithmArea = createTextArea("ชื่ออัลกอริทึม", Font.BOLD, 28, GREEN);
        overviewArea = createTextArea("ภาพรวมบทเรียน", Font.PLAIN, 16, NAVY);
        stepTitleArea = createTextArea("ชื่อขั้นตอน", Font.BOLD, 21, NAVY);
        explanationArea = createTextArea("คำอธิบายขั้นตอน", Font.PLAIN, 17, NAVY);
        calculationArea = createCalculationArea();
        lessonScroll = createLessonScroll();

        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setOpaque(false);
        content.add(graphMapPanel);
        content.add(lessonScroll);
        add(content, BorderLayout.CENTER);

        previousButton = UiButton.secondary("ขั้นก่อนหน้า", "แสดงขั้นตอนบทเรียนก่อนหน้า");
        previousButton.addActionListener(event -> showPreviousStep());
        nextButton = UiButton.primary("ขั้นถัดไป", "แสดงขั้นตอนบทเรียนถัดไป");
        nextButton.addActionListener(event -> showNextStep());
        UiButton replayButton = UiButton.secondary("เริ่มสาธิตใหม่", "กลับไปขั้นตอนแรก");
        replayButton.addActionListener(event -> restartLesson());

        statusLabel = createLabel(" ", Font.BOLD, 15, SwingConstants.CENTER);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(11, 40, 67, 225));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(createFooter(replayButton), BorderLayout.SOUTH);

        updateLesson(initialLesson);
    }

    void updateLesson(LessonViewState updatedLesson) {
        lesson = Objects.requireNonNull(updatedLesson, "updatedLesson");
        currentStepIndex = 0;
        levelTitleLabel.setText(updatedLesson.levelTitle());
        algorithmArea.setText(updatedLesson.algorithmName());
        overviewArea.setText(updatedLesson.overview());
        overviewArea.setCaretPosition(0);
        showCurrentStep();
    }

    private JPanel createHeader(Runnable backAction) {
        UiButton backButton = UiButton.secondary("กลับไปดูผล", "กลับไปดูผลภารกิจ");
        backButton.addActionListener(event -> backAction.run());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        header.add(levelTitleLabel, BorderLayout.CENTER);
        header.add(stepCounterLabel, BorderLayout.EAST);
        return header;
    }

    private JScrollPane createLessonScroll() {
        JPanel card = new LessonCard();
        card.setBackground(PAPER);
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JLabel algorithmHeading = createLabel(
            "อัลกอริทึมที่เกี่ยวข้อง",
            Font.BOLD,
            16,
            SwingConstants.LEFT
        );
        alignLeft(algorithmHeading);
        alignLeft(algorithmArea);
        alignLeft(overviewArea);
        alignLeft(stepTitleArea);
        alignLeft(explanationArea);
        alignLeft(calculationArea);

        card.add(algorithmHeading);
        card.add(Box.createVerticalStrut(6));
        card.add(algorithmArea);
        card.add(Box.createVerticalStrut(10));
        card.add(overviewArea);
        card.add(overviewGap);
        card.add(stepTitleArea);
        card.add(Box.createVerticalStrut(8));
        card.add(explanationArea);
        card.add(Box.createVerticalStrut(12));
        card.add(calculationArea);
        JScrollPane scroll = new JScrollPane(card, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(NAVY, 3, true));
        scroll.getViewport().setBackground(PAPER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getAccessibleContext().setAccessibleName("เนื้อหาบทเรียน");
        return scroll;
    }

    private JPanel createFooter(UiButton replayButton) {
        JPanel controls = new JPanel(new GridLayout(1, 3, 12, 0));
        controls.setOpaque(false);
        controls.add(previousButton);
        controls.add(replayButton);
        controls.add(nextButton);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);
        controls.setAlignmentX(CENTER_ALIGNMENT);
        footer.add(statusLabel);
        footer.add(Box.createVerticalStrut(10));
        footer.add(controls);
        return footer;
    }

    private static JLabel createCounterLabel() {
        JLabel label = createLabel("ขั้น 1 / 1", Font.BOLD, 16, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(new Color(255, 250, 237, 230));
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(NAVY, 2, true),
            BorderFactory.createEmptyBorder(9, 14, 9, 14)
        ));
        return label;
    }

    private static JTextArea createTextArea(String name, int style, int size, Color color) {
        JTextArea area = new LessonText();
        area.setLocale(THAI);
        area.getAccessibleContext().setAccessibleName(name);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setForeground(color);
        area.setFont(UiFonts.create(style, size));
        return area;
    }

    private static JTextArea createCalculationArea() {
        JTextArea area = createTextArea("การคำนวณ", Font.BOLD, 16, GREEN);
        area.setOpaque(true);
        area.setBackground(new Color(228, 244, 235));
        area.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(142, 191, 169), 1, true),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        return area;
    }

    private static JLabel createLabel(String text, int style, int size, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setForeground(NAVY);
        label.setFont(UiFonts.create(style, size));
        return label;
    }

    private static void alignLeft(JComponent component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
    }

    private void showPreviousStep() {
        if (currentStepIndex == 0) {
            return;
        }
        currentStepIndex--;
        showCurrentStep();
        stepChangedAction.accept(currentStepIndex);
    }

    private void showNextStep() {
        if (isLastStep()) {
            finishAction.run();
            return;
        }
        currentStepIndex++;
        showCurrentStep();
        stepChangedAction.accept(currentStepIndex);
    }

    private void restartLesson() {
        currentStepIndex = 0;
        showCurrentStep();
        statusLabel.setText("กลับไปขั้นแรกแล้ว");
        stepChangedAction.accept(currentStepIndex);
    }

    private void showCurrentStep() {
        LessonViewState.LessonStep step = lesson.steps().get(currentStepIndex);
        int displayNumber = currentStepIndex + 1;
        stepCounterLabel.setText(
            "ขั้น " + displayNumber + " / " + lesson.steps().size()
        );
        boolean firstStep = currentStepIndex == 0;
        overviewArea.setVisible(firstStep);
        overviewGap.setVisible(firstStep);
        stepTitleArea.setText(displayNumber + ". " + step.title());
        explanationArea.setText(step.explanation());
        explanationArea.setCaretPosition(0);
        calculationArea.setText(step.calculation());
        calculationArea.setCaretPosition(0);
        lessonScroll.getViewport().setViewPosition(new Point());
        graphMapPanel.updateLessonDiagram(
            step.diagram().orElse(defaultGraph),
            step.highlightedNodeIds(),
            step.highlightedEdgeIds()
        );
        previousButton.setEnabled(!firstStep);
        boolean lastStep = isLastStep();
        nextButton.setText(lastStep ? finishLabel : "ขั้นถัดไป");
        nextButton.getAccessibleContext().setAccessibleName(lastStep ? finishLabel : "แสดงขั้นตอนบทเรียนถัดไป");
        statusLabel.setText(lastStep ? "ขั้นสุดท้ายของบทเรียน" : "ใช้ปุ่มด้านล่างเพื่อดูแต่ละขั้น");
    }

    private boolean isLastStep() {
        return currentStepIndex == lesson.steps().size() - 1;
    }

    private static final class LessonCard extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        private LessonCard() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredSize() {
            ((BoxLayout) getLayout()).invalidateLayout(this);
            return super.getPreferredSize();
        }

        @Override
        public void doLayout() {
            ((BoxLayout) getLayout()).invalidateLayout(this);
            super.doLayout();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(18, visible.height - 18);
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

    private static final class LessonText extends JTextArea {
        @Serial
        private static final long serialVersionUID = 1L;
        private static final int CARET_WIDTH = 1;

        private LessonText() {
            putClientProperty("caretWidth", CARET_WIDTH);
        }

        @Override
        public Dimension getPreferredSize() {
            var scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, this);
            if (scroll == null || scroll.getWidth() == 0) {
                return super.getPreferredSize();
            }
            var frame = scroll.getInsets();
            var padding = getParent().getInsets();
            int width = scroll.getWidth() - frame.left - frame.right - padding.left - padding.right;
            int compactWidth = width - scroll.getVerticalScrollBar().getPreferredSize().width;
            // Wrapping at either width can change the mix of glyphs and the height of a line.
            int height = Math.max(textHeight(width), textHeight(compactWidth));
            return new Dimension(Math.max(1, compactWidth), height);
        }

        private int textHeight(int width) {
            var insets = getInsets();
            var view = getUI().getRootView(this);
            int textWidth = Math.max(1, width - insets.left - insets.right - CARET_WIDTH);
            var textBounds = new Rectangle(0, 0, textWidth, Short.MAX_VALUE);
            view.setSize(textBounds.width, textBounds.height);
            double height = view.getPreferredSpan(View.Y_AXIS);
            try {
                // Shaped Thai lines can be taller than the text view's preferred row height.
                var lastLine = view.modelToView(getDocument().getLength(), textBounds, Position.Bias.Forward);
                if (lastLine != null) {
                    height = Math.max(height, lastLine.getBounds2D().getMaxY());
                }
            } catch (BadLocationException failure) {
                throw new IllegalStateException("Cannot size lesson text", failure);
            }
            return (int) Math.ceil(height) + insets.top + insets.bottom;
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(0, getPreferredSize().height);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }
}
