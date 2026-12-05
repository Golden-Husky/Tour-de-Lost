package tourdelost.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import tourdelost.game.mission.Mission;
import tourdelost.game.mission.Mission.Action;
import tourdelost.game.mission.Mission.MapMarks;
import tourdelost.game.mission.Mission.Resource;
import tourdelost.game.mission.MissionResult;
import tourdelost.lesson.Lesson;
import tourdelost.world.Edge;
import tourdelost.world.Graph;
import tourdelost.world.MoveRecord;
import tourdelost.world.Player;

/** Commands for a single attempt, called on the Swing event dispatch thread. */
public final class GameSession {
    public static final String START_ACTION_ID = "start";
    public static final String UNDO_ACTION_ID = "undo";
    public static final String WALK_HINT = "คลิกจุดที่เชื่อมด้วยถนนเพื่อเดิน";

    private final Level level;
    private Player player;
    private Mission mission;
    private MissionResult result;
    private Move pending;
    private boolean started;
    private int travelSpent;
    private final List<Step> steps = new ArrayList<>();
    private record Step(Move move, String actionId) {}

    public GameSession(Level level) {
        this.level = level;
        resetAttempt();
        result = MissionResult.active(WALK_HINT);
    }

    public void restart() {
        resetAttempt();
        result = startAttempt();
        checkStranded();
    }

    private void resetAttempt() {
        pending = null;
        mission = level.mission().apply(level.map());
        player = new Player(mission.walkingGraph(), level.map().startNodeId());
        travelSpent = 0;
        steps.clear();
    }

    private MissionResult startAttempt() {
        started = true;
        return MissionResult.active(WALK_HINT);
    }

    public Optional<Move> requestMove(String to) {
        if (!started || pending != null || result.finished()) {
            return Optional.empty();
        }
        String from = node();
        if (from.equals(to)) {
            return Optional.empty();
        }
        Optional<Edge> road = mission.walkingGraph().roadEdgesBetween(from, to).stream()
            .min(Comparator.comparingInt(Edge::cost));
        if (road.isEmpty()) {
            result = MissionResult.rejected("ไม่มีถนนตรงไป " + to);
            return Optional.empty();
        }
        if (road.get().cost() > travelRemaining()) {
            result = MissionResult.rejected("ทรัพยากรเดินทางไม่พอไป " + to);
            return Optional.empty();
        }
        Optional<String> rejection = mission.rejectMove(from, to);
        if (rejection.isPresent()) {
            result = MissionResult.rejected(rejection.get());
            return Optional.empty();
        }
        pending = new Move(from, to, road.get().id());
        return Optional.of(pending);
    }

    public boolean canUndo() {
        return pending == null && !steps.isEmpty();
    }

    /** Rebuilds the previous state from completed commands, including mission activity state. */
    public boolean undo() {
        if (!canUndo()) {
            return false;
        }
        GameSession restored = new GameSession(level);
        restored.perform(START_ACTION_ID);
        for (Step step : steps.subList(0, steps.size() - 1)) {
            if (step.move() != null) {
                Move approved = restored.requestMove(step.move().to()).orElseThrow();
                restored.completeMove(approved);
            } else {
                restored.perform(step.actionId());
            }
        }
        player = restored.player;
        mission = restored.mission;
        result = restored.result;
        travelSpent = restored.travelSpent;
        started = restored.started;
        steps.clear();
        steps.addAll(restored.steps);
        return true;
    }

    public void completeMove(Move move) {
        if (pending == null || move != pending) {
            return;
        }
        pending = null;
        var record = player.confirmMove(move.from(), move.to(), move.edgeId()).orElseThrow();
        travelSpent += record.cost();
        result = mission.moved(record);
        steps.add(new Step(move, null));
        checkStranded();
    }

    public void perform(String id) {
        for (Action action : actions()) {
            if (action.id().equals(id) && action.enabled()) {
                Graph previous = mission.walkingGraph();
                result = action.perform().get();
                if (!id.equals(START_ACTION_ID) && result.status() != MissionResult.Status.REJECTED) {
                    steps.add(new Step(null, id));
                }
                if (previous != mission.walkingGraph()) {
                    player.updateGraph(mission.walkingGraph());
                }
                checkStranded();
                return;
            }
        }
    }

    private void checkStranded() {
        if (started && !result.finished() && mission.travelBudget().isPresent()
            && !mission.canFinishHere(node())
            && mission.walkingGraph().outgoingEdges(node()).stream()
                .noneMatch(edge -> edge.type() == Edge.Type.ROAD && edge.cost() <= travelRemaining())) {
            result = MissionResult.lost("ไม่สำเร็จ · ทรัพยากรเดินทางเหลือไม่พอไปทำภารกิจต่อ");
        }
    }

    private int travelRemaining() {
        return mission.travelBudget().map(budget -> budget.limit() - travelSpent)
            .orElse(Integer.MAX_VALUE);
    }

    public List<Action> actions() {
        if (pending != null || result.finished()) {
            return List.of();
        }
        if (!started) {
            return List.of(new Action(START_ACTION_ID, "เริ่มภารกิจ", this::startAttempt));
        }
        return mission.actions(node());
    }

    /** แสดงปุ่มของตำแหน่งเริ่มต้นหลังหน้าต่างเรื่องราว โดยยังใช้กติกาเดิมเมื่อกดคำสั่ง */
    public List<Action> actionsForDisplay() {
        List<Action> commands = actions();
        if (started || commands.isEmpty()) {
            return commands;
        }
        List<Action> preview = new ArrayList<>(commands);
        preview.addAll(mission.actions(node()));
        return List.copyOf(preview);
    }

    public List<Resource> resources() {
        List<Resource> resources = new ArrayList<>();
        mission.travelBudget().ifPresent(budget -> resources.add(new Resource(
            budget.label(), travelRemaining() + " / " + budget.limit())));
        resources.addAll(mission.resources());
        return List.copyOf(resources);
    }

    public List<String> progress() {
        return mission.progress();
    }

    public String node() {
        return player.currentNodeId();
    }

    public boolean isMoving() {
        return pending != null;
    }

    public Graph visibleGraph() {
        return mission.visibleGraph();
    }

    public List<MoveRecord> travelHistory() {
        return player.history();
    }

    public MapMarks mapMarks() {
        return mission.mapMarks();
    }

    public MissionResult.Status status() {
        return result.status();
    }

    public MissionResult result() {
        return result;
    }

    public String message() {
        return pending == null ? result.message() : "กำลังเดินไป " + pending.to();
    }

    public Optional<Lesson> lesson() {
        return status() == MissionResult.Status.WON ? Optional.of(mission.lesson()) : Optional.empty();
    }

    public record Move(String from, String to, String edgeId) { }
}
