package tourdelost.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.io.Serial;
import javax.swing.JPanel;

/** พื้นหลังสำหรับเมนู หน้าภารกิจ และหน้าบทเรียน */
class ScreenBackgroundPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private final transient CityTheme theme;

    ScreenBackgroundPanel() {
        this(CityTheme.MENU);
    }

    ScreenBackgroundPanel(CityTheme theme) {
        this.theme = theme;
        setOpaque(true);
        setPreferredSize(new Dimension(1280, 720));
        setMinimumSize(new Dimension(960, 540));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setPaint(new GradientPaint(
                0.0f,
                0.0f,
                theme.sky(),
                getWidth(),
                getHeight(),
                theme.light()
            ));
            copy.fillRect(0, 0, getWidth(), getHeight());
            paintSunGlow(copy);
            paintHills(copy);
            paintForeground(copy);
        } finally {
            copy.dispose();
        }
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private void paintSunGlow(Graphics2D graphics) {
        double diameter = Math.max(260.0, getWidth() * 0.28);
        double x = (getWidth() - diameter) / 2.0;
        double y = (getHeight() * 0.12) - (diameter * 0.12);
        graphics.setColor(withAlpha(theme.light().brighter(), 105));
        graphics.fill(new Ellipse2D.Double(x, y, diameter, diameter));
    }

    private void paintHills(Graphics2D graphics) {
        double width = getWidth();
        double height = getHeight();
        Path2D distantHills = new Path2D.Double();
        distantHills.moveTo(0.0, height * 0.66);
        distantHills.curveTo(
            width * 0.18,
            height * 0.48,
            width * 0.35,
            height * 0.72,
            width * 0.52,
            height * 0.55
        );
        distantHills.curveTo(
            width * 0.68,
            height * 0.40,
            width * 0.84,
            height * 0.67,
            width,
            height * 0.51
        );
        distantHills.lineTo(width, height);
        distantHills.lineTo(0.0, height);
        distantHills.closePath();
        graphics.setColor(withAlpha(theme.ridge(), 150));
        graphics.fill(distantHills);
    }

    private void paintForeground(Graphics2D graphics) {
        double width = getWidth();
        double height = getHeight();
        Path2D foreground = new Path2D.Double();
        foreground.moveTo(0.0, height * 0.82);
        foreground.curveTo(
            width * 0.24,
            height * 0.72,
            width * 0.44,
            height * 0.91,
            width * 0.63,
            height * 0.78
        );
        foreground.curveTo(
            width * 0.78,
            height * 0.69,
            width * 0.90,
            height * 0.85,
            width,
            height * 0.75
        );
        foreground.lineTo(width, height);
        foreground.lineTo(0.0, height);
        foreground.closePath();
        graphics.setColor(withAlpha(theme.ground(), 228));
        graphics.fill(foreground);
    }
}
