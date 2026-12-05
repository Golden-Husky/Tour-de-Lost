package tourdelost.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.RouteComparison;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class PipeNetwork {
    private PipeNetwork() {
    }

    public static Lesson maximumFlow(Graph graph, String source, String sink, Map<String, Integer> initial) {
        var flow = augment(graph, source, sink, initial);
        var steps = new ArrayList<>(flow.steps());
        steps.add(new Step("ได้ปริมาณสูงสุด", "ไล่ทางที่ยังเพิ่มหรือลดน้ำได้แล้วไม่ถึงปลายทาง จึงเพิ่มยอดน้ำถึงปลายทางอีกไม่ได้",
            "ปริมาณสูงสุด = " + flow.total() + " หน่วยต่อรอบ", Set.of(source, sink), Set.of()));
        String overview = initial.isEmpty()
            ? "หาเส้นทางเพิ่มน้ำตั้งแต่ต้นทางถึงปลายทาง เพิ่มพร้อมกันทุกช่วงเพื่อให้น้ำเข้าเท่ากับน้ำออกที่สถานีกลาง "
                + "แต่ละท่อมีเพดานของตัวเอง จึงเพิ่มได้เท่าช่วงที่เหลือช่องว่างน้อยที่สุด"
            : "เริ่มจากแผนที่ส่งน้ำได้อยู่แล้ว แล้วไล่หาทางที่ปรับน้ำได้ทีละช่วงจากต้นทาง (BFS) "
                + "ทางปรับนี้เรียกว่ากราฟส่วนเหลือ เดินหน้าคือเพิ่มน้ำในท่อที่ยังไม่เต็ม ย้อนลูกศรคือลดยอดเดิม";
        return new Lesson(graph, "Maximum Flow", overview, steps);
    }

    public static Lesson minimumCut(Graph graph, String source, String sink) {
        var flow = augment(graph, source, sink, Map.of());
        var steps = new ArrayList<>(flow.steps());
        var cut = graph.edges().stream().filter(edge -> edge.type() == Edge.Type.PIPE)
            .filter(edge -> flow.reachable().contains(edge.fromNodeId()) && !flow.reachable().contains(edge.toNodeId()))
            .toList();
        steps.add(new Step("แยกฝั่งที่น้ำยังเดินทางถึง", "เริ่มที่ S แล้วตามจุดที่ยังปรับน้ำต่อได้ จุดที่ไฮไลต์อยู่ฝั่ง S เมื่อเพิ่มน้ำไม่ได้แล้ว T จะอยู่อีกฝั่ง",
            String.join(", ", flow.reachable().stream().sorted().toList()), flow.reachable(), Set.of()));
        steps.add(new Step("ตัดท่อที่ข้ามออกจากฝั่งต้นทาง",
            "ปิดท่อที่พาน้ำข้ามออกจากฝั่ง S ยอดที่ปิดเท่ากับยอดน้ำสูงสุด จึงปิดน้อยกว่านี้ไม่ได้",
            String.join(" + ", cut.stream().map(edge -> Integer.toString(edge.capacity().orElseThrow())).toList())
                + " = " + flow.total(), flow.reachable(), Set.of(), Optional.empty(),
            Optional.of(new RouteComparison("ปิดท่อเส้นเหลืองประที่ข้ามฝั่ง",
                Set.copyOf(cut.stream().map(Edge::id).toList())))));
        return new Lesson(graph, "Minimum Cut", "Minimum Cut คือการแบ่งจุดเป็นสองฝั่งให้ S กับ T อยู่คนละฝั่ง แล้วหาชุดท่อที่ต้องปิดโดยบวกความจุให้น้อยที่สุด "
            + "การสาธิตเริ่มจากหายอดน้ำสูงสุดเพื่อช่วยบอกว่าควรแบ่งสองฝั่งตรงไหน", steps);
    }

    private static FlowRun augment(Graph graph, String source, String sink, Map<String, Integer> initial) {
        List<Edge> pipes = graph.edges().stream().filter(edge -> edge.type() == Edge.Type.PIPE).toList();
        Map<String, Integer> flow = new LinkedHashMap<>();
        pipes.forEach(pipe -> flow.put(pipe.id(), initial.getOrDefault(pipe.id(), 0)));
        List<Step> steps = new ArrayList<>();
        int total = pipes.stream().filter(pipe -> pipe.toNodeId().equals(sink))
            .mapToInt(pipe -> flow.get(pipe.id())).sum();
        steps.add(new Step(initial.isEmpty() ? "เริ่มจากท่อว่าง" : "เริ่มจากแผนเดิม",
            "หาเส้นทางจากต้นทางไปปลายทางที่ยังปรับยอดน้ำได้",
            "น้ำถึง " + sink + " = " + total, Set.of(source, sink), initial.keySet()));
        while (true) {
            Map<String, Residual> reached = search(pipes, flow, source);
            if (!reached.containsKey(sink)) {
                return new FlowRun(steps, total, Set.copyOf(reached.keySet()));
            }
            var path = new ArrayList<Residual>();
            int change = Integer.MAX_VALUE;
            for (String node = sink; !node.equals(source); ) {
                Residual via = reached.get(node);
                path.add(via);
                change = Math.min(change, via.remaining());
                node = via.from();
            }
            var nodes = new LinkedHashSet<String>();
            var edges = new LinkedHashSet<String>();
            var reducedPipes = new LinkedHashSet<String>();
            var edits = new ArrayList<String>();
            var reductions = new ArrayList<String>();
            nodes.add(source);
            for (Residual via : path.reversed()) {
                flow.merge(via.pipe().id(), via.forward() ? change : -change, Integer::sum);
                nodes.add(via.to());
                (via.forward() ? edges : reducedPipes).add(via.pipe().id());
                (via.forward() ? edits : reductions).add(via.pipe().fromNodeId() + "→" + via.pipe().toNodeId()
                    + (via.forward() ? " +" : " −") + change);
            }
            total += change;
            Optional<RouteComparison> reduction = reducedPipes.isEmpty() ? Optional.empty()
                : Optional.of(new RouteComparison("ลดน้ำเดิม · " + String.join(", ", reductions),
                    reducedPipes));
            String title = reduction.isPresent() ? "เพิ่มทางใหม่ ลดน้ำเดิม"
                : "เพิ่มน้ำตามเส้นทาง " + String.join(" → ", nodes);
            String explanation = reduction.isPresent()
                ? "เขียวคือเพิ่มน้ำ เหลืองคือลดน้ำ ลูกศรยังชี้ทิศน้ำเดิม"
                : "เพิ่มน้ำได้เท่าท่อที่เหลือที่ว่างน้อยที่สุด เพิ่มเท่ากันทุกช่วงให้น้ำเข้าและออกสมดุล";
            steps.add(new Step(title, explanation,
                String.join(", ", edits) + " · รวม " + total, nodes, edges, Optional.empty(), reduction));
        }
    }

    private record FlowRun(List<Step> steps, int total, Set<String> reachable) { }

    private static Map<String, Residual> search(List<Edge> pipes, Map<String, Integer> flow, String source) {
        Map<String, Residual> reached = new LinkedHashMap<>();
        var queue = new ArrayDeque<String>();
        reached.put(source, null);
        queue.add(source);
        while (!queue.isEmpty()) {
            String from = queue.remove();
            for (Edge pipe : pipes) {
                int amount = flow.get(pipe.id());
                if (pipe.fromNodeId().equals(from)) {
                    explore(reached, queue, new Residual(from, pipe.toNodeId(), pipe,
                        pipe.capacity().orElseThrow() - amount, true));
                }
                if (pipe.toNodeId().equals(from)) {
                    explore(reached, queue, new Residual(from, pipe.fromNodeId(), pipe, amount, false));
                }
            }
        }
        return reached;
    }

    private static void explore(Map<String, Residual> reached, ArrayDeque<String> queue, Residual via) {
        if (via.remaining() > 0 && !reached.containsKey(via.to())) {
            reached.put(via.to(), via);
            queue.add(via.to());
        }
    }

    private record Residual(String from, String to, Edge pipe, int remaining, boolean forward) { }
}
