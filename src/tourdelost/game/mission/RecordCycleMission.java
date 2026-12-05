package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import tourdelost.algorithm.Dependencies;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.MoveRecord;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class RecordCycleMission extends Mission {
    private final List<String> trace = new ArrayList<>();

    public RecordCycleMission(LevelMap map) {
        super(map);
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(Set.copyOf(trace), Set.of(), List.of());
    }

    @Override
    public List<String> progress() {
        return List.of(trace.isEmpty() ? "เลือกจุดเริ่มบันทึกได้เอง" : String.join(" → ", trace));
    }

    @Override
    public List<Action> actions(String node) {
        if (trace.isEmpty()) {
            return List.of(new Action("record", "เริ่มบันทึกวงที่ " + node, () -> {
                trace.add(node);
                return MissionResult.active("ตามลูกศรงานทีละโหนดเพื่อบันทึกวง");
            }));
        }
        return List.of(new Action("submit", "ส่งหลักฐานวง", () -> closed()
                ? MissionResult.won("สำเร็จ · ส่งหลักฐานวง " + String.join(" → ", trace))
                : MissionResult.rejected("ต้องปิดวงกลับจุดแรกก่อนส่ง")),
            new Action("clear", "ล้างการบันทึก", () -> {
                trace.clear();
                return MissionResult.active("ล้างการบันทึกแล้ว เลือกจุดเริ่มใหม่ได้");
            }));
    }

    @Override
    public Optional<String> rejectMove(String from, String to) {
        if (trace.isEmpty()) {
            return Optional.empty();
        }
        if (closed()) {
            return Optional.of("ปิดวงแล้ว ให้ส่งหลักฐานหรือล้างการบันทึก");
        }
        boolean follows = map.graph().outgoingEdges(from).stream()
            .anyMatch(edge -> edge.type() == Edge.Type.DEPENDENCY && edge.toNodeId().equals(to));
        if (!follows) {
            return Optional.of("ขณะบันทึกต้องเดินตามลูกศรจาก " + from);
        }
        if (trace.contains(to) && !trace.getFirst().equals(to)) {
            return Optional.of("จุดระหว่างทางต้องไม่ซ้ำ");
        }
        return Optional.empty();
    }

    @Override
    public MissionResult moved(MoveRecord move) {
        if (!trace.isEmpty()) {
            trace.add(move.toNodeId());
        }
        return closed() ? MissionResult.active("ปิดวงแล้ว · กดส่งหลักฐานวง") : super.moved(move);
    }

    private boolean closed() {
        return trace.size() > 1 && trace.getFirst().equals(trace.getLast());
    }

    @Override
    public Lesson lesson() {
        return Dependencies.cycleLesson(map.graph(), Set.of());
    }
}
