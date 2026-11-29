package tourdelost.ui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.io.Serial;
import java.util.List;
import java.util.Objects;
import javax.swing.JFrame;
import javax.swing.JPanel;
import tourdelost.world.WorldDemo;

/** หน้าต่างหลักและจุดเชื่อมคำสั่งจากหน้าเริ่มเกม */
public final class GameWindow extends JFrame {
    @Serial
    private static final long serialVersionUID = 1L;

    private final CardLayout screenLayout;
    private final JPanel screenContainer;
    private final GamePanel titlePanel;
    private final GameplayShellPanel gameplayPanel;
    private ScreenId currentScreen;
    private ScreenId gameplayBackScreen;

    public GameWindow() {
        super("Tour de Lost");
        screenLayout = new CardLayout();
        screenContainer = new JPanel(screenLayout);
        titlePanel = new GamePanel(this::handleMenuAction);
        gameplayBackScreen = ScreenId.TITLE;
        gameplayPanel = new GameplayShellPanel(
            WorldDemo.createGraph(),
            placeholderGameplayState("หน้าเล่นเกมตัวอย่าง"),
            nodeId -> { },
            actionId -> { },
            () -> { },
            this::returnFromGameplay
        );

        registerScreens();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(screenContainer);
        setMinimumSize(new Dimension(960, 540));
        pack();
        setLocationRelativeTo(null);
        showScreen(ScreenId.TITLE);
    }

    private void handleMenuAction(MenuAction action) {
        Objects.requireNonNull(action, "action");
        switch (action) {
            case START_GAME -> openQuickStart();
            case SELECT_LEVEL -> showScreen(ScreenId.LEVEL_SELECT);
            case HOW_TO_PLAY -> showScreen(ScreenId.HOW_TO_PLAY);
            case SETTINGS -> showScreen(ScreenId.SETTINGS);
        }
    }

    private void registerScreens() {
        screenContainer.add(titlePanel, ScreenId.TITLE.name());
        screenContainer.add(
            new LevelSelectPanel(this::openSelectedLevel, this::showTitleScreen),
            ScreenId.LEVEL_SELECT.name()
        );
        screenContainer.add(
            new PlaceholderScreenPanel(
                "วิธีเล่น",
                "หน้าวิธีเล่นจะรับเนื้อหาฉบับใหม่จากข้อมูลด่าน "
                    + "โดยโครงนำทางและปุ่มย้อนกลับพร้อมใช้งานแล้ว",
                this::showTitleScreen
            ),
            ScreenId.HOW_TO_PLAY.name()
        );
        screenContainer.add(
            new PlaceholderScreenPanel(
                "ตั้งค่า",
                "พื้นที่นี้เตรียมไว้สำหรับการตั้งค่าภาพ เสียง "
                    + "และการช่วยการเข้าถึง โดยยังไม่ผูกกับระบบเสียงจริง",
                this::showTitleScreen
            ),
            ScreenId.SETTINGS.name()
        );
        screenContainer.add(gameplayPanel, ScreenId.GAMEPLAY.name());
    }

    private void openQuickStart() {
        gameplayBackScreen = ScreenId.TITLE;
        gameplayPanel.updateView(placeholderGameplayState("เริ่มเกม"));
        showScreen(ScreenId.GAMEPLAY);
    }

    private void openSelectedLevel(int levelNumber) {
        if (levelNumber < 1 || levelNumber > 15) {
            throw new IllegalArgumentException("Level number must be between 1 and 15.");
        }
        gameplayBackScreen = ScreenId.LEVEL_SELECT;
        gameplayPanel.updateView(placeholderGameplayState(
            String.format("ด่าน %02d", levelNumber)
        ));
        showScreen(ScreenId.GAMEPLAY);
    }

    private static GameplayViewState placeholderGameplayState(String title) {
        return new GameplayViewState(
            title,
            "พื้นที่นี้รอรับโจทย์และเงื่อนไขจากข้อมูลด่านฉบับใหม่",
            "A",
            List.of(
                new GameplayViewState.ResourceItem("พลังงาน", "รอข้อมูล"),
                new GameplayViewState.ResourceItem("งบประมาณ", "รอข้อมูล")
            ),
            List.of(
                new GameplayViewState.MissionItem(
                    "รอข้อมูลภารกิจจาก GameSession",
                    GameplayViewState.MissionStatus.PENDING
                )
            ),
            List.of(
                new GameplayViewState.ActionItem(
                    "level-action",
                    "ทำกิจกรรม",
                    GameplayViewState.ActionAvailability.DISABLED
                )
            ),
            "HUD พร้อมรับสถานะเกมจริง • ตอนนี้กำลังแสดงข้อมูลจำลอง"
        );
    }

    private void returnFromGameplay() {
        showScreen(gameplayBackScreen);
    }

    private void showTitleScreen() {
        showScreen(ScreenId.TITLE);
    }

    private void showScreen(ScreenId targetScreen) {
        Objects.requireNonNull(targetScreen, "targetScreen");
        if (currentScreen == ScreenId.TITLE && targetScreen != ScreenId.TITLE) {
            titlePanel.pauseAnimation();
        }
        if (currentScreen == ScreenId.GAMEPLAY && targetScreen != ScreenId.GAMEPLAY) {
            gameplayPanel.deactivate();
        }
        screenLayout.show(screenContainer, targetScreen.name());
        currentScreen = targetScreen;
        if (targetScreen == ScreenId.TITLE) {
            titlePanel.resumeAnimation();
        }
    }
}
