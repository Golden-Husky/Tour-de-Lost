package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import tourdelost.algorithm.Dependencies;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class RepairCycleMission extends Mission {
    private static final Set<String> FUSES = Set.of("dependency-ab", "dependency-bf", "dependency-fg");
    private String disabled = "";
    private Graph visibleGraph;

    public RepairCycleMission(LevelMap map) {
        super(map);
        visibleGraph = map.graph();
    }

    @Override
    public Graph visibleGraph() {
        return visibleGraph;
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(Set.of(), FUSES.stream().filter(id -> !id.equals(disabled))
            .collect(java.util.stream.Collectors.toSet()), List.of());
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("ฟิวส์ที่ยังปลดได้", (disabled.isEmpty() ? "1" : "0") + " / 1"));
    }

    @Override
    public List<String> progress() {
        return List.of(map.graph().findEdge(disabled).map(edge -> "ปลด " + label(edge)).orElse("ยังไม่ปลดเงื่อนไข"),
            "แนวที่ซ่อมได้ A→B, B→F, F→G");
    }

    @Override
    public List<Action> actions(String node) {
        List<Action> actions = new ArrayList<>();
        actions.add(new Action("submit", "ส่งแผนซ่อม", this::submit));
        map.graph().edges().stream().filter(edge -> FUSES.contains(edge.id()))
            .filter(edge -> edge.fromNodeId().equals(node) || edge.toNodeId().equals(node))
            .forEach(edge -> {
                boolean isDisabled = edge.id().equals(disabled);
                var group = new ControlGroup(edge, List.of("ปลดฟิวส์", "กู้คืน"));
                actions.add(new Action(edge.id(), (isDisabled ? "กู้คืน " : "ปลด ") + label(edge),
                    true, () -> toggle(edge), new Control(group, isDisabled ? "กู้คืน" : "ปลดฟิวส์")));
            });
        return actions;
    }

    private MissionResult toggle(Edge edge) {
        if (disabled.equals(edge.id())) {
            disabled = "";
            visibleGraph = map.graph();
            return MissionResult.active("กู้คืน " + label(edge));
        }
        if (!disabled.isEmpty()) {
            return MissionResult.rejected("ปลดได้ครั้งละหนึ่งเส้น ให้กู้คืนเส้นเดิมก่อน");
        }
        disabled = edge.id();
        visibleGraph = new Graph(map.graph().nodes(), map.graph().edges().stream()
            .filter(candidate -> !candidate.id().equals(disabled)).toList());
        return MissionResult.active("ปลด " + label(edge));
    }

    private MissionResult submit() {
        if (disabled.isEmpty()) {
            return MissionResult.rejected("ต้องปลดเงื่อนไขหนึ่งเส้นก่อนส่ง");
        }
        return Dependencies.findCycle(visibleGraph, Set.of()).isEmpty()
            ? MissionResult.won("สำเร็จ · เงื่อนไขที่เหลือไม่มีวงรอ")
            : MissionResult.rejected("ยังมีวงรอในเงื่อนไขที่เหลือ");
    }

    private static String label(Edge edge) {
        return edge.fromNodeId() + "→" + edge.toNodeId();
    }

    @Override
    public Lesson lesson() {
        return Dependencies.repairLesson(map.graph(), disabled, FUSES);
    }
}
