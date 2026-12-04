package tourdelost.ui;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

/** Shares pointer feedback across image buttons and Swing controls. */
abstract class GameButton extends JButton {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final MouseAdapter HOVER_SOUND = new MouseAdapter() {
        @Override
        public void mouseEntered(MouseEvent event) {
            var button = (GameButton) event.getComponent();
            if (button.isEnabled() && SwingUtilities.getAncestorOfClass(GameContent.class, button)
                    instanceof GameContent game) {
                game.playButtonHover();
            }
        }
    };

    GameButton() {
        this(null);
    }

    GameButton(String text) {
        super(text);
        addMouseListener(HOVER_SOUND);
    }
}
