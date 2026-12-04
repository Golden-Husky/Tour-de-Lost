package tourdelost.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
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
            checkSamplesAndMix();
            SwingUtilities.invokeAndWait(() -> checkControls(store));
            SwingUtilities.invokeAndWait(AudioSettingsTest::checkButtonHover);
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(folder);
        }
        System.out.println("PASS audio settings apply, persist on release, and reopen");
    }

    private static void checkControls(AudioSettingsStore store) {
        var audio = new RecordingAudio();
        var settings = openSettings(store, audio);
        var music = slider(settings, "ระดับเสียงเพลง");
        var effects = slider(settings, "ระดับเสียงเอฟเฟกต์");
        require(music.getValue() == 70 && effects.getValue() == 31, "Incorrect values on screen");

        music.setValueIsAdjusting(true);
        music.setValue(0);
        require(store.load().musicVolume() == 70, "Drag unexpectedly wrote settings to disk");
        require(audio.volume.musicVolume() == 0, "Music gain did not update while dragging");
        music.setValueIsAdjusting(false);
        effects.setValue(45);
        require(store.load().equals(new SettingsViewState(0, 45)), "Settings not saved");

        settings = openSettings(store, audio);
        require(slider(settings, "ระดับเสียงเพลง").getValue() == 0, "Mute did not survive reopening");
        require(slider(settings, "ระดับเสียงเอฟเฟกต์").getValue() == 45, "Effect volume did not survive reopening");
        require(components(settings).filter(AbstractButton.class::isInstance).count() == 1,
            "Audio settings should only have the Back button and volume sliders");
        require(button(settings, "ย้อนกลับไปหน้าเริ่มเกม").isEnabled(), "Back button should be available");
        slider(settings, "ระดับเสียงเอฟเฟกต์").setValue(100);
        require(audio.volume.equals(new SettingsViewState(0, 100)), "Effect gain did not update independently");
        require(store.load().equals(new SettingsViewState(0, 100)), "Maximum effect volume was not saved");
    }

    private static void checkSamplesAndMix() throws Exception {
        var signatures = new HashSet<Integer>();
        for (var track : MusicTrack.values()) {
            short[] samples = DesktopAudio.read(track.file());
            require(samples.length >= 22_050 * 10, "Music loop is shorter than ten seconds: " + track);
            require(signatures.add(Arrays.hashCode(samples)), "Duplicate audio for " + track);
            require(Math.abs(samples[0] - samples[samples.length - 1]) < 2500, "Abrupt loop boundary: " + track);
        }
        var loop = new MusicLoop(new short[] {10, 20, 30, 40}, 4);
        require(loop.nextSample() == 10, "Music loop should start with its first sample");
        loop.transitionTo(new short[] {100, 100, 100, 100, 90});
        require(loop.isFading(), "Playback should fade between tracks");
        for (int sample : new int[] {20, 47, 70, 77, 90, 100}) {
            require(loop.nextSample() == sample, "Crossfade or loop cursor mismatch: " + sample);
        }
        require(!loop.isFading(), "Crossfade should release the old track");
        for (var cue : AudioPlayback.Cue.values()) {
            require(DesktopAudio.read(cue.file()).length > 0, "Empty effect: " + cue);
        }
        short[] hover = DesktopAudio.read(AudioPlayback.Cue.HOVER.file());
        short[] click = DesktopAudio.read(AudioPlayback.Cue.ACTION.file());
        require(hover.length < click.length && !Arrays.equals(hover, click),
            "Hover must be a separate short cue");
        require(DesktopAudio.mix((short) 6000, (short) 12000, new SettingsViewState(50, 0)) == 3000,
            "Music and effect levels are not independent");
        require(DesktopAudio.mix((short) 6000, (short) 12000, new SettingsViewState(0, 50)) == 6000,
            "Music did not mute independently");
        require(DesktopAudio.mix(Short.MAX_VALUE, Short.MAX_VALUE, new SettingsViewState(100, 100)) == Short.MAX_VALUE,
            "Mixer overflow");
    }

    private static void checkButtonHover() {
        var audio = new RecordingAudio();
        var game = new GameContent(SettingsViewState.standard(), state -> true, audio);
        var maps = button(game, "เลือกด่าน");
        hover(maps);
        require(audio.cue == AudioPlayback.Cue.HOVER, "Lobby image button did not play hover");
        maps.doClick();
        require(audio.cue == AudioPlayback.Cue.ACTION, "Click did not keep its original cue");

        var card = button(game, "เลือกด่าน L01");
        hover(card);
        require(audio.cue == AudioPlayback.Cue.HOVER, "Map card did not play hover");
        audio.cue = null;
        var disabled = button(game, "แผนที่ก่อนหน้า");
        require(!disabled.isEnabled(), "Previous arrow must start disabled");
        hover(disabled);
        require(audio.cue == null, "Disabled button played hover");
        hover(button(game, "กลับหน้าเริ่มเกม"));
        require(audio.cue == AudioPlayback.Cue.HOVER, "Shared Swing button did not play hover");
    }

    private static void hover(AbstractButton button) {
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_ENTERED,
            System.currentTimeMillis(), 0, 1, 1, 0, false, MouseEvent.NOBUTTON));
    }

    private static final class RecordingAudio implements AudioPlayback {
        private SettingsViewState volume;
        private Cue cue;

        @Override public void update(SettingsViewState state) { volume = state; }
        @Override public void play(Cue next) { cue = next; }
        @Override public void playMusic(MusicTrack track) { }
    }

    private static Component openSettings(AudioSettingsStore store, AudioPlayback audio) {
        var game = new GameContent(store.load(), store::save, audio);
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
