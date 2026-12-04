package tourdelost.ui;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumMap;
import java.util.concurrent.atomic.AtomicReference;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Streams the music loop and one effect using independent software gains. */
final class DesktopAudio implements AudioPlayback, AutoCloseable {
    private static final AudioFormat FORMAT = new AudioFormat(22_050, 16, 1, true, false);
    private static final int CHUNK_FRAMES = 512;
    private final AtomicReference<Cue> pending = new AtomicReference<>();
    private volatile SettingsViewState settings;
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
            pending.set(cue);
        }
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
            short[] music = read("canal-morning");
            var effects = new EnumMap<Cue, short[]>(Cue.class);
            for (Cue cue : Cue.values()) {
                effects.put(cue, read(cue.file()));
            }
            try (var line = AudioSystem.getSourceDataLine(FORMAT)) {
                byte[] frames = new byte[CHUNK_FRAMES * FORMAT.getFrameSize()];
                line.open(FORMAT, frames.length * 4);
                line.start();
                int musicIndex = 0;
                short[] effect = new short[0];
                int effectIndex = 0;
                while (!closed) {
                    Cue next = pending.getAndSet(null);
                    if (next != null) {
                        effect = effects.get(next);
                        effectIndex = 0;
                    }
                    var volume = settings;
                    for (int offset = 0; offset < frames.length; offset += 2) {
                        short effectSample = effectIndex < effect.length ? effect[effectIndex++] : 0;
                        short sample = mix(music[musicIndex], effectSample, volume);
                        frames[offset] = (byte) sample;
                        frames[offset + 1] = (byte) (sample >> 8);
                        musicIndex = (musicIndex + 1) % music.length;
                    }
                    line.write(frames, 0, frames.length);
                }
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                | IllegalArgumentException | SecurityException unavailable) {
            // Keep the game usable on systems without an audio output.
        }
    }

    static short mix(short music, short effect, SettingsViewState volume) {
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
