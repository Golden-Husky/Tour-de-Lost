package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Serial;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.Timer;

final class MapCard extends GameButton {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final String FONT_PATH = "/fonts/lilita-one/LilitaOne-Regular.ttf";
    static final Font DISPLAY_FONT = loadDisplayFont();
    static final Color INK = new Color(13, 35, 53);
    private static final Color CREAM = new Color(255, 246, 224);
    private static final Color GOLD = new Color(255, 211, 88);
    private static final Color COMPLETE_GREEN = new Color(27, 112, 83);
    private static final Color PENDING_BADGE = new Color(13, 35, 53, 220);
    static final int CAPTION_HEIGHT = 54;
    private static final Color CLEAR_INK = new Color(13, 35, 53, 0);
    private static final Color LABEL_SHADE = new Color(13, 35, 53, 94);
    private static final Color EDGE_SHADE = new Color(0, 0, 0, 145);

    private final transient BufferedImage artwork;
    private transient BufferedImage artworkLayer;
    private final String levelLabel;
    private final Timer popTimer = new Timer(16, event -> animatePop());
    private boolean popped;
    private boolean completed;
    private double popAmount;
    private double popStart;
    private long popStartedAt;

    MapCard(String id, int number, String country) {
        super(country);
        levelLabel = "Level " + number;
        artwork = country.isEmpty() ? null : loadArt(id);
        getAccessibleContext().setAccessibleName("เลือกด่าน " + id);
        setCompleted(false);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getModel().addChangeListener(event -> updatePop());
    }

    void setCompleted(boolean completed) {
        this.completed = completed;
        String status = completed ? "ผ่านแล้ว" : "ยังไม่ผ่าน";
        setToolTipText(status);
        getAccessibleContext().setAccessibleDescription(getText() + ", " + levelLabel + ", " + status);
        repaint();
    }

    private Rectangle artworkBounds() {
        int popPadding = 8 + (int) Math.ceil(getWidth() * .076);
        int size = Math.max(0, Math.min(getWidth() - popPadding, getHeight() - CAPTION_HEIGHT - 44));
        return new Rectangle((getWidth() - size) / 2,
            (getHeight() - size - CAPTION_HEIGHT) / 2, size, size);
    }

    @Override
    protected void processFocusEvent(FocusEvent event) {
        super.processFocusEvent(event);
        updatePop();
    }

    private void updatePop() {
        boolean next = isEnabled() && (isFocusOwner() || getModel().isRollover());
        if (next != popped) {
            popped = next;
            popStart = popAmount;
            popStartedAt = System.nanoTime();
            popTimer.restart();
        }
    }

    private void animatePop() {
        double duration = popped ? 240_000_000.0 : 160_000_000.0;
        double progress = Math.min(1.0, (System.nanoTime() - popStartedAt) / duration);
        double remaining = progress - 1.0;
        double eased = popped ? 1.0 + 3.2 * remaining * remaining * remaining
            + 2.2 * remaining * remaining : 1.0 + remaining * remaining * remaining;
        popAmount = Math.max(0.0, popStart + ((popped ? 1.0 : 0.0) - popStart) * eased);
        repaint();
        if (progress >= 1.0) {
            popTimer.stop();
        }
    }

    @Override
    public void removeNotify() {
        popTimer.stop();
        popped = false;
        popAmount = 0;
        super.removeNotify();
    }

