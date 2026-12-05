package tourdelost.game.mission;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import tourdelost.algorithm.PipeNetwork;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class ValveCutMission extends Mission {
    private static final int BUDGET = 4;
    private final List<Edge> pipes;
    private final Set<String> closed = new LinkedHashSet<>();

    public ValveCutMission(LevelMap map) {
        super(map);
        pipes = map.graph().edges().stream().filter(edge -> edge.type() == Edge.Type.PIPE).toList();
    }

    @Override
    public MapMarks mapMarks() {
        Map<String, EdgeNote> notes = new LinkedHashMap<>();
        pipes.stream().filter(pipe -> closed.contains(pipe.id())).forEach(pipe ->
            notes.put(pipe.id(), new EdgeNote(pipe.capacity().orElseThrow() + " · ปิด", true)));
        return new MapMarks(Set.of(), Set.of(), List.of(), notes);
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("ความจุที่ยังปิดได้", (BUDGET - used()) + " / " + BUDGET));
    }

    @Override
    public List<String> progress() {
        return pipes.stream().map(pipe -> label(pipe) + " · " + (closed.contains(pipe.id()) ? "ปิด" : "เปิด")).toList();
    }

    @Override
    public List<Action> actions(String node) {
        List<Action> actions = new ArrayList<>();
        actions.add(new Action("submit", "ทดสอบวาล์ว", this::submit));
        pipes.stream().filter(pipe -> pipe.fromNodeId().equals(node) || pipe.toNodeId().equals(node))
            .forEach(pipe -> {
                boolean isClosed = closed.contains(pipe.id());
                var group = new ControlGroup(pipe, List.of("ปิดวาล์ว", "เปิดวาล์ว"));
                actions.add(new Action(pipe.id(), (isClosed ? "เปิด " : "ปิด ") + label(pipe),
                    true, () -> toggle(pipe), new Control(group, isClosed ? "เปิดวาล์ว" : "ปิดวาล์ว")));
            });
        return actions;
    }

    private MissionResult toggle(Edge pipe) {
        if (closed.remove(pipe.id())) {
            return MissionResult.active("เปิดคืน " + label(pipe));
        }
        if (used() + pipe.capacity().orElseThrow() > BUDGET) {
            return MissionResult.rejected("เกินงบความจุที่ปิดได้");
        }
        closed.add(pipe.id());
        return MissionResult.active("ปิด " + label(pipe));
    }

    private MissionResult submit() {
        Set<String> reached = new LinkedHashSet<>();
        var queue = new ArrayDeque<String>();
        reached.add("S");
        queue.add("S");
        while (!queue.isEmpty()) {
            for (Edge pipe : map.graph().outgoingEdges(queue.remove())) {
                if (pipe.type() == Edge.Type.PIPE && !closed.contains(pipe.id()) && reached.add(pipe.toNodeId())) {
                    queue.add(pipe.toNodeId());
                }
            }
        }
        return reached.contains("T") ? MissionResult.rejected("น้ำยังไหลถึง T ผ่านท่อที่เปิด")
            : MissionResult.won("สำเร็จ · น้ำไปไม่ถึง T ระงับความจุ " + used() + " หน่วย");
    }

    private int used() {
        return pipes.stream().filter(pipe -> closed.contains(pipe.id())).mapToInt(pipe -> pipe.capacity().orElseThrow()).sum();
    }

    private static String label(Edge pipe) {
        return pipe.fromNodeId() + "→" + pipe.toNodeId();
    }

    @Override
    public Lesson lesson() {
        return PipeNetwork.minimumCut(map.graph(), "S", "T");
    }
}
