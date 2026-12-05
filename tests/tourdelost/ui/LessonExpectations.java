package tourdelost.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.WorldLevelMaps;

/** Worked examples checked against the routes and values in docs/level-specs.md. */
final class LessonExpectations {
    private static final String ALL_PLACES = "ABCDEFGH";

    private LessonExpectations() {
    }

    static List<ExpectedStep> delivery() {
        var graph = levelMap("L01").graph();
        return List.of(
            step(graph, "เริ่ม S  →  ตรวจยา H  →  ส่งยา T", "HT"),
            step(graph, "S → A = 3", "SA", "road-sa"),
            new ExpectedStep(graph, "ถึง B ใช้ 2", Set.of("B"), Set.of("road-sb"), Set.of("road-sa")),
            step(graph, "2 + 2 = 4", "C", "road-sb", "road-bc"),
            new ExpectedStep(graph, "ถึง A ใช้ 3", Set.of("A"), Set.of("road-sa"), Set.of("road-sb", "road-bc")),
            step(graph, "3 + 5 = 8", "H", "road-sa", "road-ah"),
            new ExpectedStep(graph, "ผ่าน B  ·  2 + 2 = 4", Set.of("C"),
                Set.of("road-sb", "road-bc"), Set.of("road-sa", "road-ac")),
            new ExpectedStep(graph, "แวะตรวจยาที่ H ก่อน", Set.of("H"), Set.of(),
                Set.of("road-sb", "road-bc", "road-ct")),
            step(graph, "3 + 5 = 8", "H", "road-sa", "road-ah"),
            step(graph, "ช่วงแรก 8 หน่วย  ·  ช่วงใหม่ 0 หน่วย", "H"),
            step(graph, "H → T = 2", "T", "road-ht"),
            step(graph, "8 + 2 = 10 หน่วย", "SAHT", "road-sa", "road-ah", "road-ht"));
    }

    static List<ExpectedStep> foodDelivery() {
        var graph = levelMap("L02").graph();
        return List.of(
            step(graph, "ระยะ 0 ช่วง · S", "S", "road-sa", "road-sc"),
            step(graph, "ระยะ 1 ช่วง · A, C", "AC", "road-ab", "road-ad"),
            step(graph, "ระยะ 2 ช่วง · B, D", "BD", "road-bt", "road-de"),
            new ExpectedStep(graph, "3 ช่วง · S → A → B → T", Set.of("T"),
                Set.of("road-sa", "road-ab", "road-bt"), Set.of("road-sc", "road-cd", "road-dt")));
    }

    static List<ExpectedStep> fogSurvey() {
        var graph = levelMap("L03").graph();
        return List.of(
            step(graph, "ตรวจแล้ว S", "S"),
            step(graph, "ตรวจแล้ว S, A", "SA"),
            step(graph, "ตรวจแล้ว S, A, B", "SAB"),
            step(graph, "ตรวจแล้ว S, A, B, D", "SABD"),
            step(graph, "ตรวจแล้ว S, A, B, D, C", "SABDC"),
            step(graph, "ตรวจแล้ว 5 จุด", "CD", "road-cd"),
            step(graph, "ตรวจแล้ว 5 จุด", "DB", "road-db"),
            step(graph, "ตรวจแล้ว 5 จุด", "BA", "road-ab"),
            step(graph, "ตรวจแล้ว S, A, B, D, C, E", "SABDCE"),
            step(graph, "ตรวจแล้ว S, A, B, D, C, E, F", "SABDCEF"),
            step(graph, "ตรวจแล้ว 7 จุด", "FE", "road-ef"),
            step(graph, "ตรวจแล้ว 7 จุด", "EA", "road-ae"),
            step(graph, "ตรวจแล้ว 7 จุด", "AS", "road-sa"));
    }

