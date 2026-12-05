package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.imageio.ImageIO;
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
import javax.swing.border.AbstractBorder;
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
    private final boolean routeLesson;
    private final transient Optional<LessonStudyNotes> studyNotes;
    private final transient BufferedImage backdrop;
    private final transient BufferedImage wordmark;

    private final transient IntConsumer stepChangedAction;
    private final String finishLabel;
    private final transient Runnable finishAction;
    private final JLabel levelTitleLabel;
    private final JLabel routeStepTitle = createLabel("", Font.BOLD, 25, SwingConstants.CENTER);
    private final JLabel routeBadge = new LessonBadge("", 18);
    private final JTextArea algorithmArea;
    private final JLabel stepCounterLabel;
    private final JTextArea stepTitleArea;
    private final JLabel statusLabel;
    private final JTextArea overviewArea;
    private final Component overviewGap = Box.createVerticalStrut(16);
    private final JTextArea explanationArea;
    private final JTextArea calculationArea;
    private final JTextArea comparisonArea;
    private final JTextArea takeawayArea;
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
        studyNotes = LessonStudyNotes.find(initialLesson.levelId());
        routeLesson = "L01".equals(initialLesson.levelId()) || studyNotes.isPresent();
        backdrop = routeLesson ? load("/images/maps/level-select-backdrop.png") : null;
        wordmark = routeLesson ? load("/images/lesson/lesson-wordmark.png") : null;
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
        stepCounterLabel = routeLesson ? new LessonBadge("ขั้น 1 / 1", 18) : createCounterLabel();
        add(createHeader(backAction), BorderLayout.NORTH);

        graphMapPanel = GraphMapPanel.createLessonMap(graph);
        graphMapPanel.useTheme(theme);
        if (routeLesson) {
            graphMapPanel.useRouteLessonStyle(initialLesson.levelId());
        }
        algorithmArea = createTextArea("ชื่ออัลกอริทึม", Font.BOLD, 28, GREEN);
        overviewArea = createTextArea("ภาพรวมบทเรียน", Font.PLAIN, 16, NAVY);
        stepTitleArea = createTextArea("ชื่อขั้นตอน", Font.BOLD, 21, NAVY);
        explanationArea = createTextArea("คำอธิบายขั้นตอน", Font.PLAIN, 17, NAVY);
        calculationArea = routeLesson
            ? createRouteArea("การคำนวณ", GraphMapPanel.LESSON_MINT, GraphMapPanel.LESSON_ROUTE)
            : createCalculationArea();
        comparisonArea = createRouteArea("ทางที่นำมาเทียบ", GraphMapPanel.LESSON_GOLD,
            GraphMapPanel.LESSON_ALTERNATIVE);
        takeawayArea = createRouteArea("สรุปบทเรียน", PAPER, NAVY);
        lessonScroll = createLessonScroll();

        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setOpaque(false);
        content.add(graphMapPanel);
        content.add(lessonScroll);
        add(content, BorderLayout.CENTER);

        previousButton = secondaryButton("ขั้นก่อนหน้า", "แสดงขั้นตอนบทเรียนก่อนหน้า");
        previousButton.addActionListener(event -> showPreviousStep());
        nextButton = routeLesson
            ? UiButton.outlinedPrimary("ขั้นถัดไป", "แสดงขั้นตอนบทเรียนถัดไป", NAVY)
            : UiButton.primary("ขั้นถัดไป", "แสดงขั้นตอนบทเรียนถัดไป");
        nextButton.addActionListener(event -> showNextStep());
        UiButton replayButton = secondaryButton("เริ่มสาธิตใหม่", "กลับไปขั้นตอนแรก");
        replayButton.addActionListener(event -> restartLesson());

        statusLabel = createLabel(" ", Font.BOLD, 15, SwingConstants.CENTER);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(11, 40, 67, 225));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        statusLabel.setVisible(!routeLesson);
        add(createFooter(replayButton), BorderLayout.SOUTH);

        updateLesson(initialLesson);
    }

    void updateLesson(LessonViewState updatedLesson) {
        lesson = Objects.requireNonNull(updatedLesson, "updatedLesson");
        currentStepIndex = 0;
        levelTitleLabel.setText(updatedLesson.levelTitle());
        algorithmArea.setText(updatedLesson.algorithmName());
        overviewArea.setText(studyNotes.map(LessonStudyNotes::introduction).orElse(updatedLesson.overview()));
        String badgeText = "ด่าน " + Integer.parseInt(updatedLesson.levelId().substring(1))
            + " · " + updatedLesson.algorithmName();
        routeBadge.setText(badgeText);
        int badgeWidth = routeBadge.getFontMetrics(routeBadge.getFont()).stringWidth(badgeText) + 32;
        routeBadge.setPreferredSize(new Dimension(Math.max(224, badgeWidth), 42));
        takeawayArea.setText(studyNotes.map(note -> "จำไว้ · " + note.takeaway()).orElse(""));
        overviewArea.setCaretPosition(0);
        showCurrentStep();
    }

    private JPanel createHeader(Runnable backAction) {
        UiButton backButton = secondaryButton(routeLesson ? "←  กลับไปดูผล" : "กลับไปดูผล",
            "กลับไปดูผลภารกิจ");
        backButton.addActionListener(event -> backAction.run());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        if (routeLesson) {
            header.setPreferredSize(new Dimension(0, 60));
            backButton.setPreferredSize(new Dimension(188, 54));
            stepCounterLabel.setPreferredSize(new Dimension(148, 54));
            header.getAccessibleContext().setAccessibleName("บทเรียน");
        } else {
            header.add(levelTitleLabel, BorderLayout.CENTER);
        }
        header.add(stepCounterLabel, BorderLayout.EAST);
        return header;
    }

    private JScrollPane createLessonScroll() {
        JPanel card = new LessonCard();
        card.setOpaque(!routeLesson);
        card.setBackground(PAPER);
        card.setBorder(routeLesson ? BorderFactory.createEmptyBorder(13, 22, 12, 22)
            : BorderFactory.createEmptyBorder(20, 22, 20, 22));

        if (routeLesson) {
            addRouteContent(card);
        } else {
            addStandardContent(card);
        }

        JScrollPane scroll = new JScrollPane(card, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(routeLesson ? new PaperBorder(8) : BorderFactory.createLineBorder(NAVY, 3, true));
        scroll.setOpaque(!routeLesson);
        scroll.getViewport().setOpaque(!routeLesson);
        scroll.getViewport().setBackground(PAPER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getAccessibleContext().setAccessibleName("เนื้อหาบทเรียน");
        return scroll;
    }

    private void addRouteContent(JPanel card) {
        card.setLayout(new GridBagLayout());
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.weightx = 1;
        card.add(routeBadge, row);

        row.fill = GridBagConstraints.HORIZONTAL;
        row.insets = new Insets(9, 0, 0, 0);
        row.gridy++;
        card.add(overviewArea, row);
        row.gridy++;
        card.add(routeStepTitle, row);
        row.gridy++;
        card.add(explanationArea, row);
        row.gridy++;
        card.add(calculationArea, row);
        row.gridy++;
        card.add(comparisonArea, row);
        row.gridy++;
        card.add(takeawayArea, row);
    }

    private void addStandardContent(JPanel card) {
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
        if (!routeLesson) {
            footer.add(Box.createVerticalStrut(10));
        }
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

    private static JTextArea createRouteArea(String name, Color fill, Color stripe) {
        JTextArea area = createTextArea(name, Font.BOLD, 19, NAVY);
        area.setOpaque(true);
        area.setBackground(fill);
        area.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 6, 1, 1, stripe),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        return area;
    }

    private UiButton secondaryButton(String text, String accessibleName) {
        return routeLesson ? UiButton.outlinedSecondary(text, accessibleName, NAVY)
            : UiButton.secondary(text, accessibleName);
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
        routeStepTitle.setText(step.title());
        fitRouteTitle();
        explanationArea.setText(step.explanation());
        explanationArea.setCaretPosition(0);
        calculationArea.setText(step.calculation());
        calculationArea.setCaretPosition(0);
        comparisonArea.setText(step.comparison().map(item -> item.calculation()).orElse(""));
        comparisonArea.setCaretPosition(0);
        comparisonArea.setVisible(step.comparison().isPresent());
        lessonScroll.getViewport().setViewPosition(new Point());
        graphMapPanel.updateLessonDiagram(
            step.diagram().orElse(defaultGraph),
            step.highlightedNodeIds(),
            step.highlightedEdgeIds(),
            step.comparison().map(item -> item.edges()).orElse(Set.of())
        );
        previousButton.setEnabled(!firstStep);
        boolean lastStep = isLastStep();
        takeawayArea.setVisible(lastStep && studyNotes.isPresent());
        nextButton.setText(lastStep ? finishLabel : "ขั้นถัดไป");
        nextButton.getAccessibleContext().setAccessibleName(lastStep ? finishLabel : "แสดงขั้นตอนบทเรียนถัดไป");
        statusLabel.setText(lastStep ? "ขั้นสุดท้ายของบทเรียน" : "ใช้ปุ่มด้านล่างเพื่อดูแต่ละขั้น");
    }

    private boolean isLastStep() {
        return currentStepIndex == lesson.steps().size() - 1;
    }

    @Override
    public void doLayout() {
        super.doLayout();
        fitRouteTitle();
        fitStudyNotes();
    }

    private void fitRouteTitle() {
        if (!routeLesson || lessonScroll.getWidth() == 0) {
            return;
        }
        Font headline = UiFonts.create(Font.BOLD, 25);
        int fullWidth = routeStepTitle.getFontMetrics(headline).stringWidth(routeStepTitle.getText());
        int room = Math.max(1, lessonScroll.getWidth() - 80);
        int size = fullWidth <= room ? 25 : Math.max(16, 25 * room / fullWidth);
        if (routeStepTitle.getFont().getSize() != size) {
            routeStepTitle.setFont(UiFonts.create(Font.BOLD, size));
        }
    }

    private void fitStudyNotes() {
        if (studyNotes.isEmpty()) {
            return;
        }
        boolean compact = getHeight() < 590;
        resizeText(overviewArea, Font.PLAIN, compact ? 15 : 16);
        resizeText(explanationArea, Font.PLAIN, compact ? 16 : 17);
        resizeText(calculationArea, Font.BOLD, compact ? 17 : 19);
        resizeText(comparisonArea, Font.BOLD, compact ? 17 : 19);
        resizeText(takeawayArea, Font.BOLD, compact ? 16 : 19);
    }

    private static void resizeText(JTextArea area, int style, int size) {
        if (area.getFont().getSize() != size) {
            area.setFont(UiFonts.create(style, size));
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!routeLesson) {
            super.paintComponent(graphics);
            return;
        }
        Graphics2D canvas = (Graphics2D) graphics.create();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            canvas.drawImage(backdrop, 0, 0, getWidth(), getHeight(), null);
            double scale = Math.min(269.0 / wordmark.getWidth(), 78.0 / wordmark.getHeight());
            int width = (int) Math.round(wordmark.getWidth() * scale);
            int height = (int) Math.round(wordmark.getHeight() * scale);
            canvas.drawImage(wordmark, (getWidth() - width) / 2, 47 - height / 2, width, height, null);
        } finally {
            canvas.dispose();
        }
    }

    private static BufferedImage load(String path) {
        try (InputStream stream = LessonShellPanel.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) {
                throw new IOException("ไม่พบหรืออ่านภาพไม่ได้: " + path);
            }
            return image;
        } catch (IOException failure) {
            throw new IllegalStateException("โหลดภาพหน้าบทเรียนไม่สำเร็จ: " + path, failure);
        }
    }

    private static final class LessonBadge extends JLabel {
        @Serial
        private static final long serialVersionUID = 1L;

        private LessonBadge(String text, int fontSize) {
            super(text, SwingConstants.CENTER);
            setFont(UiFonts.create(Font.BOLD, fontSize));
            setForeground(NAVY);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintPaper(graphics, 0, 0, getWidth(), getHeight(), GraphMapPanel.LESSON_ALTERNATIVE);
            super.paintComponent(graphics);
        }
    }

    private static void paintPaper(Graphics graphics, int x, int y, int width, int height, Color outline) {
        Graphics2D canvas = (Graphics2D) graphics.create();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(PAPER);
            canvas.fillRoundRect(x + 2, y + 2, width - 4, height - 4, 30, 30);
            canvas.setColor(outline);
            canvas.setStroke(new BasicStroke(3.0f));
            canvas.drawRoundRect(x + 2, y + 2, width - 5, height - 5, 30, 30);
        } finally {
            canvas.dispose();
        }
    }

    private static final class PaperBorder extends AbstractBorder {
        @Serial
        private static final long serialVersionUID = 1L;
        private final int padding;

        private PaperBorder(int padding) {
            this.padding = padding;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(padding, padding, padding, padding);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            paintPaper(graphics, x, y, width, height, NAVY);
        }
    }

    private static final class LessonCard extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        private LessonCard() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredSize() {
            if (getLayout() instanceof BoxLayout layout) {
                layout.invalidateLayout(this);
            }
            return super.getPreferredSize();
        }

        @Override
        public void doLayout() {
            if (getLayout() instanceof BoxLayout layout) {
                layout.invalidateLayout(this);
            }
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
