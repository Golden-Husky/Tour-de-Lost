package tourdelost.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import tourdelost.game.Levels;
import tourdelost.ui.LessonExpectations.ExpectedStep;

/** Clicks the actual title, level selector, map, activity, and lesson controls. */
public final class GameFlowTest {
    private final List<MusicTrack> music = new ArrayList<>();
    private final GameContent content = new GameContent(SettingsViewState.standard(), state -> true, new AudioPlayback() {
        @Override public void update(SettingsViewState state) { }
        @Override public void play(Cue cue) { }
        @Override public void playMusic(MusicTrack track) { music.add(track); }
    });
    private CityTheme expectedTheme = CityTheme.forLevel("L01");
    private String expectedLevelId = "L01";

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            checkRealAnimation();
        }
        SwingUtilities.invokeAndWait(() -> {
            if (args.length == 0 || Arrays.asList(args).contains("L01")) {
                new GameFlowTest().checkReturnToPrevious();
            }
            List<String> available = IntStream.rangeClosed(1, 15)
                .mapToObj(i -> String.format(Locale.ROOT, "L%02d", i))
                .filter(id -> Levels.find(id).isPresent()).toList();
            require(available.stream().map(id -> CityTheme.forLevel(id).map()).distinct().count() == available.size(),
                "Playable levels share a map palette");
            for (String id : args.length == 0 ? available : Arrays.asList(args)) {
                checkUndoOnLevel(id);
                new GameFlowTest().check(id);
                System.out.println("PASS main game flow " + id);
            }
        });
    }

    private static void checkUndoOnLevel(String id) {
        var level = Levels.find(id).orElseThrow();
        var session = new tourdelost.game.GameSession(level);
        session.perform(tourdelost.game.GameSession.START_ACTION_ID);
        var resources = session.resources();
        var progress = session.progress();
        var marks = session.mapMarks();
        var visibleNodes = List.copyOf(session.visibleGraph().nodes());
        var visibleEdges = List.copyOf(session.visibleGraph().edges());
        var move = session.visibleGraph().outgoingEdges(session.node()).stream()
            .filter(edge -> edge.type() == tourdelost.world.Edge.Type.ROAD)
            .map(edge -> edge.fromNodeId().equals(session.node()) ? edge.toNodeId() : edge.fromNodeId())
            .map(session::requestMove).flatMap(Optional::stream).findFirst().orElseThrow();
        session.completeMove(move);
        require(session.undo(), "Cannot undo a completed move on " + id);
        require(session.node().equals(level.map().startNodeId()) && session.travelHistory().isEmpty()
            && session.resources().equals(resources) && session.progress().equals(progress)
            && session.mapMarks().equals(marks) && List.copyOf(session.visibleGraph().nodes()).equals(visibleNodes)
            && List.copyOf(session.visibleGraph().edges()).equals(visibleEdges),
            "Undo did not restore mission and map state on " + id);
    }

    private void checkReturnToPrevious() {
        start("L01");
        expectResourceCount(11);
        require(!button("ย้อนขั้นก่อนหน้า").isEnabled(), "Undo enabled before a completed step");
        move("A");
        expectResourceCount(8);
        GraphMapPanel map = clickMap("H");
        require(!button("ย้อนขั้นก่อนหน้า").isEnabled(), "Undo enabled while moving");
        map.finishCharacterAnimation();
        press("ตรวจอุณหภูมิยา");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: H", "3 / 11");
        expectResourceCount(3);
        require(button("ตรวจอุณหภูมิยา").isEnabled(), "Undo must restore inspection activity");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: A", "8 / 11");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: S", "11 / 11");
        expectResourceCount(11);
        require(!button("ย้อนขั้นก่อนหน้า").isEnabled(), "Undo history should be empty");
        move("B"); move("C");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: B", "9 / 11", "เดินแล้ว S → B");
        press("ส่งคำสั่งเริ่มด่านใหม่");
        expect("11 / 11");
        expectResourceCount(11);
        require(!button("ย้อนขั้นก่อนหน้า").isEnabled(), "Restart must clear undo history");
        move("A"); move("H"); press("ตรวจอุณหภูมิยา"); move("T"); press("ส่งยา");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: T", "1 / 11");
        noButton("เปิดบทเรียน");
        require(button("ส่งยา").isEnabled(), "Undo victory must restore delivery action");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: H", "3 / 11");
        move("T"); move("D");
        press("ย้อนขั้นก่อนหน้า");
        expect("ตำแหน่ง: T", "1 / 11");
        require(button("ส่งยา").isEnabled(), "Undo must recover a stranded attempt");
        System.out.println("PASS undo restores energy, route history, inspection, win/loss state; blocks pending moves and resets");
    }

    private void expectResourceCount(int remaining) {
        expectResourceCount(remaining, 11);
    }

    private void expectResourceCount(int remaining, int capacity) {
        ResourceHud resource = components(current()).filter(ResourceHud.class::isInstance)
            .map(ResourceHud.class::cast).findFirst().orElseThrow();
        require(resource.isVisible() && resource.remaining() == remaining && resource.capacity() == capacity,
            "Resource counter does not match remaining budget");
    }

    private static void checkRealAnimation() throws Exception {
        var started = new FutureTask<>(() -> {
            var game = new GameFlowTest();
            game.press("เริ่มเกม");
            game.expect("L01", "ตำแหน่ง: S");
            game.expectIntro("L01");
            require(game.music.equals(List.of(MusicTrack.MENU, MusicTrack.L01)), "Quick start did not cue L01");
            game.startMission();
            game.clickMap("A");
            game.expect("ตำแหน่ง: S", "11 / 11", "กำลังเดินไป A");
            return game;
        });
        SwingUtilities.invokeLater(started);
        GameFlowTest game = started.get(5, TimeUnit.SECONDS);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            var arrived = new FutureTask<>(() -> {
                if (!game.hasText("ตำแหน่ง: A")) {
                    return false;
                }
                game.expect("8 / 11");
                return true;
            });
            SwingUtilities.invokeLater(arrived);
            if (arrived.get(1, TimeUnit.SECONDS)) {
                System.out.println("PASS title quick start and real Swing movement timer");
                SwingUtilities.invokeAndWait(game::checkQuickStartNextLevel);
                return;
            }
            Thread.sleep(30);
        }
        throw new AssertionError("Swing animation timer did not complete the approved move");
    }

    private void checkQuickStartNextLevel() {
        walk("H");
        press("ตรวจอุณหภูมิยา");
        walk("T");
        press("ส่งยา");
        finishLesson("ไปยังด่านถัดไป", LessonExpectations.delivery().size());
        expectIntro("L02");
        expect("ตำแหน่ง: S", "3 / 3");
        press("ย้อนกลับจากคำแนะนำภารกิจ");
        require(current() instanceof GamePanel, "Continuing from quick start should still return to the title");
        require(music.equals(List.of(MusicTrack.MENU, MusicTrack.L01, MusicTrack.L02, MusicTrack.MENU)),
            "Continuing to L02 did not switch music once");
        System.out.println("PASS quick start continues from the lesson to a fresh L02 briefing");
    }

    private void check(String id) {
        switch (id) {
            case "L01" -> checkL01();
            case "L02" -> checkL02();
            case "L04" -> checkL04();
            case "L06" -> checkL06();
            case "L07" -> checkL07();
            case "L08" -> checkL08();
            case "L09" -> checkL09();
            case "L10" -> checkL10();
            case "L11" -> checkL11();
            case "L12" -> checkL12();
            case "L13" -> checkL13();
            case "L14" -> checkL14();
            case "L03" -> checkL03();
            case "L05" -> checkL05();
            case "L15" -> checkL15();
            default -> throw new AssertionError("Missing game flow test for " + id);
        }
    }

    private void checkL01() {
        select("L01");
        move("A");
        expect("ตำแหน่ง: S", "11 / 11");
        noButton("เปิดบทเรียน");
        startMission();
        require(components(current()).filter(MissionBriefing.class::isInstance).noneMatch(Component::isVisible),
            "Starting should dismiss the mission briefing");
        expect("เริ่มที่ S", "ใช้พลังงาน 0 หน่วย");
        expectChecklist("รอดำเนินการ", "ล็อก");

        GraphMapPanel map = clickMap("A");
        clickMap("B");
        expect("ตำแหน่ง: S", "กำลังเดินไป A", "เริ่มที่ S", "ใช้พลังงาน 0 หน่วย");
        press("เริ่มใหม่");
        map.finishCharacterAnimation();
        expect("ตำแหน่ง: S", "11 / 11");
        expect("เริ่มที่ S", "ใช้พลังงาน 0 หน่วย");

        move("T");
        expect("ไม่มีถนนตรง", "ตำแหน่ง: S", "เริ่มที่ S", "ใช้พลังงาน 0 หน่วย");
        expectMapWarning("ไม่มีถนนตรง");
        require(visibleResult().isEmpty(), "A rejected move opened the result modal");
        expectChecklist("รอดำเนินการ", "ล็อก");
        walk("B", "C", "T");
        expect("3 / 11", "เดินแล้ว S → B → C → T", "ใช้พลังงาน 8 หน่วย");
        noButton("ส่งยา");
        expectMapWarning("แวะตรวจอุณหภูมิยาที่ศูนย์ตรวจยาก่อนส่งยา");
        noButton("เปิดบทเรียน");

        press("เริ่มใหม่");
        require(components(current()).filter(MapWarning.class::isInstance).noneMatch(Component::isVisible),
            "Restart left the previous warning over the map");
        walk("A", "S", "B", "C");
        expect("ไม่สำเร็จ", "1 / 11", "เดินแล้ว S → A → S → B → C");
        checkResult(false);
        expectChecklist("ทำต่อไม่ได้", "ทำต่อไม่ได้");
        noButton("เปิดบทเรียน");
        noButton("ด่านถัดไป");

        press("เริ่มใหม่");
        walk("A", "H");
        expect("เดินแล้ว S → A → H", "ใช้พลังงาน 8 หน่วย");
        expectChecklist("พร้อมทำ", "ล็อก");
        press("ตรวจอุณหภูมิยา");
        expectChecklist("สำเร็จ", "รอดำเนินการ");
        move("T");
        expect("1 / 11");
        expectChecklist("สำเร็จ", "พร้อมทำ");
        move("D");
        expectChecklist("สำเร็จ", "ทำต่อไม่ได้");
        press("ย้อนขั้นก่อนหน้า");
        expectChecklist("สำเร็จ", "พร้อมทำ");
        press("ส่งยา");
        expectChecklist("สำเร็จ", "สำเร็จ");
        wins("Dijkstra", LessonExpectations.delivery());
        require(button("ด่านถัดไป").isEnabled(), "Returning from the lesson must retain the next level action");
        press("เริ่มใหม่");
        noButton("ด่านถัดไป");
        expect("ตำแหน่ง: S", "11 / 11");
        noButton("เปิดบทเรียน");
        press("ย้อนกลับ");
        require(button("เลือกด่าน L01").isEnabled(), "Back must return to the level selector");
        require("ผ่านแล้ว".equals(button("เลือกด่าน L01").getToolTipText()),
            "A win did not mark the map after replaying");
        require("ยังไม่ผ่าน".equals(button("เลือกด่าน L02").getToolTipText()),
            "An unplayed map was marked completed");
        require(music.equals(List.of(MusicTrack.MENU, MusicTrack.L01, MusicTrack.MENU)),
            "Returning to the selector should restore menu music once");
        press("เลือกด่าน L02");
        expectIntro("L02");
        require(music.getLast() == MusicTrack.L02, "Selecting another level should switch the soundtrack");
    }

    private void checkL02() {
        start("L02");
        expectResourceCount(3, 3);
        walk("A", "S", "C");
        expect("0 / 3", "ไม่สำเร็จ");
        noButton("เปิดบทเรียน");
        for (List<String> route : List.of(List.of("A", "B"), List.of("A", "D"), List.of("C", "D"))) {
            press("เริ่มใหม่");
            expect("3 / 3");
            walk(route.get(0), route.get(1), "T");
            expect("0 / 3");
            press("ส่งอาหาร");
            wins("BFS", LessonExpectations.foodDelivery());
        }
        advanceTo("L03");
        expect("ตำแหน่ง: S");
        press("ย้อนกลับจากคำแนะนำภารกิจ");
        require(current() instanceof LevelSelectPanel, "Continuing from the selector should return to the selector");
    }

    private void expectChecklist(String... statuses) {
        Component root = visibleResult().orElseGet(this::current);
        var checklist = components(root).filter(MissionChecklist.class::isInstance)
            .filter(row -> root instanceof MissionSummary
                || SwingUtilities.getAncestorOfClass(MissionSummary.class, row) == null)
            .filter(Component::isVisible).findFirst().orElseThrow();
        var actual = components(checklist).filter(JTextArea.class::isInstance)
            .map(row -> row.getAccessibleContext().getAccessibleDescription()).toList();
        require(actual.equals(List.of(statuses)), "Unexpected checklist states: " + actual);
    }

    private void checkL04() {
        start("L04");
        walk("B");
        noButton("ต่อสายไป E (4)");
        walk("A");
        press("ต่อสายไป D (5)");
        walk("B", "C", "F");
        noButton("ต่อสายไป G (1)");
        expect("14 / 19");
        press("เริ่มใหม่");
        expect("19 / 19", "ตำแหน่ง: A");
        press("ต่อสายไป B (3)");
        press("ต่อสายไป D (5)");
        walk("D");
        press("ต่อสายไป E (2)");
        walk("E");
        press("ต่อสายไป F (5)");
        walk("F");
        press("ต่อสายไป G (1)");
        press("ต่อสายไป C (3)");
        expect("0 / 19", "7 / 7");
        wins("Prim", LessonExpectations.powerExpansion());
    }

    private void checkL06() {
        start("L06");
        String northSupply = "โรงผลิตน้ำ ไป ปั๊มเหนือ · เพิ่ม";
        String southSupply = "โรงผลิตน้ำ ไป ปั๊มใต้ · เพิ่ม";
        String northFilter = "ปั๊มเหนือ ไป สถานีกรองเหนือ · เพิ่ม";
        expect("โรงผลิตน้ำ ไป ปั๊มเหนือ", "โรงผลิตน้ำ ไป ปั๊มใต้");
        noButton(northFilter);
        press("ทดสอบแผนน้ำ");
        expect("น้ำถึงปลายทาง 0 / 8");
        adjust(northSupply, 3);
        press("ทดสอบแผนน้ำ");
        expect("น้ำเข้าออกไม่สมดุลที่ A");
        noButton("เปิดบทเรียน");
        walk("A");
        expect("ต้นทุน 0");
        noButton(northSupply);
        adjust(northFilter, 3);
        press(northFilter);
        expectMapWarning("จุดนี้รับน้ำมา 3 หน่วย");
        expect("A→C · 3 / 4");
        press("ปั๊มเหนือ ไป สถานีกรองเหนือ · ลด");
        expect("A→C · 2 / 4");
        press(northFilter);
        walk("S");
        press(northSupply);
        press(northSupply);
        expectMapWarning("ท่อนี้เต็มแล้ว");
        adjust(southSupply, 4);
        walk("A");
        press(northFilter);
        walk("S", "B");
        adjust("ปั๊มใต้ ไป สถานีแยกน้ำ · เพิ่ม", 4);
        walk("D");
        adjust("สถานีแยกน้ำ ไป บ่อพักใต้ · เพิ่ม", 3);
        press("สถานีแยกน้ำ ไป สถานีกรองเหนือ · เพิ่ม");
        press("สถานีแยกน้ำ ไป สถานีกรองเหนือ · เพิ่ม");
        expectMapWarning("จุดนี้รับน้ำมา 4 หน่วย");
        expect("D→C · 1 / 2");
        walk("E");
        adjust("บ่อพักใต้ ไป ถังน้ำกลางเมือง · เพิ่ม", 3);
        walk("T");
        noButton("เพิ่ม");
        noButton("ลด");
        walk("C");
        adjust("สถานีกรองเหนือ ไป ถังน้ำกลางเมือง · เพิ่ม", 5);
        press("ทดสอบแผนน้ำ");
        wins("Maximum Flow", LessonExpectations.water("L06"));
        press("เริ่มใหม่");
        expect("น้ำถึง T 0 / 8");
    }

    private void adjust(String name, int times) {
        for (int n = 0; n < times; n++) {
            press(name);
        }
    }

    private void checkL07() {
        start("L07");
        press("โรงผลิตน้ำ ไป ปั๊มเหนือ · ปิดวาล์ว");
        expect("เกินงบ", "4 / 4");
        walk("A");
        require(!button("ปั๊มเหนือ ไป สถานีกรองเหนือ · เปิดวาล์ว").isEnabled(), "An open valve cannot be opened again");
        press("ปั๊มเหนือ ไป สถานีกรองเหนือ · ปิดวาล์ว");
        require(!button("ปั๊มเหนือ ไป สถานีกรองเหนือ · ปิดวาล์ว").isEnabled(), "A closed valve cannot be closed again");
        press("ปั๊มเหนือ ไป สถานีกรองเหนือ · เปิดวาล์ว");
        expect("4 / 4");
        press("ปั๊มเหนือ ไป สถานีกรองเหนือ · ปิดวาล์ว");
        press("ทดสอบวาล์ว");
        expect("น้ำยังไหลถึง T");
        expectMapWarning("น้ำยังไหลถึง T");
        noButton("เปิดบทเรียน");
        walk("C");
        press("สถานีแยกน้ำ ไป สถานีกรองเหนือ · ปิดวาล์ว");
        walk("T");
        press("บ่อพักใต้ ไป ถังน้ำเขตที่พัก · ปิดวาล์ว");
        expect("0 / 4");
        press("ทดสอบวาล์ว");
        wins("Minimum Cut", LessonExpectations.water("L07"));
        press("เริ่มใหม่");
        expect("4 / 4", "A→C · เปิด");
    }

    private void checkL08() {
        start("L08");
        expect("น้ำถึง T 5 / 7");
        press("ทดสอบแผนน้ำ");
        expect("น้ำถึงปลายทาง 5 / 7");
        adjust("อ่างเก็บน้ำ ไป ปั๊มใต้ · เพิ่ม", 2);
        walk("B");
        adjust("ปั๊มใต้ ไป สถานีแบ่งน้ำใต้ · เพิ่ม", 2);
        press("ทดสอบแผนน้ำ");
        expect("น้ำเข้าออกไม่สมดุลที่ D");
        press("คำใบ้");
        press("ขอคำใบ้เพิ่ม");
        press("กลับไปเล่น");
        expect("ตำแหน่ง: B", "น้ำถึง T 5 / 7", "B→D · 3 / 3");
        walk("D");
        adjust("สถานีแบ่งน้ำเหนือ ไป สถานีแบ่งน้ำใต้ · ลด", 2);
        walk("C");
        adjust("สถานีแบ่งน้ำเหนือ ไป แปลงเกษตรรวม · เพิ่ม", 2);
        press("ทดสอบแผนน้ำ");
        expect("7 หน่วยต่อรอบ");
        wins("Maximum Flow", LessonExpectations.water("L08"));
        press("เริ่มใหม่");
        expect("น้ำถึง T 5 / 7", "C→D · 2 / 2");
    }

    private void checkL09() {
        start("L09");
        walk("B", "E");
        press("ทำงานที่ E");
        expect("รองานที่ B, D", "0 / 7");
        walk("B", "A");
        press("ทำงานที่ A");
        walk("D");
        press("ทำงานที่ D");
        walk("E");
        press("ทำงานที่ E");
        expect("รองานที่ B");
        walk("B");
        press("ทำงานที่ B");
        walk("E");
        press("ทำงานที่ E");
        walk("F");
        press("ทำงานที่ F");
        expect("รองานที่ C");
        walk("C");
        press("ทำงานที่ C");
        walk("F");
        press("ทำงานที่ F");
        walk("G");
        press("เปิดประตูท่าเรือ");
        wins("Topological Sort", LessonExpectations.harborTasks());
        press("เริ่มใหม่");
        expect("0 / 7", "ตำแหน่ง: A");
    }

    private void checkL10() {
        start("L10");
        press("เริ่มบันทึกวงที่ G");
        move("F");
        expect("ต้องเดินตามลูกศร", "ตำแหน่ง: G");
        press("ส่งหลักฐานวง");
        expect("ต้องปิดวง");
        noButton("เปิดบทเรียน");
        press("ล้างการบันทึก");
        walk("F", "C", "B");
        press("เริ่มบันทึกวงที่ B");
        walk("E", "F", "C", "B");
        press("ส่งหลักฐานวง");
        wins("Acyclic Checker", LessonExpectations.cycleTrace());
        press("เริ่มใหม่");
        expect("ตำแหน่ง: G", "เลือกจุดเริ่มบันทึกได้เอง");
    }

    private void checkL11() {
        start("L11");
        require(!button("สำนักงานใบอนุญาต ไป ฝ่ายประปา · กู้คืน").isEnabled(), "An installed fuse cannot be restored");
        press("สำนักงานใบอนุญาต ไป ฝ่ายประปา · ปลดฟิวส์");
        walk("B");
        press("ฝ่ายประปา ไป ศูนย์ทดสอบ · ปลดฟิวส์");
        expect("ปลดได้ครั้งละหนึ่งเส้น");
        press("ส่งแผนซ่อม");
        expect("ยังมีวงรอ");
        noButton("เปิดบทเรียน");
        press("สำนักงานใบอนุญาต ไป ฝ่ายประปา · กู้คืน");
        walk("F");
        press("ศูนย์ทดสอบ ไป ศูนย์ชุมชน · ปลดฟิวส์");
        press("ส่งแผนซ่อม");
        expect("ยังมีวงรอ");
        press("ศูนย์ทดสอบ ไป ศูนย์ชุมชน · กู้คืน");
        press("ฝ่ายประปา ไป ศูนย์ทดสอบ · ปลดฟิวส์");
        walk("B");
        press("ส่งแผนซ่อม");
        wins("Acyclic Checker", LessonExpectations.cycleRepair());
        press("เริ่มใหม่");
        expect("1 / 1", "ยังไม่ปลดเงื่อนไข");
    }

    private void checkL12() {
        start("L12");
        require(!button("จุดตรวจที่ ตลาดชุมชน · ถอน").isEnabled(), "An empty location cannot remove a checkpoint");
        press("จุดตรวจที่ ตลาดชุมชน · ตั้ง");
        press("ส่งแผนจุดตรวจ");
        expect("ยังมีถนน", "4 / 9");
        noButton("เปิดบทเรียน");
        walk("A");
        press("จุดตรวจที่ ท่าเรือ · ตั้ง");
        press("จุดตรวจที่ ท่าเรือ · ถอน");
        expect("5 / 6");
        press("จุดตรวจที่ ท่าเรือ · ตั้ง");
        walk("C", "D");
        press("จุดตรวจที่ สถานีรถโดยสาร · ตั้ง");
        walk("E");
        press("จุดตรวจที่ คลินิก · ตั้ง");
        expect("ดูแลถนน 9 / 9");
        press("ส่งแผนจุดตรวจ");
        expect("ใช้ 4 จุด");
        wins("Approximated Vertex Cover", LessonExpectations.checkpoints());
        press("เริ่มใหม่");
        expect("6 / 6", "ดูแลถนน 0 / 9");
    }

    private void checkL13() {
        start("L13");
        walk("F");
        move("G");
        expect("ไม่มีถนนตรง");
        paintMap();
        var lastTest = button("ทดสอบปิด H");
        var viewport = (javax.swing.JViewport) SwingUtilities.getAncestorOfClass(
            javax.swing.JViewport.class, lastTest);
        var bounds = SwingUtilities.convertRectangle(lastTest.getParent(), lastTest.getBounds(), viewport.getView());
        require(!viewport.getViewRect().contains(bounds), "Closure list should scroll at the minimum size");
        viewport.scrollRectToVisible(SwingUtilities.convertRectangle(
            lastTest.getParent(), lastTest.getBounds(), viewport));
        require(viewport.getViewRect().contains(bounds), "Last closure action remains clipped after scrolling");
        press("ทดสอบปิด H");
        expect("ทดสอบ 1 / 8");
        press("ทดสอบปิด B");
        expect("ถนนที่เหลือแยก");
        walk("E", "A");
        press("สร้างถนน A–C");
        expect("ทดสอบ 0 / 8", "0 / 1");
        walk("C");
        press("ส่งผลทดสอบถนน");
        expect("ทดสอบการปิดทุกจุด");
        for (String node : List.of("A", "B", "C", "D", "E", "F", "G", "H")) {
            press("ทดสอบปิด " + node);
        }
        press("ส่งผลทดสอบถนน");
        expect("ไม่สำเร็จ");
        noButton("เปิดบทเรียน");
        press("เริ่มใหม่");
        expect("1 / 1", "ทดสอบ 0 / 8");
        walk("F");
        press("สร้างถนน F–G");
        walk("G", "F");
        for (String node : List.of("A", "B", "C", "D", "E", "F", "G", "H")) {
            press("ทดสอบปิด " + node);
        }
        press("ส่งผลทดสอบถนน");
        wins("Biconnected Components", LessonExpectations.roads("road-fg"));
        press("เริ่มใหม่");
        walk("F", "E");
        press("สร้างถนน E–H");
        walk("H", "E");
        for (String node : List.of("A", "B", "C", "D", "E", "F", "G", "H")) {
            press("ทดสอบปิด " + node);
        }
        press("ส่งผลทดสอบถนน");
        wins("Biconnected Components", LessonExpectations.roads("road-eh"));
    }

    private void checkL14() {
        start("L14");
        walk("D");
        press("ประมวลผล D");
        expect("เกินช่องที่เหลือ", "2 / 2", "ประมวลผล 0 / 8");
        noButton("เปิดบทเรียน");
        press("เริ่มใหม่");
        expect("ประมวลผล 0 / 8", "ตำแหน่ง: G", "2 / 2");
        press("ประมวลผล G");
        walk("D", "E", "F", "H");
        press("ประมวลผล H");
        walk("F", "E", "D", "A");
        press("ประมวลผล A");
        walk("B", "C");
        press("ประมวลผล C");
        expect("คู่ใหม่สะสม B–D, B–F", "0 / 2");
        walk("B", "A", "D");
        press("ประมวลผล D");
        walk("E", "F");
        press("ประมวลผล F");
        walk("C", "B");
        press("ประมวลผล B");
        walk("E");
        press("ประมวลผล E");
        var steps = LessonExpectations.forecast();
        wins("Cholesky (symbolic)", steps);
        finishLesson("ไปยังด่านถัดไป", steps.size());
        expectIntro("L15");
        require(music.getLast() == MusicTrack.L15, "Continuing from L14 did not switch to L15 music");
        press("ย้อนกลับจากคำแนะนำภารกิจ");
        require(current() instanceof LevelSelectPanel, "Continuing from a lesson must preserve the level selector");
    }

    private void checkL03() {
        start("L03");
        GraphMapPanel fog = paintMap();
        var startPosition = fog.nodeCenter("S");
        try {
            fog.nodeCenter("F");
            throw new AssertionError("F was visible before exploring");
        } catch (IllegalStateException expected) {
            // The map has no clickable point for a hidden location.
        }
        walk("A");
        require(paintMap().nodeCenter("S").equals(startPosition), "Exploration shifted the visible map");
        move("S");
        expect("ยังมีเพื่อนบ้านที่ต้องตรวจ");
        walk("C", "D", "B");
        move("A");
        expect("ต้องม้วนสายกลับตามจุดที่เดินมา", "ตำแหน่ง: B");
        walk("D", "C", "A", "E", "F");
        expect("ตรวจแล้ว 7 / 7");
        noButton("เปิดบทเรียน");
        walk("E", "A", "S");
        wins("DFS", LessonExpectations.fogSurvey());
        press("เริ่มใหม่");
        expect("ตรวจแล้ว 1 / 7", "ตำแหน่ง: S");
    }

    private void checkL05() {
        start("L05");
        press("ต่อสาย (2) สถานีจ่ายไฟ – ศาลากลาง");
        walk("B");
        press("ต่อสาย (7) ศาลากลาง – โรงเรียนอาชีพ");
        expect("สองสายแรกต้องอยู่ภายในคนละเขต");
        press("ต่อสาย (4) ศาลากลาง – ตลาดกลาง");
        expect("สองสายแรกต้องอยู่ภายในคนละเขต");
        walk("C", "D");
        press("ต่อสาย (1) คลินิก – สถานีรถไฟ");
        press("ต่อสาย (2) โรงเรียนอาชีพ – คลินิก");
        walk("H");
        press("ต่อสาย (3) ศูนย์กีฬา – สถานีรถไฟ");
        walk("G", "C");
        press("ต่อสาย (4) โรงเรียนอาชีพ – ศูนย์กีฬา");
        expect("ปลายสายอยู่ในกลุ่มเดียวกัน");
        walk("B");
        press("ต่อสาย (4) ศาลากลาง – ตลาดกลาง");
        walk("F");
        press("ต่อสาย (3) พิพิธภัณฑ์ – ตลาดกลาง");
        walk("B");
        press("ต่อสาย (7) ศาลากลาง – โรงเรียนอาชีพ");
        expect("0 / 22");
        wins("Kruskal", LessonExpectations.districtPower());
        press("เริ่มใหม่");
        expect("22 / 22", "เริ่มงานแล้ว 0 / 2");
    }

    private void checkL15() {
        start("L15");
        noButton("มอบ A ให้ B");
        press("ส่งแผนมอบหมาย");
        expect("ต้องมอบหมายสถานี");
        walk("E");
        press("มอบ E ให้ A");
        walk("F");
        press("มอบ F ให้ C");
        walk("G");
        press("มอบ G ให้ D");
        walk("H");
        press("มอบ H ให้ C");
        press("ส่งแผนมอบหมาย");
        expect("ช่อง A–E ไม่มีช่องรองรับระหว่าง A กับ A");
        noButton("เปิดบทเรียน");
        noButton("ด่านถัดไป");
        walk("G", "F", "E");
        press("มอบ E ให้ B");
        press("ส่งแผนมอบหมาย");
        wins("Endomorphism Animator", LessonExpectations.service("B", "C", "D", "C"), "กลับไปเลือกด่าน");
        noButton("ด่านถัดไป");
        press("เริ่มใหม่");
        expect("E → รอมอบหมาย", "ตำแหน่ง: A");
        walk("E");
        press("มอบ E ให้ B");
        walk("F");
        press("มอบ F ให้ A");
        walk("G");
        press("มอบ G ให้ B");
        walk("H");
        press("มอบ H ให้ C");
        press("ส่งแผนมอบหมาย");
        var steps = LessonExpectations.service("B", "A", "B", "C");
        wins("Endomorphism Animator", steps, "กลับไปเลือกด่าน");
        finishLesson("กลับไปเลือกด่าน", steps.size());
        require(current() instanceof LevelSelectPanel, "The final lesson should return to the level selector");
        require(music.getLast() == MusicTrack.MENU, "Finishing L15 did not restore menu music");
    }

    private void select(String id) {
        press("เลือกด่าน");
        for (int i = 1; i <= 15; i++) {
            String candidate = String.format(Locale.ROOT, "L%02d", i);
            require(button("เลือกด่าน " + candidate).isEnabled() == Levels.find(candidate).isPresent(),
                "Incorrect availability for " + candidate);
        }
        press("เลือกด่าน " + id);
        require(music.equals(List.of(MusicTrack.MENU, MusicTrack.forLevel(id))),
            "Level selector did not cue the soundtrack for " + id);
        expectedTheme = CityTheme.forLevel(id);
        expectedLevelId = id;
        require(expectedTheme != CityTheme.MENU, "Missing theme for " + id);
        expect(id);
        expectIntro(id);
        paintMap();
    }

    private void expectIntro(String id) {
        String story = Levels.find(id).orElseThrow().story();
        require(!story.isBlank(), "Missing story for " + id);
        var modal = components(current()).filter(MissionBriefing.class::isInstance)
            .filter(Component::isVisible).findFirst().orElseThrow();
        buttons("ข้ามแอนิเมชัน").findFirst().ifPresent(button -> button.doClick(0));
        var briefing = components(modal).filter(JTextPane.class::isInstance)
            .map(JTextPane.class::cast).findFirst().orElseThrow();
        require(briefing.getText().equals(story), "Wrong story for " + id);
        require(button("ต่อไป").isEnabled(), "Briefing has no story action for " + id);
        noButton("เปิดบทเรียน");
        noButton("ด่านถัดไป");
    }

    private void advanceTo(String id) {
        expect("สำเร็จ");
        var compactSize = content.getSize();
        for (Dimension size : List.of(compactSize, new Dimension(1280, 720))) {
            content.setSize(size);
            layout(content);
            for (String action : List.of("เปิดบทเรียน", "ด่านถัดไป")) {
                var button = button(action);
                require(button.getVisibleRect().equals(new Rectangle(button.getSize()))
                        && button.getFontMetrics(button.getFont()).stringWidth(button.getText()) <= button.getWidth() - 16,
                    action + " is clipped at " + size);
            }
        }
        content.setSize(compactSize);
        GameplayLayoutTest.click(content, "ด่านถัดไป");
        expectedTheme = CityTheme.forLevel(id);
        expect(id);
        expectIntro(id);
        require(music.getLast() == MusicTrack.forLevel(id), "Next level did not switch the soundtrack to " + id);
    }

    private void start(String id) {
        select(id);
        startMission();
    }

    private void walk(String... nodes) {
        for (String node : nodes) {
            move(node);
            expect("ตำแหน่ง: " + node);
        }
    }

    private void move(String node) {
        clickMap(node).finishCharacterAnimation();
    }

    private GraphMapPanel paintMap() {
        content.setSize(944, 501);
        layout(content);
        GraphMapPanel map = components(current()).filter(GraphMapPanel.class::isInstance)
            .map(GraphMapPanel.class::cast).findFirst().orElseThrow();
        require(map.getWidth() > 0 && map.getHeight() > 0, "Map collapsed at minimum window size");
        BufferedImage rendered = renderMap(map);
        if (map.getParent() instanceof CanalGameplayHud) {
            String levelId = IntStream.rangeClosed(1, 15)
                .mapToObj(index -> String.format(Locale.ROOT, "L%02d", index))
                .filter(id -> CityTheme.forLevel(id).equals(expectedTheme)).findFirst().orElseThrow();
            var center = map.nodeCenter(Levels.find(levelId).orElseThrow().map().startNodeId());
            require((rendered.getRGB(center.x, center.y) >>> 24) != 0, "The illustrated map did not draw the start");
        } else {
            require(rendered.getRGB(12, 55) == expectedTheme.map().getRGB(), "The map did not use the level palette");
        }
        return map;
    }

    private static BufferedImage renderMap(GraphMapPanel map) {
        var image = new BufferedImage(map.getWidth(), map.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            map.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static void layout(Container container) {
        container.doLayout();
        for (Component component : container.getComponents()) {
            if (component.isVisible() && component instanceof Container child) {
                layout(child);
            }
        }
    }

    private GraphMapPanel clickMap(String node) {
        GraphMapPanel map = paintMap();
        var point = map.nodeCenter(node);
        require(map.contains(point), "Map node outside viewport: " + node);
        map.dispatchEvent(new MouseEvent(map, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
            0, point.x, point.y, 1, false, MouseEvent.BUTTON1));
        return map;
    }

    private void wins(String algorithm, List<ExpectedStep> expectedSteps) {
        wins(algorithm, expectedSteps, "ไปยังด่านถัดไป");
    }

    private void wins(String algorithm, List<ExpectedStep> expectedSteps, String finishLabel) {
        expect("สำเร็จ");
        checkResult(true);
        int musicRequests = music.size();
        press("เปิดบทเรียน");
        expect(algorithm);
        var notes = LessonStudyNotes.find(expectedLevelId).orElseThrow();
        var overview = lessonNote("ภาพรวมบทเรียน");
        var takeaway = lessonNote("สรุปบทเรียน");
        require(overview.isVisible() && overview.getText().equals(notes.introduction()),
            expectedLevelId + " should open with its own introduction");
        int total = expectedSteps.size();
        require(total >= 2, "Missing worked steps for " + algorithm);
        require(!button("ขั้นก่อนหน้า").isEnabled(), "The first step must not have a predecessor");
        for (int index = 0; index < total; index++) {
            int step = index + 1;
            expect("ขั้น " + step + " / " + total);
            checkLessonStep(expectedSteps.get(index), paintMap(), step);
            saveLessonSnapshot(step);
            require(takeaway.isVisible() == (step == total),
                expectedLevelId + " should show its takeaway only on the last step");
            if (step == total) {
                require(takeaway.getText().contains(notes.takeaway()), expectedLevelId + " has the wrong takeaway");
            }
            if (index == 0 && algorithm.equals("BFS")) {
                checkLessonScroll();
            }
            if (step < total) {
                noButton(finishLabel);
                press("ขั้นถัดไป");
            } else {
                noButton("ขั้นถัดไป");
                expect("ขั้นสุดท้ายของบทเรียน");
                checkLessonFinishButton(finishLabel);
            }
        }
        press("ขั้นก่อนหน้า");
        expect("ขั้น " + (total - 1) + " / " + total);
        checkLessonStep(expectedSteps.get(total - 2), paintMap(), total - 1);
        noButton(finishLabel);
        require(button("ขั้นถัดไป").isEnabled(), "Going back should restore the next-step action");
        press("ขั้นถัดไป");
        press("เริ่มสาธิตใหม่");
        expect("ขั้น 1 / " + total);
        checkLessonStep(expectedSteps.getFirst(), paintMap(), 1);
        noButton(finishLabel);
        require(button("ขั้นถัดไป").isEnabled(), "Replaying should restore the next-step action");
        press("กลับไปดูผลภารกิจ");
        checkResult(true);
        require(button("เปิดบทเรียน").isEnabled(), "Back must retain the win");
        require(music.size() == musicRequests, "Opening, replaying or leaving a lesson restarted the music");
    }

    private void checkLessonFinishButton(String finishLabel) {
        var compact = content.getSize();
        for (Dimension size : List.of(compact, new Dimension(1280, 720))) {
            content.setSize(size);
            layout(content);
            var finish = button(finishLabel);
            require(finish.isEnabled() && finishLabel.equals(finish.getAccessibleContext().getAccessibleName()),
                "The last step must offer an accessible " + finishLabel + " action");
            require(finish.getVisibleRect().equals(new Rectangle(finish.getSize()))
                    && finish.getFontMetrics(finish.getFont()).stringWidth(finish.getText()) <= finish.getWidth() - 16,
                "Clipped lesson finish button at " + size);
            var status = components(current()).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(label -> "ขั้นสุดท้ายของบทเรียน".equals(label.getText())).findFirst().orElseThrow();
            var insets = status.getInsets();
            require(!status.isVisible() || status.getFontMetrics(status.getFont()).stringWidth(status.getText())
                    <= status.getWidth() - insets.left - insets.right,
                "Clipped lesson finish status at " + size);
        }
        content.setSize(compact);
        layout(content);
    }

    private void finishLesson(String finishLabel, int steps) {
        press("เปิดบทเรียน");
        for (int index = 1; index < steps; index++) {
            press("ขั้นถัดไป");
        }
        press(finishLabel);
    }

    private Optional<Component> visibleResult() {
        return components(current()).filter(MissionSummary.class::isInstance).filter(Component::isVisible).findFirst();
    }

    private void checkResult(boolean success) {
        Component modal = visibleResult().orElseThrow(() -> new AssertionError("Missing mission result modal"));
        noButton("คำใบ้");
        layout(content);
        var labels = components(modal).filter(JLabel.class::isInstance).map(JLabel.class::cast).toList();
        require(labels.stream().anyMatch(label -> (success ? "Success" : "Fail")
            .equals(label.getText())), "Wrong mission result title");
        require(labels.stream().anyMatch(label -> label.getIcon() != null
            && label.getWidth() >= label.getIcon().getIconWidth()
            && label.getHeight() >= label.getIcon().getIconHeight()), "Missing or clipped result icon");
        var detail = components(modal).filter(JTextPane.class::isInstance).map(JTextPane.class::cast)
            .findFirst().orElseThrow();
        require(!detail.getText().isBlank() && detail.getWidth() > 0
                && detail.getVisibleRect().equals(new Rectangle(detail.getSize())),
            "Missing or clipped result details");
        GameplayLayoutTest.checkLastLine(detail, "mission result");
        require(SwingUtilities.isDescendingFrom(button("เริ่มใหม่"), modal), "Retry must be inside the result modal");
        if (success) {
            require(SwingUtilities.isDescendingFrom(button("เปิดบทเรียน"), modal),
                "Lesson must be inside the result modal");
        } else {
            noButton("เปิดบทเรียน");
        }
    }

    private void checkLessonStep(ExpectedStep expected, GraphMapPanel map, int step) {
        String context = expectedTheme + " lesson step " + step;
        require(lessonScroll().getViewport().getViewPosition().equals(new Point()),
            context + " should start at the top of the lesson");
        require(lessonNote("ภาพรวมบทเรียน").isVisible() == (step == 1),
            context + " should show the overview only on the first step");
        checkLessonTextBounds(context);
        boolean calculationMatches = screenText().contains(expected.calculation());
        require(calculationMatches,
            context + " expected calculation " + expected.calculation() + " in " + screenText());
        var reference = GraphMapPanel.createLessonMap(expected.graph());
        reference.useTheme(expectedTheme);
        if ("L01".equals(expectedLevelId) || LessonStudyNotes.find(expectedLevelId).isPresent()) {
            reference.useRouteLessonStyle(expectedLevelId);
        }
        reference.setSize(map.getSize());
        reference.updateLessonDiagram(expected.graph(), expected.nodes(), expected.edges(), expected.alternateEdges());
        require(Arrays.equals(renderedPixels(map), renderedPixels(reference)),
            context + " rendered a different graph or highlights than " + expected.nodes() + " / " + expected.edges());
        if (!expected.alternateEdges().isEmpty()) {
            var viewport = lessonScroll().getViewport();
            var comparison = components(viewport).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .filter(area -> "ทางที่นำมาเทียบ".equals(area.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow();
            var bounds = SwingUtilities.convertRectangle(comparison.getParent(), comparison.getBounds(), viewport);
            require(comparison.isVisible() && bounds.y + bounds.height <= viewport.getHeight(),
                context + " hides part of the amber route explanation");
        }

        var compactSize = content.getSize();
        content.setSize(1280, 720);
        layout(content);
        checkLessonTextBounds(context);
        content.setSize(compactSize);
        layout(content);
    }

    private JTextArea lessonNote(String name) {
        return components(current()).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
            .filter(area -> name.equals(area.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
    }

    private JScrollPane lessonScroll() {
        return components(current()).filter(JScrollPane.class::isInstance)
            .map(JScrollPane.class::cast).findFirst().orElseThrow();
    }

    private void saveLessonSnapshot(int step) {
        String directory = System.getProperty("tourdelost.lessonSnapshots");
        if (directory == null) {
            return;
        }
        Path folder = Path.of(directory, expectedLevelId);
        var image = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
        var canvas = image.createGraphics();
        try {
            content.printAll(canvas);
            Files.createDirectories(folder);
            ImageIO.write(image, "png", folder.resolve(String.format(Locale.ROOT, "step-%02d.png", step)).toFile());
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        } finally {
            canvas.dispose();
        }
    }

    private void checkLessonTextBounds(String context) {
        var viewport = lessonScroll().getViewport();
        require(viewport.getView().getWidth() == viewport.getExtentSize().width,
            context + " has text outside the viewport width");
        components(viewport.getView()).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
            .filter(Component::isVisible).forEach(area -> {
                var last = lastLine(area);
                require(last != null && last.getMaxY() <= area.getHeight() + 1,
                    context + " clips lesson text at " + content.getSize() + ": " + area.getText()
                        + "; area height " + area.getHeight() + ", last line " + last);
            });
    }

    private void checkLessonScroll() {
        var scroll = lessonScroll();
        var viewport = scroll.getViewport();
        var calculation = components(viewport.getView()).filter(JTextArea.class::isInstance)
            .map(JTextArea.class::cast)
            .filter(area -> "การคำนวณ".equals(area.getAccessibleContext().getAccessibleName()))
            .findFirst().orElseThrow();
        var finalLine = SwingUtilities.convertRectangle(calculation, lastLine(calculation).getBounds(), viewport.getView());
        if (viewport.getViewRect().contains(finalLine)) {
            return;
        }
        scroll.dispatchEvent(new MouseWheelEvent(scroll, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
            0, 10, 10, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 30));
        require(viewport.getViewRect().contains(finalLine), "Scrolling should reveal the full calculation");
    }

    private static Rectangle2D lastLine(JTextArea area) {
        try {
            return area.modelToView2D(area.getDocument().getLength());
        } catch (BadLocationException failure) {
            throw new AssertionError("Cannot locate the final line of lesson text", failure);
        }
    }

    private static int[] renderedPixels(GraphMapPanel map) {
        return ((DataBufferInt) renderMap(map).getRaster().getDataBuffer()).getData();
    }

    private Component current() {
        return Arrays.stream(content.getComponents()).filter(Component::isVisible).findFirst().orElseThrow();
    }

    private void startMission() {
        buttons("ข้ามแอนิเมชัน").findFirst().ifPresent(button -> button.doClick(0));
        while (buttons("ต่อไป").findAny().isPresent()) {
            press("ต่อไป");
            buttons("ข้ามแอนิเมชัน").findFirst().ifPresent(button -> button.doClick(0));
        }
        press("เริ่มเกม");
    }

    private void press(String name) {
        AbstractButton button = button(name);
        require(button.isEnabled(), "Disabled button: " + name);
        button.doClick(0);
    }

    private AbstractButton button(String name) {
        return buttons(name).findFirst().orElseThrow(() -> new AssertionError("Missing button: " + name));
    }

    private void noButton(String name) {
        require(buttons(name).findAny().isEmpty(), "Unexpected button: " + name);
    }

    private Stream<AbstractButton> buttons(String name) {
        return components(current()).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(button -> (GameplayLayoutTest.visibleWithin(button, current()) || button instanceof MenuImageButton)
                && (name.equals(button.getText()) || name.equals(button.getAccessibleContext().getAccessibleName())));
    }

    private boolean hasText(String part) {
        return screenText().stream().anyMatch(value -> value != null && value.contains(part));
    }

    private List<String> screenText() {
        return components(current()).map(component -> switch (component) {
            case JLabel label -> label.getText();
            case JTextArea area -> area.getText();
            case ResourceHud hud -> hud.getAccessibleContext().getAccessibleDescription();
            default -> "";
        }).toList();
    }

    private void expectMapWarning(String message) {
        layout(content);
        var warning = components(current()).filter(MapWarning.class::isInstance).map(MapWarning.class::cast)
            .filter(Component::isVisible).findFirst().orElseThrow(() -> new AssertionError("Missing map warning"));
        var text = components(warning).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
            .findFirst().orElseThrow();
        require(text.getText().contains(message) && text.getHeight() >= text.getFontMetrics(text.getFont()).getHeight(),
            "Missing or clipped warning text: " + message);
        require(components(current()).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
            .filter(area -> "สถานะภารกิจ".equals(area.getAccessibleContext().getAccessibleName()))
            .noneMatch(area -> area.getText().contains(message)), "Warning was duplicated in the mission sidebar");
        var center = SwingUtilities.convertPoint(warning, warning.getWidth() / 2, warning.getHeight() / 2, content);
        require(SwingUtilities.getDeepestComponentAt(content, center.x, center.y) instanceof GraphMapPanel,
            "The warning intercepted the map pointer");
    }

    private void expect(String... expected) {
        var text = screenText();
        for (String part : expected) {
            require(text.stream().anyMatch(value -> value != null && value.contains(part)),
                "Expected " + part + " in " + text);
        }
    }

    private static Stream<Component> components(Component root) {
        return root instanceof Container container
            ? Stream.concat(Stream.of(root), Arrays.stream(container.getComponents()).flatMap(GameFlowTest::components))
            : Stream.of(root);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
