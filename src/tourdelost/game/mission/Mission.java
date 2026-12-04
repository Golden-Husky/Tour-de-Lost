package tourdelost.game.mission;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import tourdelost.lesson.Lesson;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.WorldLevelMaps.LevelMap;

/** One attempt at a level's rules. GameSession owns commands and travel. */
public abstract class Mission {
    protected final LevelMap map;

    protected Mission(LevelMap map) {
        this.map = map;
    }

    public Graph visibleGraph() {
        return map.graph();
    }

    public Optional<TravelBudget> travelBudget() {
        return Optional.empty();
    }

    public Optional<String> rejectMove(String from, String to) {
        return Optional.empty();
    }

    public MissionResult moved(MoveRecord move) {
        return MissionResult.active("เดินถึง " + move.toNodeId() + " · ต้นทุน " + move.cost());
    }

    public boolean canFinishHere(String node) {
        return false;
    }

    public List<Resource> resources() {
        return List.of();
    }

    public abstract List<String> progress();

    public abstract List<Action> actions(String node);

    public abstract Lesson lesson();

    public record Resource(String label, String value) { }

    public record TravelBudget(String label, int limit) { }

    public record Action(String id, String label, boolean enabled, Supplier<MissionResult> perform) {
        public Action(String id, String label, Supplier<MissionResult> perform) {
            this(id, label, true, perform);
        }
    }
}
