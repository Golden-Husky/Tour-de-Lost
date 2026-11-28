package tourdelost;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import tourdelost.ui.GameWindow;
import tourdelost.ui.UiFonts;

/** จุดเริ่มโปรแกรมและการตั้งค่าหน้าตาของ Swing */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            configureFonts();
            GameWindow window = new GameWindow();
            window.setVisible(true);
        });
    }

    private static void configureFonts() {
        java.awt.Font messageFont = UiFonts.create(java.awt.Font.PLAIN, 16);
        java.awt.Font buttonFont = UiFonts.create(java.awt.Font.BOLD, 15);
        UIManager.put("OptionPane.messageFont", messageFont);
        UIManager.put("OptionPane.buttonFont", buttonFont);
        UIManager.put("ToolTip.font", messageFont);
        UIManager.put("Button.font", buttonFont);
        UIManager.put("Label.font", messageFont);
        UIManager.put("TextArea.font", messageFont);
    }
}
