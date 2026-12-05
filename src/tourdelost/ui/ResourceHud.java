package tourdelost.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Serial;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.JLabel;

/** Floating mission resource or progress counter above the sidebar. */
final class ResourceHud extends JLabel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final Color TEXT_OUTLINE = new Color(0xFFF8E6);
    private static final int ICON_GAP = 7;
    private static final int PIP_PITCH = 17;
    private static final int PIP_SIZE = 15;
    private static final Pattern FRACTION = Pattern.compile("\\s*(\\d+)\\s*/\\s*(\\d+)\\s*");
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
        String value = asset.progress ? "" : resource.map(GameplayViewState.ResourceItem::displayValue).orElse("");
        var counts = FRACTION.matcher(value);
        boolean numeric = counts.matches();
        remaining = numeric ? Integer.parseInt(counts.group(1)) : 0;
        capacity = numeric ? Integer.parseInt(counts.group(2)) : 0;
        setText(caption);
        setToolTipText(caption);
        getAccessibleContext().setAccessibleDescription(caption);
        setVisible(!caption.isBlank());
        repaint();
    }

    int remaining() { return remaining; }
    int capacity() { return capacity; }
    String assetName() { return asset == null ? "" : asset.fileName; }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (asset == null || getText().isBlank() || getWidth() <= 0 || getHeight() <= 0) return;

        int maxColumns = Math.max(1, (getWidth() - 12) / PIP_PITCH);
        int rows = capacity > 1 ? Math.ceilDiv(capacity, maxColumns) : 0;
        int captionHeight = getHeight() - rows * PIP_PITCH;
        int iconSize = Math.clamp(captionHeight - 4, 18, 44);
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            paintCaption(copy, captionHeight, iconSize);
            if (rows > 0) paintPips(copy, captionHeight, Math.ceilDiv(capacity, rows));
        } finally {
            copy.dispose();
        }
    }

    private void paintCaption(Graphics2D graphics, int height, int iconSize) {
        int fontSize = height < 37 ? 16 : 19;
        Font font = UiFonts.create(Font.BOLD, fontSize);
        var context = graphics.getFontRenderContext();
        var label = new TextLayout(getText(), font, context);
        int available = Math.max(1, getWidth() - iconSize - ICON_GAP - 12);
        if (label.getAdvance() > available) {
            label = new TextLayout(getText(), font.deriveFont(fontSize * available / label.getAdvance()), context);
        }
        int left = (int) Math.round((getWidth() - iconSize - ICON_GAP - label.getAdvance()) / 2.0);
        double baseline = (height + label.getAscent() - label.getDescent()) / 2;
        graphics.drawImage(asset.image, left, (height - iconSize) / 2, iconSize, iconSize, null);
        var outline = label.getOutline(AffineTransform.getTranslateInstance(left + iconSize + ICON_GAP, baseline));
        graphics.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.setColor(TEXT_OUTLINE);
        graphics.draw(outline);
        graphics.setColor(CanalMapArt.INK);
        graphics.fill(outline);
    }

    private void paintPips(Graphics2D graphics, int top, int columns) {
        var filled = graphics.getComposite();
        var spent = AlphaComposite.SrcOver.derive(.32f);
        for (int index = 0; index < capacity; index++) {
            int column = index % columns;
            int row = index / columns;
            int rowCount = Math.min(columns, capacity - row * columns);
            int left = (getWidth() - ((rowCount - 1) * PIP_PITCH + PIP_SIZE)) / 2;
            graphics.setComposite(index < remaining ? filled : spent);
            graphics.drawImage(asset.image, left + column * PIP_PITCH, top + row * PIP_PITCH,
                PIP_SIZE, PIP_SIZE, null);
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
