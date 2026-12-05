package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tourdelost.algorithm.PipeNetwork;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class WaterFlowMission extends Mission {
    public enum PipeControls { EITHER_END, OUTGOING_ONLY }

    private final List<Edge> pipes;
    private final Map<String, Integer> flow = new LinkedHashMap<>();
    private final int target;
    private final Map<String, Integer> initial;
    private final PipeControls pipeControls;

    public WaterFlowMission(LevelMap map, int target, Map<String, Integer> initial) {
        this(map, target, initial, PipeControls.EITHER_END);
    }

    public WaterFlowMission(LevelMap map, int target, Map<String, Integer> initial, PipeControls pipeControls) {
        super(map);
        this.initial = Map.copyOf(initial);
        this.target = target;
        this.pipeControls = pipeControls;
        pipes = map.graph().edges().stream().filter(edge -> edge.type() == Edge.Type.PIPE).toList();
        pipes.forEach(pipe -> flow.put(pipe.id(), initial.getOrDefault(pipe.id(), 0)));
    }

    @Override
    public MapMarks mapMarks() {
        Map<String, EdgeNote> notes = new LinkedHashMap<>();
        pipes.forEach(pipe -> notes.put(pipe.id(), new EdgeNote(
            flow.get(pipe.id()) + "/" + pipe.capacity().orElseThrow(), false, flow.get(pipe.id()))));
        return new MapMarks(Set.of(), Set.of(), List.of(), notes);
    }

    @Override
    public List<String> progress() {
        List<String> rows = new ArrayList<>();
        rows.add("น้ำถึง T " + balances().get("T") + " / " + target);
        pipes.forEach(pipe -> rows.add(label(pipe) + " · " + flow.get(pipe.id()) + " / "
            + pipe.capacity().orElseThrow()));
        return rows;
    }

    @Override
    public List<Action> actions(String node) {
        List<Action> actions = new ArrayList<>();
        actions.add(new Action("submit", "ทดสอบแผนน้ำ", this::submit));
        boolean outgoingOnly = pipeControls == PipeControls.OUTGOING_ONLY;
        for (Edge pipe : pipes) {
            if (pipe.fromNodeId().equals(node) || (!outgoingOnly && pipe.toNodeId().equals(node))) {
                int amount = flow.get(pipe.id());
                var group = new ControlGroup(pipe, List.of("เพิ่ม", "ลด"));
                actions.add(new Action(pipe.id() + "+", label(pipe) + " เพิ่มน้ำ",
                    outgoingOnly || amount < pipe.capacity().orElseThrow(), () -> increase(pipe),
                    new Control(group, "เพิ่ม")));
                actions.add(new Action(pipe.id() + "-", label(pipe) + " ลดน้ำ", amount > 0,
                    () -> adjust(pipe, -1), new Control(group, "ลด")));
            }
        }
        return actions;
    }

    private MissionResult increase(Edge pipe) {
        String source = pipe.fromNodeId();
        if (pipeControls == PipeControls.OUTGOING_ONLY && !source.equals(map.startNodeId())
            && balances().get(source) <= 0) {
            int received = pipes.stream().filter(incoming -> incoming.toNodeId().equals(source))
                .mapToInt(incoming -> flow.get(incoming.id())).sum();
            return MissionResult.rejected("เพิ่มน้ำไม่ได้ จุดนี้รับน้ำมา " + received
                + " หน่วย ส่งน้ำออกรวมได้ไม่เกิน " + received + " หน่วย");
        }
        if (flow.get(pipe.id()) >= pipe.capacity().orElseThrow()) {
            return MissionResult.rejected("เพิ่มน้ำไม่ได้ ท่อนี้เต็มแล้ว");
        }
        return adjust(pipe, 1);
    }

    private MissionResult adjust(Edge pipe, int delta) {
        int amount = flow.merge(pipe.id(), delta, Integer::sum);
        return MissionResult.active(label(pipe) + " · " + amount + " / " + pipe.capacity().orElseThrow());
    }

    private MissionResult submit() {
        Map<String, Integer> balance = balances();
        var unbalanced = balance.entrySet().stream()
            .filter(entry -> !entry.getKey().equals("S") && !entry.getKey().equals("T") && entry.getValue() != 0)
            .map(Map.Entry::getKey).toList();
        if (!unbalanced.isEmpty()) {
            return MissionResult.rejected("น้ำเข้าออกไม่สมดุลที่ " + String.join(", ", unbalanced)
                + " · ปรับให้น้ำเข้ารวมเท่ากับน้ำออกรวม");
        }
        int delivered = balance.get("T");
        return delivered == target ? MissionResult.won("สำเร็จ · น้ำถึงปลายทาง " + delivered + " หน่วยต่อรอบ")
            : MissionResult.rejected("น้ำถึงปลายทาง " + delivered + " / " + target + " หน่วย");
    }

    private Map<String, Integer> balances() {
        Map<String, Integer> balance = new LinkedHashMap<>();
        map.graph().nodes().forEach(node -> balance.put(node.id(), 0));
        for (Edge pipe : pipes) {
            int amount = flow.get(pipe.id());
            balance.merge(pipe.fromNodeId(), -amount, Integer::sum);
            balance.merge(pipe.toNodeId(), amount, Integer::sum);
        }
        return balance;
    }

    private static String label(Edge pipe) {
        return pipe.fromNodeId() + "→" + pipe.toNodeId();
    }

    @Override
    public Lesson lesson() {
        return PipeNetwork.maximumFlow(map.graph(), "S", "T", initial);
    }
}