    static List<ExpectedStep> powerExpansion() {
        var graph = levelMap("L04").graph();
        return List.of(
            step(graph, "งบที่ใช้ 0", "A"),
            marked(graph, "เพิ่ม 3 · รวม 3 หน่วย", "AB", "power-", "ab"),
            marked(graph, "เพิ่ม 4 · รวม 7 หน่วย", "ABE", "power-", "ab be"),
            marked(graph, "เพิ่ม 2 · รวม 9 หน่วย", "ABDE", "power-", "ab be de"),
            marked(graph, "เพิ่ม 5 · รวม 14 หน่วย", "ABDEF", "power-", "ab be de ef"),
            marked(graph, "เพิ่ม 1 · รวม 15 หน่วย", "ABDEFG", "power-", "ab be de ef fg"),
            marked(graph, "เพิ่ม 3 · รวม 18 หน่วย", "ABCDEFG", "power-", "ab be de ef fg cf"));
    }

    static List<ExpectedStep> districtPower() {
        var graph = levelMap("L05").graph();
        return List.of(
            marked(graph, "งบที่ใช้ 1 · เหลือ 7 กลุ่ม", "DH", "power-", "dh"),
            marked(graph, "งบที่ใช้ 3 · เหลือ 6 กลุ่ม", "AB", "power-", "dh ab"),
            marked(graph, "งบที่ใช้ 5 · เหลือ 5 กลุ่ม", "CD", "power-", "dh ab cd"),
            marked(graph, "งบที่ใช้ 8 · เหลือ 4 กลุ่ม", "EF", "power-", "dh ab cd ef"),
            marked(graph, "งบที่ใช้ 11 · เหลือ 3 กลุ่ม", "GH", "power-", "dh ab cd ef gh"),
            marked(graph, "งบที่ใช้ 15 · เหลือ 2 กลุ่ม", "BF", "power-", "dh ab cd ef gh bf"),
            new ExpectedStep(graph, "ต่อไว้แล้ว · งบที่ใช้ 15", Set.of("C", "G"),
                Set.of("power-dh", "power-ab", "power-cd", "power-ef", "power-gh", "power-bf"), Set.of("power-cg")),
            new ExpectedStep(graph, "ต่อไว้แล้ว · งบที่ใช้ 15", Set.of("A", "E"),
                Set.of("power-dh", "power-ab", "power-cd", "power-ef", "power-gh", "power-bf"), Set.of("power-ae")),
            marked(graph, "งบที่ใช้ 21 · เหลือ 1 กลุ่ม", "FG", "power-", "dh ab cd ef gh bf fg"));
    }

    static List<ExpectedStep> harborTasks() {
        var graph = levelMap("L09").graph();
        return List.of(
            step(graph, "งานพร้อมทำต่อ · B, D", "A", "dependency-ab", "dependency-ad"),
            step(graph, "งานพร้อมทำต่อ · D, C", "B", "dependency-bc", "dependency-be"),
            step(graph, "งานพร้อมทำต่อ · C, E", "D", "dependency-de"),
            step(graph, "งานพร้อมทำต่อ · E", "C", "dependency-cf"),
            step(graph, "งานพร้อมทำต่อ · F", "E", "dependency-ef"),
            step(graph, "งานพร้อมทำต่อ · G", "F", "dependency-fg"),
            step(graph, "งานพร้อมทำต่อ · ไม่มี", "G"),
            step(graph, "A → B → D → C → E → F → G", "ABCDEFG"));
    }

    static List<ExpectedStep> cycleTrace() {
        var graph = levelMap("L10").graph();
        return List.of(
            marked(graph, "A → B", "AB", "dependency-", "ab"),
            marked(graph, "A → B → E", "ABE", "dependency-", "ab be"),
            marked(graph, "A → B → E → D", "ABED", "dependency-", "ab be ed"),
            marked(graph, "A → B → E → D → A", "ABED", "dependency-", "ab be ed da"));
    }

    static List<ExpectedStep> cycleRepair() {
        var graph = levelMap("L11").graph();
        return List.of(
            marked(withoutEdge(graph, "dependency-ab"), "B → F → G → C → B", "BFGC", "dependency-", "bf fg gc cb"),
            marked(withoutEdge(graph, "dependency-fg"), "A → B → F → E → A", "ABFE", "dependency-", "ab bf fe ea"),
            step(withoutEdge(graph, "dependency-bf"), "F → E → G → A → C → H → B → D", "BF"));
    }

