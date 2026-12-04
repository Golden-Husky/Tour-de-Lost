package tourdelost.ui;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Per-user settings for the desktop launcher. */
final class AudioSettingsStore {
    private static final String MUSIC = "music";
    private static final String EFFECTS = "effects";
    private final Path file;

    AudioSettingsStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    static AudioSettingsStore forCurrentUser() {
        return new AudioSettingsStore(userDataFolder().resolve("audio.properties"));
    }

    static Path userDataFolder() {
        String localAppData = System.getenv("LOCALAPPDATA");
        return localAppData == null || localAppData.isBlank()
            ? Path.of(System.getProperty("user.home"), ".tour-de-lost")
            : Path.of(localAppData, "Tour de Lost");
    }

    SettingsViewState load() {
        var defaults = SettingsViewState.standard();
        var values = new Properties();
        try (var input = Files.newInputStream(file)) {
            values.load(input);
        } catch (IOException | IllegalArgumentException | SecurityException unavailable) {
            return defaults;
        }
        return new SettingsViewState(volume(values, MUSIC, defaults.musicVolume()),
            volume(values, EFFECTS, defaults.soundEffectVolume()));
    }

    boolean save(SettingsViewState state) {
        var values = new Properties();
        values.setProperty(MUSIC, Integer.toString(state.musicVolume()));
        values.setProperty(EFFECTS, Integer.toString(state.soundEffectVolume()));
        try {
            Path folder = Files.createDirectories(file.getParent());
            Path temporary = Files.createTempFile(folder, "audio-", ".tmp");
            try {
                try (var output = Files.newOutputStream(temporary)) {
                    values.store(output, "Tour de Lost audio");
                }
                try {
                    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            return true;
        } catch (IOException | SecurityException unavailable) {
            return false;
        }
    }

    private static int volume(Properties values, String key, int fallback) {
        try {
            int value = Integer.parseInt(values.getProperty(key, ""));
            return value >= 0 && value <= 100 ? value : fallback;
        } catch (NumberFormatException invalid) {
            return fallback;
        }
    }
}
