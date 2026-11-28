package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

/** หน้าปลายทางชั่วคราวที่ทำให้ทดสอบเส้นทางเมนูได้ก่อนระบบจริงพร้อม */
final class PlaceholderScreenPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private final JLabel titleLabel;
    private final JTextArea detailArea;

    PlaceholderScreenPanel(String title, String detail, Runnable backAction) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(backAction, "backAction");
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(48, 48, 48, 48));

        JPanel card = new JPanel(new BorderLayout(0, 28));
        card.setOpaque(true);
        card.setBackground(new Color(255, 250, 239, 235));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(11, 40, 67), 3, true),
            BorderFactory.createEmptyBorder(40, 52, 40, 52)
        ));

        titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setForeground(new Color(11, 40, 67));
        titleLabel.setFont(UiFonts.create(java.awt.Font.BOLD, 40));

        detailArea = new JTextArea(detail);
        detailArea.setEditable(false);
        detailArea.setFocusable(false);
        detailArea.setOpaque(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setForeground(new Color(47, 62, 72));
        detailArea.setFont(UiFonts.create(java.awt.Font.PLAIN, 20));
        detailArea.setRows(4);

        JLabel statusLabel = new JLabel(
            "โครง UI พร้อมเชื่อมข้อมูลจริงภายหลัง",
            SwingConstants.CENTER
        );
        statusLabel.setForeground(new Color(30, 100, 79));
        statusLabel.setFont(UiFonts.create(java.awt.Font.BOLD, 16));

        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าก่อนหน้า");
        backButton.addActionListener(event -> backAction.run());

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);
        backButton.setAlignmentX(CENTER_ALIGNMENT);
        footer.add(statusLabel);
        footer.add(Box.createVerticalStrut(18));
        footer.add(backButton);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(detailArea, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(56, 140, 56, 140);
        add(card, constraints);
    }

    void updateContent(String title, String detail) {
        titleLabel.setText(Objects.requireNonNull(title, "title"));
        detailArea.setText(Objects.requireNonNull(detail, "detail"));
        detailArea.setCaretPosition(0);
    }
}
