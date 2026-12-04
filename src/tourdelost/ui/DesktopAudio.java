package tourdelost.ui;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Streams music, gameplay effects, and button hover feedback with software gains. */
final class DesktopAudio implements AudioPlayback, AutoCloseable {
    private static final AudioFormat FORMAT = new AudioFormat(22_050, 16, 1, true, false);
    private static final int CHUNK_FRAMES = 512;
    private static final int FADE_FRAMES = Math.round(FORMAT.getSampleRate() * 0.16f);
    private final AtomicReference<Cue> pending = new AtomicReference<>();
    private final AtomicBoolean pendingHover = new AtomicBoolean();
    private volatile SettingsViewState settings;
    private volatile MusicTrack requestedMusic = MusicTrack.MENU;
    private volatile boolean closed;
    private Thread worker;

    DesktopAudio(SettingsViewState settings) {
        this.settings = settings;
    }

    void start() {
        if (worker != null || closed) {
            return;
        }
        worker = new Thread(this::stream, "tour-de-lost-audio");
        worker.setDaemon(true);
        worker.start();
    }

    @Override
    public void update(SettingsViewState state) {
        settings = state;
    }

    @Override
    public void play(Cue cue) {
        if (settings.soundEffectVolume() > 0) {
            if (cue == Cue.HOVER) {
                pendingHover.set(true);
            } else {
                pending.set(cue);
            }
        }
    }

    @Override
    public void playMusic(MusicTrack track) {
        requestedMusic = track;
    }

    @Override
    public void close() {
        closed = true;
        if (worker != null) {
            worker.interrupt();
        }
    }

    private void stream() {
        try {
            short[] menu = read(MusicTrack.MENU.file());
            var music = new MusicLoop(menu, FADE_FRAMES);
            var effects = new EnumMap<Cue, short[]>(Cue.class);
            for (Cue cue : Cue.values()) {
                effects.put(cue, read(cue.file()));
            }
            try (var line = AudioSystem.getSourceDataLine(FORMAT)) {
                byte[] frames = new byte[CHUNK_FRAMES * FORMAT.getFrameSize()];
                line.open(FORMAT, frames.length * 4);
                line.start();
                MusicTrack selected = MusicTrack.MENU;
                short[] effect = new short[0];
                int effectIndex = 0;
                short[] hover = effects.get(Cue.HOVER);
                int hoverIndex = hover.length;
                while (!closed) {
                    MusicTrack request = requestedMusic;
                    if (request != selected && !music.isFading()) {
                        selected = request;
                        music.transitionTo(loadTrack(request, menu));
                    }
                    Cue next = pending.getAndSet(null);
                    if (next != null) {
                        effect = effects.get(next);
                        effectIndex = 0;
                    }
                    if (pendingHover.getAndSet(false)) {
                        hoverIndex = 0;
                    }
                    var volume = settings;
                    for (int offset = 0; offset < frames.length; offset += 2) {
                        int effectSample = effectIndex < effect.length ? effect[effectIndex++] : 0;
                        if (hoverIndex < hover.length) {
                            effectSample += hover[hoverIndex++];
                        }
                        short sample = mix(music.nextSample(), effectSample, volume);
                        frames[offset] = (byte) sample;
                        frames[offset + 1] = (byte) (sample >> 8);
                    }
                    line.write(frames, 0, frames.length);
                }
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                | IllegalArgumentException | SecurityException unavailable) {
            // Keep the game usable on systems without an audio output.
        }
    }

    private static short[] loadTrack(MusicTrack track, short[] menu) {
        if (track == MusicTrack.MENU) {
            return menu;
        }
        try {
            return read(track.file());
        } catch (IOException | UnsupportedAudioFileException unavailable) {
            System.getLogger(DesktopAudio.class.getName()).log(System.Logger.Level.WARNING,
                "Could not load level soundtrack " + track, unavailable);
            return menu;
        }
    }

    static short mix(short music, int effect, SettingsViewState volume) {
        int mixed = (music * volume.musicVolume() + effect * volume.soundEffectVolume()) / 100;
        return (short) Math.clamp(mixed, Short.MIN_VALUE, Short.MAX_VALUE);
    }

    static short[] read(String file) throws IOException, UnsupportedAudioFileException {
        try (var resource = DesktopAudio.class.getResourceAsStream("/sounds/" + file + ".wav")) {
            if (resource == null) {
                throw new IOException("Missing audio resource: " + file);
            }
            try (var input = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
                if (!FORMAT.matches(input.getFormat())) {
                    throw new IOException("Unexpected PCM format: " + file);
                }
                byte[] bytes = input.readAllBytes();
                if (bytes.length < FORMAT.getFrameSize() || bytes.length % FORMAT.getFrameSize() != 0) {
                    throw new IOException("Incomplete PCM frames: " + file);
                }
                var samples = new short[bytes.length / FORMAT.getFrameSize()];
                ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
                return samples;
            }
        }
    }
}
