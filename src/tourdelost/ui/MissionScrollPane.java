package tourdelost.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.Serial;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Scrollable mission content with a slim, game-themed scrollbar. */
final class MissionScrollPane extends JScrollPane {
    @Serial
    private static final long serialVersionUID = 1L;

    MissionScrollPane(JComponent content) {
        super(content, VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_NEVER);
        setBorder(BorderFactory.createEmptyBorder());
        setOpaque(false);
        getViewport().setOpaque(false);
        var scrollbar = getVerticalScrollBar();
        scrollbar.setUI(new Track());
        scrollbar.setOpaque(false);
        scrollbar.setPreferredSize(new Dimension(12, 0));
        scrollbar.setUnitIncrement(16);
        scrollbar.setBlockIncrement(64);
        scrollbar.getAccessibleContext().setAccessibleName("เลื่อนแผงภารกิจ");
    }

    private static final class Track extends BasicScrollBarUI {
        private static final Color RAIL = new Color(0xE9DEC6);
        private static final Color THUMB = new Color(0x56836D);
        private static final Color ACTIVE = new Color(0x24644F);

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(8, 24);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return emptyButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return emptyButton();
        }

        private static JButton emptyButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setFocusable(false);
            button.setVisible(false);
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            paintPill(graphics, bounds, 4, RAIL);
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (!bounds.isEmpty() && scrollbar.isEnabled()) {
                paintPill(graphics, bounds, 2, isDragging || isThumbRollover() ? ACTIVE : THUMB);
            }
        }

        private static void paintPill(Graphics graphics, Rectangle bounds, int inset, Color color) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = bounds.width - 2 * inset;
                copy.setColor(color);
                copy.fillRoundRect(bounds.x + inset, bounds.y + 1, width, bounds.height - 2, width, width);
            } finally {
                copy.dispose();
            }
        }
    }
}
