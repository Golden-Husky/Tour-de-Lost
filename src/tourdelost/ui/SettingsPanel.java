package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicSliderUI;

/** หน้าตั้งค่าระดับเสียงเพลงและเอฟเฟกต์ */
final class SettingsPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;
    private static final Color INK = new Color(13, 35, 53);
    private static final Color CREAM = new Color(255, 246, 226);
    private static final Color GOLD = new Color(255, 193, 9);
    private static final Color BADGE = new Color(255, 204, 52);
    private static final Color DIVIDER = new Color(234, 213, 175);
    private static final Color TILE = new Color(255, 221, 118);
    private static final int ROW_GAP = 141;

    private final transient Predicate<SettingsViewState> saveSettings;
    private final transient Consumer<SettingsViewState> applyVolume;
    private final transient BufferedImage backdrop = load("audio-settings-backdrop.png");
    private final transient BufferedImage wordmark = load("audio-settings-wordmark.png");
    private final UiButton back = UiButton.outlinedSecondary("←  กลับเมนู", "ย้อนกลับไปหน้าเริ่มเกม", INK);
    private final JLabel status = label("", SwingConstants.CENTER);
    private final VolumeRow music;
    private final VolumeRow effects;
    private transient BufferedImage scene;
    private double scale;
    private int originX;
    private int originY;

    SettingsPanel(SettingsViewState initialState, Consumer<SettingsViewState> applyVolume,
        Predicate<SettingsViewState> saveSettings, Runnable backAction) {
        this.saveSettings = Objects.requireNonNull(saveSettings, "saveSettings");
        this.applyVolume = Objects.requireNonNull(applyVolume, "applyVolume");
        Objects.requireNonNull(backAction, "backAction");
        setLayout(null);
        getAccessibleContext().setAccessibleName("ตั้งค่าเสียง");
        back.addActionListener(event -> backAction.run());
        add(back);
        music = addRow("เพลงประกอบ", "ระดับเสียงเพลง", initialState.musicVolume());
        effects = addRow("เสียงเอฟเฟกต์", "ระดับเสียงเอฟเฟกต์", initialState.soundEffectVolume());
        status.setForeground(CREAM);
        status.setBackground(INK);
        status.setOpaque(true);
        status.setVisible(false);
        add(status);
        music.slider().addChangeListener(event -> handleSettingsChanged());
        effects.slider().addChangeListener(event -> handleSettingsChanged());
    }

    private VolumeRow addRow(String title, String accessibleName, int initialValue) {
        JLabel heading = label(title, SwingConstants.LEFT);
        JLabel value = label(initialValue + "%", SwingConstants.CENTER);
        JSlider slider = new JSlider(0, 100, initialValue);
        slider.setOpaque(false);
        slider.setFocusable(true);
        slider.setUI(new VolumeSliderUi(slider));
        slider.getAccessibleContext().setAccessibleName(accessibleName);
        heading.setLabelFor(slider);
        add(heading);
        add(value);
        add(slider);
        return new VolumeRow(heading, value, slider);
    }

    private static JLabel label(String text, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setForeground(INK);
        return label;
    }

    private void handleSettingsChanged() {
        SettingsViewState state = new SettingsViewState(music.slider().getValue(), effects.slider().getValue());
        music.value().setText(state.musicVolume() + "%");
        effects.value().setText(state.soundEffectVolume() + "%");
        applyVolume.accept(state);
        if (music.slider().getValueIsAdjusting() || effects.slider().getValueIsAdjusting()) {
            return;
        }
        boolean saved = saveSettings.test(state);
        status.setText(saved ? "" : "บันทึกไม่ได้ · ใช้ค่าใหม่ในเกมรอบนี้");
        status.setVisible(!saved);
    }

    @Override
    public void doLayout() {
        double previousScale = scale;
        int previousX = originX;
        int previousY = originY;
        scale = Math.min((double) getWidth() / WIDTH, (double) getHeight() / HEIGHT);
        originX = (getWidth() - px(WIDTH)) / 2;
        originY = (getHeight() - px(HEIGHT)) / 2;
        if (scale != previousScale || originX != previousX || originY != previousY) {
            scene = null;
        }
        place(back, 30, 30, 190, 59, 25);
        placeRow(music, 0);
        placeRow(effects, ROW_GAP);
        place(status, 440, 552, 400, 34, 17);
    }

    private void placeRow(VolumeRow row, int y) {
        place(row.heading(), 382, 255 + y, 490, 59, 35);
        place(row.value(), 891, 260 + y, 109, 45, 32);
        place(row.slider(), 367, 306 + y, 648, 49, 17);
    }

    private void place(JComponent component, int x, int y, int width, int height, int fontSize) {
        component.setBounds(originX + px(x), originY + px(y), px(width), px(height));
        component.setFont(UiFonts.create(Font.BOLD, Math.max(1, px(fontSize))));
    }

    private int px(int value) {
        return (int) Math.round(value * scale);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (scale <= 0) {
            return;
        }
        Graphics2D canvas = (Graphics2D) graphics;
        double dpiX = canvas.getTransform().getScaleX();
        double dpiY = canvas.getTransform().getScaleY();
        int width = Math.max(1, (int) Math.ceil(getWidth() * dpiX));
        int height = Math.max(1, (int) Math.ceil(getHeight() * dpiY));
        if (scene == null || scene.getWidth() != width || scene.getHeight() != height) {
            scene = renderScene(width, height, dpiX, dpiY);
        }
        canvas.drawImage(scene, 0, 0, getWidth(), getHeight(), null);
    }

    private BufferedImage renderScene(int width, int height, double dpiX, double dpiY) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = image.createGraphics();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            canvas.drawImage(backdrop, 0, 0, width, height, null);
            canvas.scale(dpiX, dpiY);
            canvas.translate(originX, originY);
            canvas.scale(scale, scale);
            paintCard(canvas);
        } finally {
            canvas.dispose();
        }
        return image;
    }

    private void paintCard(Graphics2D canvas) {
        double logoScale = Math.min(485.0 / wordmark.getWidth(), 151.0 / wordmark.getHeight());
        int width = (int) Math.round(wordmark.getWidth() * logoScale);
        int height = (int) Math.round(wordmark.getHeight() * logoScale);
        canvas.drawImage(wordmark, (WIDTH - width) / 2, (154 - height) / 2, width, height, null);

        canvas.setColor(CREAM);
        canvas.fillRoundRect(234, 228, 812, 302, 53, 53);
        canvas.setColor(INK);
        canvas.setStroke(stroke(4));
        canvas.drawRoundRect(234, 228, 812, 302, 53, 53);
        canvas.setColor(DIVIDER);
        canvas.drawLine(279, 379, 1000, 379);
        canvas.setColor(BADGE);
        canvas.fillRoundRect(891, 263, 109, 40, 34, 34);
        canvas.fillRoundRect(891, 263 + ROW_GAP, 109, 40, 34, 34);
        paintIconTiles(canvas);
    }

    private static void paintIconTiles(Graphics2D canvas) {
        int x = 279;
        int y = 270;
        canvas.setColor(TILE);
        canvas.fillRoundRect(x, y, 79, 74, 36, 36);
        canvas.fillRoundRect(x, y + ROW_GAP, 79, 74, 36, 36);
        canvas.setColor(INK);
        canvas.setStroke(stroke(3.5f));
        canvas.drawRoundRect(x, y, 79, 74, 36, 36);
        canvas.drawRoundRect(x, y + ROW_GAP, 79, 74, 36, 36);

        Path2D note = new Path2D.Double();
        note.moveTo(308, 317);
        note.lineTo(308, 290);
        note.lineTo(337, 282);
        note.lineTo(337, 312);
        canvas.draw(note);
        canvas.drawLine(309, 299, 336, 291);
        canvas.drawOval(292, 311, 16, 16);
        canvas.drawOval(321, 306, 16, 16);

        Path2D speaker = new Path2D.Double();
        speaker.moveTo(296, 438);
        speaker.lineTo(309, 438);
        speaker.lineTo(323, 427);
        speaker.lineTo(323, 471);
        speaker.lineTo(309, 460);
        speaker.lineTo(296, 460);
        speaker.closePath();
        canvas.setColor(GOLD);
        canvas.fill(speaker);
        canvas.setColor(INK);
        canvas.draw(speaker);
        canvas.drawArc(318, 436, 23, 25, -59, 118);
        canvas.drawArc(324, 430, 27, 37, -58, 116);
    }

    private static BasicStroke stroke(float width) {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static BufferedImage load(String name) {
        String path = "/images/settings/" + name;
        try (InputStream stream = SettingsPanel.class.getResourceAsStream(path)) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) {
                throw new IOException("ไม่พบหรืออ่านภาพไม่ได้: " + path);
            }
            return image;
        } catch (IOException failure) {
            throw new IllegalStateException("โหลดภาพหน้าตั้งค่าเสียงไม่สำเร็จ: " + path, failure);
        }
    }

    private record VolumeRow(JLabel heading, JLabel value, JSlider slider) {
    }

    private static final class VolumeSliderUi extends BasicSliderUI {
        private static final Color TRACK = new Color(208, 205, 202);

        private VolumeSliderUi(JSlider slider) {
            super(slider);
        }

        @Override
        public void paintFocus(Graphics graphics) {
            // ซ่อนกรอบเส้นประของ Swing โดยยังรับโฟกัสจากแป้นพิมพ์ได้
        }

        @Override
        public void paintTrack(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int center = trackRect.y + trackRect.height / 2;
                int start = xPositionForValue(slider.getMinimum());
                int end = xPositionForValue(slider.getMaximum());
                int value = xPositionForValue(slider.getValue());
                float size = Math.max(8, slider.getHeight() * .42f);
                copy.setStroke(stroke(size * 1.39f));
                copy.setColor(INK);
                copy.drawLine(start, center, end, center);
                copy.setStroke(stroke(size));
                copy.setColor(TRACK);
                copy.drawLine(start, center, end, center);
                copy.setColor(GOLD);
                copy.drawLine(start, center, value, center);
            } finally {
                copy.dispose();
            }
        }

        @Override
        public void paintThumb(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int inset = Math.max(2, thumbRect.width / 11);
                int width = thumbRect.width - 2 * inset;
                int height = thumbRect.height - 2 * inset;
                copy.setColor(CREAM);
                copy.fillOval(thumbRect.x + inset, thumbRect.y + inset, width, height);
                copy.setColor(INK);
                copy.setStroke(stroke(inset + 1f));
                copy.drawOval(thumbRect.x + inset, thumbRect.y + inset, width, height);
            } finally {
                copy.dispose();
            }
        }

        @Override
        protected Dimension getThumbSize() {
            int size = Math.max(16, Math.round(slider.getHeight() * .98f));
            return new Dimension(size, size);
        }
    }
}
