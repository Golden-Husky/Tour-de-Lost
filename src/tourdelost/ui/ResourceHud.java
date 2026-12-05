package tourdelost.ui;

import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Serial;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

/** Floating mission resource or progress counter above the sidebar. */
final class ResourceHud extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int ICON_SIZE = 44;
    private static final int GAP = 4;
    static final int MAX_HEIGHT = 2 * ICON_SIZE + GAP;
    private static final Pattern FRACTION = Pattern.compile("(-?\\d+)\\s*/\\s*(\\d+)\\s*$");
    private final Asset asset;
    private int remaining;
    private int capacity;

    ResourceHud(String levelId) {
        asset = switch (levelId) {
            case "L01", "L04", "L05" -> Asset.BOLT;
            case "L02" -> Asset.ROAD;
            case "L03", "L09" -> Asset.CHECKLIST;
            case "L06", "L08" -> Asset.WATER;
            case "L07" -> Asset.VALVE;
            case "L11" -> Asset.FUSE;
            case "L12" -> Asset.CHECKPOINT;
            case "L13" -> Asset.TOOLBOX;
            case "L14" -> Asset.CONNECTION;
            default -> null;
        };
        setOpaque(false);
        setVisible(false);
        getAccessibleContext().setAccessibleName("ตัวนับภารกิจ");
    }

    void update(GameplayViewState state) {
        if (asset == null) return;

        var resource = state.resources().stream().findFirst();
        String caption = asset.progress ? state.progress().stream().findFirst().orElse("")
            : resource.map(item -> item.label() + " " + item.displayValue()).orElse("");
        var counts = FRACTION.matcher(caption);
        boolean numeric = counts.find();
        remaining = numeric ? Integer.parseInt(counts.group(1)) : 0;
        capacity = numeric ? Integer.parseInt(counts.group(2)) : 0;
        getAccessibleContext().setAccessibleDescription(caption);
        setVisible(iconCount() > 0);
        repaint();
    }

    int remaining() { return remaining; }
    int capacity() { return capacity; }
    String assetName() { return asset == null ? "" : asset.fileName; }

    int preferredWidth(int availableHeight) {
        int columns = Math.ceilDiv(iconCount(), 2);
        int size = Math.min(ICON_SIZE, (availableHeight - GAP) / 2);
        return columns > 0 ? span(columns, size) : 0;
    }

    IconGrid gridFor(int width, int height) {
        int count = iconCount();
        if (count == 0) return new IconGrid(0, 0, 0);
        int rows = count == 1 || span(count, ICON_SIZE) <= width ? 1 : 2;
        int columns = Math.ceilDiv(count, rows);
        int size = Math.min(ICON_SIZE, Math.min((width - GAP * (columns - 1)) / columns,
            (height - GAP * (rows - 1)) / rows));
        return new IconGrid(columns, rows, Math.max(0, size));
    }

    private int iconCount() {
        return Math.max(capacity, remaining);
    }

    private static int span(int count, int size) {
        return count * size + (count - 1) * GAP;
    }

    record IconGrid(int columns, int rows, int size) {
        int height() {
            return rows > 0 ? span(rows, size) : 0;
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        var grid = gridFor(getWidth(), getHeight());
        if (grid.size() == 0) return;

        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int pitch = grid.size() + GAP;
            int top = (getHeight() - grid.height()) / 2;
            var filled = copy.getComposite();
            var empty = AlphaComposite.SrcOver.derive(.32f);
            for (int index = 0; index < iconCount(); index++) {
                int column = index % grid.columns();
                int row = index / grid.columns();
                int rowCount = Math.min(grid.columns(), iconCount() - row * grid.columns());
                int left = (getWidth() - span(rowCount, grid.size())) / 2;
                copy.setComposite(index < remaining ? filled : empty);
                copy.drawImage(asset.image, left + column * pitch, top + row * pitch,
                    grid.size(), grid.size(), null);
            }
        } finally {
            copy.dispose();
        }
    }

    private enum Asset {
        BOLT("bolt"), ROAD("road"), CHECKLIST("checklist", true), WATER("water", true),
        VALVE("valve"), FUSE("fuse"), CHECKPOINT("checkpoint"), TOOLBOX("toolbox"), CONNECTION("connection");

        private final String fileName;
        private final boolean progress;
        private final BufferedImage image;

        Asset(String fileName) {
            this(fileName, false);
        }

        Asset(String fileName, boolean progress) {
            this.fileName = fileName;
            this.progress = progress;
            String path = "/images/hud/" + fileName + ".png";
            try (var stream = ResourceHud.class.getResourceAsStream(path)) {
                image = stream == null ? null : ImageIO.read(stream);
                if (image == null) throw new IOException("Missing or unreadable sprite");
            } catch (IOException failure) {
                throw new IllegalStateException("Cannot load HUD image " + path, failure);
            }
        }
    }
}