    @Override
    public boolean contains(int x, int y) {
        Rectangle bounds = artworkBounds();
        bounds.height += CAPTION_HEIGHT;
        return bounds.contains(x, y);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Rectangle bounds = artworkBounds();
        int size = bounds.width;
        if (size == 0) {
            return;
        }
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int pixelSize = Math.max(1, (int) Math.ceil(size * Math.max(
                copy.getTransform().getScaleX(), copy.getTransform().getScaleY())));
            if (artworkLayer == null || artworkLayer.getWidth() != pixelSize) {
                artworkLayer = renderArtwork(pixelSize);
            }
            double scale = 1.0 + (.065 * popAmount);
            double grow = size * (scale - 1.0) * .5;
            int pressOffset = getModel().isPressed() ? 3 : 0;
            copy.translate(bounds.x - grow, bounds.y - grow - 13.0 * popAmount + pressOffset);
            copy.scale(scale, scale);
            paintArtwork(copy, size, popped);
            paintCompletion(copy, size);
            if (!getText().isEmpty()) {
                drawLabel(copy, getText(), size * .5f, size * .51f,
                    size * .165f, size * .88f, 3.6f);
            }
            drawLabel(copy, levelLabel, size * .5f, size + 28f,
                Math.clamp(size * .105f, 23f, 34f), size, 3.2f);
        } finally {
            copy.dispose();
        }
    }

    private void paintCompletion(Graphics2D graphics, int size) {
        double diameter = Math.min(42.0, size * .15);
        double inset = size * .047;
        double x = size - inset - diameter;
        double y = inset;
        var badge = new Ellipse2D.Double(x, y, diameter, diameter);
        graphics.setColor(completed ? COMPLETE_GREEN : PENDING_BADGE);
        graphics.fill(badge);
        graphics.setColor(CREAM);
        graphics.setStroke(new BasicStroke(2f));
        graphics.draw(badge);
        if (completed) {
            var check = new Path2D.Double();
            check.moveTo(x + diameter * .27, y + diameter * .51);
            check.lineTo(x + diameter * .43, y + diameter * .67);
            check.lineTo(x + diameter * .74, y + diameter * .33);
            graphics.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            graphics.draw(check);
        }
    }

    private void paintArtwork(Graphics2D graphics, int size, boolean highlighted) {
        var frame = new RoundRectangle2D.Double(0, 0, size, size, 24, 24);
        graphics.setColor(new Color(13, 35, 53, 160));
        graphics.fill(new RoundRectangle2D.Double(0, 6, size, size, 24, 24));
        Graphics2D image = (Graphics2D) graphics.create();
        try {
            image.clip(frame);
            image.drawImage(artworkLayer, 0, 0, size, size, null);
        } finally {
            image.dispose();
        }
        graphics.setColor(INK);
        graphics.setStroke(new BasicStroke(7f));
        graphics.draw(frame);
        graphics.setColor(highlighted ? GOLD : CREAM);
        graphics.setStroke(new BasicStroke(highlighted ? 4f : 2.5f));
        graphics.draw(frame);
    }

    private BufferedImage renderArtwork(int size) {
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D image = result.createGraphics();
        try {
            image.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            image.setColor(INK);
            image.fillRect(0, 0, size, size);
            if (artwork != null) {
                int edge = Math.min(artwork.getWidth(), artwork.getHeight());
                int x = (artwork.getWidth() - edge) / 2;
                int y = (artwork.getHeight() - edge) / 2;
                image.drawImage(artwork, 0, 0, size, size, x, y, x + edge, y + edge, null);
            }
            image.setPaint(new LinearGradientPaint(0, 0, 0, size,
                new float[] {0f, .24f, .51f, .78f, 1f},
                new Color[] {CLEAR_INK, CLEAR_INK, LABEL_SHADE, CLEAR_INK, CLEAR_INK}));
            image.fillRect(0, 0, size, size);
            image.setPaint(new RadialGradientPaint(size * .5f, size * .5f, size * .71f,
                new float[] {0f, .38f, .70f, 1f},
                new Color[] {new Color(0, 0, 0, 0), new Color(0, 0, 0, 0),
                    new Color(0, 0, 0, 76), EDGE_SHADE}));
            image.fillRect(0, 0, size, size);
        } finally {
            image.dispose();
        }
        return result;
    }

    private static void drawLabel(Graphics2D graphics, String text, float centerX, float centerY,
        float fontSize, float maxWidth, float stroke) {
        var context = graphics.getFontRenderContext();
        var layout = new TextLayout(text, DISPLAY_FONT.deriveFont(fontSize), context);
        if (layout.getBounds().getWidth() > maxWidth) {
            float fittedSize = (float) (fontSize * maxWidth / layout.getBounds().getWidth());
            layout = new TextLayout(text, DISPLAY_FONT.deriveFont(fittedSize), context);
        }
        var ink = layout.getBounds();
        var outline = layout.getOutline(AffineTransform.getTranslateInstance(
            centerX - ink.getCenterX(), centerY - ink.getCenterY()));
        graphics.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.setColor(INK);
        graphics.draw(outline);
        graphics.setColor(CREAM);
        graphics.fill(outline);
    }

    private static Font loadDisplayFont() {
        try (var stream = MapCard.class.getResourceAsStream(FONT_PATH)) {
            if (stream == null) {
                throw new IOException("Missing font: " + FONT_PATH);
            }
            return Font.createFont(Font.TRUETYPE_FONT, stream);
        } catch (IOException | FontFormatException failure) {
            throw new IllegalStateException("Cannot load Maps display font", failure);
        }
    }

    private static BufferedImage loadArt(String id) {
        String path = "/images/maps/" + id.toLowerCase(Locale.ROOT) + ".jpg";
        try (var stream = MapCard.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) {
                throw new IOException("Missing or unreadable image: " + path);
            }
            return image;
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot load the map card for " + id, failure);
        }
    }
}
