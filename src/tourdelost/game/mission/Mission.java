package tourdelost.game.mission;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.WorldLevelMaps.LevelMap;

/** One attempt at a level's rules. GameSession owns commands and travel. */
public abstract class Mission {
    protected final LevelMap map;

    protected Mission(LevelMap map) {
        this.map = map;
    }

    public Graph walkingGraph() {
        return map.graph();
    }

    public Graph visibleGraph() {
        return walkingGraph();
    }

    public MapMarks mapMarks() {
        return MapMarks.NONE;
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

    public record MapMarks(Set<String> nodes, Set<String> edges, List<Edge> candidates,
                           Map<String, EdgeNote> edgeNotes) {
        public MapMarks(Set<String> nodes, Set<String> edges, List<Edge> candidates) {
            this(nodes, edges, candidates, Map.of());
        }

        public static final MapMarks NONE = new MapMarks(Set.of(), Set.of(), List.of());

        public MapMarks {
            nodes = Set.copyOf(nodes);
            edges = Set.copyOf(edges);
            candidates = List.copyOf(candidates);
            edgeNotes = Map.copyOf(edgeNotes);
        }
    }

    public record EdgeNote(String label, boolean inactive, int flow) {
        public EdgeNote(String label, boolean inactive) {
            this(label, inactive, -1);
        }
    }

    public record Resource(String label, String value) { }

    public record TravelBudget(String label, int limit) { }

    public record ControlGroup(String fromNode, String toNode, String prefix, List<String> buttons) {
        public ControlGroup {
            buttons = List.copyOf(buttons);
        }

        public ControlGroup(Edge edge, List<String> buttons) {
            this(edge.fromNodeId(), edge.toNodeId(), "", buttons);
        }
    }

    public record Control(ControlGroup group, String button) { }

    public record Action(String id, String label, boolean enabled, Supplier<MissionResult> perform, Control control) {
        public Action(String id, String label, boolean enabled, Supplier<MissionResult> perform) {
            this(id, label, enabled, perform, null);
        }

        public Action(String id, String label, Supplier<MissionResult> perform) {
            this(id, label, true, perform);
        }
    }
}
