package tourdelost.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

/** หน้าตั้งค่าเสียงที่ส่งค่าผ่าน callback โดยไม่บันทึกหรือควบคุมระบบเสียงเอง */
final class SettingsPanel extends ScreenBackgroundPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(11, 40, 67);
    private static final Color GREEN = new Color(28, 102, 78);

    private final transient Consumer<SettingsViewState> settingsChangedAction;
    private final JSlider musicSlider;
    private final JSlider soundEffectSlider;
    private final JLabel musicValueLabel;
    private final JLabel soundEffectValueLabel;
    private final JLabel statusLabel;
    private boolean suppressChangeEvents;

    SettingsPanel(
        SettingsViewState initialState,
        Consumer<SettingsViewState> settingsChangedAction,
        Runnable backAction
    ) {
        Objects.requireNonNull(initialState, "initialState");
        this.settingsChangedAction = Objects.requireNonNull(
            settingsChangedAction,
            "settingsChangedAction"
        );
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
        statusLabel = createStatusLabel();
        add(createFooter(resetButton, statusLabel), BorderLayout.SOUTH);

        applyState(initialState);
        installChangeListeners();
    }

    void updateView(SettingsViewState state) {
        applyState(Objects.requireNonNull(state, "state"));
        statusLabel.setText("อัปเดตระดับเสียงที่แสดงจากระบบแล้ว");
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

        JLabel sectionTitle = new JLabel("เสียง");
        sectionTitle.setForeground(NAVY);
        sectionTitle.setFont(UiFonts.create(Font.BOLD, 28));
        sectionTitle.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea detailArea = createTextArea(
            "ปรับระดับเสียงเพลงและเสียงเอฟเฟกต์ "
                + "ค่าที่เปลี่ยนจะถูกส่งให้ระบบเสียงผ่าน callback ภายหลัง",
            Font.PLAIN,
            17,
            2
        );
        detailArea.setForeground(new Color(49, 61, 70));
        detailArea.setAlignmentX(LEFT_ALIGNMENT);
        detailArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        card.add(sectionTitle);
        card.add(Box.createVerticalStrut(6));
        card.add(detailArea);
        card.add(Box.createVerticalStrut(24));
        card.add(createSliderRow("เพลงประกอบ", musicSlider, musicValueLabel));
        card.add(Box.createVerticalStrut(20));
        card.add(createSliderRow(
            "เสียงเอฟเฟกต์",
            soundEffectSlider,
            soundEffectValueLabel
        ));
        card.add(Box.createVerticalStrut(20));
        card.add(createNoteArea(
            "หน้าจอนี้ส่งค่าผ่าน callback เท่านั้น "
                + "จึงยังไม่เปิด ปิด หรือบันทึกเสียงลงเครื่อง"
        ));

        JPanel area = new JPanel(new GridBagLayout());
        area.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(4, 130, 4, 130);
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

    private static JTextArea createNoteArea(String text) {
        JTextArea note = createTextArea(text, Font.BOLD, 14, 2);
        note.setOpaque(true);
        note.setBackground(new Color(228, 244, 235));
        note.setForeground(GREEN);
        note.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        note.setAlignmentX(LEFT_ALIGNMENT);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        return note;
    }

    private static JSlider createVolumeSlider(String accessibleName) {
        JSlider slider = new JSlider(0, 100);
        slider.setOpaque(false);
        slider.setMajorTickSpacing(25);
        slider.setPaintTicks(true);
        slider.setFocusable(true);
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
            "ค่าตัวอย่างยังไม่ถูกบันทึกถาวร",
            SwingConstants.CENTER
        );
        label.setOpaque(true);
        label.setBackground(new Color(11, 40, 67, 225));
        label.setForeground(Color.WHITE);
        label.setFont(UiFonts.create(Font.BOLD, 15));
        label.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        return label;
    }

    private static JPanel createFooter(UiButton resetButton, JLabel statusLabel) {
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(resetButton.getPreferredSize());

        JPanel footer = new JPanel(new BorderLayout(18, 0));
        footer.setOpaque(false);
        footer.add(spacer, BorderLayout.WEST);
        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(resetButton, BorderLayout.EAST);
        return footer;
    }

    private static JTextArea createTextArea(String text, int style, int size, int rows) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiFonts.create(style, size));
        area.setRows(rows);
        area.setBorder(null);
        return area;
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
        statusLabel.setText("ส่งระดับเสียงผ่าน callback แล้ว • รอระบบจริงเชื่อมต่อ");
        settingsChangedAction.accept(state);
    }

    private void resetSettings() {
        SettingsViewState state = SettingsViewState.standard();
        applyState(state);
        statusLabel.setText("คืนระดับเสียงเริ่มต้นแล้ว • ส่งค่าผ่าน callback แล้ว");
        settingsChangedAction.accept(state);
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
}
