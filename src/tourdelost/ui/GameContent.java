package tourdelost.ui;

import java.awt.CardLayout;
import java.io.Serial;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.JPanel;
import tourdelost.game.GameSession;
import tourdelost.game.Level;
import tourdelost.game.Levels;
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
    private final transient AudioPlayback audio;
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
        this.audio = audio;
        setLayout(screens);
        titlePanel = new GamePanel(this::handleMenuAction);
        add(titlePanel, ScreenId.TITLE.name());
        add(new LevelSelectPanel(this::openSelectedLevel, this::showTitle), ScreenId.LEVEL_SELECT.name());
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
                var first = Levels.first();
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
        var move = session.requestMove(node);
        if (move.isEmpty()) {
            if (session.status() == Status.REJECTED) {
                audio.play(AudioPlayback.Cue.REJECTED);
            }
            refreshGameplay();
            return;
        }
        var approved = move.get();
        var activeSession = session;
        gameplayPanel.animateMove(approved.from(), approved.to(), () -> {
            if (session == activeSession) {
                session.completeMove(approved);
                playOutcome(AudioPlayback.Cue.STEP);
                refreshGameplay();
            }
        });
    }

    private void perform(String id) {
        if (id.equals(GameSession.UNDO_ACTION_ID)) {
            if (session.undo()) {
                audio.play(AudioPlayback.Cue.ACTION);
                refreshGameplay();
            }
            return;
        }
        session.perform(id);
        playOutcome(AudioPlayback.Cue.ACTION);
        refreshGameplay();
    }

    private void playOutcome(AudioPlayback.Cue activity) {
        audio.play(switch (session.status()) {
            case WON -> AudioPlayback.Cue.SUCCESS;
            case LOST, REJECTED -> AudioPlayback.Cue.REJECTED;
            case ACTIVE -> activity;
        });
    }

    private void restart() {
        session.restart();
        refreshGameplay();
    }

    private void leaveGameplay() {
        gameplayPanel.deactivate();
        session.restart();
        showScreen(gameplayBackScreen);
    }

    private void refreshGameplay() {
        List<MoveRecord> travelHistory = session.travelHistory();
        gameplayPanel.updateView(session.visibleGraph(), gameplayState(), level.places(), session.mapMarks(),
            travelHistory);
    }

    private GameplayViewState gameplayState() {
        MissionStatus status = switch (session.status()) {
            case ACTIVE -> MissionStatus.ACTIVE;
            case REJECTED, LOST -> MissionStatus.FAILED;
            case WON -> MissionStatus.COMPLETED;
        };
        var resources = session.resources().stream().map(r -> new ResourceItem(r.label(), r.value())).toList();
        var progress = session.progress().stream().map(p -> new MissionItem(p, status)).toList();
        var actions = new java.util.ArrayList<>(session.actions().stream().map(a -> new ActionItem(a.id(), a.label(),
            a.enabled() ? ActionAvailability.AVAILABLE : ActionAvailability.DISABLED)).toList());
        actions.add(new ActionItem(GameSession.UNDO_ACTION_ID, "ย้อนขั้นก่อนหน้า",
            session.canUndo() ? ActionAvailability.AVAILABLE : ActionAvailability.DISABLED));
        MissionOutcome outcome = switch (session.status()) {
            case WON -> MissionOutcome.SUCCESS;
            case LOST -> MissionOutcome.FAILURE;
            case ACTIVE, REJECTED -> MissionOutcome.IN_PROGRESS;
        };
        return new GameplayViewState(level.title(), level.story(), level.name() + "\n" + level.objective(),
            session.node(), resources, progress, actions, session.message(), outcome,
            outcome == MissionOutcome.SUCCESS && Levels.nextAfter(level.id()).isPresent());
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
