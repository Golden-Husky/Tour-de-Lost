package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import tourdelost.game.Levels;

/** หน้าเลือกด่าน */
final class LevelSelectPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int LEVEL_COUNT = 15;

    LevelSelectPanel(Consumer<String> levelSelectedAction, Runnable backAction) {
        Objects.requireNonNull(levelSelectedAction, "levelSelectedAction");
        Objects.requireNonNull(backAction, "backAction");
        setLayout(new BorderLayout(24, 24));
        setBorder(BorderFactory.createEmptyBorder(28, 40, 32, 40));

        add(createHeader(backAction), BorderLayout.NORTH);
        add(createLevelGrid(levelSelectedAction), BorderLayout.CENTER);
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
        titles.add(title);

        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(backButton.getPreferredSize());

        header.add(backButton, BorderLayout.WEST);
        header.add(titles, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);
        return header;
    }

    private static JScrollPane createLevelGrid(Consumer<String> levelSelectedAction) {
        JPanel grid = new LevelGridPanel();
        grid.setLayout(new GridLayout(0, 5, 18, 18));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        for (int levelNumber = 1; levelNumber <= LEVEL_COUNT; levelNumber++) {
            String id = String.format(java.util.Locale.ROOT, "L%02d", levelNumber);
            var level = Levels.find(id);
            String country = level.map(tourdelost.game.Level::country).orElse("รอสเปก");
            String text = id + "\n" + country;
            UiButton levelButton = UiButton.secondary(text, "เลือกด่าน " + id);
            levelButton.setEnabled(level.isPresent());
            levelButton.addActionListener(event -> levelSelectedAction.accept(id));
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

    private static final class LevelGridPanel extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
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
            return true;
        }
    }

}
