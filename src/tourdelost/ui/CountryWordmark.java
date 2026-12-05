package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.io.Serial;
import java.util.Locale;
import javax.swing.JLabel;

/** The gameplay sticker uses the MAPS lettering and each map's palette and landmarks. */
final class CountryWordmark extends JLabel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color OUTLINE = MapCard.INK;
    private static final Color PAPER = new Color(0xfffbeb);
    private static final int ART_HEIGHT = 100;

    private final transient Shape letters;
    private final transient Shape sticker;
    private final transient Shape route;
    private final transient CityTheme theme;
    private final double pinX;
    private final double artWidth;

    CountryWordmark(String country, CityTheme theme) {
        super(country);
        this.theme = theme;
        setOpaque(false);

        var font = MapCard.DISPLAY_FONT.deriveFont(70f);
        var context = new FontRenderContext(null, true, true);
        var glyphs = font.createGlyphVector(context, country.toUpperCase(Locale.ROOT));
        var word = new Area();
        for (int index = 0; index < glyphs.getNumGlyphs(); index++) {
            Shape letter = glyphs.getGlyphOutline(index);
            var bounds = letter.getBounds2D();
            double tilt = Math.toRadians(index % 2 == 0 ? -5 : 4);
            word.add(new Area(AffineTransform.getRotateInstance(tilt,
                bounds.getCenterX(), bounds.getCenterY()).createTransformedShape(letter)));
        }
        Rectangle2D bounds = word.getBounds2D();
        letters = AffineTransform.getTranslateInstance(12 - bounds.getX(), 15 - bounds.getY())
            .createTransformedShape(word);
        pinX = letters.getBounds2D().getMaxX() + 29;
        artWidth = pinX + 34;
        double right = letters.getBounds2D().getMaxX();
        Path2D road = new Path2D.Double();
        road.moveTo(18, 72);
        road.curveTo(right * .31, 94, right * .69, 65, pinX - 7, 83);
        route = road;
        Area silhouette = new Area(stroke(17).createStrokedShape(letters));
        silhouette.add(new Area(letters));
        silhouette.add(new Area(stroke(14).createStrokedShape(route)));
        sticker = silhouette;
    }

    int artworkRight() {
        return getX() + (int) Math.ceil((getWidth() + artWidth * artworkScale()) / 2);
    }

    private double artworkScale() {
        return Math.min(getWidth() / artWidth, getHeight() / (double) ART_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        double scale = artworkScale();
        if (scale <= 0) return;

        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.translate((getWidth() - artWidth * scale) / 2, (getHeight() - ART_HEIGHT * scale) / 2);
            copy.scale(scale, scale);
            paintWord(copy);
            paintPin(copy);
        } finally {
            copy.dispose();
        }
    }

    private void paintWord(Graphics2D graphics) {
        graphics.setColor(PAPER);
        graphics.setStroke(stroke(7));
        graphics.draw(sticker);
        graphics.setColor(OUTLINE);
        graphics.fill(sticker);
        graphics.setPaint(new GradientPaint(0, 15, PAPER, 0, 63, theme.sky()));
        graphics.fill(letters);
        graphics.setColor(PAPER);
        graphics.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            1, new float[] {5, 8}, 0));
        graphics.draw(route);
    }

    private void paintPin(Graphics2D graphics) {
        graphics.translate(pinX, 51);
        Path2D pin = new Path2D.Double();
        pin.moveTo(-11, 35);
        pin.curveTo(-13, 16, -24, 10, -20, -7);
        pin.curveTo(-16, -33, 24, -30, 25, -5);
        pin.curveTo(27, 11, 11, 20, -11, 35);
        pin.closePath();
        graphics.setStroke(stroke(12));
        graphics.setColor(PAPER);
        graphics.draw(pin);
        graphics.setStroke(stroke(6));
        graphics.setColor(OUTLINE);
        graphics.draw(pin);
        graphics.setPaint(new GradientPaint(0, -24, theme.ridge(), 0, 31, theme.ground()));
        graphics.fill(pin);
        graphics.setColor(theme.light());
        graphics.fillOval(-13, -20, 31, 30);
        graphics.setColor(OUTLINE);
        graphics.setStroke(stroke(2.2f));
        graphics.translate(2, -5);
        paintLandmark(graphics);
    }

    private void paintLandmark(Graphics2D graphics) {
        switch (theme.motif()) {
            case CANAL -> {
                line(graphics, -10, 0, -4, -6, 0, -10, 4, -6, 10, 0, -10, 0);
                line(graphics, -6, 1, -6, 7, 6, 7, 6, 1);
            }
            case GATE -> {
                line(graphics, -10, -7, -6, -5, 6, -5, 10, -7);
                line(graphics, -8, 0, 8, 0);
                line(graphics, -5, -5, -6, 8);
                line(graphics, 5, -5, 6, 8);
            }
            case LIGHTHOUSE -> {
                line(graphics, -6, -4, 0, -9, 6, -4, -6, -4);
                line(graphics, -3, -4, -5, 8, 5, 8, 3, -4);
                line(graphics, -4, 3, 4, 3);
            }
            case GEOTHERMAL -> {
                line(graphics, -10, 7, -4, 0, 4, 0, 10, 7, -10, 7);
                line(graphics, -3, -4, 0, -7, -1, -10);
                line(graphics, 3, -4, 6, -7, 5, -10);
            }
            case ROOFS -> {
                line(graphics, -10, -1, -5, -8, 0, -1, 5, -8, 10, -1);
                line(graphics, -8, -3, -8, 7, 8, 7, 8, -3);
                line(graphics, 0, -1, 0, 7);
            }
            case WINDMILL -> {
                line(graphics, -7, -9, 7, 5);
                line(graphics, -7, 5, 7, -9);
                line(graphics, 0, -2, -4, 9, 4, 9, 0, -2);
            }
            case WELL -> {
                graphics.drawOval(-8, -4, 16, 6);
                line(graphics, -8, -1, -8, 6, 8, 6, 8, -1);
                line(graphics, -6, -4, -6, -8, 6, -8, 6, -4);
            }
            case FIELDS -> {
                line(graphics, -10, 7, 0, -9, 10, 7, -10, 7);
                line(graphics, 0, -9, -2, 7);
            }
            case HARBOR -> {
                line(graphics, -10, 4, -6, 8, 6, 8, 10, 4, -10, 4);
                line(graphics, -6, 1, 1, -9, 1, 1, -6, 1);
                line(graphics, 4, -5, 8, 1, 4, 1);
            }
            case FACTORY -> line(graphics, -9, 8, -9, -1, -3, -5, -3, 0, 2, -4, 2, 0,
                5, 0, 6, -9, 9, -9, 9, 8, -9, 8);
            case FESTIVAL -> {
                line(graphics, -9, -7, 0, -4, 9, -7);
                line(graphics, -8, -6, -5, 2, 0, -4, 5, 2, 8, -6);
                line(graphics, -3, 5, 0, 9, 3, 5);
            }
            case BRIDGE -> {
                graphics.drawArc(-8, -2, 16, 14, 0, 180);
                line(graphics, -10, -3, 10, -3);
                line(graphics, -9, -6, -9, 7);
                line(graphics, 9, -6, 9, 7);
            }
            case OBSERVATORY -> {
                line(graphics, -10, 7, -2, -7, 4, 2, 7, -2, 10, 7, -10, 7);
                line(graphics, -5, -2, -2, 0, 1, -2);
            }
            case SKYLINE -> {
                line(graphics, -10, -6, -5, -3, 9, -3, 10, -6, -10, -6);
                line(graphics, -7, -3, -7, 8, -3, 8, -3, -3);
                line(graphics, 0, -3, 0, 8, 4, 8, 4, -3);
                line(graphics, 7, -3, 7, 8);
            }
            case NONE -> graphics.drawOval(-5, -5, 10, 10);
        }
    }

    private static BasicStroke stroke(float width) {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static void line(Graphics2D graphics, int... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int index = 2; index < points.length; index += 2) {
            path.lineTo(points[index], points[index + 1]);
        }
        graphics.draw(path);
    }
}
