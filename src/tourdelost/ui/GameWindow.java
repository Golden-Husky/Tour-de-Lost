package tourdelost.ui;

import java.awt.Dimension;
import java.io.Serial;
import javax.swing.JFrame;

/** The desktop host for the game's Swing screens. */
public final class GameWindow extends JFrame {
    @Serial
    private static final long serialVersionUID = 1L;

    public GameWindow() {
        super("Tour de Lost");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        var settings = AudioSettingsStore.forCurrentUser();
        setContentPane(new GameContent(settings.load(), settings::save));
        setMinimumSize(new Dimension(960, 540));
        pack();
        setLocationRelativeTo(null);
    }
}
