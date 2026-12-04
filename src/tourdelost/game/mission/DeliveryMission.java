package tourdelost.game.mission;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import tourdelost.algorithm.RoadSearch;
import tourdelost.lesson.Lesson;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class DeliveryMission extends Mission {
    private boolean inspected;

    public DeliveryMission(LevelMap map) {
        super(map);
    }

    @Override
    public Optional<TravelBudget> travelBudget() {
        return Optional.of(new TravelBudget("พลังงาน", 11));
    }

    @Override
    public List<String> progress() {
        return List.of(inspected ? "ตรวจอุณหภูมิยาแล้ว" : "รอตรวจอุณหภูมิที่ H", "ส่งยาที่โรงพยาบาล T");
    }

    @Override
    public MapMarks mapMarks() {
        return inspected ? new MapMarks(Set.of("H"), Set.of(), List.of()) : MapMarks.NONE;
    }

    @Override
    public List<Action> actions(String node) {
        return switch (node) {
            case "H" -> inspected ? List.of() : List.of(new Action("inspect", "ตรวจอุณหภูมิยา", () -> {
                inspected = true;
                return MissionResult.active("ตรวจอุณหภูมิยาแล้ว · นำยาไปส่งโรงพยาบาล T");
            }));
            case "T" -> List.of(new Action("deliver", "ส่งยา", () -> inspected
                ? MissionResult.won("สำเร็จ · ส่งยาที่ผ่านการตรวจแล้ว")
                : MissionResult.rejected("ยังส่งยาไม่ได้ · ต้องตรวจอุณหภูมิที่ H ก่อน")));
            default -> List.of();
        };
    }

    @Override
    public boolean canFinishHere(String node) {
        return node.equals("T") && inspected;
    }

    @Override
    public Lesson lesson() {
        return RoadSearch.deliveryThrough(map.graph(), map.startNodeId(), "H", "T");
    }
}
