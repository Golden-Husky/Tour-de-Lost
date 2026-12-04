package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tourdelost.algorithm.RoadResilience;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class BackupRoadMission extends Mission {
    private final Map<String, Boolean> tests = new LinkedHashMap<>();
    private Graph graph;
    private Edge builtRoad;

    public BackupRoadMission(LevelMap map) {
        super(map);
        graph = map.graph();
    }

    @Override
    public Graph walkingGraph() {
        return graph;
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(Set.of(), builtRoad == null ? Set.of() : Set.of(builtRoad.id()),
            builtRoad == null ? map.candidateRoads() : List.of());
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("ชุดก่อสร้าง", (builtRoad == null ? 1 : 0) + " / 1"));
    }

    @Override
    public List<String> progress() {
        List<String> rows = new ArrayList<>();
        rows.add(builtRoad == null ? "แนวเส้นประ A–C, F–G, E–H" : "สร้างถนน " + label(builtRoad) + " แล้ว");
        rows.add("ทดสอบ " + tests.size() + " / " + graph.nodes().size() + " กรณี");
        if (!tests.isEmpty()) {
            rows.add(String.join(" · ", tests.entrySet().stream()
                .map(test -> test.getKey() + (test.getValue() ? " ผ่าน" : " ขาด")).toList()));
        }
        return rows;
    }

    @Override
    public List<Action> actions(String node) {
        List<Action> actions = new ArrayList<>();
        actions.add(new Action("submit", "ส่งผลทดสอบถนน", this::submit));
        if (builtRoad == null) {
            map.candidateRoads().stream()
                .filter(road -> road.fromNodeId().equals(node) || road.toNodeId().equals(node))
                .forEach(road -> actions.add(new Action(road.id(), "สร้างถนน " + label(road), () -> build(road))));
        }
        graph.nodes().forEach(place -> actions.add(new Action("test-" + place.id(),
            "ทดสอบปิด " + place.id(), () -> test(place.id()))));
        return actions;
    }

    private MissionResult build(Edge road) {
        List<Edge> roads = new ArrayList<>(map.graph().edges());
        roads.add(road);
        graph = new Graph(map.graph().nodes(), roads);
        builtRoad = road;
        tests.clear();
        return MissionResult.active("สร้างถนน " + label(road) + " แล้ว · ทดสอบผังใหม่");
    }

    private MissionResult test(String closed) {
        boolean connected = RoadResilience.connectedWithout(graph, closed);
        tests.put(closed, connected);
        return connected ? MissionResult.active("เมื่อปิด " + closed + " จุดที่เหลือยังเชื่อมถึงกัน")
            : MissionResult.rejected("เมื่อปิด " + closed + " ถนนที่เหลือแยกออกจากกัน");
    }

    private MissionResult submit() {
        if (builtRoad == null || tests.size() != graph.nodes().size()) {
            return MissionResult.rejected("ต้องสร้างถนนหนึ่งเส้นและทดสอบการปิดทุกจุดบนผังใหม่");
        }
        return tests.containsValue(false) ? MissionResult.lost("ไม่สำเร็จ · ผังใหม่ยังขาดเมื่อปิดบางจุด ให้เริ่มใหม่")
            : MissionResult.won("สำเร็จ · เมืองยังเชื่อมถึงกันเมื่อปิดจุดใดจุดหนึ่ง");
    }

    private static String label(Edge road) {
        return road.fromNodeId() + "–" + road.toNodeId();
    }

    @Override
    public Lesson lesson() {
        return RoadResilience.compare(map.graph(), graph, builtRoad);
    }
}
