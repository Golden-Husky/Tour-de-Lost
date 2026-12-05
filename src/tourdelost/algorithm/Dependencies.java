package tourdelost.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
        steps.add(new Step("ลำดับที่ทำงานได้", "ลองอ่านลำดับจากซ้ายไปขวา ทุกงานมาหลังงานที่ต้องทำก่อนเสมอ ถ้ามีหลายงานพร้อมกัน อาจสลับลำดับได้",
            String.join(" → ", order), Set.copyOf(order), Set.of()));
        return new Lesson(graph, "Topological Sort", "Topological Sort คือการเรียงงานให้ทุกลูกศรชี้จากงานที่ทำก่อนสู่งานที่ทำทีหลัง เริ่มจากงานที่ไม่มีงานค้างให้รอ "
            + "ทำเสร็จแล้วจึงตรวจว่างานปลายลูกศรพร้อมหรือยัง",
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
            steps.add(new Step("ทำงานที่ " + next, "งานนี้ไม่ต้องรอใครแล้ว เมื่อทำเสร็จ ลูกศรที่ไฮไลต์จะหมดเงื่อนไขไปหนึ่งข้อ งานพร้อมต่อเมื่อหมดทุกข้อ",
                "งานพร้อมทำต่อ · " + (ready.isEmpty() ? "ไม่มี" : String.join(", ", ready)), Set.of(next),
                Set.copyOf(removed.stream().map(Edge::id).toList())));
        }
        return order;
    }

    public static List<Edge> findCycle(Graph graph, Set<String> excluded) {
        Set<String> done = new HashSet<>();
        List<Edge> stack = new ArrayList<>();
        Set<String> active = new HashSet<>();
        for (var node : graph.nodes()) {
            var cycle = visit(graph, node.id(), excluded, active, done, stack);
            if (!cycle.isEmpty()) {
                return cycle;
            }
        }
        return List.of();
    }

    private static List<Edge> visit(Graph graph, String node, Set<String> excluded, Set<String> active,
                                    Set<String> done, List<Edge> stack) {
        if (done.contains(node)) {
            return List.of();
        }
        if (!active.add(node)) {
            int start = 0;
            while (!stack.get(start).fromNodeId().equals(node)) {
                start++;
            }
            return List.copyOf(stack.subList(start, stack.size()));
        }
        for (Edge edge : graph.outgoingEdges(node)) {
            if (isDependency(edge, excluded)) {
                stack.add(edge);
                var found = visit(graph, edge.toNodeId(), excluded, active, done, stack);
                stack.removeLast();
                if (!found.isEmpty()) {
                    return found;
                }
            }
        }
        active.remove(node);
        done.add(node);
        return List.of();
    }

    public static Lesson cycleLesson(Graph graph, Set<String> excluded) {
        List<Step> steps = new ArrayList<>();
        var cycle = findCycle(graph, excluded);
        List<String> trace = new ArrayList<>();
        trace.add(cycle.getFirst().fromNodeId());
        List<String> edges = new ArrayList<>();
        for (Edge edge : cycle) {
            trace.add(edge.toNodeId());
            edges.add(edge.id());
            boolean closed = trace.getFirst().equals(trace.getLast());
            steps.add(new Step("ตามลูกศรไป " + edge.toNodeId(),
                closed ? "ลูกศรพากลับไปยังงานที่ยังอยู่ในเส้นทางที่กำลังตาม จึงปิดวง งานในวงต่างรอกันและเริ่มตามลำดับนี้ไม่ได้"
                    : "อ่านลูกศรจากงานที่ต้องทำก่อนสู่งานถัดไป แล้วเก็บรายชื่อบนเส้นทางนี้ไว้เพื่อตรวจว่ากลับมาหาจุดเดิมหรือยัง",
                String.join(" → ", trace), Set.copyOf(trace), Set.copyOf(edges)));
        }
        return new Lesson(graph, "Acyclic Checker", "นี่คือตัวอย่างการตรวจวงตามลูกศร อาจเป็นคนละวงกับที่คุณส่ง เมื่อตามลูกศรแล้วเจองานบนเส้นทางที่กำลังสำรวจอีกครั้ง "
            + "ส่วนตั้งแต่งานที่เจอซ้ำคือวงรอ", steps);
    }

    public static Lesson repairLesson(Graph graph, String removed, Set<String> candidates) {
        List<Step> steps = new ArrayList<>();
        candidates.stream().sorted().filter(id -> !id.equals(removed)).forEach(id -> {
            Graph diagram = withoutDependency(graph, id);
            var cycle = findCycle(diagram, Set.of());
            Edge attempted = graph.findEdge(id).orElseThrow();
            steps.add(new Step("ลองปลด " + attempted.fromNodeId() + " → " + attempted.toNodeId(),
                "ลูกศรที่ปลดหายไปจากผังแล้ว แต่ลองตามลูกศรที่ไฮไลต์จะยังกลับถึงงานเดิมได้ แผนนี้จึงยังมีวง",
                String.join(" → ", cycle.stream().map(Edge::fromNodeId).toList())
                    + " → " + cycle.getLast().toNodeId(),
                Set.copyOf(cycle.stream().map(Edge::fromNodeId).toList()),
                Set.copyOf(cycle.stream().map(Edge::id).toList()), Optional.of(diagram)));
        });
        Edge fixed = graph.findEdge(removed).orElseThrow();
        Graph repaired = withoutDependency(graph, removed);
        var order = topologicalOrder(repaired, Set.of(), new ArrayList<>());
        steps.add(new Step("ปลด " + fixed.fromNodeId() + " → " + fixed.toNodeId(),
            "เมื่อปลดเส้นนี้แล้ว จัดลำดับงานได้ครบโดยให้งานต้นลูกศรอยู่ก่อนงานปลายลูกศรทุกเส้น จึงไม่มีวงรอเหลือ",
            String.join(" → ", order), Set.of(fixed.fromNodeId(), fixed.toNodeId()), Set.of(), Optional.of(repaired)));
        return new Lesson(graph, "Acyclic Checker", "ฟิวส์หนึ่งตัวลบเงื่อนไขหนึ่งเส้น ถ้ามีหลายวง เส้นที่ลบต้องอยู่ในทุกวงจึงจะตัดวงได้หมด "
            + "ลองเปรียบเทียบผังหลังปลดแต่ละเส้นกับลำดับงานที่ทำได้จริง", steps);
    }

    private static Graph withoutDependency(Graph graph, String id) {
        return new Graph(graph.nodes(), graph.edges().stream().filter(edge -> !edge.id().equals(id)).toList());
    }

    private static boolean isDependency(Edge edge, Set<String> excluded) {
        return edge.type() == Edge.Type.DEPENDENCY && !excluded.contains(edge.id());
    }
}
