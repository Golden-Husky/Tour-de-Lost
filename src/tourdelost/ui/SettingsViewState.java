package tourdelost.ui;

/** ค่าที่หน้าตั้งค่าใช้แสดงผลโดยไม่รับผิดชอบการบันทึกหรือระบบเสียงจริง */
record SettingsViewState(
    int musicVolume,
    int soundEffectVolume
) {
    SettingsViewState {
        validateVolume(musicVolume, "musicVolume");
        validateVolume(soundEffectVolume, "soundEffectVolume");
    }

    static SettingsViewState standard() {
        return new SettingsViewState(70, 80);
    }

    private static void validateVolume(int volume, String fieldName) {
        if (volume < 0 || volume > 100) {
            throw new IllegalArgumentException(fieldName + " must be between 0 and 100.");
        }
    }
}
