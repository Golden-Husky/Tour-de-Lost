package tourdelost.game.mission;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tourdelost.algorithm.PowerNetwork;
import tourdelost.algorithm.PowerNetwork.Components;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class DistrictPowerMission extends Mission {
    private static final int BUDGET = 22;
    private static final Set<String> WEST = Set.of("A", "B", "E", "F");
    private final Components groups;
    private final Map<String, String> placeNames;
    private final Set<String> installed = new LinkedHashSet<>();
    private final Set<Boolean> startedDistricts = new LinkedHashSet<>();
    private int spent;

    public DistrictPowerMission(LevelMap map, Map<String, String> placeNames) {
        super(map);
        groups = new Components(map.graph());
        this.placeNames = Map.copyOf(placeNames);
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("งบติดตั้ง", (BUDGET - spent) + " / " + BUDGET));
    }

    @Override
    public List<String> progress() {
        return List.of("เริ่มงานแล้ว " + startedDistricts.size() + " / 2 เขต", "กลุ่มที่ยังแยกกัน " + groups.count());
    }

    @Override
    public MapMarks mapMarks() {
        Set<String> energized = new LinkedHashSet<>();
        for (var node : map.graph().nodes()) {
            if (groups.connected(map.startNodeId(), node.id())) energized.add(node.id());
        }
        return new MapMarks(energized, installed, List.of());
    }

    @Override
    public List<Action> actions(String node) {
        return map.graph().outgoingEdges(node).stream().filter(edge -> edge.type() == Edge.Type.POWER_LINE)
            .filter(edge -> !installed.contains(edge.id()))
            .map(edge -> new Action(edge.id(),
                "ต่อสาย (" + edge.cost() + ")\n"
                    + placeNames.get(edge.fromNodeId()) + " – " + placeNames.get(edge.toNodeId()),
                () -> install(edge))).toList();
    }

    private MissionResult install(Edge edge) {
        if (!initialDistrictAllowed(edge)) {
            return MissionResult.rejected("สองสายแรกต้องอยู่ภายในคนละเขต");
        }
        if (groups.connected(edge.fromNodeId(), edge.toNodeId())) {
            return MissionResult.rejected("ปลายสายอยู่ในกลุ่มเดียวกันแล้ว");
        }
        if (spent + edge.cost() > BUDGET) {
            return MissionResult.rejected("งบติดตั้งไม่พอสำหรับสายนี้");
        }
        if (startedDistricts.size() < 2) {
            startedDistricts.add(WEST.contains(edge.fromNodeId()));
        }
        groups.join(edge.fromNodeId(), edge.toNodeId());
        installed.add(edge.id());
        spent += edge.cost();
        if (groups.count() == 1) {
            return MissionResult.won("สำเร็จ · เชื่อมทุกอาคาร ใช้ " + spent + " หน่วย");
        }
        boolean canBuild = map.graph().edges().stream().anyMatch(candidate ->
            candidate.type() == Edge.Type.POWER_LINE && candidate.cost() <= BUDGET - spent
                && initialDistrictAllowed(candidate) && !groups.connected(candidate.fromNodeId(), candidate.toNodeId()));
        return canBuild ? MissionResult.active("รวมกลุ่มแล้ว เหลือ " + groups.count() + " กลุ่ม")
            : MissionResult.lost("ไม่สำเร็จ · งบที่เหลือไม่พอรวมกลุ่มที่ยังแยกกัน");
    }

    private boolean initialDistrictAllowed(Edge edge) {
        boolean west = WEST.contains(edge.fromNodeId());
        return startedDistricts.size() == 2 || (west == WEST.contains(edge.toNodeId()) && !startedDistricts.contains(west));
    }

    @Override
    public Lesson lesson() {
        return PowerNetwork.kruskal(map.graph());
    }
}
