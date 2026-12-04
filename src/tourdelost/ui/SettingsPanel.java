package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.Serial;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicSliderUI;

/** หน้าตั้งค่าระดับเสียงเพลงและเอฟเฟกต์ */
final class SettingsPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color GREEN = new Color(28, 102, 78);

    private final transient Predicate<SettingsViewState> saveSettings;
    private final transient Consumer<SettingsViewState> applyVolume;
    private final JSlider musicSlider;
    private final JSlider soundEffectSlider;
    private final JLabel musicValueLabel;
    private final JLabel soundEffectValueLabel;
    private final JLabel statusLabel;
    private boolean suppressChangeEvents;

    SettingsPanel(
        SettingsViewState initialState,
        Consumer<SettingsViewState> applyVolume,
        Predicate<SettingsViewState> saveSettings,
        Runnable previewEffect,
        Runnable backAction
    ) {
        Objects.requireNonNull(initialState, "initialState");
        this.saveSettings = Objects.requireNonNull(saveSettings, "saveSettings");
        this.applyVolume = Objects.requireNonNull(applyVolume, "applyVolume");
        Objects.requireNonNull(backAction, "backAction");

        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        add(createHeader(backAction), BorderLayout.NORTH);

        musicSlider = createVolumeSlider("ระดับเสียงเพลง");
        soundEffectSlider = createVolumeSlider("ระดับเสียงเอฟเฟกต์");
        musicValueLabel = createValueLabel();
        soundEffectValueLabel = createValueLabel();
        add(createSettingsArea(), BorderLayout.CENTER);

        UiButton resetButton = UiButton.secondary("คืนค่าเริ่มต้น", "คืนค่าระดับเสียงมาตรฐาน");
        resetButton.addActionListener(event -> resetSettings());
        UiButton previewButton = UiButton.secondary("ฟังเสียงตัวอย่าง", "ฟังเสียงเอฟเฟกต์ตัวอย่าง");
        previewButton.addActionListener(event -> previewEffect.run());
        statusLabel = createStatusLabel();
        add(createFooter(previewButton, resetButton, statusLabel), BorderLayout.SOUTH);

        applyState(initialState);
        installChangeListeners();
    }

    private static JPanel createHeader(Runnable backAction) {
        UiButton backButton = UiButton.secondary("ย้อนกลับ", "ย้อนกลับไปหน้าเริ่มเกม");
        backButton.addActionListener(event -> backAction.run());

        JLabel titleLabel = new JLabel("ตั้งค่าเสียง", SwingConstants.CENTER);
        titleLabel.setForeground(NAVY);
        titleLabel.setFont(UiFonts.create(Font.BOLD, 38));

        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(backButton.getPreferredSize());

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(backButton, BorderLayout.WEST);
        header.add(titleLabel, BorderLayout.CENTER);
        header.add(spacer, BorderLayout.EAST);
        return header;
    }

    private JPanel createSettingsArea() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(255, 250, 237, 242));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(NAVY, 3, true),
            BorderFactory.createEmptyBorder(26, 32, 26, 32)
        ));
        card.setPreferredSize(new Dimension(820, 260));

        card.add(createSliderRow("เพลงประกอบ", musicSlider, musicValueLabel));
        card.add(Box.createVerticalStrut(20));
        card.add(createSliderRow(
            "เสียงเอฟเฟกต์",
            soundEffectSlider,
            soundEffectValueLabel
        ));

        JPanel area = new JPanel(new GridBagLayout());
        area.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(4, 4, 4, 4);
        area.add(card, constraints);
        return area;
    }

    private static JPanel createSliderRow(
        String label,
        JSlider slider,
        JLabel valueLabel
    ) {
        JLabel nameLabel = new JLabel(label);
        nameLabel.setForeground(NAVY);
        nameLabel.setFont(UiFonts.create(Font.BOLD, 19));

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.add(nameLabel, BorderLayout.WEST);
        heading.add(valueLabel, BorderLayout.EAST);

        JPanel row = new JPanel(new BorderLayout(0, 8));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        row.add(heading, BorderLayout.NORTH);
        row.add(slider, BorderLayout.CENTER);
        return row;
    }

    private static JSlider createVolumeSlider(String accessibleName) {
        JSlider slider = new JSlider(0, 100);
        slider.setOpaque(false);
        slider.setMajorTickSpacing(25);
        slider.setPaintTicks(false);
        slider.setFocusable(true);
        slider.setUI(new VolumeSliderUi(slider));
        slider.getAccessibleContext().setAccessibleName(accessibleName);
        return slider;
    }

    private static JLabel createValueLabel() {
        JLabel label = new JLabel("0%", SwingConstants.RIGHT);
        label.setForeground(GREEN);
        label.setFont(UiFonts.create(Font.BOLD, 19));
        return label;
    }

    private static JLabel createStatusLabel() {
        JLabel label = new JLabel(
            "เลื่อนเป็น 0% เพื่อปิดเสียง",
            SwingConstants.CENTER
        );
        label.setOpaque(true);
        label.setBackground(new Color(11, 40, 67, 225));
        label.setForeground(Color.WHITE);
        label.setFont(UiFonts.create(Font.BOLD, 15));
        label.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        return label;
    }

    private static JPanel createFooter(UiButton previewButton, UiButton resetButton, JLabel statusLabel) {

        JPanel footer = new JPanel(new BorderLayout(18, 0));
        footer.setOpaque(false);
        footer.add(previewButton, BorderLayout.WEST);
        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(resetButton, BorderLayout.EAST);
        return footer;
    }

    private void installChangeListeners() {
        musicSlider.addChangeListener(event -> handleSettingsChanged());
        soundEffectSlider.addChangeListener(event -> handleSettingsChanged());
    }

    private void handleSettingsChanged() {
        if (suppressChangeEvents) {
            return;
        }
        SettingsViewState state = readState();
        updateDisplayedValues(state);
        applyVolume.accept(state);
        if (!musicSlider.getValueIsAdjusting() && !soundEffectSlider.getValueIsAdjusting()) {
            save(state, "บันทึกระดับเสียงแล้ว");
        }
    }

    private void resetSettings() {
        SettingsViewState state = SettingsViewState.standard();
        applyState(state);
        applyVolume.accept(state);
        save(state, "คืนระดับเสียงเริ่มต้นแล้ว");
    }

    private void save(SettingsViewState state, String success) {
        statusLabel.setText(saveSettings.test(state) ? success : "บันทึกไม่ได้ · ใช้ค่าใหม่ในเกมรอบนี้");
    }

    private void applyState(SettingsViewState state) {
        suppressChangeEvents = true;
        try {
            musicSlider.setValue(state.musicVolume());
            soundEffectSlider.setValue(state.soundEffectVolume());
            updateDisplayedValues(state);
        } finally {
            suppressChangeEvents = false;
        }
    }

    private SettingsViewState readState() {
        return new SettingsViewState(
            musicSlider.getValue(),
            soundEffectSlider.getValue()
        );
    }

    private void updateDisplayedValues(SettingsViewState state) {
        musicValueLabel.setText(state.musicVolume() + "%");
        soundEffectValueLabel.setText(state.soundEffectVolume() + "%");
    }

    private static final class VolumeSliderUi extends BasicSliderUI {
        private static final Color TRACK = new Color(191, 201, 195);
        private static final Color ACTIVE_TRACK = new Color(28, 102, 78);
        private static final Color THUMB = new Color(255, 207, 52);

        private VolumeSliderUi(JSlider slider) {
            super(slider);
        }

        @Override
        public void paintTrack(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
                int centerY = trackRect.y + (trackRect.height / 2);
                int startX = trackRect.x;
                int endX = trackRect.x + trackRect.width;
                int valueX = xPositionForValue(slider.getValue());
                copy.setStroke(new java.awt.BasicStroke(8.0f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                copy.setColor(TRACK);
                copy.drawLine(startX, centerY, endX, centerY);
                copy.setColor(ACTIVE_TRACK);
                copy.drawLine(startX, centerY, valueX, centerY);
            } finally {
                copy.dispose();
            }
        }

        @Override
        public void paintThumb(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
                Rectangle thumb = thumbRect;
                copy.setColor(new Color(17, 31, 45, 65));
                copy.fillOval(thumb.x + 2, thumb.y + 3, thumb.width - 2, thumb.height - 2);
                copy.setColor(THUMB);
                copy.fillOval(thumb.x, thumb.y, thumb.width - 2, thumb.height - 2);
                copy.setColor(NAVY);
                copy.drawOval(thumb.x, thumb.y, thumb.width - 2, thumb.height - 2);
            } finally {
                copy.dispose();
            }
        }

        @Override
        protected Dimension getThumbSize() {
            return new Dimension(22, 22);
        }
    }
}
