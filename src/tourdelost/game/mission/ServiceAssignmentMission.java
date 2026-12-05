package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.RouteComparison;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class ServiceAssignmentMission extends Mission {
    private static final List<String> CENTERS = List.of("A", "B", "C", "D");
    private static final List<String> SERVICES = List.of("E", "F", "G", "H");
    private final Map<String, String> assignment = new LinkedHashMap<>();
    private final List<Edge> links;

    public ServiceAssignmentMission(LevelMap map) {
        super(map);
        CENTERS.forEach(center -> assignment.put(center, center));
        links = map.graph().edges().stream().filter(edge -> edge.type() == Edge.Type.DATA_LINK).toList();
    }

    @Override
    public List<String> progress() {
        List<String> rows = new ArrayList<>();
        rows.add("ศูนย์หลัก A, B, C, D รับหน้าที่เดิม");
        SERVICES.forEach(node -> rows.add(node + " → " + assignment.getOrDefault(node, "รอมอบหมาย")));
        return rows;
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(Set.copyOf(CENTERS), Set.of(), List.of());
    }

    @Override
    public List<Action> actions(String node) {
        List<Action> actions = new ArrayList<>();
        actions.add(new Action("submit", "ส่งแผนมอบหมาย", this::submit));
        if (SERVICES.contains(node)) {
            for (String center : CENTERS) {
                actions.add(new Action("assign-" + center, "มอบ " + node + " ให้ " + center, () -> {
                    assignment.put(node, center);
                    return MissionResult.active(node + " รับดูแลโดย " + center);
                }));
            }
        }
        return actions;
    }

    private MissionResult submit() {
        if (assignment.size() < CENTERS.size() + SERVICES.size()) {
            return MissionResult.rejected("ต้องมอบหมายสถานี E, F, G, H ให้ครบ");
        }
        for (Edge original : links) {
            String from = assignment.get(original.fromNodeId());
            String to = assignment.get(original.toNodeId());
            if (channel(from, to).isEmpty()) {
                return MissionResult.rejected("ช่อง " + original.fromNodeId() + "–" + original.toNodeId()
                    + " ไม่มีช่องรองรับระหว่าง " + from + " กับ " + to);
            }
        }
        return MissionResult.won("สำเร็จ · มอบหมายครบและรักษาช่องสื่อสารเดิมทุกเส้น");
    }

    private Optional<Edge> channel(String from, String to) {
        return map.graph().outgoingEdges(from).stream().filter(edge ->
            edge.type() == Edge.Type.DATA_LINK && edge.allowsTraversal(from, to)).findFirst();
    }

    @Override
    public Lesson lesson() {
        List<Step> steps = new ArrayList<>();
        steps.add(new Step("ตรึงศูนย์หลัก", "A–D ดูแลงานของตัวเอง อ่าน E → B ว่าโอนงานของ E ไปให้ B ตัวอักษรหลังลูกศรคือผู้รับงาน",
            String.join(" · ", SERVICES.stream().map(node -> node + " → " + assignment.get(node)).toList()),
            Set.copyOf(CENTERS), Set.of()));
        for (Edge original : links) {
            String from = assignment.get(original.fromNodeId());
            String to = assignment.get(original.toNodeId());
            Edge mapped = channel(from, to).orElseThrow();
            Optional<RouteComparison> originalChannel = original.id().equals(mapped.id())
                ? Optional.empty()
                : Optional.of(new RouteComparison("เส้นเหลืองประ · สายเดิม " + original.fromNodeId()
                    + "–" + original.toNodeId(), Set.of(original.id())));
            steps.add(new Step("ตรวจช่อง " + original.fromNodeId() + "–" + original.toNodeId(),
                "ตามหาผู้รับงานของทั้งสองปลาย แล้วดูว่ามีสายจริงระหว่างผู้รับงาน " + from + " กับ " + to + " หรือไม่",
                original.fromNodeId() + "–" + original.toNodeId() + " → " + from + "–" + to,
                Set.copyOf(List.of(original.fromNodeId(), original.toNodeId(), from, to)),
                Set.of(mapped.id()), Optional.empty(), originalChannel));
        }
        return new Lesson(map.graph(), "Endomorphism Animator",
            "Endomorphism คือการจับคู่จุดกับจุดในแผนที่เดิมโดยรักษาเส้นเชื่อม ทุกสถานีคู่ที่เคยติดต่อกัน "
            + "ต้องส่งงานไปยังผู้รับที่ติดต่อกันได้ด้วยสายเดิมที่มีอยู่", steps);
    }
}
