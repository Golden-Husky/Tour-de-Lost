package tourdelost.game.mission;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tourdelost.algorithm.PowerNetwork;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class PowerExpansionMission extends Mission {
    private static final int BUDGET = 19;
    private final Set<String> powered = new LinkedHashSet<>();
    private final Set<String> installed = new LinkedHashSet<>();
    private int spent;

    public PowerExpansionMission(LevelMap map) {
        super(map);
        powered.add(map.startNodeId());
    }

    @Override
    public List<Resource> resources() {
        return List.of(new Resource("งบติดตั้ง", (BUDGET - spent) + " / " + BUDGET));
    }

    @Override
    public List<String> progress() {
        return List.of("มีไฟแล้ว " + powered.size() + " / " + map.graph().nodes().size()
            + " · " + String.join(", ", powered));
    }

    @Override
    public MapMarks mapMarks() {
        return new MapMarks(powered, installed, List.of());
    }

    @Override
    public List<Action> actions(String node) {
        if (!powered.contains(node)) {
            return List.of();
        }
        return map.graph().outgoingEdges(node).stream()
            .filter(edge -> edge.type() == Edge.Type.POWER_LINE)
            .map(edge -> new Extension(edge, edge.fromNodeId().equals(node) ? edge.toNodeId() : edge.fromNodeId()))
            .filter(extension -> !powered.contains(extension.target()))
            .map(extension -> new Action(extension.edge().id(),
                "ต่อสายไป " + extension.target() + " (" + extension.edge().cost() + ")",
                () -> install(extension.edge(), extension.target())))
            .toList();
    }

    private MissionResult install(Edge edge, String target) {
        if (spent + edge.cost() > BUDGET) {
            return MissionResult.rejected("งบติดตั้งไม่พอสำหรับสายนี้");
        }
        powered.add(target);
        installed.add(edge.id());
        spent += edge.cost();
        if (powered.size() == map.graph().nodes().size()) {
            return MissionResult.won("สำเร็จ · ทุกอาคารมีไฟ ใช้งบ " + spent + " หน่วย");
        }
        boolean canExpand = map.graph().edges().stream().anyMatch(candidate ->
            candidate.type() == Edge.Type.POWER_LINE && candidate.cost() <= BUDGET - spent
                && powered.contains(candidate.fromNodeId()) != powered.contains(candidate.toNodeId()));
        return canExpand ? MissionResult.active("จ่ายไฟถึง " + target)
            : MissionResult.lost("ไม่สำเร็จ · งบที่เหลือไม่พอต่อไฟถึงอาคารที่ยังมืด");
    }

    private record Extension(Edge edge, String target) { }

    @Override
    public Lesson lesson() {
        return PowerNetwork.prim(map.graph(), map.startNodeId());
    }
}
