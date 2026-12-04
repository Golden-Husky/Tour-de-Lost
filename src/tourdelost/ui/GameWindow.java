package tourdelost.ui;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.Serial;
import javax.swing.JFrame;

/** The desktop host for the game's Swing screens. */
public final class GameWindow extends JFrame {
    @Serial
    private static final long serialVersionUID = 1L;

    public GameWindow() {
        super("Tour de Lost");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        var store = AudioSettingsStore.forCurrentUser();
        var settings = store.load();
        var audio = new DesktopAudio(settings);
        var progress = new LevelProgress(AudioSettingsStore.userDataFolder().resolve("completed-levels"));
        setContentPane(new GameContent(settings, store::save, audio, progress));
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                audio.start();
            }

            @Override
            public void windowClosed(WindowEvent event) {
                audio.close();
            }
        });
        setMinimumSize(new Dimension(960, 540));
        pack();
        setLocationRelativeTo(null);
    }
}
