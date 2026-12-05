package tourdelost.ui;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import static tourdelost.ui.GameplayLayoutTest.button;
import static tourdelost.ui.GameplayLayoutTest.checkGuideSlides;
import static tourdelost.ui.GameplayLayoutTest.checkIntro;
import static tourdelost.ui.GameplayLayoutTest.checkPlayingObjective;
import static tourdelost.ui.GameplayLayoutTest.click;
import static tourdelost.ui.GameplayLayoutTest.clickMapCard;
import static tourdelost.ui.GameplayLayoutTest.clickToSkipOpening;
import static tourdelost.ui.GameplayLayoutTest.descendants;
import static tourdelost.ui.GameplayLayoutTest.layout;
import static tourdelost.ui.GameplayLayoutTest.require;
import static tourdelost.ui.GameplayLayoutTest.revealMapCard;
import static tourdelost.ui.GameplayLayoutTest.visibleCard;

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
            SwingUtilities.invokeAndWait(() ->
                require(window.isDisplayable(), "Game window has no desktop peer"));
            clickToSkipOpening(game);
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

            SwingUtilities.invokeAndWait(() -> {
                window.setSize(1920, 1020);
                window.validate();
                checkTitleEdges(game);
                snapshot(game, snapshots, "title-wide");
                click(game, "ตั้งค่า");
                require(visibleCard(game) instanceof SettingsPanel, "Settings did not open from the wide title");
            });
        } finally {
            SwingUtilities.invokeAndWait(window::dispose);
        }
        System.out.println("PASS Windows JFrame: title clicks, settings, and all 15 stories, maps and start buttons at two sizes");
    }

    private static void checkTitleEdges(GameContent game) {
        layout(game);
        GamePanel title = (GamePanel) visibleCard(game);
        int width = title.getWidth();
        int height = title.getHeight();
        require((long) width * TitleAnimation.DESIGN_HEIGHT > (long) height * TitleAnimation.DESIGN_WIDTH,
            "Title window must be wider than the design");
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            title.paintComponent(graphics);
        } finally {
            graphics.dispose();
        }
        int background = title.getBackground().getRGB();
        for (int y : new int[] {height / 4, height / 2, 3 * height / 4}) {
            require(image.getRGB(0, y) != background && image.getRGB(width - 1, y) != background,
                "Title scene leaves an uncovered side at y=" + y);
        }
    }

    private static void checkScreens(GameContent game, Path snapshots) throws Exception {
        checkGuideSlides(game);
        if (snapshots != null) {
            SwingUtilities.invokeAndWait(() -> captureGuideSlides(game, snapshots));
        }
        SwingUtilities.invokeAndWait(() -> {
            click(game, "เริ่มเกม");
            require(visibleCard(game) instanceof GameplayShellPanel, "Quick start did not open gameplay");
            checkIntro(game, "L01");
            click(game, "เริ่มเกม");
            checkPlayingObjective(game, "L01");
            click(game, "ย้อนกลับไปหน้าก่อนหน้า");
            click(game, "ตั้งค่า");
            require(visibleCard(game) instanceof SettingsPanel, "Settings did not open");
            layout(game);
        });
        SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, "settings"));
        checkLevelCards(game, snapshots);
    }

    private static void captureGuideSlides(GameContent game, Path snapshots) {
        click(game, "วิธีเล่น");
        for (int page = 1; page < 4; page++) {
            snapshot(game, snapshots, "guide-" + page);
            click(game, "ถัดไป");
        }
        snapshot(game, snapshots, "guide-4");
        click(game, "จบวิธีเล่น");
    }

    private static void checkLevelCards(GameContent game, Path snapshots) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            click(game, "ย้อนกลับไปหน้าเริ่มเกม");
            click(game, "เลือกด่าน");
            require(visibleCard(game) instanceof LevelSelectPanel, "Level selector did not open");
            revealMapCard(game, "L01");
        });
        SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, "level-select"));

        for (int index = 1; index <= 15; index++) {
            String id = String.format(Locale.ROOT, "L%02d", index);
            SwingUtilities.invokeAndWait(() -> {
                clickMapCard(game, id);
                require(visibleCard(game) instanceof GameplayShellPanel, "Did not open " + id);
                checkIntro(game, id);
                layout(game);
            });
            SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, id + "-intro"));
            SwingUtilities.invokeAndWait(() -> {
                click(game, "เริ่มเกม");
                checkPlayingObjective(game, id);
                if (id.equals("L05")) {
                    var action = button(game, "ต่อสาย (2) สถานีจ่ายไฟ – ศาลากลาง");
                    require(action.getVisibleRect().equals(new Rectangle(action.getSize())),
                        "Germany's longer objective clips the first power action");
                }
            });
            SwingUtilities.invokeAndWait(() -> snapshot(game, snapshots, id));
            if (id.equals("L08")) {
                SwingUtilities.invokeAndWait(() -> {
                    click(game, "คำใบ้");
                    snapshot(game, snapshots, id + "-hint");
                    click(game, "ขอคำใบ้เพิ่ม");
                    snapshot(game, snapshots, id + "-extra-hint");
                    click(game, "กลับไปเล่น");
                    checkPlayingObjective(game, id);
                });
            }
            if (id.equals("L01")) {
                SwingUtilities.invokeAndWait(() -> {
                    walkCanalRoute(game);
                    checkPlayingObjective(game, "L01");
                    checkChecklistFits(game);
                    snapshot(game, snapshots, "L01-route");
                    if (snapshots != null) {
                        captureDeliveryLesson(game, snapshots);
                    }
                });
            }
            if (id.equals("L03") || id.equals("L04")) {
                SwingUtilities.invokeAndWait(() -> {
                    if (id.equals("L03")) {
                        for (String node : List.of("A", "C", "D", "B", "D", "C", "A", "E", "F")) {
                            GraphMapPanel map = paintedMap(game);
                            clickMapPoint(game, map, map.nodeCenter(node));
                        }
                        require(paintedMap(game).nodeCenter("F").x > 0, "L03 did not reveal the watch cabin");
                    } else {
                        for (String action : List.of("ต่อสายไป B (3)", "ต่อสายไป D (5)")) {
                            var button = button(game, action);
                            require(button.getVisibleRect().equals(new Rectangle(button.getSize())),
                                "L04 starting action is clipped: " + action);
                        }
                        checkMissionScroll(game, snapshots);
                        click(game, "ต่อสายไป B (3)");
                    }
                    checkPlayingObjective(game, id);
                    snapshot(game, snapshots, id + "-progress");
                });
            }
            SwingUtilities.invokeAndWait(() -> {
                click(game, "ส่งคำสั่งเริ่มด่านใหม่");
                require(descendants(visibleCard(game)).filter(MissionBriefing.class::isInstance)
                    .noneMatch(Component::isVisible), "Restart reopened the story for " + id);
                click(game, "ย้อนกลับไปหน้าก่อนหน้า");
            });
        }
        SwingUtilities.invokeAndWait(() -> {
            snapshot(game, snapshots, "level-select-end");
            revealMapCard(game, "L01");
            click(game, "กลับหน้าเริ่มเกม");
        });
    }

    private static GraphMapPanel paintedMap(GameContent game) {
        GraphMapPanel map = descendants(visibleCard(game)).filter(GraphMapPanel.class::isInstance)
            .map(GraphMapPanel.class::cast).findFirst().orElseThrow();
        BufferedImage image = new BufferedImage(map.getWidth(), map.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            map.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return map;
    }

    private static void captureDeliveryLesson(GameContent game, Path snapshots) {
        click(game, "ตรวจอุณหภูมิยา");
        snapshot(game, snapshots, "L01-checklist-inspected");
        GraphMapPanel map = paintedMap(game);
        clickMapPoint(game, map, map.nodeCenter("T"));
        checkChecklistFits(game);
        clickMapPoint(game, map, map.nodeCenter("D"));
        snapshot(game, snapshots, "L01-checklist-failed");
        var resultDetail = descendants(visibleCard(game)).filter(javax.swing.JTextPane.class::isInstance)
            .map(javax.swing.JTextPane.class::cast)
            .filter(pane -> "รายละเอียดผลภารกิจ".equals(pane.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
        require(resultDetail.getHeight() >= resultDetail.getFontMetrics(resultDetail.getFont()).getHeight(),
            "The checklist obscured the failure explanation");
        click(game, "ย้อนขั้นก่อนหน้า");
        click(game, "ส่งยา");
        snapshot(game, snapshots, "L01-checklist-completed");
        click(game, "เปิดบทเรียน");
        for (int step = 1; step <= 12; step++) {
            snapshot(game, snapshots, String.format(Locale.ROOT, "L01-lesson-%02d", step));
            if (step < 12) {
                click(game, "แสดงขั้นตอนบทเรียนถัดไป");
            }
        }
        click(game, "กลับไปดูผลภารกิจ");
    }

    private static void checkChecklistFits(GameContent game) {
        layout(game);
        var checklist = descendants(visibleCard(game)).filter(MissionChecklist.class::isInstance)
            .filter(row -> SwingUtilities.getAncestorOfClass(CanalGameplayHud.class, row) != null)
            .map(MissionChecklist.class::cast).filter(Component::isVisible).findFirst().orElseThrow();
        require(checklist.getPreferredSize().height <= checklist.getVisibleRect().height,
            "A mission checklist row is clipped");
    }

    private static void checkMissionScroll(GameContent game, Path snapshots) {
        var scroll = descendants(visibleCard(game)).filter(MissionScrollPane.class::isInstance)
            .map(MissionScrollPane.class::cast).filter(Component::isVisible).findFirst().orElseThrow();
        var bar = scroll.getVerticalScrollBar();
        if (!bar.isVisible()) {
            return;
        }
        require(bar.getWidth() == 12, "The mission scrollbar does not use the slim game track");
        int start = bar.getValue();
        scroll.dispatchEvent(new MouseWheelEvent(scroll, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
            0, 12, 10, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1));
        require(bar.getValue() > start, "Mouse wheel did not scroll mission content");
        checkPlayingObjective(game, "L04");
        var guide = descendants(scroll).filter(javax.swing.JTextArea.class::isInstance)
            .map(javax.swing.JTextArea.class::cast)
            .filter(text -> "คำอธิบายแผนที่".equals(text.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
        guide.scrollRectToVisible(new Rectangle(guide.getSize()));
        require(guide.getVisibleRect().equals(new Rectangle(guide.getSize())),
            "The map guide is clipped when scrolled into view");
        snapshot(game, snapshots, "L04-map-guide");
        bar.setValue(start);
        layout(game);
    }

    private static void walkCanalRoute(GameContent game) {
        GraphMapPanel map = paintedMap(game);
        require(map.nodeCenter("A").y < map.nodeCenter("H").y
                && map.nodeCenter("H").y < map.nodeCenter("S").y
                && map.nodeCenter("T").x < map.nodeCenter("D").x
                && map.nodeCenter("T").y < map.nodeCenter("D").y,
            "Canal landmarks must use the staggered layout");
        for (String id : List.of("A", "H")) {
            Point point = map.nodeCenter(id);
            if (id.equals("A")) {
                point.translate(75 * map.getWidth() / CanalMapArt.MAP_WIDTH,
                    -60 * map.getHeight() / CanalMapArt.HEIGHT);
            }
            clickMapPoint(game, map, point);
        }
        require(descendants(visibleCard(game)).filter(javax.swing.JLabel.class::isInstance)
            .map(javax.swing.JLabel.class::cast)
            .anyMatch(label -> "เดินแล้ว S → A → H".equals(label.getText())),
            "L01 footer did not record the completed route");
    }

    private static void clickMapPoint(GameContent game, GraphMapPanel map, Point point) {
        Point onScreen = SwingUtilities.convertPoint(map, point, game);
        require(SwingUtilities.getDeepestComponentAt(game, onScreen.x, onScreen.y) == map,
            "Map location is covered by another UI element: " + point);
        map.dispatchEvent(new MouseEvent(map, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
            0, point.x, point.y, 1, false, MouseEvent.BUTTON1));
        map.finishCharacterAnimation();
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
                String accessibleName = button.getAccessibleContext().getAccessibleName();
                require((text != null && !text.isBlank()) || (button.getIcon() != null
                        && accessibleName != null && !accessibleName.isBlank()),
                    "Visible button has no label on " + screenName + ": " + accessibleName);
                require(text == null || !text.toLowerCase(Locale.ROOT).contains("<html>"),
                    "Visible button exposes HTML markup on " + screenName + ": " + text);
            });
    }
}
