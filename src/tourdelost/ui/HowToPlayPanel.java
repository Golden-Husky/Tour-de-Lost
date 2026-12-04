package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

/** คู่มือกติกากลางที่ใช้ได้กับทุกด่านโดยไม่เก็บกติกาเฉพาะด่าน */
final class HowToPlayPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color CREAM = new Color(255, 250, 237);
    private static final Color GREEN = new Color(28, 102, 78);
    private static final Color PINK = new Color(230, 91, 128);

    private final JScrollPane guideScroll;

    HowToPlayPanel(Runnable backAction) {
        Objects.requireNonNull(backAction, "backAction");
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        add(createHeader(backAction), BorderLayout.NORTH);
        guideScroll = createGuideScrollPane();
        add(guideScroll, BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
    }

    void scrollToTop() {
        guideScroll.getViewport().setViewPosition(new Point());
    }

    private static JPanel createHeader(Runnable backAction) {
        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าเริ่มเกม");
        backButton.addActionListener(event -> backAction.run());

        JLabel titleLabel = new JLabel("วิธีเล่น", SwingConstants.CENTER);
        titleLabel.setForeground(NAVY);
        titleLabel.setFont(UiFonts.create(Font.BOLD, 38));

        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(backButton.getPreferredSize());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        header.add(titleLabel, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);
        return header;
    }

    private static JScrollPane createGuideScrollPane() {
        JPanel content = new GuideContentPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(new Color(255, 250, 237, 242));
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));

        JTextArea introduction = createTextArea(
            "วางแผนเส้นทาง ทำภารกิจ และดูแลทรัพยากรของเมืองให้สำเร็จ "
                + "ผู้เล่นเป็นคนตัดสินใจเอง เกมจะไม่เฉลยอัลกอริทึมก่อนผ่านด่าน",
            Font.PLAIN,
            18,
            2
        );
        introduction.setForeground(new Color(49, 61, 70));
        introduction.setAlignmentX(LEFT_ALIGNMENT);
        content.add(introduction);
        content.add(Box.createVerticalStrut(18));
        content.add(createSectionTitle("เล่นหนึ่งด่านตามลำดับนี้"));
        content.add(Box.createVerticalStrut(10));
        content.add(createFlowPanel());
        content.add(Box.createVerticalStrut(24));
        content.add(createSectionTitle("กติกาที่ควรรู้"));
        content.add(Box.createVerticalStrut(10));
        content.add(createInstructionGrid());

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(BorderFactory.createLineBorder(NAVY, 3, true));
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        return scrollPane;
    }

    private static JPanel createFlowPanel() {
        JPanel flow = new JPanel(new GridLayout(1, 5, 10, 0));
        flow.setOpaque(false);
        flow.setAlignmentX(LEFT_ALIGNMENT);
        flow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));
        flow.add(createFlowStep("1", "อ่านโจทย์"));
        flow.add(createFlowStep("2", "ดูแผนที่"));
        flow.add(createFlowStep("3", "เดินและทำกิจกรรม"));
        flow.add(createFlowStep("4", "ผ่านภารกิจ"));
        flow.add(createFlowStep("5", "เรียนรู้อัลกอริทึม"));
        return flow;
    }

    private static JPanel createFlowStep(String number, String label) {
        JLabel numberLabel = new JLabel(number, SwingConstants.CENTER);
        numberLabel.setOpaque(true);
        numberLabel.setBackground(new Color(255, 207, 52));
        numberLabel.setForeground(NAVY);
        numberLabel.setFont(UiFonts.create(Font.BOLD, 20));
        numberLabel.setPreferredSize(new Dimension(44, 44));
        numberLabel.setBorder(BorderFactory.createLineBorder(NAVY, 2, true));

        JTextArea labelArea = createTextArea(label, Font.BOLD, 15, 2);
        labelArea.setForeground(NAVY);

        JPanel step = new JPanel(new BorderLayout(8, 0));
        step.setOpaque(true);
        step.setBackground(CREAM);
        step.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(219, 205, 179), 1, true),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        step.add(numberLabel, BorderLayout.WEST);
        step.add(labelArea, BorderLayout.CENTER);
        return step;
    }

    private static JPanel createInstructionGrid() {
        JPanel grid = new JPanel(new GridLayout(0, 2, 14, 14));
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        grid.add(createInstructionCard(
            "1",
            "อ่านโจทย์ก่อนเริ่ม",
            "ดูเป้าหมาย แผนที่ และทรัพยากรได้ก่อนออกคำสั่ง "
                + "การเปิดดูข้อมูลที่แสดงอยู่ไม่ทำให้เสียทรัพยากร",
            "บางด่านอาจซ่อนข้อมูลจนกว่าจะสำรวจถึงเงื่อนไขที่กำหนด"
        ));
        grid.add(createInstructionCard(
            "2",
            "อ่านโหนดและเส้นเชื่อม",
            "โหนดคือสถานที่ ส่วนเส้นคือทางเชื่อม ตัวเลขบนเส้นคือต้นทุนของเส้น "
                + "ไม่ใช่จำนวนช่องที่วาดบนแผนที่",
            "เดินตามเส้นถนน ลูกศรบนท่อหรือเงื่อนไขงานใช้กับภารกิจของด่าน"
        ));
        grid.add(createInstructionCard(
            "3",
            "สั่งเดินทีละจุด",
            "คลิกโหนดที่เชื่อมโดยตรงกับตำแหน่งปัจจุบัน แล้วรอให้ตัวละครเดินจบ "
                + "ก่อนส่งคำสั่งถัดไป",
            "การเดินย้อนกลับยังเสียทรัพยากรตามต้นทุนของด่าน"
        ));
        grid.add(createInstructionCard(
            "4",
            "ทำกิจกรรมให้ถูกตำแหน่ง",
            "กิจกรรมที่โหนดต้องยืนอยู่ที่โหนดนั้น ส่วนงานบนเส้นต้องยืนที่ปลายเส้น "
                + "ตามเงื่อนไขของด่าน",
            "ปุ่มกิจกรรมจะเปิดใช้เมื่อสถานะและตำแหน่งตรงตามข้อกำหนด"
        ));
        grid.add(createInstructionCard(
            "5",
            "ดูแลทรัพยากรและเริ่มใหม่",
            "หากทรัพยากรไม่พอ เกมจะปฏิเสธคำสั่งโดยไม่หักค่าใช้จ่ายซ้ำ "
                + "ปุ่มเริ่มใหม่จะคืนตำแหน่งและสถานะทั้งหมด",
            "เริ่มใหม่ได้โดยไม่มีโทษสะสมจากรอบก่อน"
        ));
        grid.add(createInstructionCard(
            "6",
            "ผ่านด่านแล้วค่อยเปิดบทเรียน",
            "เมื่อทำภารกิจสำเร็จ เกมจะแสดงชื่อ หลักการ และขั้นสาธิตของอัลกอริทึม "
                + "ที่เกี่ยวข้องกับโจทย์",
            "หนึ่งด่านอาจมีคำตอบที่ถูกต้องได้หลายแบบ"
        ));
        return grid;
    }

    private static JPanel createInstructionCard(
        String number,
        String title,
        String body,
        String reminder
    ) {
        JLabel numberLabel = new JLabel(number, SwingConstants.CENTER);
        numberLabel.setOpaque(true);
        numberLabel.setBackground(PINK);
        numberLabel.setForeground(Color.WHITE);
        numberLabel.setFont(UiFonts.create(Font.BOLD, 19));
        numberLabel.setPreferredSize(new Dimension(40, 40));
        numberLabel.setBorder(BorderFactory.createLineBorder(NAVY, 2, true));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(NAVY);
        titleLabel.setFont(UiFonts.create(Font.BOLD, 19));

        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setOpaque(false);
        heading.add(numberLabel, BorderLayout.WEST);
        heading.add(titleLabel, BorderLayout.CENTER);

        JTextArea bodyArea = createTextArea(body, Font.PLAIN, 16, 3);
        bodyArea.setForeground(new Color(49, 61, 70));

        JTextArea reminderArea = createTextArea("จำไว้: " + reminder, Font.BOLD, 14, 2);
        reminderArea.setOpaque(true);
        reminderArea.setBackground(new Color(228, 244, 235));
        reminderArea.setForeground(GREEN);
        reminderArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CREAM);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(11, 40, 67, 125), 2, true),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        bodyArea.setAlignmentX(LEFT_ALIGNMENT);
        reminderArea.setAlignmentX(LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(10));
        card.add(bodyArea);
        card.add(Box.createVerticalStrut(8));
        card.add(reminderArea);
        return card;
    }

    private static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(NAVY);
        label.setFont(UiFonts.create(Font.BOLD, 23));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private static JTextArea createTextArea(String text, int style, int size, int rows) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setCaretPosition(0);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiFonts.create(style, size));
        area.setRows(rows);
        area.setBorder(null);
        return area;
    }

    private static JLabel createFooter() {
        JLabel footer = new JLabel(
            "กติกาและทรัพยากรเฉพาะด่านจะแสดงใน Gameplay HUD",
            SwingConstants.CENTER
        );
        footer.setOpaque(true);
        footer.setBackground(new Color(11, 40, 67, 225));
        footer.setForeground(Color.WHITE);
        footer.setFont(UiFonts.create(Font.BOLD, 15));
        footer.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        return footer;
    }

    private static final class GuideContentPanel extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(1100, 520);
        }

        @Override
        public int getScrollableUnitIncrement(
            Rectangle visibleRectangle,
            int orientation,
            int direction
        ) {
            Objects.requireNonNull(visibleRectangle, "visibleRectangle");
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(
            Rectangle visibleRectangle,
            int orientation,
            int direction
        ) {
            Objects.requireNonNull(visibleRectangle, "visibleRectangle");
            return Math.max(18, visibleRectangle.height - 36);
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
}
