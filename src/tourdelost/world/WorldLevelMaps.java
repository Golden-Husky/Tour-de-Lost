package tourdelost.world;

import static tourdelost.world.Edge.Direction.BIDIRECTIONAL;
import static tourdelost.world.Edge.Direction.DIRECTED;
import static tourdelost.world.Edge.Type.DATA_LINK;
import static tourdelost.world.Edge.Type.DEPENDENCY;
import static tourdelost.world.Edge.Type.PIPE;
import static tourdelost.world.Edge.Type.POWER_LINE;
import static tourdelost.world.Edge.Type.ROAD;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

/** Initial world maps from the 15-level design. */
public final class WorldLevelMaps {
    public record LevelMap(String levelId, String startNodeId, Graph graph, List<Edge> candidateRoads) {
        public LevelMap {
            candidateRoads = List.copyOf(candidateRoads);
        }
    }

    private static final List<LevelMap> MAPS = List.of(
        map("L01", "S", grid("S A H", "B C T", ". . D"), List.of(
            road("SA", 3), road("AH", 5), road("SB", 2), road("BC", 2),
            road("CT", 4), road("AC", 3), road("HT", 2), road("TD", 1)
        )),
        map("L02", "S", grid("S A B", "C D T", ". E ."), List.of(
            road("SA", 1), road("AB", 1), road("SC", 1), road("AD", 1),
            road("BT", 1), road("CD", 1), road("DT", 1), road("DE", 1)
        )),
        map("L03", "S", grid(". C D", "S A B", ". E F"), List.of(
            road("SA", 1), road("AB", 1), road("AC", 1), road("CD", 1),
            road("DB", 1), road("AE", 1), road("EF", 1)
        )),
        map("L04", "A", grid("A B C .", "D E F G"), withServiceRoads(List.of(
            power("AB", 3), power("BC", 6), power("AD", 5), power("BE", 4),
            power("CF", 3), power("DE", 2), power("EF", 5), power("FG", 1)
        ))),
        map("L05", "A", grid("A B C D", "E F G H"), withServiceRoads(List.of(
            power("AB", 2), power("BC", 7), power("CD", 2), power("EF", 3), power("FG", 6),
            power("GH", 3), power("AE", 5), power("BF", 4), power("CG", 4), power("DH", 1)
        ))),
        map("L06", "S", grid("A C T", "S . .", "B D E"), withServiceRoads(List.of(
            pipe("SA", 4), pipe("SB", 4), pipe("AC", 4), pipe("BD", 4),
            pipe("CT", 5), pipe("DE", 3), pipe("ET", 3), pipe("DC", 2)
        ))),
        map("L07", "S", grid("A C T", "S . .", "B D E"), withServiceRoads(List.of(
            pipe("SA", 6), pipe("SB", 5), pipe("AC", 2), pipe("BD", 5),
            pipe("CT", 5), pipe("DE", 3), pipe("ET", 1), pipe("DC", 1)
        ))),
        map("L08", "S", grid("A C T", "S . .", "B D E"), withServiceRoads(List.of(
            pipe("SA", 4), pipe("SB", 3), pipe("AC", 4), pipe("BD", 3),
            pipe("CT", 4), pipe("DE", 3), pipe("ET", 3), pipe("CD", 2)
        ))),
        map("L09", "A", grid("A B C .", "D E F G"), withServiceRoads(List.of(
            dependency("AB"), dependency("AD"), dependency("BC"), dependency("BE"),
            dependency("DE"), dependency("EF"), dependency("CF"), dependency("FG")
        ))),
        map("L10", "G", grid("A B C .", "D E F G"), withServiceRoads(List.of(
            dependency("AB"), dependency("BE"), dependency("ED"), dependency("DA"),
            dependency("EF"), dependency("FC"), dependency("CB"), dependency("FG")
        ))),
        map("L11", "A", grid("A B C D", "E F G H"), withServiceRoads(List.of(
            dependency("AB"), dependency("BF"), dependency("FE"), dependency("EA"),
            dependency("FG"), dependency("GC"), dependency("CB"), dependency("GH"),
            dependency("HD"), dependency("CD")
        ))),
        map("L12", "C", grid("A B E F", ". C D .", ". G H ."), List.of(
            road("AB", 1), road("BC", 1), road("AC", 1), road("CD", 1), road("DE", 1),
            road("EF", 1), road("FD", 1), road("CG", 1), road("DH", 1)
        )),
        new LevelMap("L13", "B", new Graph(grid("A B C D", "E F G H"), List.of(
            road("AB", 1), road("BF", 1), road("FE", 1), road("EA", 1), road("BC", 1),
            road("CD", 1), road("DH", 1), road("HG", 1), road("GC", 1)
        )), List.of(road("AC", 1), road("FG", 1), road("EH", 1))),
        map("L14", "G", grid("A B C", "D E F", "G . H"), withServiceRoads(List.of(
            dataLink("AB"), dataLink("BC"), dataLink("AD"), dataLink("BE"), dataLink("CF"),
            dataLink("DE"), dataLink("EF"), dataLink("DG"), dataLink("FH")
        ))),
        map("L15", "A", grid("A B C D", "E F G H"), withServiceRoads(List.of(
            dataLink("AB"), dataLink("BC"), dataLink("CD"), dataLink("AE"), dataLink("BF"),
            dataLink("CG"), dataLink("DH"), dataLink("EF"), dataLink("FG"), dataLink("GH")
        )))
    );

