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
                       Set<String> nodes, Set<String> edges, Optional<Graph> diagram,
                       Optional<RouteComparison> comparison) {
        public Step(String title, String explanation, String calculation,
                    Set<String> nodes, Set<String> edges) {
            this(title, explanation, calculation, nodes, edges, Optional.empty(), Optional.empty());
        }

        public Step(String title, String explanation, String calculation,
                    Set<String> nodes, Set<String> edges, Optional<Graph> diagram) {
            this(title, explanation, calculation, nodes, edges, diagram, Optional.empty());
        }

        public Step {
            Objects.requireNonNull(diagram, "diagram");
            Objects.requireNonNull(comparison, "comparison");
            nodes = Set.copyOf(nodes);
            edges = Set.copyOf(edges);
        }
    }

    public record RouteComparison(String calculation, Set<String> edges) {
        public RouteComparison {
            Objects.requireNonNull(calculation, "calculation");
            edges = Set.copyOf(edges);
        }
    }
}
