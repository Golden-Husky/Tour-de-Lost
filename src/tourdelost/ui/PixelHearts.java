package tourdelost.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.util.regex.Pattern;
import javax.swing.JPanel;

/** One pixel heart per resource unit. Spent units remain visible as empty hearts. */
final class PixelHearts extends JPanel {
    private static final Pattern FRACTION = Pattern.compile("\\s*(\\d+)\\s*/\\s*(\\d+)\\s*");
    private static final String[] HEART = {
        ".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#..."
    };
    private int remaining;
    private int capacity;
    private int availableWidth = 174;

    PixelHearts() {
        setOpaque(false);
        getAccessibleContext().setAccessibleName("ทรัพยากรคงเหลือ");
    }

    void setResource(String label, String value) {
        var match = FRACTION.matcher(value);
        boolean numeric = match.matches();
        setVisible(numeric);
        remaining = numeric ? Integer.parseInt(match.group(1)) : 0;
        capacity = numeric ? Integer.parseInt(match.group(2)) : 0;
        setToolTipText(label + " " + value);
        getAccessibleContext().setAccessibleDescription(label + " " + value);
        revalidate();
        repaint();
    }

    int remaining() { return remaining; }
    int capacity() { return capacity; }

    void setAvailableWidth(int width) {
        availableWidth = Math.max(32, width);
    }

    private int pixelScale() {
        if (capacity <= 5) return 4;
        return capacity <= 12 && capacity * 24 - 3 <= contentWidth() ? 3 : 2;
    }

    private int contentWidth() {
        var padding = getInsets();
        return Math.max(1, availableWidth - padding.left - padding.right);
    }

    private int columns() {
        return Math.max(1, Math.min(capacity, (contentWidth() + pixelScale()) / (8 * pixelScale())));
    }

    @Override
    public Dimension getPreferredSize() {
        if (capacity == 0) return new Dimension(0, 0);
        int rows = (capacity + columns() - 1) / columns();
        var padding = getInsets();
        return new Dimension(columns() * 8 * pixelScale() - pixelScale() + padding.left + padding.right,
            rows * 8 * pixelScale() - pixelScale() + padding.top + padding.bottom);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        int scale = pixelScale();
        int columnCount = columns();
        var padding = getInsets();
        int top = padding.top + Math.max(0, (getHeight() - getPreferredSize().height) / 2);
        for (int heart = 0; heart < capacity; heart++) {
            int rowCount = Math.min(columnCount, capacity - (heart / columnCount) * columnCount);
            int left = padding.left + (getWidth() - padding.left - padding.right
                - (rowCount * 8 * scale - scale)) / 2;
            for (int row = 0; row < HEART.length; row++) {
                for (int column = 0; column < HEART[row].length(); column++) {
                    if (HEART[row].charAt(column) != '#') continue;
                    boolean filled = heart < remaining;
                    graphics.setColor(new Color(0x3a2530));
                    int x = left + (heart % columnCount) * 8 * scale + column * scale;
                    int y = top + (heart / columnCount) * 8 * scale + row * scale;
                    graphics.fillRect(x, y, scale, scale);
                    boolean inside = row > 0 && row < 6 && column > 0 && column < 6
                        && HEART[row].charAt(column - 1) == '#' && HEART[row].charAt(column + 1) == '#';
                    if (inside) {
                        graphics.setColor(new Color(filled ? 0xe34452 : 0x756570));
                        graphics.fillRect(x, y, scale, scale);
                    }
                    if (filled && row == 1 && (column == 1 || column == 4)) {
                        graphics.setColor(new Color(0xffb5b0));
                        graphics.fillRect(x, y, scale, scale);
                    }
                }
            }
        }
    }
}
