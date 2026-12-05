package tourdelost.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTextPane;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.ChangeListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.JTextComponent;
import javax.swing.text.StyleConstants;
import tourdelost.game.Levels;
import tourdelost.ui.GameplayViewState.MissionItem;
import tourdelost.ui.GameplayViewState.MissionOutcome;
import tourdelost.ui.GameplayViewState.MissionStatus;

/** Checks the production Swing screen without depending on a desktop window. */
public final class GameplayLayoutTest {
    // Minimum content area after allowing for Windows title bar and frame borders.
    private static final Dimension MINIMUM = new Dimension(944, 501);

    public static void main(String[] args) throws Exception {
        var create = new FutureTask<>(GameContent::new);
        SwingUtilities.invokeAndWait(create);
        GameContent game = create.get();
        var title = (GamePanel) visibleCard(game);
        var normal = title.getPreferredSize();
        SwingUtilities.invokeAndWait(() -> game.setSize(MINIMUM));
        clickToSkipOpening(game);
        if (Arrays.asList(args).contains("--title-only")) {
            return;
        }
        checkResumeFromSavedProgress();
        for (Dimension size : new Dimension[] {MINIMUM, normal}) {
            SwingUtilities.invokeAndWait(() -> game.setSize(size));
            checkGuideSlides(game);
            SwingUtilities.invokeAndWait(() -> {
                checkResultChecklist(size);
                click(game, "เริ่มเกม");
                checkIntro(game, "L01");
                startWithMatchingBackdrop(game, "L01");
                checkPlayingObjective(game, "L01");
                click(game, "ย้อนกลับไปหน้าก่อนหน้า");
                click(game, "เลือกด่าน");
                checkMapNavigation(game);
                for (int number = 1; number <= 15; number++) {
                    String id = String.format(Locale.ROOT, "L%02d", number);
                    clickMapCard(game, id);
                    checkIntro(game, id);
                    startWithMatchingBackdrop(game, id);
                    checkPlayingObjective(game, id);
                    checkMissionHints(game, id);
                    click(game, "ย้อนกลับไปหน้าก่อนหน้า");
                }
                click(game, "กลับหน้าเริ่มเกม");
                System.out.println("PASS headless guide and gameplay layout for L01–L15 at "
                    + size.width + "×" + size.height);
            });
        }
    }

    private static void startWithMatchingBackdrop(GameContent game, String id) {
        var screen = visibleCard(game);
        var hud = (CanalGameplayHud) mapOf(screen).getParent();
        var bulb = button(game, "คำใบ้");
        require(bulb.isVisible(), "The briefing backdrop should show the hint bulb in " + id);
        bulb.doClick(0);
        require(descendants(screen).filter(MissionHintPanel.class::isInstance).noneMatch(Component::isVisible),
            "The hint opened before the mission started in " + id);
        int[] before = hudPixels(hud);
        click(game, "เริ่มเกม");
        layout(game);
        int mismatch = Arrays.mismatch(before, hudPixels(hud));
        require(mismatch < 0, "The briefing backdrop changed after Start in " + id
            + " at x=" + mismatch % hud.getWidth() + ", y=" + mismatch / hud.getWidth());
    }

    private static int[] hudPixels(CanalGameplayHud hud) {
        BufferedImage image = new BufferedImage(hud.getWidth(), hud.getHeight(), BufferedImage.TYPE_INT_RGB);
        var canvas = image.createGraphics();
        try {
            hud.printAll(canvas);
            return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        } finally {
            canvas.dispose();
        }
    }

    private static void checkResumeFromSavedProgress() throws Exception {
        var directory = Files.createTempDirectory("tour-de-lost-progress-");
        try {
            var saved = new LevelProgress(directory);
            List.of("L01", "L02", "L04").forEach(saved::complete);
            var create = new FutureTask<>(() -> new GameContent(SettingsViewState.standard(), state -> true,
                AudioPlayback.SILENT, new LevelProgress(directory)));
            SwingUtilities.invokeAndWait(create);
            var reopened = create.get();
            SwingUtilities.invokeAndWait(() -> reopened.setSize(MINIMUM));
            clickToSkipOpening(reopened);
            SwingUtilities.invokeAndWait(() -> {
                click(reopened, "เริ่มเกม");
                checkIntro(reopened, "L03");
                click(reopened, "ย้อนกลับจากคำแนะนำภารกิจ");
            });

            for (int number = 1; number <= 15; number++) {
                saved.complete(String.format(Locale.ROOT, "L%02d", number));
            }
            SwingUtilities.invokeAndWait(() -> {
                click(reopened, "เริ่มเกม");
                require(visibleCard(reopened) instanceof LevelSelectPanel,
                    "Start should open the selector when every level is complete");
                clickMapCard(reopened, "L01");
                checkIntro(reopened, "L01");
                click(reopened, "ย้อนกลับจากคำแนะนำภารกิจ");
            });
        } finally {
            for (int number = 1; number <= 15; number++) {
                Files.deleteIfExists(directory.resolve(String.format(Locale.ROOT, "L%02d", number)));
            }
            Files.deleteIfExists(directory);
        }
        System.out.println("PASS Start resumes from saved progress and completed levels can still be replayed");
    }

