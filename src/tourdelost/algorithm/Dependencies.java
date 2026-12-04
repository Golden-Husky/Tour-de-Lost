package tourdelost.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class Dependencies {
    private Dependencies() {
    }

    public static Lesson topologicalLesson(Graph graph) {
        List<Step> steps = new ArrayList<>();
        var order = topologicalOrder(graph, Set.of(), steps);
        steps.add(new Step("ลำดับที่ทำงานได้", "ทุกงานปรากฏหลังงานที่ต้องเสร็จก่อน",
            String.join(" → ", order), Set.copyOf(order), Set.of()));
        return new Lesson(graph, "Topological Sort", "นำงานที่ไม่มีเงื่อนไขค้างออกทีละงานแล้วลดยอดเงื่อนไขของงานถัดไป",
            steps);
    }

    private static List<String> topologicalOrder(Graph graph, Set<String> excluded, List<Step> steps) {
        Map<String, Integer> incoming = new LinkedHashMap<>();
        graph.nodes().forEach(node -> incoming.put(node.id(), 0));
        graph.edges().stream().filter(edge -> isDependency(edge, excluded))
            .forEach(edge -> incoming.merge(edge.toNodeId(), 1, Integer::sum));
        var ready = new ArrayDeque<String>();
        incoming.forEach((node, count) -> {
            if (count == 0) {
                ready.add(node);
            }
        });
        List<String> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            String next = ready.remove();
            order.add(next);
            List<Edge> removed = graph.outgoingEdges(next).stream().filter(edge -> isDependency(edge, excluded)).toList();
            for (Edge edge : removed) {
                if (incoming.merge(edge.toNodeId(), -1, Integer::sum) == 0) {
                    ready.add(edge.toNodeId());
                }
            }
            steps.add(new Step("ทำงานที่ " + next, "งานนี้ไม่มีเงื่อนไขค้าง จึงปลดลูกศรที่ออกจากงานนี้",
                "งานพร้อมทำต่อ · " + (ready.isEmpty() ? "ไม่มี" : String.join(", ", ready)), Set.of(next),
                Set.copyOf(removed.stream().map(Edge::id).toList())));
        }
        return order;
    }

    private static boolean isDependency(Edge edge, Set<String> excluded) {
        return edge.type() == Edge.Type.DEPENDENCY && !excluded.contains(edge.id());
    }
}
