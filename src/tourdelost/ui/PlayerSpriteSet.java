package tourdelost.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.imageio.ImageIO;

/** โหลดและแบ่ง sprite ตัวละครที่ใช้ร่วมกันระหว่างหน้า Title และ Gameplay */
record PlayerSpriteSet(List<BufferedImage> frames) {
    private static final String RESOURCE_PATH = "/images/player/student-sprites.png";
    private static final int FRAME_COUNT = 8;
    private static final int COLUMN_COUNT = 4;
    private static final int FRAME_WIDTH = 320;
    private static final int FRAME_HEIGHT = 360;

    PlayerSpriteSet {
        frames = List.copyOf(frames);
        if (frames.size() != FRAME_COUNT || frames.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Player sprite set requires eight frames.");
        }
    }

    static PlayerSpriteSet load() {
        URL resource = PlayerSpriteSet.class.getResource(RESOURCE_PATH);
        if (resource == null) {
            throw new IllegalStateException("Missing player sprite: " + RESOURCE_PATH);
        }
        try {
            BufferedImage spriteSheet = ImageIO.read(resource);
            if (spriteSheet == null) {
                throw new IllegalStateException("Unsupported player sprite: " + RESOURCE_PATH);
            }
            return new PlayerSpriteSet(createFrames(spriteSheet));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read player sprite: " + RESOURCE_PATH,
                exception);
        }
    }

    BufferedImage frame(int frameIndex) {
        if (frameIndex < 0 || frameIndex >= frames.size()) {
            throw new IllegalArgumentException("Player frame index must be between 0 and 7.");
        }
        return frames.get(frameIndex);
    }

    private static List<BufferedImage> createFrames(BufferedImage spriteSheet) {
        int cellWidth = spriteSheet.getWidth() / COLUMN_COUNT;
        int cellHeight = spriteSheet.getHeight() / 2;
        if (cellWidth <= 0 || cellHeight <= 0) {
            throw new IllegalArgumentException("Player sprite sheet dimensions are invalid.");
        }
        List<BufferedImage> frames = new ArrayList<>(FRAME_COUNT);
        for (int frameIndex = 0; frameIndex < FRAME_COUNT; frameIndex++) {
            int column = frameIndex % COLUMN_COUNT;
            int row = frameIndex / COLUMN_COUNT;
            BufferedImage frame = new BufferedImage(
                FRAME_WIDTH,
                FRAME_HEIGHT,
                BufferedImage.TYPE_INT_ARGB_PRE
            );
            Graphics2D graphics = frame.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
                graphics.drawImage(
                    spriteSheet,
                    0,
                    0,
                    FRAME_WIDTH,
                    FRAME_HEIGHT,
                    column * cellWidth,
                    row * cellHeight,
                    (column + 1) * cellWidth,
                    (row + 1) * cellHeight,
                    null
                );
            } finally {
                graphics.dispose();
            }
            frames.add(frame);
        }
        return frames;
    }
}
