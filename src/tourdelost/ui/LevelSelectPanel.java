package tourdelost.ui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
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
    private final Map<String, MapCard> cards = new HashMap<>();
    private final transient BufferedImage backdrop = loadImage("level-select-backdrop.png");
    private final transient BufferedImage wordmark = loadImage("maps-wordmark.png");
    private transient BufferedImage scenery;
    private final UiButton back = UiButton.outlinedSecondary("←  ย้อนกลับ", "กลับหน้าเริ่มเกม", MapCard.INK);
    private final UiButton previous = UiButton.outlinedSecondary("‹", "แผนที่ก่อนหน้า", MapCard.INK);
    private final UiButton next = UiButton.outlinedSecondary("›", "แผนที่ถัดไป", MapCard.INK);
    private final Timer scrollTimer = new Timer(16, event -> animateScroll());
    private int scrollStart;
    private int scrollTarget;
    private long scrollStartedAt;

    LevelSelectPanel(Consumer<String> levelSelectedAction, Runnable backAction) {
        setLayout(null);
        getAccessibleContext().setAccessibleName("Maps");
        back.addActionListener(event -> backAction.run());
        add(back);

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
            cards.put(id, card);
        }
        viewport.setOpaque(false);
        viewport.setView(row);
        viewport.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        viewport.addChangeListener(event -> updateArrows());
        viewport.addMouseWheelListener(event -> {
            move(event.getWheelRotation());
            event.consume();
        });

        previous.setFont(previous.getFont().deriveFont(34f));
        next.setFont(next.getFont().deriveFont(34f));
        previous.addActionListener(event -> move(-VISIBLE_CARDS));
        next.addActionListener(event -> move(VISIBLE_CARDS));
        add(previous);
        add(next);
        add(viewport);
        bindArrow("LEFT", -1);
        bindArrow("RIGHT", 1);
        updateArrows();
    }

    void updateCompletion(Predicate<String> isComplete) {
        cards.forEach((id, card) -> card.setCompleted(isComplete.test(id)));
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        int margin = Math.max(12, (int) Math.round(width * .023));
        back.setBounds(margin, (int) Math.round(height * .034),
            Math.max(108, (int) Math.round(width * .125)), Math.max(40, (int) Math.round(height * .092)));

        int inset = (int) Math.round(width * .071);
        int viewWidth = (width - 2 * inset + GAP) / VISIBLE_CARDS * VISIBLE_CARDS - GAP;
        int viewHeight = (int) Math.round(height * .70);
        int artworkCenter = (int) Math.round(height * .516);
        viewport.setBounds((width - viewWidth) / 2, artworkCenter - (viewHeight - MapCard.CAPTION_HEIGHT) / 2,
            viewWidth, viewHeight);

        int arrowWidth = Math.max(37, (int) Math.round(width * .041));
        int arrowHeight = Math.max(40, (int) Math.round(height * .078));
        int arrowY = artworkCenter - arrowHeight / 2 + 2;
        previous.setBounds(margin, arrowY, arrowWidth, arrowHeight);
        next.setBounds(width - margin - arrowWidth, arrowY, arrowWidth, arrowHeight);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        Graphics2D canvas = (Graphics2D) graphics;
        int pixelWidth = Math.max(1, (int) Math.ceil(width * canvas.getTransform().getScaleX()));
        int pixelHeight = Math.max(1, (int) Math.ceil(height * canvas.getTransform().getScaleY()));
        if (scenery == null || scenery.getWidth() != pixelWidth || scenery.getHeight() != pixelHeight) {
            scenery = renderScenery(pixelWidth, pixelHeight);
        }
        canvas.drawImage(scenery, 0, 0, width, height, null);
    }

    private BufferedImage renderScenery(int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D copy = result.createGraphics();
        try {
            copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            copy.drawImage(backdrop, 0, 0, width, height, null);
            double scale = Math.min(width * .212 / wordmark.getWidth(), height * .156 / wordmark.getHeight());
            int logoWidth = (int) Math.round(wordmark.getWidth() * scale);
            int logoHeight = (int) Math.round(wordmark.getHeight() * scale);
            copy.drawImage(wordmark, (width - logoWidth) / 2, (int) (height * .014),
                logoWidth, logoHeight, null);
        } finally {
            copy.dispose();
        }
        return result;
    }

    private static BufferedImage loadImage(String name) {
        String path = "/images/maps/" + name;
        try (InputStream stream = LevelSelectPanel.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) {
                throw new IOException("ไม่พบหรืออ่านภาพไม่ได้: " + path);
            }
            return image;
        } catch (IOException failure) {
            throw new IllegalStateException("โหลดภาพหน้าเลือกด่านไม่สำเร็จ: " + path, failure);
        }
    }

    private void bindArrow(String key, int direction) {
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                move(direction * VISIBLE_CARDS);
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
        int position = Math.clamp(target + (int) Math.round(offset), 0, limit);
        if (position != viewport.getViewPosition().x) {
            viewport.setViewPosition(new Point(position, 0));
        }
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
