package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.io.Serial;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Scrollable;

import tourdelost.ui.GameplayViewState.MissionItem;
import tourdelost.ui.GameplayViewState.MissionStatus;

import static tourdelost.ui.CanalMapArt.INK;
import static tourdelost.ui.CanalMapArt.PAPER;

/** Read-only task rows. Actions live in the gameplay controls. */
final class MissionChecklist extends JPanel implements Scrollable {
    @Serial
    private static final long serialVersionUID = 1L;
    private List<MissionItem> items = List.of();

    MissionChecklist() {
        setOpaque(false);
        setAlignmentX(LEFT_ALIGNMENT);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        getAccessibleContext().setAccessibleName("รายการภารกิจ");
    }

    void update(List<MissionItem> tasks) {
        if (items.equals(tasks)) {
            return;
        }
        items = List.copyOf(tasks);
        removeAll();
        for (MissionItem task : items) {
            if (getComponentCount() > 0) {
                add(Box.createVerticalStrut(6));
            }
            add(new Row(task));
        }
        revalidate();
        repaint();
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean widthChanged = width != getWidth();
        super.setBounds(x, y, width, height);
        if (widthChanged) {
            // BoxLayout caches the preferred row heights, which change when text wraps.
            ((BoxLayout) getLayout()).invalidateLayout(this);
            revalidate();
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return Math.max(16, visible.height - 24);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    private static final class Row extends JPanel {
        @Serial
        private static final long serialVersionUID = 1L;
        private final Style style;
        private final JTextArea text;

        Row(MissionItem task) {
            super(new BorderLayout(9, 0));
            style = Style.forStatus(task.status());
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
            add(new JLabel(style), BorderLayout.WEST);
            text = new JTextArea(task.description());
            text.setLocale(Locale.forLanguageTag("th-TH"));
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setFont(UiFonts.create(Font.BOLD, 15));
            text.setForeground(INK);
            text.setOpaque(false);
            text.setEditable(false);
            text.setFocusable(false);
            text.getAccessibleContext().setAccessibleName(task.description());
            text.getAccessibleContext().setAccessibleDescription(style.label);
            setToolTipText(task.description() + " · " + style.label);
            JPanel caption = new JPanel(new java.awt.GridBagLayout());
            caption.setOpaque(false);
            var cell = new java.awt.GridBagConstraints();
            cell.weightx = 1;
            cell.fill = java.awt.GridBagConstraints.HORIZONTAL;
            caption.add(text, cell);
            add(caption, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredSize() {
            int width = getParent() == null ? 0 : getParent().getWidth();
            width = width > 0 ? width : 215;
            var view = text.getUI().getRootView(text);
            view.setSize(Math.max(1, width - 53), Integer.MAX_VALUE);
            return new Dimension(width, Math.max(38,
                (int) Math.ceil(view.getPreferredSpan(javax.swing.text.View.Y_AXIS)) + 14));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(0, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                var outline = new RoundRectangle2D.Double(.75, .75, getWidth() - 1.5, getHeight() - 1.5, 14, 14);
                copy.setColor(style.fill);
                copy.fill(outline);
                copy.setColor(style.accent);
                copy.draw(outline);
            } finally {
                copy.dispose();
            }
        }
    }

    private enum Style implements Icon {
        PENDING("รอดำเนินการ", 0xF1EEE6, 0x777C7E),
        LOCKED("ล็อก", 0xE9E7E1, 0x5C6570),
        ACTIVE("พร้อมทำ", 0xFFE59B, 0x7C5316),
        COMPLETED("สำเร็จ", 0xB2E9CF, 0x196549),
        FAILED("ทำต่อไม่ได้", 0xFAC9C1, 0x963831);

        private final String label;
        private final Color fill;
        private final Color accent;

        Style(String label, int fill, int accent) {
            this.label = label;
            this.fill = new Color(fill);
            this.accent = new Color(accent);
        }

        static Style forStatus(MissionStatus status) {
            return switch (status) {
                case PENDING -> PENDING;
                case LOCKED -> LOCKED;
                case ACTIVE -> ACTIVE;
                case COMPLETED -> COMPLETED;
                case FAILED -> FAILED;
            };
        }

        @Override
        public int getIconWidth() {
            return 24;
        }

        @Override
        public int getIconHeight() {
            return 24;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.translate(x, y);
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                copy.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                copy.setColor(accent);
                if (this == PENDING) {
                    copy.drawOval(2, 2, 20, 20);
                    return;
                }
                copy.fillOval(1, 1, 22, 22);
                copy.setColor(PAPER);
                switch (this) {
                    case LOCKED -> {
                        copy.drawRoundRect(9, 6, 6, 8, 5, 5);
                        copy.fillRoundRect(7, 11, 10, 7, 3, 3);
                    }
                    case ACTIVE -> copy.fillOval(9, 9, 6, 6);
                    case COMPLETED -> copy.drawPolyline(new int[] {6, 10, 17}, new int[] {12, 16, 8}, 3);
                    case FAILED -> {
                        copy.drawLine(8, 8, 16, 16);
                        copy.drawLine(16, 8, 8, 16);
                    }
                    default -> { }
                }
            } finally {
                copy.dispose();
            }
        }
    }
}
