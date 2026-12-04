package tourdelost.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Console checks for the initial graphs and movement in the level maps. */
public final class WorldLevelMapsDemo {
    private WorldLevelMapsDemo() {
    }

    public static void main(String[] args) {
        List<String> expectedLevelIds = List.of(
            "L01", "L02", "L03", "L04", "L05", "L06", "L07", "L08", "L09", "L10", "L11", "L12", "L13", "L14", "L15"
        );
        require(WorldLevelMaps.all().stream().map(WorldLevelMaps.LevelMap::levelId).toList()
            .equals(expectedLevelIds), "Unexpected level IDs");

        for (WorldLevelMaps.LevelMap map : WorldLevelMaps.all()) {
            checkReachability(map);
            for (Edge edge : map.graph().edges()) {
                checkMovement(map.graph(), edge);
            }
            for (Edge road : map.candidateRoads()) {
                require(map.graph().findNode(road.fromNodeId()).isPresent()
                        && map.graph().findNode(road.toNodeId()).isPresent()
                        && map.graph().findEdge(road.id()).isEmpty()
                        && !map.graph().canMove(road.fromNodeId(), road.toNodeId()),
                    "Candidate road is invalid or walkable before construction: " + road.id());
            }
            System.out.println("PASS " + map.levelId() + " initial graph and movement");
        }

        checkRoute("L01", 10, "S", "A", "H", "T");
        checkRoute("L01", 8, "S", "B", "C", "T");
        checkRoute("L02", 3, "S", "A", "B", "T");
        checkRoute("L02", 3, "S", "A", "D", "T");
        checkRoute("L02", 3, "S", "C", "D", "T");
        System.out.println("PASS L01 and L02 example route costs");
        checkReversePipeRoad();
        checkCandidateRoads();
    }

    private static void checkReversePipeRoad() {
        Graph graph = WorldLevelMaps.find("L06").orElseThrow().graph();
        Edge pipe = graph.findEdge("pipe-sa").orElseThrow();
        require(pipe.type() == Edge.Type.PIPE && pipe.capacity().orElseThrow() == 4
                && pipe.allowsTraversal("S", "A") && !pipe.allowsTraversal("A", "S"),
            "L06 expected a one-way pipe S -> A with capacity 4");
        Player player = new Player(graph, "S");
        player.confirmMove("S", "A", "road-sa").orElseThrow();
        List<MoveRecord> outbound = player.history();
        require(player.confirmMove("A", "S", pipe.id()).isEmpty(), "L06 cannot walk on the pipe");
        player.confirmMove("A", "S", "road-sa").orElseThrow();
        MoveRecord first = new MoveRecord("S", "A", "road-sa", 0);
        require(player.history().equals(List.of(first, new MoveRecord("A", "S", "road-sa", 0))),
            "L06 expected two free road moves");
        player.reset();
        require(outbound.equals(List.of(first)) && player.history().isEmpty()
                && player.currentNodeId().equals("S"), "L06 reset or history snapshot failed");
        System.out.println("PASS L06 reverse travel uses the road, preserving pipe direction");
    }

    private static void checkCandidateRoads() {
        var map = WorldLevelMaps.find("L13").orElseThrow();
        require(map.candidateRoads().stream().map(Edge::id).sorted().toList()
                .equals(List.of("road-ac", "road-eh", "road-fg")),
            "L13 expected AC, FG and EH");
        for (Edge road : map.candidateRoads()) {
            String from = road.fromNodeId();
            String to = road.toNodeId();
            for (String start : List.of(from, to)) {
                String end = start.equals(from) ? to : from;
                Player player = new Player(map.graph(), start);
                require(!map.graph().canMove(start, end)
                        && player.confirmMove(start, end, road.id()).isEmpty()
                        && player.currentNodeId().equals(start) && player.history().isEmpty(),
                    "L13 unbuilt road accepted: " + road.id());
            }
            // Model one completed road without deciding when GameSession may build it.
            var edges = new ArrayList<>(map.graph().edges());
            edges.add(road);
            Graph built = new Graph(map.graph().nodes(), edges);
            require(road.type() == Edge.Type.ROAD && road.cost() == 1,
                "L13 expected a road with walking cost 1: " + road.id());
            checkMovement(built, road);
        }
        System.out.println("PASS L13 all three roads blocked initially and walkable in separate built graphs");
    }

    private static void checkReachability(WorldLevelMaps.LevelMap map) {
        Set<String> visited = new HashSet<>();
        var pending = new ArrayDeque<String>();
        pending.add(map.startNodeId());
        visited.add(map.startNodeId());
        while (!pending.isEmpty()) {
            String from = pending.remove();
            for (Edge edge : map.graph().outgoingEdges(from)) {
                if (edge.type() == Edge.Type.ROAD) {
                    String to = edge.fromNodeId().equals(from) ? edge.toNodeId() : edge.fromNodeId();
                    if (visited.add(to)) {
                        pending.add(to);
                    }
                }
            }
        }
        require(visited.equals(Set.copyOf(map.graph().nodes().stream().map(Node::id).toList())),
            "Unreachable nodes in " + map.levelId());
    }

    private static void checkMovement(Graph graph, Edge edge) {
        String from = edge.fromNodeId();
        String to = edge.toNodeId();
        Player player = new Player(graph, from);
        if (edge.type() != Edge.Type.ROAD) {
            require(player.confirmMove(from, to, edge.id()).isEmpty()
                    && player.currentNodeId().equals(from) && player.history().isEmpty()
                    && graph.roadEdgesBetween(to, from).stream().anyMatch(road -> road.cost() == 0),
                "Expected a separate, free road at " + edge.id());
            return;
        }

        MoveRecord outbound = new MoveRecord(from, to, edge.id(), edge.cost());
        MoveRecord inbound = new MoveRecord(to, from, edge.id(), edge.cost());
        require(player.confirmMove(from, to, edge.id()).orElseThrow().equals(outbound)
                && player.confirmMove(to, from, edge.id()).orElseThrow().equals(inbound)
                && player.currentNodeId().equals(from)
                && player.history().equals(List.of(outbound, inbound)),
            "Unexpected round-trip records at " + edge.id());
    }

    private static void checkRoute(String levelId, int expectedCost, String... route) {
        WorldLevelMaps.LevelMap map = WorldLevelMaps.find(levelId).orElseThrow();
        Player player = new Player(map.graph(), map.startNodeId());
        for (int index = 1; index < route.length; index++) {
            String from = route[index - 1];
            String to = route[index];
            Edge road = map.graph().roadEdgesBetween(from, to).getFirst();
            player.confirmMove(from, to, road.id()).orElseThrow();
        }
        int cost = player.history().stream().mapToInt(MoveRecord::cost).sum();
        require(cost == expectedCost, "Unexpected route cost in " + levelId + ": " + cost);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
