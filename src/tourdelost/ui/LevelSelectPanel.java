package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.io.Serial;
import java.util.Objects;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;

/** หน้าเลือกด่านแบบข้อมูลจำลองที่ไม่ผูกกับรายละเอียดด่านจริง */
final class LevelSelectPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int PLACEHOLDER_LEVEL_COUNT = 15;

    LevelSelectPanel(IntConsumer levelSelectedAction, Runnable backAction) {
        Objects.requireNonNull(levelSelectedAction, "levelSelectedAction");
        Objects.requireNonNull(backAction, "backAction");
        setLayout(new BorderLayout(24, 24));
        setBorder(BorderFactory.createEmptyBorder(28, 40, 32, 40));

        add(createHeader(backAction), BorderLayout.NORTH);
        add(createLevelGrid(levelSelectedAction), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
    }

    private static JPanel createHeader(Runnable backAction) {
        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setOpaque(false);

        UiButton backButton = UiButton.secondary("ย้อนกลับ", "กลับหน้าเริ่มเกม");
        backButton.addActionListener(event -> backAction.run());

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("เลือกด่าน", SwingConstants.CENTER);
        title.setForeground(new Color(11, 40, 67));
        title.setFont(UiFonts.create(java.awt.Font.BOLD, 42));
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel(
            "โครงหน้าจอพร้อมรับข้อมูลด่านฉบับใหม่",
            SwingConstants.CENTER
        );
        subtitle.setForeground(new Color(64, 60, 77));
        subtitle.setFont(UiFonts.create(java.awt.Font.BOLD, 17));
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(6));
        titles.add(subtitle);

        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(backButton.getPreferredSize());

        header.add(backButton, BorderLayout.WEST);
        header.add(titles, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);
        return header;
    }

    private static JScrollPane createLevelGrid(IntConsumer levelSelectedAction) {
        JPanel grid = new JPanel(new GridLayout(0, 5, 18, 18));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        for (int levelNumber = 1; levelNumber <= PLACEHOLDER_LEVEL_COUNT; levelNumber++) {
            int selectedLevel = levelNumber;
            String displayText = String.format(
                "<html><center>ด่าน %02d<br><span style='font-size:12px'>รอข้อมูลด่าน</span></center></html>",
                levelNumber
            );
            String accessibleName = String.format("เลือกด่าน %02d", levelNumber);
            UiButton levelButton = UiButton.secondary(displayText, accessibleName);
            levelButton.addActionListener(event -> levelSelectedAction.accept(selectedLevel));
            grid.add(levelButton);
        }

        JScrollPane scrollPane = new JScrollPane(grid);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(11, 40, 67, 170), 3, true),
            BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        return scrollPane;
    }

    private static JLabel createFooter() {
        JLabel footer = new JLabel(
            "ยังไม่กำหนดประเทศ ภารกิจ สถานะล็อก หรือกติกาของด่าน",
            SwingConstants.CENTER
        );
        footer.setForeground(Color.WHITE);
        footer.setFont(UiFonts.create(java.awt.Font.BOLD, 16));
        return footer;
    }
}