    private static void checkMapNavigation(GameContent game) {
        layout(game);
        var selector = (LevelSelectPanel) visibleCard(game);
        var viewport = (JViewport) button(game, "เลือกด่าน L01").getParent().getParent();
        viewport.setViewPosition(new Point());
        require(!button(game, "แผนที่ก่อนหน้า").isEnabled(), "Previous arrow should stop at L01");
        scrollMapRow(game, viewport, 1);
        scrollMapRow(game, viewport, -1);
        checkMapScroll(game, viewport, 3, () -> pressMapArrowKey(selector, "RIGHT"));
        checkMapScroll(game, viewport, -3, () -> pressMapArrowKey(selector, "LEFT"));
        checkMapScroll(game, viewport, 1, () -> scrollMapWheel(viewport, 1));
        checkMapScroll(game, viewport, -1, () -> scrollMapWheel(viewport, -1));

        var last = button(game, "เลือกด่าน L15");
        revealMapCard(game, "L15");
        require(last.getVisibleRect().equals(new Rectangle(last.getSize()))
                && !button(game, "แผนที่ถัดไป").isEnabled(), "Next arrow should stop at L15");
        revealMapCard(game, "L01");
    }

    private static void pressMapArrowKey(LevelSelectPanel selector, String key) {
        Object binding = selector.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
            .get(KeyStroke.getKeyStroke(key));
        selector.getActionMap().get(binding).actionPerformed(new ActionEvent(selector, ActionEvent.ACTION_PERFORMED, key));
    }

    private static void scrollMapWheel(JViewport viewport, int direction) {
        viewport.dispatchEvent(new MouseWheelEvent(viewport, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
            0, 10, 10, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, direction));
    }