    private WorldLevelMaps() {
    }

    public static List<LevelMap> all() {
        return MAPS;
    }

    public static Optional<LevelMap> find(String levelId) {
        return MAPS.stream().filter(map -> map.levelId().equals(levelId)).findFirst();
    }

    private static LevelMap map(String levelId, String startNodeId, List<Node> nodes, List<Edge> edges) {
        return new LevelMap(levelId, startNodeId, new Graph(nodes, edges), List.of());
    }

    // Each token is one grid cell, with "." marking an empty cell.
    private static List<Node> grid(String... rows) {
        List<Node> nodes = new ArrayList<>();
        for (int y = 0; y < rows.length; y++) {
            String[] cells = rows[y].split(" ");
            for (int x = 0; x < cells.length; x++) {
                if (!cells[x].equals(".")) {
                    nodes.add(new Node(cells[x], x, y, List.of()));
                }
            }
        }
        return nodes;
    }

    /** Each mission connection here also has a separate, free, two-way walking road. */
    private static List<Edge> withServiceRoads(List<Edge> missionEdges) {
        List<Edge> edges = new ArrayList<>(2 * missionEdges.size());
        for (Edge edge : missionEdges) {
            edges.add(road(edge.fromNodeId() + edge.toNodeId(), 0));
        }
        edges.addAll(missionEdges);
        return edges;
    }

    private static Edge road(String endpoints, int cost) {
        return edge("road", endpoints, BIDIRECTIONAL, ROAD, cost, OptionalInt.empty());
    }

    private static Edge power(String endpoints, int cost) {
        return edge("power", endpoints, BIDIRECTIONAL, POWER_LINE, cost, OptionalInt.empty());
    }

    private static Edge pipe(String endpoints, int capacity) {
        return edge("pipe", endpoints, DIRECTED, PIPE, 0, OptionalInt.of(capacity));
    }

    private static Edge dependency(String endpoints) {
        return edge("dependency", endpoints, DIRECTED, DEPENDENCY, 1, OptionalInt.empty());
    }

    private static Edge dataLink(String endpoints) {
        return edge("data", endpoints, BIDIRECTIONAL, DATA_LINK, 1, OptionalInt.empty());
    }

    // Node IDs in these maps are single letters from the level design.
    private static Edge edge(String prefix, String endpoints, Edge.Direction direction, Edge.Type type,
                             int cost, OptionalInt capacity) {
        return new Edge(prefix + "-" + endpoints.toLowerCase(Locale.ROOT), endpoints.substring(0, 1),
            endpoints.substring(1), direction, type, cost, capacity);
    }
}
