package tourdelost.game.mission;

import java.util.List;
import java.util.Optional;
import tourdelost.algorithm.RoadSearch;
import tourdelost.lesson.Lesson;
import tourdelost.world.WorldLevelMaps.LevelMap;

public final class FoodDeliveryMission extends Mission {
    public FoodDeliveryMission(LevelMap map) {
        super(map);
    }

    @Override
    public Optional<TravelBudget> travelBudget() {
        return Optional.of(new TravelBudget("ช่วงถนน", 3));
    }

    @Override
    public List<String> progress() {
        return List.of("ส่งอาหารที่ศูนย์เทศกาล T");
    }

    @Override
    public List<Action> actions(String node) {
        return canFinishHere(node) ? List.of(new Action("deliver", "ส่งอาหาร",
            () -> MissionResult.won("สำเร็จ · ส่งอาหารทันเปิดเทศกาล"))) : List.of();
    }

    @Override
    public boolean canFinishHere(String node) {
        return node.equals("T");
    }

    @Override
    public Lesson lesson() {
        return RoadSearch.byLayer(map.graph(), map.startNodeId(), "T");
    }
}
