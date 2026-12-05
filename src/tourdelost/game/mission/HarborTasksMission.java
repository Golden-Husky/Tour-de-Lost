package tourdelost.game.mission;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tourdelost.algorithm.Dependencies;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class HarborTasksMission extends Mission {
    private final Set<String> completed = new LinkedHashSet<>();

    public HarborTasksMission(LevelMap map) {
        super(map);
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(completed, Set.of(), List.of());
    }

    @Override
    public List<String> progress() {
        return List.of("งานเสร็จ " + completed.size() + " / " + map.graph().nodes().size(),
            completed.isEmpty() ? "เริ่มที่สำนักงาน A" : String.join(" → ", completed));
    }

    @Override
    public List<Action> actions(String node) {
        return completed.contains(node) ? List.of()
            : List.of(new Action("work", node.equals("G") ? "เปิดประตูท่าเรือ" : "ทำงานที่ " + node,
                () -> work(node)));
    }

    private MissionResult work(String node) {
        List<String> waitingFor = map.graph().edges().stream()
            .filter(edge -> edge.type() == Edge.Type.DEPENDENCY && edge.toNodeId().equals(node))
            .map(Edge::fromNodeId).filter(id -> !completed.contains(id)).toList();
        if (!waitingFor.isEmpty()) {
            return MissionResult.rejected("ยังต้องรองานที่ " + String.join(", ", waitingFor));
        }
        completed.add(node);
        return completed.size() == map.graph().nodes().size()
            ? MissionResult.won("สำเร็จ · งานครบและเปิดประตูท่าเรือแล้ว")
            : MissionResult.active("ทำงานที่ " + node + " เสร็จแล้ว");
    }

    @Override
    public Lesson lesson() {
        return Dependencies.topologicalLesson(map.graph());
    }
}