    static List<ExpectedStep> checkpoints() {
        var graph = levelMap("L12").graph();
        return List.of(
            step(graph, "จุดตรวจ A, B", "AB", "road-ab"),
            step(graph, "จุดตรวจ A, B, C, D", "ABCD", "road-ab", "road-cd"),
            step(graph, "จุดตรวจ A, B, C, D, E, F", "ABCDEF", "road-ab", "road-cd", "road-ef"),
            step(graph, "ใช้ 6 จุด · อาจมีแผนที่ใช้จุดน้อยกว่านี้", "ABCDEF", "road-ab", "road-cd", "road-ef"));
    }

    static List<ExpectedStep> water(String id) {
        Graph graph = levelMap(id).graph();
        return switch (id) {
            case "L06" -> List.of(
                step(graph, "น้ำถึง T = 0", "ST"),
                flow(graph, "S→A +4, A→C +4, C→T +4 · รวม 4", "SACT", "sa ac ct"),
                flow(graph, "S→B +3, B→D +3, D→E +3, E→T +3 · รวม 7", "SBDET", "sb bd de et"),
                flow(graph, "S→B +1, B→D +1, D→C +1, C→T +1 · รวม 8", "SBDCT", "sb bd dc ct"),
                step(graph, "ปริมาณสูงสุด = 8 หน่วยต่อรอบ", "ST"));
            case "L07" -> List.of(
                step(graph, "น้ำถึง T = 0", "ST"),
                flow(graph, "S→A +2, A→C +2, C→T +2 · รวม 2", "SACT", "sa ac ct"),
                flow(graph, "S→B +1, B→D +1, D→E +1, E→T +1 · รวม 3", "SBDET", "sb bd de et"),
                flow(graph, "S→B +1, B→D +1, D→C +1, C→T +1 · รวม 4", "SBDCT", "sb bd dc ct"),
                step(graph, "A, B, D, E, S", "ABDES"),
                new ExpectedStep(graph, "2 + 1 + 1 = 4", Set.of("A", "B", "D", "E", "S"), Set.of(),
                    Set.of("pipe-ac", "pipe-dc", "pipe-et")));
            case "L08" -> List.of(
                flow(graph, "น้ำถึง T = 5", "ST", "sa sb ac bd ct de et cd"),
                new ExpectedStep(graph, "S→B +2, B→D +2, C→D −2, C→T +2 · รวม 7",
                    Set.of("S", "B", "D", "C", "T"), Set.of("pipe-sb", "pipe-bd", "pipe-ct"), Set.of("pipe-cd")),
                step(graph, "ปริมาณสูงสุด = 7 หน่วยต่อรอบ", "ST"));
            default -> throw new IllegalArgumentException(id);
        };
    }

    static List<ExpectedStep> roads(String builtId) {
        var map = levelMap("L13");
        Graph before = map.graph();
        Edge built = map.candidateRoads().stream().filter(edge -> edge.id().equals(builtId)).findFirst().orElseThrow();
        var roads = new ArrayList<>(before.edges());
        roads.add(built);
        Graph after = new Graph(before.nodes(), roads);
        return List.of(
            step(before, "C, D, G, H", "CDGH", "road-cd", "road-dh", "road-hg", "road-gc"),
            step(before, "B, C", "BC", "road-bc"),
            step(before, "A, B, E, F", "ABEF", "road-ab", "road-bf", "road-fe", "road-ea"),
            step(after, "ตรวจกลุ่มถนนในผังใหม่", built.fromNodeId() + built.toNodeId(), builtId),
            step(after, "A, B, C, D, E, F, G, H", ALL_PLACES, roads.stream().map(Edge::id).toArray(String[]::new)));
    }

    static List<ExpectedStep> forecast() {
        return List.of(
            forecastStep("ไม่เพิ่มคู่ใหม่ · สะสม 0", "DG", "ab bc ad be cf de ef dg fh"),
            forecastStep("ไม่เพิ่มคู่ใหม่ · สะสม 0", "FH", "ab bc ad be cf de ef fh"),
            forecastStep("เพิ่ม B–D · สะสม 1", "ABD", "ab bc ad be cf de ef bd", "data-bd"),
            forecastStep("เพิ่ม B–F · สะสม 2", "BCF", "bc be cf de ef bd bf", "data-bf"),
            forecastStep("ไม่เพิ่มคู่ใหม่ · สะสม 2", "BDE", "be de ef bd bf"),
            forecastStep("ไม่เพิ่มคู่ใหม่ · สะสม 2", "BEF", "be ef bf"),
            forecastStep("ไม่เพิ่มคู่ใหม่ · สะสม 2", "BE", "be"),
            forecastStep("ไม่เพิ่มคู่ใหม่ · สะสม 2", "E", ""));
    }

