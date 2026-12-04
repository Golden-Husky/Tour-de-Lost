package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tourdelost.algorithm.SymbolicCholesky;
import tourdelost.algorithm.SymbolicCholesky.Link;
import tourdelost.lesson.Lesson;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class ForecastMission extends Mission {
    private static final int LIMIT = 2;
    private final Set<String> finished = new LinkedHashSet<>();
    private final List<Link> newLinks = new ArrayList<>();
    private Set<Link> links;

    public ForecastMission(LevelMap map) {
        super(map);
        links = SymbolicCholesky.initialLinks(map.graph());
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("ช่องสำหรับคู่ใหม่", (LIMIT - newLinks.size()) + " / " + LIMIT));
    }

    @Override
    public List<String> progress() {
        List<String> rows = new ArrayList<>();
        rows.add("ประมวลผล " + finished.size() + " / " + map.graph().nodes().size());
        rows.add(finished.isEmpty() ? "ยังไม่ได้ประมวลผล" : String.join(" → ", finished));
        rows.add(newLinks.isEmpty() ? "ยังไม่มีคู่ใหม่" : "คู่ใหม่สะสม " + SymbolicCholesky.describe(newLinks));
        rows.add(links.isEmpty() ? "ไม่มีสายข้อมูลคงเหลือ" : "สายข้อมูลคงเหลือ " + SymbolicCholesky.describe(List.copyOf(links)));
        return rows;
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(finished, Set.of(), List.of());
    }

    @Override
    public List<Action> actions(String node) {
        return finished.contains(node) ? List.of()
            : List.of(new Action("process", "ประมวลผล " + node, () -> process(node)));
    }

    private MissionResult process(String node) {
        var change = SymbolicCholesky.eliminate(links, node);
        if (newLinks.size() + change.fill().size() > LIMIT) {
            return MissionResult.rejected("ประมวลผล " + node + " ตอนนี้ต้องเพิ่ม " + change.fill().size()
                + " คู่ เกินช่องที่เหลือ");
        }
        links = change.remaining();
        newLinks.addAll(change.fill());
        finished.add(node);
        if (finished.size() == map.graph().nodes().size()) {
            return MissionResult.won("สำเร็จ · ประมวลผลครบ เพิ่ม " + newLinks.size() + " คู่");
        }
        return MissionResult.active("ประมวลผล " + node + " แล้ว · เพิ่ม " + change.fill().size() + " คู่");
    }

    @Override
    public Lesson lesson() {
        return SymbolicCholesky.lesson(map.graph(), List.of("G", "H", "A", "C", "D", "F", "B", "E"));
    }
}
