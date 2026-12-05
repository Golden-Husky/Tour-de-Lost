package tourdelost.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class RoadResilience {
    private RoadResilience() {
    }

    public static boolean connectedWithout(Graph graph, String closed) {
        String first = graph.nodes().stream().map(node -> node.id()).filter(id -> !id.equals(closed)).findFirst().orElseThrow();
        Set<String> visited = new HashSet<>();
        var queue = new ArrayDeque<String>();
        visited.add(first);
        queue.add(first);
        while (!queue.isEmpty()) {
            String from = queue.remove();
            for (Edge road : graph.outgoingEdges(from)) {
                String to = other(road, from);
                if (road.type() == Edge.Type.ROAD && !to.equals(closed) && visited.add(to)) {
                    queue.add(to);
                }
            }
        }
        return visited.size() == graph.nodes().size() - 1;
    }

    public static Lesson compare(Graph before, Graph after, Edge built) {
        List<Step> steps = new ArrayList<>();
        appendBlocks(before, "ก่อนสร้าง", steps);
        steps.add(new Step("เพิ่มถนน " + built.fromNodeId() + "–" + built.toNodeId(),
            "เส้นที่ไฮไลต์เป็นทางข้ามระหว่างสองย่านอีกเส้น ลองเทียบกลุ่มถนนก่อนสร้างกับหลังสร้าง", "ตรวจกลุ่มถนนในผังใหม่",
            Set.of(built.fromNodeId(), built.toNodeId()), Set.of(built.id())));
        appendBlocks(after, "หลังสร้าง", steps);
        return new Lesson(after, "Biconnected Components", "จุดตัดคืออาคารที่ปิดแล้วทำให้จุดที่เหลือเดินถึงกันไม่ได้ ค้นไปตามถนนแล้วดูว่ามีทางย้อนออกจากแต่ละกิ่ง "
            + "โดยไม่ผ่านอาคารเดิมไหม เราใช้ข้อมูลนี้แยกกลุ่มถนนที่เห็นในแต่ละขั้น", steps);
    }

    private static void appendBlocks(Graph graph, String label, List<Step> steps) {
        var search = new BlockSearch(graph);
        for (var node : graph.nodes()) {
            if (!search.discovered.containsKey(node.id())) {
                search.visit(node.id(), null);
            }
        }
        for (Set<Edge> block : search.blocks) {
            Set<String> nodes = new LinkedHashSet<>();
            block.forEach(edge -> {
                nodes.add(edge.fromNodeId());
                nodes.add(edge.toNodeId());
            });
            steps.add(new Step(label + " · กลุ่มถนน",
                "สีไฮไลต์แสดงถนนในกลุ่มเดียวกัน ถ้ากลุ่มมีเส้นเดียว เส้นนั้นคือสะพานเชื่อม ซึ่งตัดแล้วจุดสองฝั่งจะเดินถึงกันไม่ได้",
                String.join(", ", nodes.stream().sorted().toList()), nodes,
                Set.copyOf(block.stream().map(Edge::id).toList()), Optional.of(graph)));
        }
    }

    private static String other(Edge edge, String node) {
        return edge.fromNodeId().equals(node) ? edge.toNodeId() : edge.fromNodeId();
    }

    private static final class BlockSearch {
        private final Graph graph;
        private final Map<String, Integer> discovered = new HashMap<>();
        private final ArrayDeque<Edge> pending = new ArrayDeque<>();
        private final List<Set<Edge>> blocks = new ArrayList<>();

        private BlockSearch(Graph graph) {
            this.graph = graph;
        }

        private int visit(String node, Edge parent) {
            int order = discovered.size() + 1;
            int low = order;
            discovered.put(node, order);
            for (Edge road : graph.outgoingEdges(node)) {
                if (road.type() != Edge.Type.ROAD || road.equals(parent)) {
                    continue;
                }
                String next = other(road, node);
                Integer prior = discovered.get(next);
                if (prior == null) {
                    pending.push(road);
                    int childLow = visit(next, road);
                    low = Math.min(low, childLow);
                    if (childLow >= order) {
                        popBlock(road);
                    }
                } else if (prior < order) {
                    low = Math.min(low, prior);
                    pending.push(road);
                }
            }
            return low;
        }

        private void popBlock(Edge last) {
            Set<Edge> block = new LinkedHashSet<>();
            Edge edge;
            do {
                edge = pending.pop();
                block.add(edge);
            } while (!edge.equals(last));
            blocks.add(block);
        }
    }
}
