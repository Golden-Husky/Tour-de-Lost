package tourdelost.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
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
        steps.add(new Step("รวมต้นทุนสองช่วง", "บวกค่าจากคลังยาไปศูนย์ตรวจ กับค่าจากศูนย์ตรวจไปโรงพยาบาล จึงได้พลังงานต่ำสุดสำหรับเส้นทางที่ส่งยาได้",
            toStop + " + " + toGoal + " = " + (toStop + toGoal) + " หน่วย", Set.of(start, stop, goal), Set.of()));
        return new Lesson(graph, "Dijkstra", "ต้นทุนคือพลังงานรวมจากจุดเริ่ม เลือกจุดที่มียอดน้อยสุดในบรรดาจุดที่ยังไม่ยืนยัน "
            + "แล้วลองต่อถนนทีละเส้น ถ้าได้ยอดถูกลงให้จำค่าใหม่ วิธีนี้ใช้ได้เพราะทุกถนนมีต้นทุนไม่ติดลบ", steps);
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
                "ช่วง " + start + " → " + goal + " ยืนยันจุดที่มียอดต่ำสุด เส้นที่ไฮไลต์คือถนนเส้นสุดท้ายที่พามาถึงจุดนี้",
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
            Set<String> edges = new LinkedHashSet<>();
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
                layer.contains(goal) ? "พบศูนย์เทศกาลในชั้นนี้ ชั้นก่อนหน้าไม่มี T จึงไปถึงด้วยจำนวนช่วงน้อยกว่านี้ไม่ได้"
                    : "จุดที่ไฮไลต์อยู่ชั้นปัจจุบัน เส้นที่ไฮไลต์พาไปจุดที่เพิ่งพบในชั้นถัดไป",
                "ระยะ " + depth + " ช่วง · " + String.join(", ", layer.stream().sorted().toList()),
                layer, layer.contains(goal) ? Set.of() : edges));
            if (layer.contains(goal)) {
                break;
            }
        }
        return new Lesson(graph, "BFS", "BFS ย่อจาก Breadth-First Search เริ่มที่ระยะ 0 แล้วไล่จุดที่เดินถึงได้ใน 1, 2, 3 ช่วงตามลำดับ "
            + "เมื่อถนนทุกเส้นนับเท่ากัน ชั้นแรกที่เจอจุดหมายคือระยะสั้นที่สุด", steps);
    }

    public static Lesson depthFirst(Graph graph, String start) {
        Set<String> visited = new LinkedHashSet<>();
        List<Step> steps = new ArrayList<>();
        exploreDepth(graph, start, visited, steps);
        return new Lesson(graph, "DFS", "DFS ย่อจาก Depth-First Search เหมือนลากสายไปให้สุดทางก่อนสำรวจทางแยกอื่น "
            + "จำอาคารที่ตรวจแล้วเพื่อไม่ให้วน และถอยตามสายเมื่อปลายสายไปต่อไม่ได้", steps);
    }

    private static void exploreDepth(Graph graph, String node, Set<String> visited, List<Step> steps) {
        visited.add(node);
        steps.add(new Step("ตรวจ " + node, "เติมอาคารนี้ในรายการที่ตรวจแล้ว จากนั้นมองหาถนนไปอาคารที่ยังไม่อยู่ในรายการ",
            "ตรวจแล้ว " + String.join(", ", visited), visited, Set.of()));
        for (Edge road : graph.outgoingEdges(node)) {
            String next = road.fromNodeId().equals(node) ? road.toNodeId() : road.fromNodeId();
            if (road.type() == Edge.Type.ROAD && !visited.contains(next)) {
                exploreDepth(graph, next, visited, steps);
                steps.add(new Step("ม้วนสายจาก " + next + " กลับ " + node,
                    "ใช้ถนนที่ไฮไลต์ม้วนสายกลับหนึ่งช่วง แล้วดูว่าจากจุดที่กลับมามีทางไปอาคารที่ยังไม่ตรวจอีกไหม",
                    "ตรวจแล้ว " + visited.size() + " จุด", Set.of(next, node), Set.of(road.id())));
            }
        }
    }

    private record Visit(String node, int distance) { }
}
