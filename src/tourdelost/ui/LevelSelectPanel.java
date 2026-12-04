package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.Serial;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import tourdelost.game.Levels;

/** แผนที่เรียงตามลำดับด่านในแถวเดียว */
final class LevelSelectPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int LEVEL_COUNT = 15;
    private static final int VISIBLE_CARDS = 3;
    private static final int GAP = 22;
    private static final long SCROLL_DURATION_NANOS = 340_000_000L;

    private final JViewport viewport = new JViewport();
    private final MapRow row = new MapRow();
    private final UiButton previous = UiButton.secondary("‹", "แผนที่ก่อนหน้า");
    private final UiButton next = UiButton.secondary("›", "แผนที่ถัดไป");
    private final Timer scrollTimer = new Timer(16, event -> animateScroll());
    private int scrollStart;
    private int scrollTarget;
    private long scrollStartedAt;

    LevelSelectPanel(Consumer<String> levelSelectedAction, Runnable backAction) {
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(24, 30, 28, 30));
        add(createHeader(backAction), BorderLayout.NORTH);

        for (int number = 1; number <= LEVEL_COUNT; number++) {
            String id = String.format(Locale.ROOT, "L%02d", number);
            var level = Levels.find(id);
            var card = new MapCard(id, number, level.map(tourdelost.game.Level::country).orElse(""));
            card.setEnabled(level.isPresent());
            card.addActionListener(event -> levelSelectedAction.accept(id));
            card.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent event) {
                    Rectangle visible = viewport.getViewRect();
                    if (card.getX() < visible.x) {
                        scrollTo(card.getX());
                    } else if (card.getX() + card.getWidth() > visible.x + visible.width) {
                        scrollTo(card.getX() + card.getWidth() - visible.width);
                    }
                }
            });
            row.add(card);
        }
        viewport.setOpaque(false);
        viewport.setView(row);
        viewport.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        viewport.addChangeListener(event -> updateArrows());
        viewport.addMouseWheelListener(event -> {
            move(event.getWheelRotation());
            event.consume();
        });

        JPanel carousel = new JPanel(new BorderLayout(14, 0));
        carousel.setOpaque(false);
        carousel.add(arrowHolder(previous, -1), BorderLayout.WEST);
        carousel.add(viewport, BorderLayout.CENTER);
        carousel.add(arrowHolder(next, 1), BorderLayout.EAST);
        add(carousel, BorderLayout.CENTER);
        bindArrow("LEFT", -1);
        bindArrow("RIGHT", 1);
        updateArrows();
    }

    private static JPanel createHeader(Runnable backAction) {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        UiButton back = UiButton.secondary("ย้อนกลับ", "กลับหน้าเริ่มเกม");
        back.addActionListener(event -> backAction.run());

        JLabel title = new JLabel("Maps", SwingConstants.CENTER);
        title.setForeground(MapCard.INK);
        title.setFont(MapCard.DISPLAY_FONT.deriveFont(54f));
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(back.getPreferredSize());
        header.add(back, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);
        return header;
    }

    private JPanel arrowHolder(UiButton button, int direction) {
        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        holder.setBorder(BorderFactory.createEmptyBorder(0, 0, MapCard.CAPTION_HEIGHT, 0));
        button.setPreferredSize(new Dimension(48, 52));
        button.setFont(button.getFont().deriveFont(30f));
        button.addActionListener(event -> move(direction));
        holder.add(button);
        return holder;
    }

    private void bindArrow(String key, int direction) {
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                move(direction);
            }
        });
    }

    private int scrollLimit() {
        return Math.max(0, viewport.getViewSize().width - viewport.getExtentSize().width);
    }

    private void updateArrows() {
        int position = scrollTimer.isRunning() ? scrollTarget : viewport.getViewPosition().x;
        previous.setEnabled(position > 0);
        next.setEnabled(position < scrollLimit());
    }

    private void move(int steps) {
        int base = scrollTimer.isRunning() ? scrollTarget : viewport.getViewPosition().x;
        scrollTo(base + steps * row.stride());
    }

    private void scrollTo(int x) {
        int target = Math.clamp(x, 0, scrollLimit());
        if (scrollTimer.isRunning() && target == scrollTarget) {
            return;
        }
        scrollStart = viewport.getViewPosition().x;
        scrollTarget = target;
        if (scrollStart == target) {
            scrollTimer.stop();
            updateArrows();
            return;
        }
        scrollStartedAt = System.nanoTime();
        scrollTimer.restart();
        updateArrows();
    }

    private void animateScroll() {
        double progress = Math.min(1.0, (double) (System.nanoTime() - scrollStartedAt) / SCROLL_DURATION_NANOS);
        double remaining = progress - 1.0;
        double eased = 1.0 + 2.35 * remaining * remaining * remaining + 1.35 * remaining * remaining;
        int limit = scrollLimit();
        int target = Math.min(scrollTarget, limit);
        int distance = target - scrollStart;
        double offset = Math.clamp(distance * (eased - 1.0),
            Math.min(-distance, -16), Math.max(-distance, 16));
        int position = target + (int) Math.round(offset);
        viewport.setViewPosition(new Point(Math.clamp(position, 0, limit), 0));
        if (progress >= 1.0) {
            scrollTimer.stop();
            updateArrows();
        }
    }

    @Override
    public void removeNotify() {
        scrollTimer.stop();
        super.removeNotify();
    }

    private static final class MapRow extends JPanel implements Scrollable {
        @Serial
        private static final long serialVersionUID = 1L;

        private MapRow() {
            super(new GridLayout(1, 0, GAP, 0));
            setOpaque(false);
        }

        private int stride() {
            int width = getParent() instanceof JViewport view ? view.getWidth() : 0;
            return width > 0 ? (width + GAP) / VISIBLE_CARDS : 300;
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(stride() * getComponentCount() - GAP, 350);
        }

        @Override public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(VISIBLE_CARDS * stride() - GAP, 350);
        }

        @Override public int getScrollableUnitIncrement(Rectangle value, int orientation, int direction) {
            return stride();
        }

        @Override public int getScrollableBlockIncrement(Rectangle value, int orientation, int direction) {
            return VISIBLE_CARDS * stride();
        }

        @Override public boolean getScrollableTracksViewportWidth() { return false; }
        @Override public boolean getScrollableTracksViewportHeight() { return true; }
    }
}
