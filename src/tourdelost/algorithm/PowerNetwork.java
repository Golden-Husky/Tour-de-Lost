package tourdelost.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.RouteComparison;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class PowerNetwork {
    private PowerNetwork() {
    }

    public static Lesson kruskal(Graph graph) {
        var groups = new Components(graph);
        Set<String> installed = new LinkedHashSet<>();
        var steps = new ArrayList<Step>();
        int spent = 0;
        for (Edge edge : graph.edges().stream().filter(candidate -> candidate.type() == Edge.Type.POWER_LINE)
            .sorted(Comparator.comparingInt(Edge::cost).thenComparing(Edge::id)).toList()) {
            String link = edge.fromNodeId() + "–" + edge.toNodeId();
            if (groups.connected(edge.fromNodeId(), edge.toNodeId())) {
                steps.add(new Step("ข้ามสาย " + link, "ปลายทั้งสองเดินถึงกันตามสายที่ต่อแล้ว ถ้าเพิ่มสายนี้จะเกิดวงและเสียเงินเพิ่ม ยอดจึงเท่าเดิม",
                    "ต่อไว้แล้ว · งบที่ใช้ " + spent, Set.of(edge.fromNodeId(), edge.toNodeId()), installed,
                    Optional.empty(), Optional.of(new RouteComparison("ข้ามสาย " + link + " เพราะจะเกิดวง",
                        Set.of(edge.id())))));
            } else {
                groups.join(edge.fromNodeId(), edge.toNodeId());
                installed.add(edge.id());
                spent += edge.cost();
                steps.add(new Step("ต่อสาย " + link, "ปลายสายยังอยู่คนละกลุ่ม ต่อเส้นนี้แล้วสองกลุ่มรวมเป็นหนึ่ง ยอดเพิ่มเท่ากับราคาสาย",
                    "งบที่ใช้ " + spent + " · เหลือ " + groups.count() + " กลุ่ม",
                    Set.of(edge.fromNodeId(), edge.toNodeId()), installed));
            }
            if (groups.count() == 1) {
                break;
            }
        }
        return new Lesson(graph, "Kruskal", "Kruskal เรียงสายจากถูกไปแพง ต่อเฉพาะเส้นที่เชื่อมสองกลุ่มที่ยังไม่ถึงกัน "
            + "ในตัวอย่างนี้เลือก D–H แล้ว A–B จึงเริ่มครบสองเขตตามกติกาด่าน", steps);
    }

    public static final class Components {
        private final Map<String, String> parent = new HashMap<>();
        private int count;

        public Components(Graph graph) {
            graph.nodes().forEach(node -> parent.put(node.id(), node.id()));
            count = parent.size();
        }

        public boolean connected(String a, String b) {
            return root(a).equals(root(b));
        }

        public void join(String a, String b) {
            String first = root(a);
            String second = root(b);
            if (!first.equals(second)) {
                parent.put(second, first);
                count--;
            }
        }

        public int count() {
            return count;
        }

        private String root(String node) {
            String current = parent.get(node);
            while (!current.equals(parent.get(current))) {
                current = parent.get(current);
            }
            return current;
        }
    }

    public static Lesson prim(Graph graph, String start) {
        Set<String> reached = new LinkedHashSet<>();
        Set<String> installed = new LinkedHashSet<>();
        var steps = new ArrayList<Step>();
        reached.add(start);
        steps.add(new Step("เริ่มจากโรงไฟฟ้า", "ตอนนี้มีไฟที่โรงไฟฟ้าเพียงจุดเดียวและยังไม่ได้จ่ายค่าติดตั้ง",
            "งบที่ใช้ 0", reached, installed));
        int cost = 0;
        while (reached.size() < graph.nodes().size()) {
            Edge next = graph.edges().stream()
                .filter(edge -> edge.type() == Edge.Type.POWER_LINE)
                .filter(edge -> reached.contains(edge.fromNodeId()) != reached.contains(edge.toNodeId()))
                .min(Comparator.comparingInt(Edge::cost).thenComparing(Edge::id)).orElseThrow();
            reached.add(next.fromNodeId());
            reached.add(next.toNodeId());
            installed.add(next.id());
            cost += next.cost();
            steps.add(new Step("ต่อสาย " + next.fromNodeId() + "–" + next.toNodeId(),
                "เทียบเฉพาะสายที่พาไฟออกจากกลุ่มที่มีไฟ เลือกเส้นถูกสุดในกลุ่มนี้ แล้วบวกค่าติดตั้งเข้ายอดเดิม",
                "เพิ่ม " + next.cost() + " · รวม " + cost + " หน่วย", reached, installed));
        }
        return new Lesson(graph, "Prim", "Prim ต่อเครือข่ายไฟเป็นกลุ่มเดียวจากโรงไฟฟ้า ทุกครั้งเลือกสายราคาต่ำสุดที่เพิ่มอาคารใหม่หนึ่งแห่ง "
            + "เมื่อครบทุกอาคารจะได้เครือข่ายที่ใช้ค่าติดตั้งรวมน้อยที่สุด", steps);
    }
}
