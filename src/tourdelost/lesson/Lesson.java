package tourdelost.lesson;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import tourdelost.world.Graph;

/** A worked example with immutable highlights for each step. */
public record Lesson(Graph graph, String algorithm, String overview, List<Step> steps) {
    public Lesson {
        steps = List.copyOf(steps);
    }

    public record Step(String title, String explanation, String calculation,
                       Set<String> nodes, Set<String> edges, Optional<Graph> diagram) {
        public Step(String title, String explanation, String calculation,
                    Set<String> nodes, Set<String> edges) {
            this(title, explanation, calculation, nodes, edges, Optional.empty());
        }

        public Step {
            Objects.requireNonNull(diagram, "diagram");
            nodes = Set.copyOf(nodes);
            edges = Set.copyOf(edges);
        }
    }
}
