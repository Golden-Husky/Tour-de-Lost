package tourdelost.game.mission;

import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;
import tourdelost.algorithm.RoadSearch;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.RouteComparison;
import tourdelost.lesson.Lesson.Step;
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
        Lesson layers = RoadSearch.byLayer(map.graph(), map.startNodeId(), "T");
        List<Step> steps = new ArrayList<>(layers.steps());
        Step last = steps.getLast();
        steps.set(steps.size() - 1, new Step("ถึงศูนย์เทศกาลในชั้นที่ 3",
            "ทั้งสองทางถึง T ใน 3 ช่วงเท่ากัน",
            "3 ช่วง · S → A → B → T", Set.of("T"), Set.of("road-sa", "road-ab", "road-bt"),
            last.diagram(), Optional.of(new RouteComparison("3 ช่วง · S → C → D → T",
                Set.of("road-sc", "road-cd", "road-dt")))));
        return new Lesson(layers.graph(), layers.algorithm(), layers.overview(), steps);
    }
}
