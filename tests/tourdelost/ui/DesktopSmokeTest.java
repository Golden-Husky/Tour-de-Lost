package tourdelost.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JTextArea;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import tourdelost.game.Levels;

/** Exercises the actual JFrame and Swing hit-testing without moving the system pointer. */
public final class DesktopSmokeTest {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("A Windows desktop is required for this test");
        }
        Path snapshots = args.length == 0 ? null : Files.createDirectories(Path.of(args[0]));
        var create = new FutureTask<>(GameWindow::new);
        SwingUtilities.invokeLater(create);
        GameWindow window = create.get(10, TimeUnit.SECONDS);
        try {
            GameContent game = (GameContent) window.getContentPane();
            SwingUtilities.invokeAndWait(() -> {
                require(window.isDisplayable(), "Game window has no desktop peer");
                GamePanel title = (GamePanel) visibleCard(game);
                title.getActionMap().get("skipIntro").actionPerformed(new ActionEvent(title, 0, "skipIntro"));
            });
            waitForMenu(game);
            var resize = new FutureTask<>(() -> {
                var normal = window.getSize();
                window.setSize(window.getMinimumSize());
                window.validate();
                return normal;
            });
            SwingUtilities.invokeLater(resize);
            var normal = resize.get(5, TimeUnit.SECONDS);
            checkScreens(game, snapshots == null ? null : snapshots.resolve("minimum"));

            SwingUtilities.invokeAndWait(() -> {
                window.setSize(normal);
                window.validate();
            });
            checkScreens(game, snapshots == null ? null : snapshots.resolve("normal"));
        } finally {
            SwingUtilities.invokeAndWait(window::dispose);
        }
        System.out.println("PASS Windows JFrame: title clicks, settings, and all 15 stories, maps and start buttons at two sizes");
    }

    private static void waitForMenu(GameContent game) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        while (System.nanoTime() < deadline) {
            var ready = new FutureTask<>(() -> {
                layout(game);
                var button = button(game, "ตั้งค่า");
                return button.isVisible() && button.getX() + button.getWidth() < game.getWidth();
            });
            SwingUtilities.invokeLater(ready);
            if (ready.get(2, TimeUnit.SECONDS)) {
                return;
            }
            Thread.sleep(40);
        }
        throw new AssertionError("Title menu did not settle");
    }

    private static void checkScreens(GameContent game, Path snapshots) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            click(game, "เริ่มเกม");
            require(visibleCard(game) instanceof GameplayShellPanel, "Quick start did not open gameplay");
            checkIntro(game, "L01");
            click(game, "เริ่มภารกิจ");
            click(game, "ย้อนกลับไปหน้าก่อนหน้า");
            click(game, "ตั้งค่า");
            require(visibleCard(game) instanceof SettingsPanel, "Settings did not open");
            layout(game);
        });
        SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, "settings"));
        checkLevelCards(game, snapshots);
    }

    private static void checkLevelCards(GameContent game, Path snapshots) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            click(game, "ย้อนกลับไปหน้าเริ่มเกม");
            click(game, "เลือกด่าน");
            require(visibleCard(game) instanceof LevelSelectPanel, "Level selector did not open");
        });
        SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, "level-select"));

        for (int index = 1; index <= 15; index++) {
            String id = String.format(Locale.ROOT, "L%02d", index);
            SwingUtilities.invokeAndWait(() -> {
                click(game, "เลือกด่าน " + id);
                require(visibleCard(game) instanceof GameplayShellPanel, "Did not open " + id);
                checkIntro(game, id);
                layout(game);
            });
            SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, id + "-intro"));
            SwingUtilities.invokeAndWait(() -> {
                click(game, "เริ่มภารกิจ");
                layout(game);
            });
            SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, id));
            SwingUtilities.invokeAndWait(() -> click(game, "ย้อนกลับไปหน้าก่อนหน้า"));
        }
        SwingUtilities.invokeAndWait(() -> click(game, "กลับหน้าเริ่มเกม"));
    }

    private static void checkIntro(GameContent game, String id) {
        layout(game);
        var level = Levels.find(id).orElseThrow();
        var story = displayedText(game, "เรื่องราว");
        var objective = displayedText(game, "เป้าหมาย");
        require(compactText(story.getText()).equals(compactText(level.story())) && !level.story().isBlank(),
            "Wrong story for " + id);
        require(compactText(objective.getText()).contains(compactText(level.objective())),
            "Wrong objective for " + id);
        for (JTextArea area : new JTextArea[] {story, objective}) {
            var viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, area);
            var bounds = SwingUtilities.convertRectangle(area.getParent(), area.getBounds(), viewport.getView());
            require(area.isVisible() && area.getParent().isVisible() && viewport.getViewRect().contains(bounds),
                area.getAccessibleContext().getAccessibleName() + " is clipped at " + game.getSize() + " in " + id);
        }

        var map = descendants(visibleCard(game)).filter(GraphMapPanel.class::isInstance).findFirst().orElseThrow();
        require(map.isVisible() && map.getWidth() > 0 && map.getHeight() > 0, "No visible map for " + id);
    }

    private static JTextArea displayedText(GameContent game, String name) {
        return descendants(visibleCard(game)).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
            .filter(area -> name.equals(area.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow(() -> new AssertionError("Missing " + name));
    }

    private static String compactText(String text) {
        return text.replaceAll("\\s+", "");
    }

    private static void snapshot(GameContent game, Path snapshots, String name) {
        requireVisibleButtonText(game, name);
        if (snapshots == null) {
            return;
        }
        layout(game);
        var image = new BufferedImage(game.getWidth(), game.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            game.printAll(graphics);
            Files.createDirectories(snapshots);
            ImageIO.write(image, "png", snapshots.resolve(name + ".png").toFile());
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        } finally {
            graphics.dispose();
        }
    }

    private static void requireVisibleButtonText(GameContent game, String screenName) {
        descendants(visibleCard(game))
            .filter(UiButton.class::isInstance)
            .map(UiButton.class::cast)
            .filter(Component::isVisible)
            .forEach(button -> {
                String text = button.getText();
                require(text != null && !text.isBlank(),
                    "Visible button has no text on " + screenName + ": "
                        + button.getAccessibleContext().getAccessibleName());
                require(!text.toLowerCase(Locale.ROOT).contains("<html>"),
                    "Visible button exposes HTML markup on " + screenName + ": " + text);
            });
    }

    private static void click(GameContent game, String name) {
        layout(game);
        var button = button(game, name);
        int x = button.getWidth() / 2;
        int y = button.getHeight() / 2;
        var point = SwingUtilities.convertPoint(button, x, y, game);
        require(button.isVisible() && button.isEnabled() &&
                SwingUtilities.getDeepestComponentAt(game, point.x, point.y) == button,
            "Button did not receive the mouse at its center: " + name);
        long time = System.currentTimeMillis();
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_PRESSED, time,
            MouseEvent.BUTTON1_DOWN_MASK, x, y, point.x, point.y, 1, false, MouseEvent.BUTTON1));
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_RELEASED, time,
            0, x, y, point.x, point.y, 1, false, MouseEvent.BUTTON1));
    }

    private static void layout(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child.isVisible() && child instanceof Container panel) {
                layout(panel);
            }
        }
    }

    private static Component visibleCard(GameContent game) {
        return Arrays.stream(game.getComponents()).filter(Component::isVisible).findFirst().orElseThrow();
    }

    private static AbstractButton button(GameContent game, String name) {
        return descendants(visibleCard(game)).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(child -> name.equals(child.getText()) || name.equals(child.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow(() -> new AssertionError("Missing button: " + name));
    }

    private static Stream<Component> descendants(Component root) {
        return root instanceof Container panel
            ? Stream.concat(Stream.of(root), Arrays.stream(panel.getComponents()).flatMap(DesktopSmokeTest::descendants))
            : Stream.of(root);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
