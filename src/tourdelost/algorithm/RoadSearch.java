package tourdelost.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class RoadSearch {
    private RoadSearch() {
    }

    public static Lesson deliveryThrough(Graph graph, String start, String stop, String goal) {
        List<Step> steps = new ArrayList<>();
        int toStop = shortest(graph, start, stop, steps);
        int toGoal = shortest(graph, stop, goal, steps);
        steps.add(new Step("รวมต้นทุนสองช่วง", "เส้นทางที่ส่งยาได้ต้องผ่านศูนย์ตรวจยาก่อนโรงพยาบาล",
            toStop + " + " + toGoal + " = " + (toStop + toGoal) + " หน่วย", Set.of(start, stop, goal), Set.of()));
        return new Lesson(graph, "Dijkstra", "เลือกจุดที่มีต้นทุนสะสมน้อยที่สุด แล้วทดสอบทางอ้อมไปเพื่อนบ้าน "
            + "คำนวณแยกเป็นช่วงถึงศูนย์ตรวจยาและช่วงจากศูนย์ตรวจยาไปโรงพยาบาล", steps);
    }

    private static int shortest(Graph graph, String start, String goal, List<Step> steps) {
        Map<String, Integer> distance = new HashMap<>();
        Map<String, Edge> previous = new HashMap<>();
        var next = new PriorityQueue<>(Comparator.comparingInt(Visit::distance).thenComparing(Visit::node));
        next.add(new Visit(start, 0));
        distance.put(start, 0);
        while (!next.isEmpty()) {
            Visit visit = next.remove();
            if (visit.distance() != distance.get(visit.node())) {
                continue;
            }
            Edge incoming = previous.get(visit.node());
            steps.add(new Step("ยืนยันต้นทุนถึง " + visit.node(),
                "ช่วง " + start + " → " + goal + " เลือกจุดที่มีต้นทุนสะสมน้อยที่สุดในคิว",
                start + " → " + visit.node() + " = " + visit.distance(), Set.of(visit.node()),
                incoming == null ? Set.of() : Set.of(incoming.id())));
            if (visit.node().equals(goal)) {
                return visit.distance();
            }
            for (Edge road : graph.outgoingEdges(visit.node())) {
                if (road.type() != Edge.Type.ROAD) {
                    continue;
                }
                String to = road.fromNodeId().equals(visit.node()) ? road.toNodeId() : road.fromNodeId();
                int candidate = visit.distance() + road.cost();
                if (candidate < distance.getOrDefault(to, Integer.MAX_VALUE)) {
                    distance.put(to, candidate);
                    previous.put(to, road);
                    next.add(new Visit(to, candidate));
                }
            }
        }
        throw new IllegalArgumentException("Unreachable destination: " + goal);
    }

    public static Lesson byLayer(Graph graph, String start, String goal) {
        List<Step> steps = new ArrayList<>();
        Map<String, Integer> distance = new HashMap<>();
        var queue = new ArrayDeque<String>();
        queue.add(start);
        distance.put(start, 0);

        for (int depth = 0; !queue.isEmpty(); depth++) {
            Set<String> layer = Set.copyOf(queue);
            Set<String> edges = new java.util.LinkedHashSet<>();
            int count = queue.size();
            for (int index = 0; index < count; index++) {
                String from = queue.remove();
                for (Edge road : graph.outgoingEdges(from)) {
                    if (road.type() != Edge.Type.ROAD) {
                        continue;
                    }
                    String to = road.fromNodeId().equals(from) ? road.toNodeId() : road.fromNodeId();
                    if (distance.putIfAbsent(to, depth + 1) == null) {
                        queue.add(to);
                        edges.add(road.id());
                    }
                }
            }
            steps.add(new Step("ชั้นที่ " + depth,
                layer.contains(goal) ? "พบศูนย์เทศกาลที่ระยะน้อยที่สุด" : "ค้นจุดที่ยังไม่เคยเข้าคิวจากชั้นปัจจุบัน",
                "ระยะ " + depth + " ช่วง · " + String.join(", ", layer.stream().sorted().toList()),
                layer, layer.contains(goal) ? Set.of() : edges));
            if (layer.contains(goal)) {
                break;
            }
        }
        return new Lesson(graph, "BFS", "เมื่อทุกถนนนับหนึ่งช่วง ค้นหาจากจุดเริ่มทีละชั้นเพื่อหาระยะสั้นที่สุด", steps);
    }

    private record Visit(String node, int distance) { }
}
