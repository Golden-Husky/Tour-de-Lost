package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.Serial;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicSliderUI;

/** หน้าตั้งค่าระดับเสียงเพลงและเอฟเฟกต์ */
final class SettingsPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color GREEN = new Color(28, 102, 78);
    private static final Color PAPER = new Color(252, 246, 230);
    private static final Color LINE = new Color(214, 206, 186);
    private static final Color MUTED = new Color(72, 91, 86);
    private static final Color GOLD = new Color(241, 193, 108);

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

        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(1280, 720));
        setMinimumSize(new Dimension(960, 540));
        add(createLandscape(backAction), BorderLayout.CENTER);

        musicSlider = createVolumeSlider("ระดับเสียงเพลง");
        soundEffectSlider = createVolumeSlider("ระดับเสียงเอฟเฟกต์");
        musicValueLabel = createValueLabel();
        soundEffectValueLabel = createValueLabel();
        var resetButton = new SettingsButton("คืนค่าเริ่มต้น", "คืนค่าระดับเสียงมาตรฐาน", ButtonStyle.OUTLINE,
            ControlIcon.RESET);
        resetButton.addActionListener(event -> resetSettings());
        var previewButton = new SettingsButton("ฟังเสียงตัวอย่าง", "ฟังเสียงเอฟเฟกต์ตัวอย่าง", ButtonStyle.PRIMARY,
            ControlIcon.PLAY);
        previewButton.addActionListener(event -> previewEffect.run());
        statusLabel = createStatusLabel();
        add(createSettingsArea(previewButton, resetButton), BorderLayout.EAST);

        applyState(initialState);
        installChangeListeners();
    }

    private static JPanel createLandscape(Runnable backAction) {
        var artwork = new LandscapePanel();
        var backButton = new SettingsButton("ย้อนกลับ", "ย้อนกลับไปหน้าเริ่มเกม", ButtonStyle.BACK,
            ControlIcon.BACK);
        backButton.addActionListener(event -> backAction.run());
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navigation.setOpaque(false);
        navigation.setBorder(BorderFactory.createEmptyBorder(24, 26, 0, 0));
        navigation.add(backButton);
        artwork.add(navigation, BorderLayout.NORTH);
        return artwork;
    }

    private JPanel createSettingsArea(SettingsButton previewButton, SettingsButton resetButton) {
        JPanel area = new JPanel(new GridBagLayout());
        area.setBackground(PAPER);
        area.setPreferredSize(new Dimension(462, 0));
        area.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, LINE));

        JLabel title = new JLabel("ตั้งค่าเสียง");
        title.setForeground(NAVY);
        title.setFont(UiFonts.create(Font.BOLD, 39));
        title.setAlignmentX(LEFT_ALIGNMENT);

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.add(title);
        controls.add(Box.createVerticalStrut(30));
        controls.add(createSliderRow("เพลงประกอบ", musicSlider, musicValueLabel));
        controls.add(Box.createVerticalStrut(20));
        controls.add(createSliderRow("เสียงเอฟเฟกต์", soundEffectSlider, soundEffectValueLabel));
        controls.add(Box.createVerticalStrut(22));
        controls.add(statusLabel);
        controls.add(Box.createVerticalStrut(16));

        JPanel actions = new JPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.setOpaque(false);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.add(previewButton);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(resetButton);
        controls.add(actions);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(24, 36, 24, 36);
        area.add(controls, constraints);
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
        nameLabel.setLabelFor(slider);

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.add(nameLabel, BorderLayout.WEST);
        heading.add(valueLabel, BorderLayout.EAST);

        JPanel row = new JPanel(new BorderLayout(0, 3));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));
        slider.setPreferredSize(new Dimension(280, 41));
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
        JLabel label = new JLabel("เลื่อนเป็น 0% เพื่อปิดเสียง");
        label.setForeground(MUTED);
        label.setFont(UiFonts.create(Font.PLAIN, 14));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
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

    private static final class LandscapePanel extends JPanel {
        @Serial
        private static final long serialVersionUID = 1L;
        private final transient BufferedImage scene = TitleAssets.lobbyLandscape();

        private LandscapePanel() {
            super(new BorderLayout());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                double scale = Math.max(getWidth() / (double) scene.getWidth(),
                    getHeight() / (double) scene.getHeight());
                int width = (int) Math.ceil(scene.getWidth() * scale);
                int height = (int) Math.ceil(scene.getHeight() * scale);
                copy.drawImage(scene, (getWidth() - width) / 2, (getHeight() - height) / 2,
                    width, height, null);
                copy.setPaint(new GradientPaint(0, 0, new Color(11, 40, 67, 111),
                    0, 170, new Color(11, 40, 67, 0)));
                copy.fillRect(0, 0, getWidth(), 170);
            } finally {
                copy.dispose();
            }
        }
    }

    private enum ButtonStyle {
        BACK(new Color(15, 41, 57, 218), new Color(32, 62, 76), new Color(255, 246, 224), GOLD),
        PRIMARY(GREEN, new Color(35, 121, 94), Color.WHITE, GREEN),
        OUTLINE(PAPER, new Color(235, 228, 208), NAVY, new Color(151, 160, 140));

        private final Color fill;
        private final Color hover;
        private final Color text;
        private final Color border;

        ButtonStyle(Color fill, Color hover, Color text, Color border) {
            this.fill = fill;
            this.hover = hover;
            this.text = text;
            this.border = border;
        }
    }

    private static final class SettingsButton extends GameButton {
        @Serial
        private static final long serialVersionUID = 1L;
        private final ButtonStyle style;

        private SettingsButton(String text, String name, ButtonStyle style, ControlIcon icon) {
            super(text);
            this.style = style;
            getAccessibleContext().setAccessibleName(name);
            setIcon(icon);
            setIconTextGap(8);
            setFont(UiFonts.create(Font.BOLD, 16));
            setForeground(style.text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(11, 15, 11, 15));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = getModel().isPressed() ? style.hover.darker()
                    : getModel().isRollover() ? style.hover : style.fill;
                copy.setColor(fill);
                copy.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 14, 14);
                copy.setColor(style.border);
                copy.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 14, 14);
                if (isFocusOwner()) {
                    copy.setColor(style == ButtonStyle.BACK ? PAPER : GREEN);
                    copy.setStroke(new BasicStroke(1.5f));
                    copy.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 17, 17);
                }
            } finally {
                copy.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    private enum ControlIcon implements Icon {
        BACK, PLAY, RESET;

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create(x, y, 16, 16);
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                copy.setColor(component.getForeground());
                copy.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (this) {
                    case BACK -> {
                        copy.drawPolyline(new int[] {8, 3, 8}, new int[] {4, 8, 12}, 3);
                        copy.drawLine(3, 8, 13, 8);
                    }
                    case PLAY -> copy.fillPolygon(new int[] {5, 5, 13}, new int[] {3, 13, 8}, 3);
                    case RESET -> {
                        copy.drawArc(3, 3, 10, 10, 145, 290);
                        copy.drawPolyline(new int[] {2, 2, 6}, new int[] {3, 7, 7}, 3);
                    }
                }
            } finally {
                copy.dispose();
            }
        }
    }

    private static final class VolumeSliderUi extends BasicSliderUI {
        private static final Color TRACK = new Color(213, 218, 201);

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
                int endX = trackRect.x + trackRect.width - 1;
                int valueX = xPositionForValue(slider.getValue());
                copy.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                copy.setColor(TRACK);
                copy.drawLine(startX, centerY, endX, centerY);
                if (valueX > startX) {
                    copy.setColor(GREEN);
                    copy.drawLine(startX, centerY, valueX, centerY);
                }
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
                if (slider.isFocusOwner() || isDragging()) {
                    copy.setColor(new Color(28, 102, 78, 48));
                    copy.fillOval(thumb.x, thumb.y, thumb.width, thumb.height);
                }
                copy.setColor(isDragging() ? GOLD : GREEN);
                copy.fillOval(thumb.x + 3, thumb.y + 3, thumb.width - 6, thumb.height - 6);
                copy.setColor(PAPER);
                copy.fillOval(thumb.x + 9, thumb.y + 9, thumb.width - 18, thumb.height - 18);
            } finally {
                copy.dispose();
            }
        }

        @Override
        protected Dimension getThumbSize() {
            return new Dimension(23, 23);
        }

        @Override
        public void paintFocus(Graphics graphics) {
            // The thumb carries the focus ring.
        }
    }
}
