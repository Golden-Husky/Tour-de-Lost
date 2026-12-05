package tourdelost.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;
import java.util.Locale;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.text.View;

/** One temporary message above the board, with no effect on map input or layout. */
final class MapWarning extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int MESSAGE_X = 54;
    private static final long SLIDE_MS = 200;
    private static final long FADE_MS = 260;
    private static final Color INK = new Color(0x19334A);
    private static final Color PAPER = new Color(255, 250, 238, 247);
    private static final Color AMBER = new Color(0xFFCC62);

    private final JTextArea text = new JTextArea();
    private final Timer timer = new Timer(16, event -> tick());
    private int mapWidth;
    private int top;
    private long openedAt;
    private long holdMs;
    private float opacity;
    private int offset;

    MapWarning() {
        super(null);
        setOpaque(false);
        setVisible(false);
        text.setOpaque(false);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setLocale(Locale.forLanguageTag("th-TH"));
        text.setFont(UiFonts.create(Font.BOLD, 16));
        text.setForeground(INK);
        text.getAccessibleContext().setAccessibleName("แจ้งเตือนบนแผนที่");
        add(text);
    }

    void showMessage(String message) {
        text.setText(message);
        holdMs = Math.clamp(2_800L + message.length() * 23L, 3_600L, 6_000L);
        openedAt = System.nanoTime();
        opacity = 1f;
        offset = -12;
        setVisible(true);
        position();
        timer.restart();
    }

    void clear() {
        timer.stop();
        setVisible(false);
        text.setText("");
    }

    void place(int width, int y) {
        mapWidth = width;
        top = y;
        if (isVisible()) {
            position();
        }
    }

    private void position() {
        int measured = text.getFontMetrics(text.getFont()).stringWidth(text.getText());
        int width = Math.min(Math.min(570, Math.max(1, mapWidth - 28)), measured + MESSAGE_X + 24);
        int textWidth = Math.max(1, width - MESSAGE_X - 16);
        View view = text.getUI().getRootView(text);
        view.setSize(textWidth, Short.MAX_VALUE);
        int textHeight = (int) Math.ceil(view.getPreferredSpan(View.Y_AXIS));
        int height = Math.max(52, textHeight + 22);
        setBounds((mapWidth - width) / 2, top + offset, width, height);
        text.setBounds(MESSAGE_X, (height - 4 - textHeight) / 2, textWidth, textHeight + 2);
    }

    private void tick() {
        long elapsed = (System.nanoTime() - openedAt) / 1_000_000L;
        if (elapsed >= holdMs + FADE_MS) {
            clear();
            return;
        }
        double entry = Math.max(0, 1.0 - elapsed / (double) SLIDE_MS);
        offset = -(int) Math.round(12 * entry * entry * entry);
        opacity = (float) Math.clamp((holdMs + FADE_MS - elapsed) / (double) FADE_MS, 0.0, 1.0);
        if (getY() != top + offset) {
            setLocation(getX(), top + offset);
        }
        repaint();
    }

    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    @Override
    public void removeNotify() {
        clear();
        super.removeNotify();
    }

    @Override
    public void paint(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setComposite(AlphaComposite.SrcOver.derive(opacity));
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            super.paint(copy);
        } finally {
            copy.dispose();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics;
        var frame = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 5, 22, 22);
        g.setColor(new Color(25, 51, 74, 125));
        g.fill(new RoundRectangle2D.Double(1, 4, getWidth() - 2, getHeight() - 5, 22, 22));
        g.setColor(PAPER);
        g.fill(frame);
        g.setColor(INK);
        g.draw(frame);
        int center = (getHeight() - 4) / 2;
        g.setColor(AMBER);
        g.fillOval(13, center - 15, 30, 30);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(28, center - 7, 28, center + 1);
        g.fillOval(26, center + 5, 4, 4);
    }
}
