package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.Serial;
import java.util.Objects;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import tourdelost.world.Graph;

/** โครงหน้าบทเรียนที่แสดงขั้นตอนจากระบบภายนอกโดยไม่คำนวณคำตอบเอง */
final class LessonShellPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color GREEN = new Color(28, 102, 78);

    private final transient IntConsumer stepChangedAction;
    private final JLabel levelTitleLabel;
    private final JLabel algorithmLabel;
    private final JLabel stepCounterLabel;
    private final JLabel stepTitleLabel;
    private final JLabel statusLabel;
    private final JTextArea overviewArea;
    private final JTextArea explanationArea;
    private final JTextArea calculationArea;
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
        Runnable backAction
    ) {
        super(theme);
        defaultGraph = Objects.requireNonNull(graph, "graph");
        lesson = Objects.requireNonNull(initialLesson, "initialLesson");
        this.stepChangedAction = Objects.requireNonNull(
            stepChangedAction,
            "stepChangedAction"
        );
        Objects.requireNonNull(backAction, "backAction");

        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));

        levelTitleLabel = createLabel("บทเรียน", Font.BOLD, 32, SwingConstants.CENTER);
        stepCounterLabel = createCounterLabel();
        add(createHeader(backAction), BorderLayout.NORTH);

        graphMapPanel = GraphMapPanel.createLessonMap(graph);
        graphMapPanel.useTheme(theme);
        algorithmLabel = createAlgorithmLabel();
        overviewArea = createTextArea(Font.PLAIN, 16, 3);
        stepTitleLabel = createLabel("ขั้นตอน", Font.BOLD, 21, SwingConstants.LEFT);
        explanationArea = createTextArea(Font.PLAIN, 17, 5);
        calculationArea = createCalculationArea();

        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setOpaque(false);
        content.add(graphMapPanel);
        content.add(createLessonCard());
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
        algorithmLabel.setText(updatedLesson.algorithmName());
        overviewArea.setText(updatedLesson.overview());
        overviewArea.setCaretPosition(0);
        statusLabel.setText(updatedLesson.statusMessage());
        showCurrentStep();
    }

    private JPanel createHeader(Runnable backAction) {
        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าเล่นเกม");
        backButton.addActionListener(event -> backAction.run());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        header.add(levelTitleLabel, BorderLayout.CENTER);
        header.add(stepCounterLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel createLessonCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(255, 250, 237, 238));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(NAVY, 3, true),
            BorderFactory.createEmptyBorder(20, 22, 20, 22)
        ));

        JLabel algorithmHeading = createLabel(
            "อัลกอริทึมที่เกี่ยวข้อง",
            Font.BOLD,
            16,
            SwingConstants.LEFT
        );
        alignLeft(algorithmHeading);
        alignLeft(algorithmLabel);
        alignLeft(overviewArea);
        alignLeft(stepTitleLabel);
        alignLeft(explanationArea);
        alignLeft(calculationArea);

        card.add(algorithmHeading);
        card.add(Box.createVerticalStrut(6));
        card.add(algorithmLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(overviewArea);
        card.add(Box.createVerticalStrut(16));
        card.add(stepTitleLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(explanationArea);
        card.add(Box.createVerticalStrut(12));
        card.add(calculationArea);
        return card;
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

    private static JLabel createAlgorithmLabel() {
        JLabel label = createLabel("-", Font.BOLD, 28, SwingConstants.LEFT);
        label.setForeground(GREEN);
        return label;
    }

    private static JTextArea createTextArea(int style, int size, int rows) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setForeground(new Color(49, 61, 70));
        area.setFont(UiFonts.create(style, size));
        area.setRows(rows);
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, rows * 30));
        return area;
    }

    private static JTextArea createCalculationArea() {
        JTextArea area = createTextArea(Font.BOLD, 16, 2);
        area.setOpaque(true);
        area.setBackground(new Color(228, 244, 235));
        area.setForeground(GREEN);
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
        if (currentStepIndex >= lesson.steps().size() - 1) {
            return;
        }
        currentStepIndex++;
        showCurrentStep();
        stepChangedAction.accept(currentStepIndex);
    }

    private void restartLesson() {
        currentStepIndex = 0;
        showCurrentStep();
        statusLabel.setText("เริ่มการสาธิตใหม่จากขั้นแรกแล้ว");
        stepChangedAction.accept(currentStepIndex);
    }

    private void showCurrentStep() {
        LessonViewState.LessonStep step = lesson.steps().get(currentStepIndex);
        int displayNumber = currentStepIndex + 1;
        stepCounterLabel.setText(
            "ขั้น " + displayNumber + " / " + lesson.steps().size()
        );
        stepTitleLabel.setText(displayNumber + ". " + step.title());
        explanationArea.setText(step.explanation());
        explanationArea.setCaretPosition(0);
        calculationArea.setText(step.calculation());
        calculationArea.setCaretPosition(0);
        graphMapPanel.updateLessonDiagram(
            step.diagram().orElse(defaultGraph),
            step.highlightedNodeIds(),
            step.highlightedEdgeIds()
        );
        previousButton.setEnabled(currentStepIndex > 0);
        nextButton.setEnabled(currentStepIndex < lesson.steps().size() - 1);
        statusLabel.setText(lesson.statusMessage());
    }
}
