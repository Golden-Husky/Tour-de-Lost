package tourdelost.world;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Console checks for the initial graphs and movement in the level maps. */
public final class WorldLevelMapsDemo {
    private WorldLevelMapsDemo() {
    }

    public static void main(String[] args) {
        List<String> expectedLevelIds = List.of(
            "L01", "L02", "L04", "L06", "L07", "L08", "L09", "L10", "L11", "L12", "L13", "L14"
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
