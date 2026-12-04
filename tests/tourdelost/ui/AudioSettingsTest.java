package tourdelost.ui;

import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;

/** Verifies the settings controls against a disposable per-user settings file. */
public final class AudioSettingsTest {
    public static void main(String[] args) throws Exception {
        var folder = Files.createTempDirectory("tour-de-lost-audio-");
        var file = folder.resolve("audio.properties");
        try {
            var store = new AudioSettingsStore(file);
            require(store.load().equals(SettingsViewState.standard()), "Missing file should use defaults");
            Files.writeString(file, "music=200\neffects=31\n");
            require(store.load().equals(new SettingsViewState(70, 31)), "Invalid value should use its default");
            SwingUtilities.invokeAndWait(() -> checkControls(store));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(folder);
        }
        System.out.println("PASS audio settings apply, persist on release, reopen, and reset");
    }

    private static void checkControls(AudioSettingsStore store) {
        var settings = openSettings(store);
        var music = slider(settings, "ระดับเสียงเพลง");
        var effects = slider(settings, "ระดับเสียงเอฟเฟกต์");
        require(music.getValue() == 70 && effects.getValue() == 31, "Incorrect values on screen");

        music.setValueIsAdjusting(true);
        music.setValue(0);
        require(store.load().musicVolume() == 70, "Drag unexpectedly wrote settings to disk");
        music.setValueIsAdjusting(false);
        effects.setValue(45);
        require(store.load().equals(new SettingsViewState(0, 45)), "Settings not saved");

        settings = openSettings(store);
        require(slider(settings, "ระดับเสียงเพลง").getValue() == 0, "Mute did not survive reopening");
        require(slider(settings, "ระดับเสียงเอฟเฟกต์").getValue() == 45, "Effect volume did not survive reopening");
        button(settings, "คืนค่าระดับเสียงมาตรฐาน").doClick();
        require(store.load().equals(SettingsViewState.standard()), "Defaults not saved");
    }

    private static Component openSettings(AudioSettingsStore store) {
        var game = new GameContent(store.load(), store::save);
        button(game, "ตั้งค่า").doClick();
        return Arrays.stream(game.getComponents()).filter(SettingsPanel.class::isInstance)
            .filter(Component::isVisible).findFirst().orElseThrow();
    }

    private static JSlider slider(Component root, String name) {
        return components(root).filter(JSlider.class::isInstance).map(JSlider.class::cast)
            .filter(slider -> name.equals(slider.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
    }

    private static AbstractButton button(Component root, String name) {
        return components(root).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(button -> name.equals(button.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
    }

    private static Stream<Component> components(Component root) {
        if (root instanceof Container parent) {
            return Stream.concat(Stream.of(root), Arrays.stream(parent.getComponents()).flatMap(AudioSettingsTest::components));
        }
        return Stream.of(root);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
