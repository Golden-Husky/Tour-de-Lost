package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** ไอคอนหลอดไฟสำหรับเปิดคำใบ้ */
enum HintBulb implements Icon {
    INSTANCE;

    private static final int SIZE = 24;
    private static final Color AMBER = new Color(0xFFCF34);
    private static final Color FOCUSED_AMBER = new Color(0xFF9E19);

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.translate(x, y);
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D bulb = new Path2D.Double();
            bulb.moveTo(9, 18);
            bulb.curveTo(9, 15, 5.5, 14, 5.5, 10);
            bulb.curveTo(5.5, 2, 18.5, 2, 18.5, 10);
            bulb.curveTo(18.5, 14, 15, 15, 15, 18);
            bulb.closePath();
            copy.setColor(component.hasFocus() ? FOCUSED_AMBER : AMBER);
            copy.fill(bulb);
            copy.setColor(CanalMapArt.INK);
            copy.draw(bulb);
            copy.drawLine(9, 21, 15, 21);
            copy.drawLine(11, 23, 13, 23);
            copy.drawLine(12, 1, 12, 2);
            copy.drawLine(2, 5, 3, 6);
            copy.drawLine(22, 5, 21, 6);
            copy.drawLine(1, 11, 2, 11);
            copy.drawLine(23, 11, 22, 11);
        } finally {
            copy.dispose();
        }
    }
}
