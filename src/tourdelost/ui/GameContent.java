package tourdelost.ui;

import java.awt.CardLayout;
import java.io.Serial;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.JPanel;
import tourdelost.game.GameSession;
import tourdelost.game.Level;
import tourdelost.game.Levels;
import tourdelost.game.mission.MissionResult;
import tourdelost.game.mission.MissionResult.Status;
import tourdelost.ui.GameplayViewState.ActionAvailability;
import tourdelost.ui.GameplayViewState.ActionItem;
import tourdelost.ui.GameplayViewState.MissionItem;
import tourdelost.ui.GameplayViewState.MissionOutcome;
import tourdelost.ui.GameplayViewState.MissionStatus;
import tourdelost.ui.GameplayViewState.ResourceItem;
import tourdelost.world.MoveRecord;

/** The same navigation and controls for the game window and headless Swing tests. */
final class GameContent extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private final CardLayout screens = new CardLayout();
    private final GamePanel titlePanel;
    private final HowToPlayPanel howToPlayPanel;
    private final LevelSelectPanel levelSelectPanel;
    private final transient AudioPlayback audio;
    private final transient LevelProgress levelProgress;
    private GameplayShellPanel gameplayPanel;
    private LessonShellPanel lessonPanel;
    private ScreenId currentScreen;
    private MusicTrack activeMusic;
    private ScreenId gameplayBackScreen;
    private Level level;
    private GameSession session;

    GameContent() {
        this(SettingsViewState.standard(), state -> true, AudioPlayback.SILENT);
    }

    GameContent(SettingsViewState settings, Predicate<SettingsViewState> saveSettings, AudioPlayback audio) {
        this(settings, saveSettings, audio, new LevelProgress());
    }

    GameContent(SettingsViewState settings, Predicate<SettingsViewState> saveSettings, AudioPlayback audio,
        LevelProgress levelProgress) {
        this.audio = audio;
        this.levelProgress = levelProgress;
        setLayout(screens);
        titlePanel = new GamePanel(this::handleMenuAction);
        add(titlePanel, ScreenId.TITLE.name());
        levelSelectPanel = new LevelSelectPanel(this::openSelectedLevel, this::showTitle);
        add(levelSelectPanel, ScreenId.LEVEL_SELECT.name());
        howToPlayPanel = new HowToPlayPanel(this::showTitle);
        add(howToPlayPanel, ScreenId.HOW_TO_PLAY.name());
        add(new SettingsPanel(settings, audio::update, saveSettings, this::showTitle),
            ScreenId.SETTINGS.name());
        showTitle();
    }

    void playButtonHover() {
        audio.play(AudioPlayback.Cue.HOVER);
    }

    private void handleMenuAction(MenuAction action) {
        audio.play(AudioPlayback.Cue.ACTION);
        switch (action) {
            case START_GAME -> {
                var first = Levels.firstUnfinished(levelProgress::isComplete);
                if (first.isPresent()) {
                    openLevel(first.get(), ScreenId.TITLE);
                } else {
                    showScreen(ScreenId.LEVEL_SELECT);
                }
            }
            case SELECT_LEVEL -> showScreen(ScreenId.LEVEL_SELECT);
            case HOW_TO_PLAY -> {
                showScreen(ScreenId.HOW_TO_PLAY);
                howToPlayPanel.reset();
            }
            case SETTINGS -> showScreen(ScreenId.SETTINGS);
        }
    }

    private void openSelectedLevel(String id) {
        Levels.find(id).ifPresent(selected -> openLevel(selected, ScreenId.LEVEL_SELECT));
    }

    private void openLevel(Level selected, ScreenId backScreen) {
        level = selected;
        session = new GameSession(level);
        gameplayBackScreen = backScreen;
        if (gameplayPanel != null) {
            gameplayPanel.deactivate();
            remove(gameplayPanel);
        }
        gameplayPanel = new GameplayShellPanel(level.id(), CityTheme.forLevel(level.id()), level.map().graph(),
            gameplayState(), this::walk,
            this::perform, this::restart, this::openLesson, this::openNextLevel, this::leaveGameplay);
        add(gameplayPanel, ScreenId.GAMEPLAY.name());
        refreshGameplay();
        showScreen(ScreenId.GAMEPLAY);
    }

    private void walk(String node) {
        if (session.isMoving()) {
            return;
        }
        var previous = session.result();
        var move = session.requestMove(node);
        if (move.isEmpty()) {
            finishCommand(previous, AudioPlayback.Cue.STEP);
            return;
        }
        var approved = move.get();
        var activeSession = session;
        gameplayPanel.animateMove(approved.from(), approved.to(), () -> {
            if (session == activeSession) {
                var beforeMove = session.result();
                session.completeMove(approved);
                if (finishCommand(beforeMove, AudioPlayback.Cue.STEP)
                        && session.status() == Status.ACTIVE && deliveryNeedsInspection()) {
                    gameplayPanel.warn("แวะตรวจอุณหภูมิยาที่ศูนย์ตรวจยาก่อนส่งยา");
                }
            }
        });
    }

    private void perform(String id) {
        if (id.equals(GameSession.UNDO_ACTION_ID)) {
            if (session.undo()) {
                gameplayPanel.clearWarning();
                audio.play(AudioPlayback.Cue.ACTION);
                refreshGameplay();
            }
            return;
        }
        var previous = session.result();
        session.perform(id);
        if (GameSession.START_ACTION_ID.equals(id) && session.result() != previous
                && session.status() == Status.ACTIVE) {
            playOutcome(AudioPlayback.Cue.ACTION);
            gameplayPanel.finishBriefing();
            return;
        }
        finishCommand(previous, AudioPlayback.Cue.ACTION);
    }

    private boolean finishCommand(MissionResult previous, AudioPlayback.Cue cue) {
        boolean changed = session.result() != previous;
        if (changed) {
            playOutcome(cue);
        }
        refreshGameplay();
        if (changed) {
            if (session.status() == Status.REJECTED) {
                gameplayPanel.warn(session.message());
            } else {
                gameplayPanel.clearWarning();
            }
        }
        return changed;
    }

    private boolean deliveryNeedsInspection() {
        return level.id().equals("L01") && session.node().equals("T")
            && !session.mapMarks().nodes().contains("H");
    }

    private void playOutcome(AudioPlayback.Cue activity) {
        audio.play(switch (session.status()) {
            case WON -> AudioPlayback.Cue.SUCCESS;
            case LOST, REJECTED -> AudioPlayback.Cue.REJECTED;
            case ACTIVE -> activity;
        });
    }

    private void restart() {
        gameplayPanel.clearWarning();
        session.restart();
        refreshGameplay();
    }

    private void leaveGameplay() {
        gameplayPanel.deactivate();
        session.restart();
        showScreen(gameplayBackScreen);
    }

    private void refreshGameplay() {
        if (session.status() == Status.WON) {
            levelProgress.complete(level.id());
        }
        List<MoveRecord> travelHistory = session.travelHistory();
        gameplayPanel.updateView(session.visibleGraph(), gameplayState(), level.places(), session.mapMarks(),
            travelHistory);
    }

    private GameplayViewState gameplayState() {
        var resources = session.resources().stream().map(r -> new ResourceItem(r.label(), r.value())).toList();
        var actions = new java.util.ArrayList<>(session.actionsForDisplay().stream().map(a -> new ActionItem(a.id(), a.label(),
            a.enabled() ? ActionAvailability.AVAILABLE : ActionAvailability.DISABLED, a.control())).toList());
        actions.add(new ActionItem(GameSession.UNDO_ACTION_ID, "ย้อนขั้นก่อนหน้า",
            session.canUndo() ? ActionAvailability.AVAILABLE : ActionAvailability.DISABLED));
        MissionOutcome outcome = switch (session.status()) {
            case WON -> MissionOutcome.SUCCESS;
            case LOST -> MissionOutcome.FAILURE;
            case ACTIVE, REJECTED -> MissionOutcome.IN_PROGRESS;
        };
        var checklist = missionChecklist(actions, outcome);
        if (deliveryNeedsInspection()) {
            actions.removeIf(action -> action.id().equals("deliver"));
        }
        return new GameplayViewState(level.title(), level.story(), level.name() + "\n" + level.objective(),
            session.node(), resources, checklist, session.progress(), actions, session.message(),
            session.status() == Status.REJECTED, outcome,
            outcome == MissionOutcome.SUCCESS && Levels.nextAfter(level.id()).isPresent());
    }

    private List<MissionItem> missionChecklist(List<ActionItem> actions, MissionOutcome outcome) {
        MissionStatus unfinished = outcome == MissionOutcome.FAILURE ? MissionStatus.FAILED : MissionStatus.PENDING;
        MissionStatus goal = outcome == MissionOutcome.SUCCESS ? MissionStatus.COMPLETED : unfinished;
        return switch (level.id()) {
            case "L01" -> {
                boolean inspected = session.mapMarks().nodes().contains("H");
                yield List.of(
                    new MissionItem("ตรวจยาที่ศูนย์ตรวจยา", inspected ? MissionStatus.COMPLETED
                        : actionStatus(actions, "inspect", unfinished)),
                    new MissionItem("ส่งยาที่โรงพยาบาล", goal == MissionStatus.PENDING
                        ? inspected ? actionStatus(actions, "deliver", goal) : MissionStatus.LOCKED
                        : goal));
            }
            case "L02" -> List.of(new MissionItem("ส่งอาหารที่ศูนย์เทศกาล",
                goal == MissionStatus.PENDING ? actionStatus(actions, "deliver", goal) : goal));
            case "L03" -> {
                boolean surveyed = session.mapMarks().nodes().size() == level.map().graph().nodes().size();
                yield List.of(new MissionItem("สำรวจให้ครบทุกอาคาร", surveyed ? MissionStatus.COMPLETED : unfinished),
                    new MissionItem("ม้วนสายกลับฐานกู้ภัย", surveyed || goal == MissionStatus.FAILED
                        ? goal : MissionStatus.LOCKED));
            }
            case "L04" -> List.of(new MissionItem("จ่ายไฟให้ครบทุกอาคาร", goal));
            case "L05" -> List.of(new MissionItem("เชื่อมไฟทั้งสองเขต", goal));
            case "L06" -> List.of(new MissionItem("ส่งน้ำ 8 หน่วยถึงถังน้ำกลางเมือง", goal));
            case "L07" -> List.of(new MissionItem("กันน้ำขุ่นจากถังน้ำเขตที่พัก", goal));
            case "L08" -> List.of(new MissionItem("ส่งน้ำ 7 หน่วยถึงแปลงเกษตรรวม", goal));
            case "L09" -> List.of(new MissionItem("ทำงานครบแล้วเปิดประตูท่าเรือ", goal));
            case "L10" -> List.of(new MissionItem("บันทึกและส่งหลักฐานวงรอ", goal));
            case "L11" -> List.of(new MissionItem("ส่งแผนที่แก้วงรอแล้ว", goal));
            case "L12" -> List.of(new MissionItem("วางจุดตรวจให้ครอบคลุมทุกถนน", goal));
            case "L13" -> List.of(new MissionItem("สร้างทางสำรองและส่งผลทดสอบ", goal));
            case "L14" -> List.of(new MissionItem("ประมวลผลครบในข้อจำกัด", goal));
            case "L15" -> List.of(new MissionItem("มอบหมายงานให้สายสื่อสารครบ", goal));
            default -> List.of(new MissionItem(level.name(), goal));
        };
    }

    private static MissionStatus actionStatus(List<ActionItem> actions, String id, MissionStatus fallback) {
        return actions.stream().anyMatch(action -> action.id().equals(id)
            && action.availability() == ActionAvailability.AVAILABLE) ? MissionStatus.ACTIVE : fallback;
    }

    private void openNextLevel() {
        if (session.status() == Status.WON) {
            Levels.nextAfter(level.id()).ifPresent(next -> {
                audio.play(AudioPlayback.Cue.ACTION);
                openLevel(next, gameplayBackScreen);
            });
        }
    }

    private void openLesson() {
        session.lesson().ifPresent(lesson -> {
            if (lessonPanel != null) {
                remove(lessonPanel);
            }
            var steps = lesson.steps().stream().map(step -> new LessonViewState.LessonStep(
                step.title(), step.explanation(), step.calculation(), step.nodes(), step.edges(),
                step.diagram(), step.comparison())).toList();
            boolean hasNextLevel = Levels.nextAfter(level.id()).isPresent();
            String finishLabel = hasNextLevel ? "ไปยังด่านถัดไป" : gameplayBackLabel();
            Runnable finishAction = hasNextLevel ? this::openNextLevel : this::leaveGameplay;
            lessonPanel = new LessonShellPanel(CityTheme.forLevel(level.id()), lesson.graph(),
                new LessonViewState(level.id(), level.title(),
                lesson.algorithm(), lesson.overview(), steps),
                step -> { }, () -> {
                    showScreen(ScreenId.GAMEPLAY);
                    gameplayPanel.focusResult();
                }, finishLabel, finishAction);
            add(lessonPanel, ScreenId.LESSON.name());
            showScreen(ScreenId.LESSON);
        });
    }

    private String gameplayBackLabel() {
        return gameplayBackScreen == ScreenId.LEVEL_SELECT ? "กลับไปเลือกด่าน" : "กลับหน้าหลัก";
    }

    private void showTitle() {
        showScreen(ScreenId.TITLE);
    }

    private void showScreen(ScreenId screen) {
        if (screen == ScreenId.LEVEL_SELECT) {
            levelSelectPanel.updateCompletion(levelProgress::isComplete);
        }
        if (currentScreen == ScreenId.TITLE && screen != ScreenId.TITLE) {
            titlePanel.pauseAnimation();
        }
        screens.show(this, screen.name());
        currentScreen = screen;
        MusicTrack nextMusic = switch (screen) {
            case GAMEPLAY, LESSON -> MusicTrack.forLevel(level.id());
            default -> MusicTrack.MENU;
        };
        if (nextMusic != activeMusic) {
            audio.playMusic(nextMusic);
            activeMusic = nextMusic;
        }
        if (screen == ScreenId.TITLE) {
            titlePanel.resumeAnimation();
        }
    }
}
