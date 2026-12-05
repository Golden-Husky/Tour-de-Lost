package tourdelost.algorithm;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class SymbolicCholesky {
    private SymbolicCholesky() {
    }

    public static Set<Link> initialLinks(Graph graph) {
        Set<Link> links = new LinkedHashSet<>();
        graph.edges().stream().filter(edge -> edge.type() == Edge.Type.DATA_LINK)
            .map(edge -> new Link(edge.fromNodeId(), edge.toNodeId())).forEach(links::add);
        return links;
    }

    public static Elimination eliminate(Set<Link> links, String node) {
        List<String> neighbors = links.stream().filter(link -> link.touches(node)).map(link -> link.other(node))
            .sorted().toList();
        Set<Link> next = new LinkedHashSet<>(links);
        Set<Link> fill = new LinkedHashSet<>();
        for (int a = 0; a < neighbors.size(); a++) {
            for (int b = a + 1; b < neighbors.size(); b++) {
                Link link = new Link(neighbors.get(a), neighbors.get(b));
                if (next.add(link)) {
                    fill.add(link);
                }
            }
        }
        next.removeIf(link -> link.touches(node));
        return new Elimination(next, List.copyOf(fill), neighbors);
    }

    public static Lesson lesson(Graph graph, List<String> order) {
        Set<Link> links = initialLinks(graph);
        List<Step> steps = new ArrayList<>();
        int used = 0;
        for (String node : order) {
            Elimination change = eliminate(links, node);
            used += change.fill().size();
            var ids = new LinkedHashSet<>(change.neighbors());
            ids.add(node);
            steps.add(new Step("ประมวลผล " + node, "ดูเครื่องที่ยังต่อกับ " + node + " โดยตรง ถ้าสองเครื่องในกลุ่มนี้ยังไม่มีสายเชื่อม จึงเพิ่มสายก่อนปิด " + node,
                (change.fill().isEmpty() ? "ไม่เพิ่มคู่ใหม่" : "เพิ่ม " + describe(change.fill())) + " · สะสม " + used,
                ids, change.fill().stream().map(Link::edgeId).collect(Collectors.toSet()),
                Optional.of(diagram(graph, links, change.fill()))));
            links = change.remaining();
        }
        return new Lesson(graph, "Cholesky (symbolic)", "ก่อนปิดเครื่อง ให้เชื่อมคู่เครื่องที่คุยกับมันโดยตรงถ้ายังไม่มีสาย เส้นที่เกิดเพิ่มเรียกว่า fill-in "
            + "นี่คือการจำลองเฉพาะตำแหน่งคู่ใหม่ใน Cholesky แบบเชิงสัญลักษณ์ ลำดับที่เลือกเปลี่ยนจำนวนคู่ใหม่ได้", steps);
    }

    private static Graph diagram(Graph graph, Set<Link> currentLinks, List<Link> fill) {
        var edges = new ArrayList<Edge>();
        currentLinks.forEach(link -> edges.add(link.toEdge()));
        fill.forEach(link -> edges.add(link.toEdge()));
        return new Graph(graph.nodes(), edges);
    }

    public static String describe(List<Link> links) {
        return String.join(", ", links.stream().map(link -> link.first() + "–" + link.second()).toList());
    }

    public record Elimination(Set<Link> remaining, List<Link> fill, List<String> neighbors) { }

    public record Link(String first, String second) {
        public Link {
            if (first.compareTo(second) > 0) {
                String swap = first;
                first = second;
                second = swap;
            }
        }

        private String edgeId() {
            return "data-" + (first + second).toLowerCase(Locale.ROOT);
        }

        private Edge toEdge() {
            return new Edge(edgeId(), first, second, Edge.Direction.BIDIRECTIONAL,
                Edge.Type.DATA_LINK, 1, OptionalInt.empty());
        }

        public boolean touches(String node) {
            return first.equals(node) || second.equals(node);
        }

        public String other(String node) {
            return first.equals(node) ? second : first;
        }
    }
}