    static List<ExpectedStep> service(String e, String f, String g, String h) {
        Graph graph = levelMap("L15").graph();
        Map<String, String> assigned = Map.of("A", "A", "B", "B", "C", "C", "D", "D", "E", e, "F", f, "G", g, "H", h);
        var steps = new ArrayList<ExpectedStep>();
        steps.add(step(graph, "E → " + e + " · F → " + f + " · G → " + g + " · H → " + h, "ABCD"));
        for (String channel : List.of("AB", "BC", "CD", "AE", "BF", "CG", "DH", "EF", "FG", "GH")) {
            String from = channel.substring(0, 1);
            String to = channel.substring(1);
            String mappedFrom = assigned.get(from);
            String mappedTo = assigned.get(to);
            String mapped = mappedFrom.compareTo(mappedTo) < 0 ? mappedFrom + mappedTo : mappedTo + mappedFrom;
            String sourceEdge = "data-" + channel.toLowerCase(Locale.ROOT);
            String targetEdge = "data-" + mapped.toLowerCase(Locale.ROOT);
            Set<String> alternate = sourceEdge.equals(targetEdge) ? Set.of() : Set.of(sourceEdge);
            var nodes = (channel + mapped).chars().mapToObj(value -> Character.toString((char) value))
                .collect(Collectors.toSet());
            steps.add(new ExpectedStep(graph, from + "–" + to + " → " + mappedFrom + "–" + mappedTo,
                nodes, Set.of(targetEdge), alternate));
        }
        return steps;
    }

    private static ExpectedStep forecastStep(String calculation, String nodes, String edges, String... newLinks) {
        var initial = levelMap("L14").graph();
        var links = new ArrayList<Edge>();
        if (!edges.isEmpty()) {
            for (String pair : edges.split(" ")) {
                var link = initial.findEdge("data-" + pair).orElseGet(() -> new Edge("data-" + pair,
                    pair.substring(0, 1).toUpperCase(Locale.ROOT), pair.substring(1).toUpperCase(Locale.ROOT),
                    Edge.Direction.BIDIRECTIONAL, Edge.Type.DATA_LINK, 1, OptionalInt.empty()));
                links.add(link);
            }
        }
        return step(new Graph(initial.nodes(), links), calculation, nodes, newLinks);
    }

    private static ExpectedStep flow(Graph graph, String calculation, String nodes, String pipes) {
        return marked(graph, calculation, nodes, "pipe-", pipes);
    }

    private static ExpectedStep marked(Graph graph, String calculation, String nodes, String prefix, String links) {
        return step(graph, calculation, nodes,
            Arrays.stream(links.split(" ")).map(link -> prefix + link).toArray(String[]::new));
    }

    private static ExpectedStep step(Graph graph, String calculation, String nodes, String... edges) {
        var places = nodes.chars().mapToObj(value -> Character.toString((char) value)).collect(Collectors.toSet());
        return new ExpectedStep(graph, calculation, places, Set.of(edges));
    }

    private static Graph withoutEdge(Graph graph, String removed) {
        return new Graph(graph.nodes(), graph.edges().stream().filter(edge -> !edge.id().equals(removed)).toList());
    }

    private static WorldLevelMaps.LevelMap levelMap(String id) {
        return WorldLevelMaps.find(id).orElseThrow();
    }

    record ExpectedStep(Graph graph, String calculation, Set<String> nodes, Set<String> edges,
                        Set<String> alternateEdges) {
        ExpectedStep(Graph graph, String calculation, Set<String> nodes, Set<String> edges) {
            this(graph, calculation, nodes, edges, Set.of());
        }
    }
}
