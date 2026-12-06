package alarmclock;

import alarmclock.ui.AlarmClockFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class AlarmClockApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            AlarmClockFrame frame = new AlarmClockFrame();
            frame.setVisible(true);
        });
    }
}
