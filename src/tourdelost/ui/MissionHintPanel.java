package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.io.Serial;
import java.util.Locale;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import static tourdelost.ui.CanalMapArt.INK;
import static tourdelost.ui.CanalMapArt.PAPER;

/** Optional help overlay with a second prompt for players who are still stuck. */
final class MissionHintPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private final JTextArea copy = new JTextArea();
    private final UiButton more = UiButton.secondary("ขอคำใบ้เพิ่ม", "ขอคำใบ้เพิ่ม");
    private final UiButton close = UiButton.primary("กลับไปเล่น", "ปิดคำใบ้และกลับไปเล่น");

    MissionHintPanel(MissionHints hints, Runnable returnToGame) {
        super(new GridBagLayout());
        setOpaque(false);
        setVisible(false);
        setFocusCycleRoot(true);
        addMouseListener(new MouseAdapter() { });
        addMouseWheelListener(event -> event.consume());

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(PAPER);
        card.setPreferredSize(new Dimension(540, 320));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(INK, 2, true),
            BorderFactory.createEmptyBorder(18, 24, 18, 24)));
        JLabel heading = new JLabel("คำใบ้ภารกิจ");
        heading.setFont(UiFonts.create(Font.BOLD, 24));
        heading.setForeground(INK);
        card.add(heading, BorderLayout.NORTH);

        copy.setLocale(Locale.forLanguageTag("th-TH"));
        copy.setFont(UiFonts.create(Font.PLAIN, 18));
        copy.setForeground(INK);
        copy.setOpaque(false);
        copy.setEditable(false);
        copy.setFocusable(false);
        copy.setLineWrap(true);
        copy.setWrapStyleWord(true);
        copy.getAccessibleContext().setAccessibleName("ข้อความคำใบ้");
        card.add(copy, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(more, BorderLayout.WEST);
        actions.add(close, BorderLayout.EAST);
        card.add(actions, BorderLayout.SOUTH);
        add(card);

        more.setFocusPainted(true);
        close.setFocusPainted(true);
        String firstHint = "1. " + hints.first();
        more.addActionListener(event -> {
            copy.setText(firstHint + "\n\n2. " + hints.more());
            more.setVisible(false);
            close.requestFocusInWindow();
        });
        close.addActionListener(event -> returnToGame.run());
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "closeHint");
        getActionMap().put("closeHint", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                returnToGame.run();
            }
        });
        copy.setText(firstHint);
    }

    void open() {
        setVisible(true);
        SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                (more.isVisible() ? more : close).requestFocusInWindow();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        graphics.setColor(new Color(11, 31, 48, 170));
        graphics.fillRect(0, 0, getWidth(), getHeight());
    }
}
