package tourdelost.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Edge;
import tourdelost.world.Graph;

public final class PowerNetwork {
    private PowerNetwork() {
    }

    public static Lesson prim(Graph graph, String start) {
        Set<String> reached = new LinkedHashSet<>();
        Set<String> installed = new LinkedHashSet<>();
        var steps = new ArrayList<Step>();
        reached.add(start);
        steps.add(new Step("เริ่มจากโรงไฟฟ้า", "ตั้งต้นด้วยโรงไฟฟ้าเพียงแห่งเดียว",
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
                "เลือกสายที่ถูกที่สุดจากกลุ่มที่มีไฟไปยังอาคารที่ยังไม่มีไฟ",
                "เพิ่ม " + next.cost() + " · รวม " + cost + " หน่วย", reached, installed));
        }
        return new Lesson(graph, "Prim", "ขยายกลุ่มอาคารจากโรงไฟฟ้าทีละเส้นจนทุกแห่งมีไฟ", steps);
    }
}
