package tourdelost.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import tourdelost.game.GameSession;
import tourdelost.game.Levels;
import tourdelost.game.Level;
import tourdelost.game.mission.Mission.EdgeNote;
import tourdelost.world.Edge;

/** Verifies every atlas cell, landmark hit target and mission overlay on the illustrated boards. */
public final class CountryMapArtTest {
    public static void main(String[] args) throws Exception {
        Path output = args.length == 0 ? null : Path.of(args[0]);
        if (output != null) Files.createDirectories(output);
        SwingUtilities.invokeAndWait(() -> {
            var sheet = new BufferedImage(1440, 5 * 300, BufferedImage.TYPE_INT_RGB);
            var contact = sheet.createGraphics();
            contact.setColor(new Color(0x172a37));
            contact.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            var terrainHashes = new java.util.HashSet<Integer>();
            for (int number = 1; number <= 15; number++) {
                String id = String.format(Locale.ROOT, "L%02d", number);
                var level = Levels.find(id).orElseThrow();
                var session = new GameSession(level);
                session.restart();
                var art = CanalMapArt.forLevel(id);
                int[] terrain = renderTerrain(art);
                if (!Arrays.equals(terrain, renderTerrain(art)) || !terrainHashes.add(Arrays.hashCode(terrain))) {
                    throw new AssertionError("Terrain must be stable and distinct for " + id);
                }
                checkScenery(id);
                int[] baseline = renderBoard(art, level, List.of(), Map.of(), Set.of());
                var missionEdge = level.map().graph().edges().stream()
                    .filter(edge -> edge.type() != Edge.Type.ROAD).findFirst();
                missionEdge.ifPresent(edge -> {
                    int[] highlighted = renderBoard(art, level, List.of(), Map.of(), Set.of(edge.id()));
                    requireChanged(baseline, highlighted, id + " selected connection");
                    if (edge.type() == Edge.Type.PIPE) {
                        requireChanged(baseline, renderBoard(art, level, List.of(),
                            Map.of(edge.id(), new EdgeNote("1/9", false)), Set.of()), id + " live pipe label");
                        requireChanged(baseline, renderBoard(art, level, List.of(),
                            Map.of(edge.id(), new EdgeNote("ปิด", true)), Set.of()), id + " closed pipe");
                    }
                });
                if (!level.map().candidateRoads().isEmpty()) {
                    requireChanged(baseline, renderBoard(art, level, level.map().candidateRoads(), Map.of(), Set.of()),
                        id + " candidate roads");
                }
                for (Dimension size : List.of(new Dimension(678,501), new Dimension(1200,941))) {
                    for (var node : level.map().graph().nodes()) {
                        var center = art.center(node.id(), size.width, size.height);
                        if (!art.findNodeAt(new Point((int) center.x, (int) center.y), size.width, size.height,
                            level.map().graph()).orElseThrow().equals(node.id())) {
                            throw new AssertionError(id + " wrong hit target for " + node.id());
                        }
                    }
                }
                var state = new GameplayViewState(level.title(), level.story(), level.name()+"\n"+level.objective(),
                    session.node(), session.resources().stream().map(r -> new GameplayViewState.ResourceItem(r.label(),r.value())).toList(),
                    session.progress().stream().map(p -> new GameplayViewState.MissionItem(p, GameplayViewState.MissionStatus.ACTIVE)).toList(),
                    session.actions().stream().map(a -> new GameplayViewState.ActionItem(a.id(),a.label(),a.enabled()
                        ? GameplayViewState.ActionAvailability.AVAILABLE : GameplayViewState.ActionAvailability.DISABLED)).toList(),
                    session.message(), GameplayViewState.MissionOutcome.IN_PROGRESS, false);
                var panel = new GameplayShellPanel(id, CityTheme.forLevel(id), session.visibleGraph(), state,
                    node -> {}, action -> {}, () -> {}, () -> {}, () -> {}, () -> {});
                panel.updateView(session.visibleGraph(),state,level.places(),session.mapMarks(),session.travelHistory());
                panel.setSize(1672,941);
                GameplayLayoutTest.layout(panel);
                var image = new BufferedImage(1672,941,BufferedImage.TYPE_INT_RGB);
                var graphics = image.createGraphics();
                panel.paint(graphics);
                graphics.dispose();
                if (output != null) {
                    try { ImageIO.write(image,"png",output.resolve(id+".png").toFile()); }
                    catch (java.io.IOException failure) { throw new java.io.UncheckedIOException(failure); }
                }
                int index = number - 1;
                int x = index % 3 * 480;
                int y = index / 3 * 300;
                contact.drawImage(image,x,y+25,480,270,null);
                contact.setColor(Color.WHITE);
                contact.setFont(new Font(Font.SANS_SERIF,Font.BOLD,16));
                contact.drawString(level.title(),x+12,y+19);
                panel.deactivate();
                System.out.println("PASS illustrated landmarks, hit targets and overlays " + id);
            }
            contact.dispose();
            if (output != null) {
                try { ImageIO.write(sheet,"png",output.resolve("all-country-maps.png").toFile()); }
                catch (java.io.IOException failure) { throw new java.io.UncheckedIOException(failure); }
            }
        });
    }

    private static int[] renderBoard(CanalMapArt art, Level level, List<Edge> candidates,
                                     Map<String, EdgeNote> notes, Set<String> selected) {
        var image = new BufferedImage(1200,941,BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        art.paintBoard(graphics,level.map().graph(),level.places(),level.map().startNodeId(),null,
            List.of(),Set.of(),selected,candidates,notes);
        graphics.dispose();
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }

    private static void checkScenery(String id) {
        int width = 944, height = 501;
        var bounds = PixelMapBackdrop.activityBounds(id,width,height);
        int[] previous = null;
        for (int frame : new int[]{0,7}) {
            var image = new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
            var g = image.createGraphics();
            g.scale(width / (double) CanalMapArt.WIDTH,height / (double) CanalMapArt.HEIGHT);
            PixelMapBackdrop.paintActivity(g,id,frame);
            g.dispose();
            int[] pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
            for (int i = 0; i < pixels.length; i++) {
                if (pixels[i] != 0 && !bounds.contains(i % width,i / width))
                    throw new AssertionError("Scenery outside repaint area: " + id);
            }
            if (previous != null) requireChanged(previous,pixels,id + " ambient movement");
            previous = pixels;
        }
    }

    private static int[] renderTerrain(CanalMapArt art) {
        var image = new BufferedImage(1672,941,BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        art.paintBackdrop(graphics,1672,941);
        graphics.dispose();
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        for (int pixel : pixels) {
            if ((pixel >>> 24) != 255) throw new AssertionError("Terrain contains a transparent gap");
        }
        return pixels;
    }

    private static void requireChanged(int[] before, int[] after, String description) {
        if (Arrays.equals(before,after)) throw new AssertionError("Missing illustrated overlay: " + description);
    }
}
