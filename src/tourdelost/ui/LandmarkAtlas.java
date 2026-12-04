package tourdelost.ui;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Reads a four-column atlas and fits each transparent sprite to a landmark plate. */
final class LandmarkAtlas {
    private final BufferedImage image;
    private final BufferedImage[] cells = new BufferedImage[7];

    LandmarkAtlas(String path) {
        var resource = LandmarkAtlas.class.getResource(path);
        if (resource == null) {
            throw new IllegalStateException("Missing landmark atlas: " + path);
        }
        try {
            image = ImageIO.read(resource);
            if (image == null || !image.getColorModel().hasAlpha()) {
                throw new IllegalStateException("Landmark atlas must be a transparent PNG: " + path);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    CanalMapArt.Landmark landmark(int x, int y, int index) {
        if (cells[index] == null) {
            cells[index] = extract(index);
        }
        BufferedImage icon = cells[index];
        double scale = Math.min(186.0 / icon.getWidth(), 135.0 / icon.getHeight());
        return new CanalMapArt.Landmark(x, y, -icon.getWidth() / 2, -icon.getHeight(), icon, scale);
    }

    private BufferedImage extract(int index) {
        int width = image.getWidth() / 4;
        int height = image.getHeight() / 2;
        BufferedImage tile = image.getSubimage(index % 4 * width, index / 4 * height, width, height);
        int left = width;
        int top = height;
        int right = 0;
        int bottom = 0;
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                if ((tile.getRGB(col, row) >>> 24) >= 192) {
                    left = Math.min(left, col);
                    top = Math.min(top, row);
                    right = Math.max(right, col);
                    bottom = Math.max(bottom, row);
                }
            }
        }
        if (right < left || bottom < top) {
            throw new IllegalStateException("Missing landmark in atlas cell " + index);
        }
        return tile.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}