    private static void checkMissionHints(GameContent game, String id) {
        var help = button(game, "คำใบ้");
        require(help.isEnabled() && help.getVisibleRect().equals(new Rectangle(help.getSize())),
            "Mission hint button is clipped or unavailable in " + id);
        var objective = descendants(help.getParent()).filter(JTextPane.class::isInstance)
            .map(JTextPane.class::cast)
            .filter(area -> "เป้าหมาย".equals(area.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
        require(help.getIcon() == HintBulb.INSTANCE && help.getText().isEmpty()
                && help.getX() + help.getWidth() == objective.getX() + objective.getWidth()
                && help.getY() + help.getHeight() <= objective.getY(),
            "The hint bulb must sit above the mission objective at the right edge in " + id);
        click(game, "คำใบ้");
        layout(game);
        var screen = visibleCard(game);
        var overlay = descendants(screen).filter(MissionHintPanel.class::isInstance)
            .map(MissionHintPanel.class::cast).filter(Component::isVisible).findFirst().orElseThrow();
        var copy = displayedText(overlay, "ข้อความคำใบ้");
        var hints = MissionHints.forLevel(id);
        require(copy.getText().equals("1. " + hints.first()), "Wrong opening hint in " + id);
        checkLastLine(copy, id + " opening hint");
        var hit = SwingUtilities.getDeepestComponentAt(game, 6, game.getHeight() / 2);
        require(hit == overlay || SwingUtilities.isDescendingFrom(hit, overlay),
            "Hint did not block map clicks in " + id);
        click(game, "ขอคำใบ้เพิ่ม");
        layout(game);
        require(copy.getText().equals("1. " + hints.first() + "\n\n2. " + hints.more()),
            "Wrong extra hint in " + id);
        checkLastLine(copy, id + " extra hint");
        click(game, "กลับไปเล่น");
        require(!overlay.isVisible() && help.isEnabled(), "Closing the hint did not restore play in " + id);
    }

    private static void checkResultChecklist(Dimension size) {
        Runnable idle = () -> { };
        var result = new MissionSummary(idle, idle, idle, idle, idle);
        result.setSize(size);
        checkResultChecklist(result, MissionOutcome.SUCCESS, "ส่งอาหารทันเปิดเทศกาล",
            List.of(new MissionItem("ส่งอาหารที่ศูนย์เทศกาล", MissionStatus.COMPLETED)));
        var delivery = List.of(new MissionItem("ตรวจยาที่ศูนย์ตรวจยา", MissionStatus.COMPLETED),
            new MissionItem("ส่งยาที่โรงพยาบาล", MissionStatus.COMPLETED));
        checkResultChecklist(result, MissionOutcome.SUCCESS, "ส่งยาที่ผ่านการตรวจแล้ว", delivery);
        checkResultChecklist(result, MissionOutcome.FAILURE,
            "พลังงานเดินทางหมด\nให้ย้อนขั้นหรือลองใหม่",
            List.of(delivery.getFirst(), new MissionItem("ส่งยาที่โรงพยาบาล", MissionStatus.FAILED)));
    }

    private static void checkResultChecklist(MissionSummary result, MissionOutcome outcome, String message,
                                             List<MissionItem> tasks) {
        result.update(new GameplayViewState("ด่านทดสอบ", "", "โจทย์", "T", List.of(), tasks,
            List.of(), List.of(), message, false, outcome, outcome == MissionOutcome.SUCCESS));
        layout(result);
        var detail = displayedText(result, "รายละเอียดผลภารกิจ");
        var checklist = descendants(result).filter(MissionChecklist.class::isInstance)
            .map(MissionChecklist.class::cast).findFirst().orElseThrow();
        var primary = descendants(result).filter(UiButton.class::isInstance).map(UiButton.class::cast)
            .filter(Component::isVisible)
            .filter(button -> button.getText().equals(outcome == MissionOutcome.SUCCESS ? "ด่านถัดไป" : "เริ่มใหม่"))
            .findFirst().orElseThrow();
        Rectangle detailBounds = SwingUtilities.convertRectangle(detail.getParent(), detail.getBounds(), result);
        Rectangle taskBounds = SwingUtilities.convertRectangle(checklist.getParent(), checklist.getBounds(), result);
        Rectangle primaryBounds = SwingUtilities.convertRectangle(primary.getParent(), primary.getBounds(), result);
        double center = (detailBounds.getMaxY() + primaryBounds.getMinY()) / 2;
        require(Math.abs(taskBounds.getCenterY() - center) <= 1
                && Math.abs(taskBounds.getCenterX() - result.getWidth() / 2.0) <= 1
                && taskBounds.getMinY() >= detailBounds.getMaxY()
                && taskBounds.getMaxY() <= primaryBounds.getMinY()
                && checklist.getVisibleRect().height == checklist.getPreferredSize().height,
            "The " + tasks.size() + " result tasks are not centered or are clipped at " + result.getSize());
        checkLastLine(detail, outcome.toString());
    }

    static void checkGuideSlides(GameContent game) throws Exception {
        SwingUtilities.invokeAndWait(() -> click(game, "วิธีเล่น"));
        SwingUtilities.invokeAndWait(() -> {
            checkGuidePage(game, 1, "อ่านโจทย์ของด่าน");
            require(!button(game, "ก่อนหน้า").isEnabled(), "The first slide has an enabled Previous button");
            Rectangle nextBounds = button(game, "ถัดไป").getBounds();
            click(game, "ถัดไป");
            checkGuidePage(game, 2, "ดูทางก่อนเดิน");
            click(game, "ก่อนหน้า");
            checkGuidePage(game, 1, "อ่านโจทย์ของด่าน");
            click(game, "ถัดไป");
            click(game, "ถัดไป");
            checkGuidePage(game, 3, "ทำตามกติกาของด่าน");
            click(game, "ถัดไป");
            checkGuidePage(game, 4, "เช็กผลแล้วเรียนรู้");
            require(button(game, "จบวิธีเล่น").getBounds().equals(nextBounds),
                "The forward button moved between guide slides");
            click(game, "จบวิธีเล่น");
            require(visibleCard(game) instanceof GamePanel, "Finishing the guide did not open the title");
            click(game, "วิธีเล่น");
            checkGuidePage(game, 1, "อ่านโจทย์ของด่าน");
            click(game, "ถัดไป");
            click(game, "ย้อนกลับไปหน้าเริ่มเกม");
            click(game, "วิธีเล่น");
            checkGuidePage(game, 1, "อ่านโจทย์ของด่าน");
            click(game, "ย้อนกลับไปหน้าเริ่มเกม");
        });
    }

    private static void checkGuidePage(GameContent game, int page, String heading) {
        layout(game);
        var guide = visibleCard(game);
        require(guide instanceof HowToPlayPanel, "How to Play did not open");
        var labels = descendants(guide).filter(JLabel.class::isInstance).map(JLabel.class::cast).toList();
        require(labels.stream().anyMatch(label -> (page + " / 4").equals(label.getText())),
            "Wrong guide page: " + page);
        require(labels.stream().anyMatch(label -> heading.equals(label.getText())),
            "Wrong guide heading on page " + page);
        for (JLabel label : labels) {
            require(label.getVisibleRect().equals(new Rectangle(label.getSize()))
                    && label.getPreferredSize().height <= label.getHeight()
                    && label.getPreferredSize().width <= label.getWidth()
                    && Math.abs(label.getX() + label.getWidth() / 2.0 - guide.getWidth() / 2.0) <= 1,
                "Guide text is clipped or off center on page " + page + ": " + label.getText()
                    + ", bounds=" + label.getBounds() + ", visible=" + label.getVisibleRect()
                    + ", preferred=" + label.getPreferredSize() + ", guide=" + guide.getSize());
        }
    }

    static void clickToSkipOpening(GameContent game) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            layout(game);
            var title = visibleCard(game);
            int x = game.getWidth() / 2;
            int y = game.getHeight() / 2;
            require(title instanceof GamePanel && !button(game, "เริ่มเกม").isVisible(),
                "The opening animation must still be playing before the click");
            require(SwingUtilities.getDeepestComponentAt(game, x, y) == title,
                "The center of the opening should receive the mouse");
            var point = SwingUtilities.convertPoint(game, x, y, title);
            title.dispatchEvent(new MouseEvent(title, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
                0, point.x, point.y, x, y, 1, false, MouseEvent.BUTTON1));
        });
        waitForMenu(game);
        System.out.println("PASS left click skips the opening and reveals the title menu");
    }

    private static void waitForMenu(GameContent game) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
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
        throw new AssertionError("Left click did not reveal the title menu within two seconds");
    }

    static void checkIntro(GameContent game, String id) {
        layout(game);
        var level = Levels.find(id).orElseThrow();
        var card = visibleCard(game);
        require(card instanceof GameplayShellPanel, "Did not open gameplay for " + id);
        var map = mapOf(card);
        require(map.isVisible() && map.getWidth() > 0 && map.getHeight() > 0, "No visible map for " + id);
        require(map.getParent() instanceof CanalGameplayHud,
            "Briefing should render over the full-width illustrated board for " + id);
        var modal = descendants(card).filter(MissionBriefing.class::isInstance).findFirst().orElseThrow();
        var briefing = descendants(modal).filter(JTextPane.class::isInstance)
            .map(JTextPane.class::cast)
            .filter(pane -> "รายละเอียดภารกิจ".equals(pane.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
        require(briefingHasTitle(modal, level.title()) && briefingHasTitle(modal, level.name())
                && briefingHasTitle(modal, "เรื่องราว") && !briefingHasTitle(modal, "เป้าหมายภารกิจ"),
            "Briefing did not open on the story: " + id);
        var advance = button(game, "ข้ามแอนิเมชัน");
        var advanceBounds = advance.getBounds();
        click(game, "ข้ามแอนิเมชัน");
        require(button(game, "ต่อไป") == advance, "Next should reuse the Skip button: " + id);
        require(briefingText(briefing).equals(level.story()) && briefingHasTitle(modal, "เรื่องราว"),
            "Skipping the story should show it in full before advancing: " + id);
        layout(game);
        checkBriefingFits(briefing, id + " story at " + game.getSize());
        checkPlaceNames(briefing, level);
        click(game, "ต่อไป");
        require(briefingHasTitle(modal, "เป้าหมายภารกิจ") && button(game, "ข้ามแอนิเมชัน") == advance,
            "The shared button should offer Skip while the objective is typing: " + id);
        click(game, "ข้ามแอนิเมชัน");
        layout(game);
        require(briefingText(briefing).equals(level.objective()) && briefingHasTitle(modal, "เป้าหมายภารกิจ")
                && !briefingHasTitle(modal, "เรื่องราว"),
            "Skipping did not replace the story with only the objective: " + id);
        checkBriefingFits(briefing, id + " objective at " + game.getSize());
        checkPlaceNames(briefing, level);
        if (id.equals("L06")) {
            for (String example : List.of("ปั๊มเหนือก็ต้องส่งน้ำต่อให้ครบ 4 หน่วย", "บ่อพักใต้ 2 หน่วย")) {
                click(game, "ต่อไป");
                require(briefingHasTitle(modal, "รายละเอียดเพิ่มเติม"), "Missing Netherlands detail page");
                click(game, "ข้ามแอนิเมชัน");
                layout(game);
                require(briefingText(briefing).contains(example), "Wrong Netherlands example: " + example);
                checkBriefingFits(briefing, id + " details at " + game.getSize());
                checkPlaceNames(briefing, level);
            }
        }
        var start = button(game, "เริ่มเกม");
        require(start == advance && advanceBounds.equals(start.getBounds()),
            "The shared button moved before Start: " + id);
        require(start.getVisibleRect().equals(new Rectangle(start.getSize())),
            "Start button is clipped at " + game.getSize() + " in " + id);
    }

    private static GraphMapPanel mapOf(Component screen) {
        return descendants(screen).filter(GraphMapPanel.class::isInstance)
            .map(GraphMapPanel.class::cast).findFirst().orElseThrow();
    }

    private static void checkSidebar(GameContent game, Component card, tourdelost.game.Level level) {
        String id = level.id();
        var story = displayedText(card, "เรื่องราว");
        require(compactText(story.getText()).equals(compactText(level.story())) && !level.story().isBlank(),
            "Wrong story for " + id);
        var viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, story);
        var bounds = SwingUtilities.convertRectangle(story.getParent(), story.getBounds(), viewport.getView());
        require(story.isVisible() && story.getParent().isVisible() && viewport.getViewRect().contains(bounds),
            "Story is clipped at " + game.getSize() + " in " + id);
        checkLastLine(story, id);
    }

    static void checkPlayingObjective(GameContent game, String id) {
        layout(game);
        for (String name : new String[] {"ย้อนขั้นก่อนหน้า", "ส่งคำสั่งเริ่มด่านใหม่"}) {
            AbstractButton control = button(game, name);
            require(control.getVisibleRect().equals(new Rectangle(control.getSize())),
                "Shared mission control is clipped: " + name + " at " + game.getSize());
            require(control.getFontMetrics(control.getFont()).stringWidth(control.getText()) < control.getWidth() - 12,
                "Shared mission control text is clipped: " + name);
        }
        var card = visibleCard(game);
        var map = mapOf(card);
        var objective = displayedText(card, "เป้าหมาย");
        var level = Levels.find(id).orElseThrow();
        switch (id) {
            case "L05" -> {
                var action = button(game, "ต่อสาย (2) สถานีจ่ายไฟ – ศาลากลาง");
                require(action.getHeight() > 0 && action.getVisibleRect().equals(new Rectangle(action.getSize())),
                    "Germany's first named power action is clipped at " + game.getSize());
                var mission = level.mission().apply(level.map());
                var metrics = action.getFontMetrics(action.getFont().deriveFont(14f));
                for (String node : level.places().keySet()) {
                    for (var option : mission.actions(node)) {
                        String route = option.label().lines().skip(1).findFirst().orElseThrow();
                        require(metrics.stringWidth(route) <= action.getWidth() - 16,
                            "Germany's power action route is too wide at " + game.getSize() + ": " + route);
                    }
                }
            }
            case "L06" -> checkGroupedControls(game, id, "ทดสอบแผนน้ำ", "โรงผลิตน้ำ ไป ปั๊มเหนือ", "เพิ่ม", "ลด");
            case "L07" -> checkGroupedControls(game, id, "ทดสอบวาล์ว", "โรงผลิตน้ำ ไป ปั๊มเหนือ", "ปิดวาล์ว", "เปิดวาล์ว");
            case "L08" -> checkGroupedControls(game, id, "ทดสอบแผนน้ำ", "อ่างเก็บน้ำ ไป ปั๊มเหนือ", "เพิ่ม", "ลด");
            case "L11" -> checkGroupedControls(game, id, "ส่งแผนซ่อม", "สำนักงานใบอนุญาต ไป ฝ่ายประปา", "ปลดฟิวส์", "กู้คืน");
            case "L12" -> checkGroupedControls(game, id, "ส่งแผนจุดตรวจ", "จุดตรวจที่ ตลาดชุมชน", "ตั้ง", "ถอน");
            default -> { }
        }
        var logo = descendants(map.getParent()).filter(CountryWordmark.class::isInstance)
            .map(CountryWordmark.class::cast).findFirst().orElseThrow();
        require(level.country().equals(logo.getText()) && !logo.isOpaque()
                && logo.getWidth() > 0 && logo.getHeight() > 0
                && logo.getVisibleRect().equals(new Rectangle(logo.getSize()))
                && logo.getX() + logo.getWidth() <= map.getWidth(),
            "Country logo is missing or clipped above the map in " + id);
        checkResourceHud(objective.getParent(), id);
        var title = objective.getParent().getComponent(0);
        require(title instanceof JLabel label && level.name().equals(label.getText())
                && label.getVisibleRect().equals(new Rectangle(label.getSize()))
                && label.getPreferredSize().width <= label.getWidth() && label.getY() < objective.getY(),
            "Mission title must fit at the top of the sidebar in " + id);

        var objectiveBounds = SwingUtilities.convertRectangle(objective.getParent(), objective.getBounds(), card);
        var mapBounds = SwingUtilities.convertRectangle(map.getParent(), map.getBounds(), card);
        require(compactText(objective.getText()).contains(compactText(level.objective())), "Wrong objective for " + id);
        require(objective.isVisible() && objective.getVisibleRect().equals(new Rectangle(objective.getSize()))
                && objectiveBounds.x >= mapBounds.x + mapBounds.width
                && SwingUtilities.getAncestorOfClass(JViewport.class, objective) == null,
            "Objective must stay visible beside the map at " + game.getSize() + " in " + id);
        checkLastLine(objective, id);
        require(objective instanceof JTextPane, "The pinned objective should support bold place names");
        checkPlaceNames((JTextPane) objective, level);
        var guide = descendants(card).filter(JTextComponent.class::isInstance).map(JTextComponent.class::cast)
            .filter(text -> "คำอธิบายแผนที่".equals(text.getAccessibleContext().getAccessibleName())).findFirst();
        if (id.equals("L01") || id.equals("L02") || id.equals("L12")) {
            require(guide.isEmpty(), "Redundant map guide in " + id);
        } else {
            var text = guide.orElseThrow(() -> new AssertionError("Missing sidebar map guide in " + id));
            var guideBounds = SwingUtilities.convertRectangle(text.getParent(), text.getBounds(), card);
            require(!text.getText().isBlank() && guideBounds.x >= mapBounds.x + mapBounds.width
                    && SwingUtilities.getAncestorOfClass(MissionScrollPane.class, text) != null,
                "Map guide must be in the right sidebar in " + id);
        }
    }

    private static void checkGroupedControls(GameContent game, String id, String submitLabel, String title,
                                             String leftLabel, String rightLabel) {
        var submit = button(game, submitLabel);
        var left = button(game, title + " · " + leftLabel);
        var right = button(game, title + " · " + rightLabel);
        var details = (MissionScrollPane) SwingUtilities.getAncestorOfClass(MissionScrollPane.class, left);
        require(submit.getHeight() > 0 && submit.getVisibleRect().equals(new Rectangle(submit.getSize()))
                && SwingUtilities.getAncestorOfClass(JViewport.class, submit) == null
                && submit.getY() + submit.getHeight() <= details.getY(),
            "Submit button must stay above the scrolling controls in " + id);
        require(left.getParent() == right.getParent() && left.getY() == right.getY()
                && left.getX() + left.getWidth() < right.getX()
                && right.getX() + right.getWidth() <= right.getParent().getWidth(),
            "Both buttons must fit side by side in " + id);
        var heading = descendants(details).filter(JTextComponent.class::isInstance).map(JTextComponent.class::cast)
            .filter(text -> title.equals(text.getText())).findFirst().orElseThrow();
        checkLastLine(heading, id + " control heading");
        require(details.getHeight() > 0, "No space to show grouped controls in " + id + " at " + game.getSize());
        require(left.getHeight() > 0 && left.getVisibleRect().equals(new Rectangle(left.getSize()))
                && right.getVisibleRect().equals(new Rectangle(right.getSize())),
            "The first control group must be fully visible without scrolling in " + id);
    }

    private static void checkResourceHud(Container sidebar, String id) {
        var resources = descendants(sidebar.getParent()).filter(ResourceHud.class::isInstance)
            .map(ResourceHud.class::cast).findFirst().orElseThrow();
        String expected = switch (id) {
            case "L01", "L04", "L05" -> "bolt";
            case "L02" -> "road";
            case "L03", "L09" -> "checklist";
            case "L06", "L08" -> "water";
            case "L07" -> "valve";
            case "L11" -> "fuse";
            case "L12" -> "checkpoint";
            case "L13" -> "toolbox";
            case "L14" -> "connection";
            default -> "";
        };
        require(resources.assetName().equals(expected) && resources.isVisible() == !expected.isEmpty(),
            "Wrong resource icon or visibility in " + id);
        if (resources.isVisible()) {
            var grid = resources.gridFor(resources.getWidth(), resources.getHeight());
            require(!resources.isOpaque() && resources.getBorder() == null
                    && resources.getX() >= sidebar.getX()
                    && resources.getX() + resources.getWidth() <= sidebar.getX() + sidebar.getWidth()
                    && resources.getY() + resources.getHeight() <= sidebar.getY()
                    && resources.getVisibleRect().equals(new Rectangle(resources.getSize()))
                    && resources.getToolTipText() == null && resources.getComponentCount() == 0
                    && !resources.getAccessibleContext().getAccessibleDescription().isBlank(),
                "The icon-only counter is missing, clipped, or outside the sidebar in " + id);
            require(resources.capacity() > 0 && grid.size() > 0
                    && grid.height() <= resources.getHeight() && grid.rows() <= 2,
                "The resource icons do not fit within two rows in " + id);
            if (resources.capacity() <= 4) {
                require(grid.rows() == 1 && grid.size() == 44, "A small budget should use full-size icons in " + id);
            }
            if (resources.capacity() > 12) {
                require(grid.rows() == 2 && grid.size() <= 30,
                    "Large budgets need two compact rows in " + id);
            } else if (resources.capacity() > 8) {
                require(grid.size() <= 34, "Medium budgets need smaller icons in " + id);
            }
        }
    }

    private static void checkPlaceNames(JTextPane pane, tourdelost.game.Level level) {
        String text = briefingText(pane);
        require(!java.util.regex.Pattern.compile("[A-Za-z]").matcher(text).find(),
            "Mission copy still includes Latin letters: " + level.id());
        var document = pane.getStyledDocument();
        for (String name : level.places().values()) {
            for (int start = text.indexOf(name); start >= 0; start = text.indexOf(name, start + name.length())) {
                for (int index = start; index < start + name.length(); index++) {
                    require(StyleConstants.isBold(document.getCharacterElement(index).getAttributes()),
                        "Place name is not bold: " + level.id() + " " + name);
                }
            }
        }
    }

    private static void checkBriefingFits(JTextPane briefing, String context) {
        var viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, briefing);
        try {
            var last = briefing.modelToView2D(briefing.getDocument().getLength());
            require(viewport.getViewPosition().y == 0 && last != null
                    && last.getMaxY() <= viewport.getViewRect().getMaxY() + 1,
                "The mission briefing should show its last line without scrolling: " + context);
        } catch (BadLocationException failure) {
            throw new AssertionError("Cannot measure the mission briefing: " + context, failure);
        }
    }

    private static String briefingText(JTextPane briefing) {
        try {
            return briefing.getText(0, briefing.getDocument().getLength());
        } catch (BadLocationException failure) {
            throw new AssertionError("Cannot read briefing", failure);
        }
    }

    private static boolean briefingHasTitle(Component modal, String title) {
        return descendants(modal).filter(javax.swing.JLabel.class::isInstance)
            .map(javax.swing.JLabel.class::cast).anyMatch(label -> title.equals(label.getText()));
    }

    static void checkLastLine(JTextComponent area, String id) {
        try {
            var lastCaret = area.modelToView2D(area.getDocument().getLength());
            // Swing can round the fractional caret and the text view height differently.
            require(lastCaret != null && lastCaret.getMaxY() <= area.getHeight() + 1,
                area.getAccessibleContext().getAccessibleName() + " cuts off the last line in " + id
                    + ": last line " + lastCaret + ", text area " + area.getSize());
        } catch (BadLocationException failure) {
            throw new AssertionError("Could not locate the last line in " + id, failure);
        }
    }

    private static JTextComponent displayedText(Component card, String name) {
        return descendants(card).filter(JTextComponent.class::isInstance).map(JTextComponent.class::cast)
            .filter(area -> name.equals(area.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow(() -> new AssertionError("Missing " + name));
    }

    static void clickMapCard(GameContent game, String id) {
        revealMapCard(game, id);
        click(game, "เลือกด่าน " + id);
    }

    static void revealMapCard(GameContent game, String id) {
        layout(game);
        var card = button(game, "เลือกด่าน " + id);
        var viewport = (JViewport) card.getParent().getParent();
        require(card.getY() == 0 && card.getHeight() == viewport.getHeight(),
            "Map card is outside the single carousel row: " + id);
        int center = card.getX() + card.getWidth() / 2;
        for (int step = 0; step < 15; step++) {
            var visible = viewport.getViewRect();
            if (visible.contains(center, card.getHeight() / 2)) {
                return;
            }
            int direction = center < visible.x ? -1 : 1;
            scrollMapRow(game, viewport, direction);
        }
        throw new AssertionError("Could not scroll to map card: " + id);
    }

    private static void scrollMapRow(GameContent game, JViewport viewport, int direction) {
        checkMapScroll(game, viewport, direction * 3,
            () -> click(game, direction < 0 ? "แผนที่ก่อนหน้า" : "แผนที่ถัดไป"));
    }

    private static void checkMapScroll(GameContent game, JViewport viewport, int cards, Runnable navigate) {
        int start = viewport.getViewPosition().x;
        var first = button(game, "เลือกด่าน L01");
        var second = button(game, "เลือกด่าน L02");
        int stride = second.getX() - first.getX();
        int limit = viewport.getViewSize().width - viewport.getExtentSize().width;
        int target = Math.clamp(start + cards * stride, 0, limit);
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        boolean[] passedThrough = {false};
        ChangeListener motion = event -> {
            int x = viewport.getViewPosition().x;
            if (x > Math.min(start, target) && x < Math.max(start, target)) {
                passedThrough[0] = true;
            }
        };
        // Let the row finish the short rebound before checking its final alignment.
        var settle = new Timer(420, event -> loop.exit());
        settle.setRepeats(false);
        viewport.addChangeListener(motion);
        try {
            navigate.run();
            require(viewport.getViewPosition().x == start, "Map carousel jumped immediately");
            settle.start();
            loop.enter();
            require(passedThrough[0] && viewport.getViewPosition().x == target,
                "Map carousel did not slide " + cards + " cards to its target");
        } finally {
            settle.stop();
            viewport.removeChangeListener(motion);
        }
    }

    static void click(GameContent game, String name) {
        layout(game);
        var button = button(game, name);
        int x = button.getWidth() / 2;
        int y = button.getHeight() / 2;
        var point = SwingUtilities.convertPoint(button, x, y, game);
        require(button.isVisible() && button.isEnabled() &&
                SwingUtilities.getDeepestComponentAt(game, point.x, point.y) == button,
            "Button did not receive the mouse at its center: " + name + " at " + game.getSize());
        long time = System.currentTimeMillis();
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_PRESSED, time,
            MouseEvent.BUTTON1_DOWN_MASK, x, y, point.x, point.y, 1, false, MouseEvent.BUTTON1));
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_RELEASED, time,
            0, x, y, point.x, point.y, 1, false, MouseEvent.BUTTON1));
    }

    static void layout(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child.isVisible() && child instanceof Container panel) {
                layout(panel);
            }
        }
    }

    static Component visibleCard(GameContent game) {
        return Arrays.stream(game.getComponents()).filter(Component::isVisible).findFirst().orElseThrow();
    }

    static AbstractButton button(GameContent game, String name) {
        Component screen = visibleCard(game);
        var matches = descendants(screen).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(child -> name.equals(child.getText()) || name.equals(child.getAccessibleContext().getAccessibleName()))
            .toList();
        return matches.stream().filter(button -> visibleWithin(button, screen)).findFirst()
            .orElseGet(() -> matches.stream().findFirst().orElseThrow(() -> new AssertionError("Missing button: " + name)));
    }

    static boolean visibleWithin(Component component, Component screen) {
        for (Component ancestor = component; ancestor != null; ancestor = ancestor.getParent()) {
            if (!ancestor.isVisible()) {
                return false;
            }
            if (ancestor == screen) {
                return true;
            }
        }
        return false;
    }

    static Stream<Component> descendants(Component root) {
        return root instanceof Container panel
            ? Stream.concat(Stream.of(root), Arrays.stream(panel.getComponents()).flatMap(GameplayLayoutTest::descendants))
            : Stream.of(root);
    }

    static String compactText(String text) {
        return text.replaceAll("\\s+", "");
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
