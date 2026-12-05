package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class CheckpointMission extends Mission {
    private static final int LIMIT = 6;
    private final Set<String> checkpoints = new LinkedHashSet<>();

    public CheckpointMission(LevelMap map) {
        super(map);
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("ชุดจุดตรวจ", (LIMIT - checkpoints.size()) + " / " + LIMIT));
    }

    @Override
    public List<String> progress() {
        return List.of("ดูแลถนน " + coveredEdges().size() + " / " + map.graph().edges().size(),
            checkpoints.isEmpty() ? "ยังไม่มีจุดตรวจ" : "จุดตรวจ " + String.join(", ", checkpoints));
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(checkpoints, coveredEdges(), List.of());
    }

    private Set<String> coveredEdges() {
        Set<String> ids = new LinkedHashSet<>();
        for (Edge road : map.graph().edges()) {
            if (checkpoints.contains(road.fromNodeId()) || checkpoints.contains(road.toNodeId())) {
                ids.add(road.id());
            }
        }
        return ids;
    }

    @Override
    public List<Action> actions(String node) {
        String verb = checkpoints.contains(node) ? "ถอน" : "ตั้ง";
        var group = new ControlGroup(node, "", "จุดตรวจที่ ", List.of("ตั้ง", "ถอน"));
        return List.of(new Action("checkpoint", verb + "จุดตรวจที่ " + node,
                true, () -> toggle(node), new Control(group, verb)),
            new Action("submit", "ส่งแผนจุดตรวจ", () -> coveredEdges().size() == map.graph().edges().size()
                ? MissionResult.won("สำเร็จ · ถนนทุกเส้นอยู่ในความดูแล ใช้ " + checkpoints.size() + " จุด")
                : MissionResult.rejected("ยังมีถนนที่ไม่มีจุดตรวจที่ปลายทั้งสองด้าน")));
    }

    private MissionResult toggle(String node) {
        if (checkpoints.remove(node)) {
            return MissionResult.active("ถอนจุดตรวจที่ " + node);
        }
        if (checkpoints.size() == LIMIT) {
            return MissionResult.rejected("ใช้ชุดจุดตรวจครบแล้ว");
        }
        checkpoints.add(node);
        return MissionResult.active("ตั้งจุดตรวจที่ " + node);
    }

    @Override
    public Lesson lesson() {
        Set<String> endpoints = new LinkedHashSet<>();
        Set<String> matching = new LinkedHashSet<>();
        List<Step> steps = new ArrayList<>();
        for (Edge road : map.graph().edges()) {
            String a = road.fromNodeId();
            String b = road.toNodeId();
            if (!endpoints.contains(a) && !endpoints.contains(b)) {
                endpoints.add(a);
                endpoints.add(b);
                matching.add(road.id());
                steps.add(new Step("เลือกถนน " + a + "–" + b,
                    "ถนนเส้นนี้ยังไม่มีจุดตรวจทั้งสองปลาย จึงเลือกปลายทั้งคู่ จุดตรวจแต่ละจุดยังดูแลถนนเส้นอื่นที่ต่อถึงจุดนั้นด้วย",
                    "จุดตรวจ " + String.join(", ", endpoints), endpoints, matching));
            }
        }
        steps.add(new Step("ถนนทุกเส้นมีปลายที่ถูกเลือก", "ถ้ายังมีถนนที่ไม่มีจุดตรวจทั้งสองปลาย เราจะเลือกถนนนั้นเพิ่มได้ เมื่อหาเส้นแบบนี้ไม่ได้ ทุกถนนจึงมีคนดูแล",
            "ใช้ " + endpoints.size() + " จุด · อาจมีแผนที่ใช้จุดน้อยกว่านี้", endpoints, matching));
        return new Lesson(map.graph(), "Approximated Vertex Cover", "Vertex Cover คือชุดจุดที่แตะถนนทุกเส้น วิธีนี้เลือกถนนที่ไม่ใช้ปลายร่วมกันแล้ววางทั้งสองปลาย "
            + "ทุกแผนต้องวางอย่างน้อยหนึ่งจุดต่อถนนที่เลือก วิธีนี้จึงใช้ไม่เกินสองเท่าของจำนวนจุดที่น้อยที่สุด", steps);
    }
}
