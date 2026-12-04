package tourdelost.game.mission;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import tourdelost.algorithm.RoadSearch;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class FogSurveyMission extends Mission {
    private final List<String> cable = new ArrayList<>();
    private final Set<String> checked = new LinkedHashSet<>();
    private Graph revealed;

    public FogSurveyMission(LevelMap map) {
        super(map);
        cable.add(map.startNodeId());
        checked.add(map.startNodeId());
        reveal();
    }

    @Override
    public Graph visibleGraph() {
        return revealed;
    }

    @Override
    public MapMarks mapMarks() {
        Set<String> activeRoads = new LinkedHashSet<>();
        for (int index = 1; index < cable.size(); index++) {
            map.graph().roadEdgesBetween(cable.get(index - 1), cable.get(index)).stream().findFirst()
                .ifPresent(edge -> activeRoads.add(edge.id()));
        }
        return new MapMarks(checked, activeRoads, List.of());
    }

    @Override
    public List<String> progress() {
        return List.of("ตรวจแล้ว " + checked.size() + " / " + map.graph().nodes().size(),
            "แนวสาย " + String.join(" → ", cable));
    }

    @Override
    public List<Action> actions(String node) {
        return List.of();
    }

    @Override
    public Optional<String> rejectMove(String from, String to) {
        if (!checked.contains(to)) {
            return Optional.empty();
        }
        boolean newNeighbor = map.graph().outgoingEdges(from).stream().anyMatch(road -> !checked.contains(other(road, from)));
        if (newNeighbor) {
            return Optional.of("ยังมีเพื่อนบ้านที่ต้องตรวจจาก " + from);
        }
        if (cable.size() > 1 && to.equals(cable.get(cable.size() - 2))) {
            return Optional.empty();
        }
        return Optional.of("ต้องม้วนสายกลับตามจุดที่เดินมา");
    }

    @Override
    public MissionResult moved(MoveRecord move) {
        String node = move.toNodeId();
        if (checked.add(node)) {
            cable.add(node);
            reveal();
            return MissionResult.active("ตรวจ " + node + " และเปิดถนนรอบจุดนี้แล้ว");
        }
        cable.removeLast();
        if (cable.size() == 1 && checked.size() == map.graph().nodes().size()) {
            return MissionResult.won("สำเร็จ · ตรวจครบทุกอาคารและม้วนสายกลับถึงฐาน");
        }
        return MissionResult.active("ม้วนสายกลับถึง " + node);
    }

    private void reveal() {
        Set<String> visibleNodes = new LinkedHashSet<>(checked);
        var visibleRoads = map.graph().edges().stream()
            .filter(road -> checked.contains(road.fromNodeId()) || checked.contains(road.toNodeId())).toList();
        visibleRoads.forEach(road -> {
            visibleNodes.add(road.fromNodeId());
            visibleNodes.add(road.toNodeId());
        });
        revealed = new Graph(map.graph().nodes().stream().filter(node -> visibleNodes.contains(node.id())).toList(),
            visibleRoads);
    }

    private static String other(Edge road, String node) {
        return road.fromNodeId().equals(node) ? road.toNodeId() : road.fromNodeId();
    }

    @Override
    public Lesson lesson() {
        return RoadSearch.depthFirst(map.graph(), map.startNodeId());
    }
}
