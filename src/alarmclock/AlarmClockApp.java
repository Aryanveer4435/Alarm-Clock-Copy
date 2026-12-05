package alarmclock;

import com.alarmclock.ui.AlarmClockFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the Java Swing Alarm Clock application.
 */
public class AlarmClockApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default look and feel if cross-platform L&F is unavailable
            }
            AlarmClockFrame frame = new AlarmClockFrame();
            frame.setVisible(true);
        });
    }
}
