package com.alarmclock.ui;

import com.alarmclock.model.Alarm;
import com.alarmclock.service.AlarmManager;
import com.alarmclock.sound.AlarmSoundPlayer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Main Swing window for the Alarm Clock application.
 */
public class AlarmClockFrame extends JFrame {

    private static final Color BG_MAIN = new Color(15, 23, 42);
    private static final Color BG_CARD = new Color(30, 41, 59);
    private static final Color BG_INPUT = new Color(51, 65, 85);
    private static final Color BORDER_SUBTLE = new Color(51, 65, 85);
    private static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    private static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    private static final Color ACCENT_BLUE = new Color(56, 189, 248);
    private static final Color ACCENT_GREEN = new Color(34, 197, 94);
    private static final Color ACCENT_AMBER = new Color(245, 158, 11);
    private static final Color ACCENT_RED = new Color(239, 68, 68);
    private static final Color ALERT_BG_1 = new Color(153, 27, 27);
    private static final Color ALERT_BG_2 = new Color(185, 28, 28);

    private static final DateTimeFormatter CLOCK_24H = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter CLOCK_12H = DateTimeFormatter.ofPattern("hh:mm:ss a");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");

    private static final int DEFAULT_SNOOZE_MINUTES = 5;

    private final AlarmManager alarmManager = new AlarmManager();
    private final AlarmSoundPlayer soundPlayer = new AlarmSoundPlayer();

    private boolean use24Hour = true;
    private boolean pulseState = false;

    private JLabel clockLabel;
    private JLabel dateLabel;
    private JLabel nextAlarmLabel;
    private JButton formatToggleButton;

    private JPanel ringingBanner;
    private JLabel ringingTitleLabel;
    private JLabel ringingSubtitleLabel;

    private JSpinner hourSpinner;
    private JSpinner minuteSpinner;
    private JTextField labelField;
    private JCheckBox repeatCheckBox;

    private JPanel alarmListContainer;
    private Timer tickTimer;

    public AlarmClockFrame() {
        super("Java Alarm Clock");
        initWindow();
        initComponents();
        startClockLoop();
    }

    private void initWindow() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(560, 680));
        setSize(new Dimension(600, 740));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_MAIN);
        setLayout(new BorderLayout(0, 14));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                shutdown();
            }
        });
    }

    private void initComponents() {
        JPanel root = new JPanel();
        root.setBackground(BG_MAIN);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(new EmptyBorder(18, 20, 20, 20));

        root.add(createHeaderBar());
        root.add(Box.createVerticalStrut(12));
        root.add(createClockCard());
        root.add(Box.createVerticalStrut(12));

        ringingBanner = createRingingBanner();
        ringingBanner.setVisible(false);
        root.add(ringingBanner);
        root.add(Box.createVerticalStrut(12));

        root.add(createAddAlarmCard());
        root.add(Box.createVerticalStrut(12));
        root.add(createAlarmsListCard());

        add(root, BorderLayout.CENTER);
        refreshAlarmList();
        updateClockDisplay(LocalDateTime.now());
    }

    private JPanel createHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_MAIN);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel title = new JLabel("Alarm Clock");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(BG_MAIN);

        formatToggleButton = createStyledButton("24H", BG_CARD, TEXT_PRIMARY);
        formatToggleButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(6, 12, 6, 12)
        ));
        formatToggleButton.addActionListener(e -> {
            use24Hour = !use24Hour;
            formatToggleButton.setText(use24Hour ? "24H" : "12H");
            updateClockDisplay(LocalDateTime.now());
            refreshAlarmList();
        });

        JButton testSoundButton = createStyledButton("Test Sound", BG_CARD, ACCENT_BLUE);
        testSoundButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(6, 12, 6, 12)
        ));
        testSoundButton.addActionListener(e -> soundPlayer.playTestChime());

        actions.add(formatToggleButton);
        actions.add(testSoundButton);
        header.add(actions, BorderLayout.EAST);

        return header;
    }

    private JPanel createClockCard() {
        JPanel card = createCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(20, 20, 18, 20)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 175));

        clockLabel = new JLabel("00:00:00", SwingConstants.CENTER);
        clockLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        clockLabel.setFont(new Font("Monospaced", Font.BOLD, 48));
        clockLabel.setForeground(TEXT_PRIMARY);

        dateLabel = new JLabel("", SwingConstants.CENTER);
        dateLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        dateLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        dateLabel.setForeground(TEXT_SECONDARY);

        nextAlarmLabel = new JLabel("No active alarms", SwingConstants.CENTER);
        nextAlarmLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        nextAlarmLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        nextAlarmLabel.setForeground(ACCENT_BLUE);

        card.add(clockLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(dateLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(nextAlarmLabel);

        return card;
    }

    private JPanel createRingingBanner() {
        JPanel banner = new JPanel(new BorderLayout(12, 8));
        banner.setBackground(ALERT_BG_1);
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT_RED, 2),
                new EmptyBorder(14, 16, 14, 16)
        ));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));

        ringingTitleLabel = new JLabel("ALARM RINGING!");
        ringingTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        ringingTitleLabel.setForeground(Color.WHITE);

        ringingSubtitleLabel = new JLabel("Wake up");
        ringingSubtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        ringingSubtitleLabel.setForeground(new Color(254, 226, 226));

        textPanel.add(ringingTitleLabel);
        textPanel.add(Box.createVerticalStrut(4));
        textPanel.add(ringingSubtitleLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.setOpaque(false);

        JButton snoozeBtn = createStyledButton("Snooze " + DEFAULT_SNOOZE_MINUTES + "m", ACCENT_AMBER, Color.BLACK);
        snoozeBtn.addActionListener(e -> snoozeCurrentAlarm());

        JButton dismissBtn = createStyledButton("Dismiss", Color.WHITE, ALERT_BG_1);
        dismissBtn.addActionListener(e -> dismissCurrentAlarm());

        buttonPanel.add(snoozeBtn);
        buttonPanel.add(dismissBtn);

        banner.add(textPanel, BorderLayout.CENTER);
        banner.add(buttonPanel, BorderLayout.EAST);

        return banner;
    }

    private JPanel createAddAlarmCard() {
        JPanel card = createCardPanel();
        card.setLayout(new GridBagLayout());
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 155));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel sectionTitle = new JLabel("Set New Alarm");
        sectionTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        sectionTitle.setForeground(TEXT_PRIMARY);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 4;
        card.add(sectionTitle, gbc);

        LocalTime defaultTime = LocalTime.now().plusMinutes(1);
        hourSpinner = createTimeSpinner(defaultTime.getHour(), 0, 23);
        minuteSpinner = createTimeSpinner(defaultTime.getMinute(), 0, 59);

        JPanel timePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        timePanel.setOpaque(false);
        timePanel.add(hourSpinner);
        JLabel colon = new JLabel(":");
        colon.setFont(new Font("Monospaced", Font.BOLD, 20));
        colon.setForeground(TEXT_PRIMARY);
        timePanel.add(colon);
        timePanel.add(minuteSpinner);

        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        card.add(timePanel, gbc);

        labelField = new JTextField();
        labelField.setBackground(BG_INPUT);
        labelField.setForeground(TEXT_PRIMARY);
        labelField.setCaretColor(TEXT_PRIMARY);
        labelField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        labelField.setToolTipText("Optional alarm label (e.g., Morning Standup)");
        labelField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(7, 10, 7, 10)
        ));
        labelField.putClientProperty("JTextField.placeholderText", "Alarm label (optional)");

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        card.add(labelField, gbc);

        JButton addButton = createStyledButton("+ Add Alarm", ACCENT_BLUE, BG_MAIN);
        addButton.addActionListener(e -> handleAddAlarm());
        gbc.gridx = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        card.add(addButton, gbc);

        repeatCheckBox = new JCheckBox("Repeat daily", true);
        repeatCheckBox.setOpaque(false);
        repeatCheckBox.setForeground(TEXT_SECONDARY);
        repeatCheckBox.setFont(new Font("SansSerif", Font.PLAIN, 13));
        repeatCheckBox.setFocusPainted(false);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        card.add(repeatCheckBox, gbc);

        JLabel hint = new JLabel("24-hour input (00:00 - 23:59)");
        hint.setForeground(TEXT_SECONDARY);
        hint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        gbc.gridx = 2;
        gbc.gridwidth = 2;
        card.add(hint, gbc);

        return card;
    }

    private JPanel createAlarmsListCard() {
        JPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JLabel title = new JLabel("Scheduled Alarms");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setForeground(TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        alarmListContainer = new JPanel();
        alarmListContainer.setBackground(BG_CARD);
        alarmListContainer.setLayout(new BoxLayout(alarmListContainer, BoxLayout.Y_AXIS));

        JScrollPane scrollPane = new JScrollPane(alarmListContainer);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_CARD);
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);

        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(14, 16, 14, 16)
        ));
        return panel;
    }

    private JSpinner createTimeSpinner(int initial, int min, int max) {
        SpinnerNumberModel model = new SpinnerNumberModel(initial, min, max, 1);
        JSpinner spinner = new JSpinner(model);
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, "00");
        spinner.setEditor(editor);
        spinner.setPreferredSize(new Dimension(64, 36));
        spinner.setFont(new Font("Monospaced", Font.BOLD, 18));

        JComponent comp = spinner.getEditor();
        if (comp instanceof JSpinner.DefaultEditor defaultEditor) {
            JFormattedTextField tf = defaultEditor.getTextField();
            tf.setBackground(BG_INPUT);
            tf.setForeground(TEXT_PRIMARY);
            tf.setCaretColor(TEXT_PRIMARY);
            tf.setHorizontalAlignment(SwingConstants.CENTER);
            tf.setBorder(new EmptyBorder(4, 6, 4, 6));
        }
        spinner.setBorder(BorderFactory.createLineBorder(BORDER_SUBTLE));
        return spinner;
    }

    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text);
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(8, 14, 8, 14));
        return button;
    }

    private void handleAddAlarm() {
        int hour = (Integer) hourSpinner.getValue();
        int minute = (Integer) minuteSpinner.getValue();
        String label = labelField.getText();
        boolean repeatDaily = repeatCheckBox.isSelected();

        alarmManager.addAlarm(LocalTime.of(hour, minute), label, repeatDaily);
        labelField.setText("");
        refreshAlarmList();
        updateClockDisplay(LocalDateTime.now());
    }

    private void snoozeCurrentAlarm() {
        alarmManager.snoozeActiveAlarm(LocalDateTime.now(), DEFAULT_SNOOZE_MINUTES);
        syncRingingState();
        refreshAlarmList();
        updateClockDisplay(LocalDateTime.now());
    }

    private void dismissCurrentAlarm() {
        alarmManager.dismissActiveAlarm();
        syncRingingState();
        refreshAlarmList();
        updateClockDisplay(LocalDateTime.now());
    }

    private void startClockLoop() {
        tickTimer = new Timer(500, e -> onTick());
        tickTimer.setInitialDelay(0);
        tickTimer.start();
    }

    private void onTick() {
        LocalDateTime now = LocalDateTime.now();
        List<Alarm> triggered = alarmManager.evaluateAlarms(now);
        if (!triggered.isEmpty()) {
            refreshAlarmList();
            toFront();
        }
        syncRingingState();
        updateClockDisplay(now);
    }

    private void syncRingingState() {
        if (alarmManager.isRinging()) {
            Alarm active = alarmManager.getActiveRingingAlarm().orElse(null);
            if (active != null) {
                ringingTitleLabel.setText("ALARM RINGING - " + active.getFormattedTime(use24Hour));
                ringingSubtitleLabel.setText(active.getLabel());
            }
            pulseState = !pulseState;
            ringingBanner.setBackground(pulseState ? ALERT_BG_1 : ALERT_BG_2);
            ringingBanner.setVisible(true);
            if (!soundPlayer.isPlaying()) {
                soundPlayer.startRinging();
            }
        } else {
            ringingBanner.setVisible(false);
            if (soundPlayer.isPlaying()) {
                soundPlayer.stopRinging();
            }
        }
    }

    private void updateClockDisplay(LocalDateTime now) {
        clockLabel.setText(now.format(use24Hour ? CLOCK_24H : CLOCK_12H));
        dateLabel.setText(now.format(DATE_FORMAT));
        nextAlarmLabel.setText(alarmManager.getNextAlarmSummary(now));
    }

    private void refreshAlarmList() {
        alarmListContainer.removeAll();
        List<Alarm> alarms = alarmManager.getAlarms();

        if (alarms.isEmpty()) {
            JLabel emptyLabel = new JLabel("No alarms set yet. Use the form above to add one.");
            emptyLabel.setForeground(TEXT_SECONDARY);
            emptyLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
            emptyLabel.setBorder(new EmptyBorder(24, 8, 24, 8));
            emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            alarmListContainer.add(emptyLabel);
        } else {
            for (Alarm alarm : alarms) {
                alarmListContainer.add(createAlarmRow(alarm));
                alarmListContainer.add(Box.createVerticalStrut(8));
            }
        }

        alarmListContainer.revalidate();
        alarmListContainer.repaint();
    }

    private JPanel createAlarmRow(Alarm alarm) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(BG_MAIN);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(10, 14, 10, 14)
        ));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel timeLabel = new JLabel(alarm.getFormattedTime(use24Hour));
        timeLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
        timeLabel.setForeground(alarm.isEnabled() || alarm.isSnoozed() ? TEXT_PRIMARY : TEXT_SECONDARY);

        StringBuilder meta = new StringBuilder(alarm.getLabel());
        meta.append("  •  ").append(alarm.isRepeatDaily() ? "Daily" : "Once");
        if (alarm.isSnoozed()) {
            meta.append("  •  Snoozed until ").append(alarm.getFormattedSnoozeTime(use24Hour));
        }

        JLabel metaLabel = new JLabel(meta.toString());
        metaLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        metaLabel.setForeground(alarm.isSnoozed() ? ACCENT_AMBER : TEXT_SECONDARY);

        left.add(timeLabel);
        left.add(Box.createVerticalStrut(2));
        left.add(metaLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);

        JButton toggleButton = createStyledButton(
                alarm.isEnabled() ? "ON" : "OFF",
                alarm.isEnabled() ? ACCENT_GREEN : BG_INPUT,
                alarm.isEnabled() ? BG_MAIN : TEXT_SECONDARY
        );
        toggleButton.setPreferredSize(new Dimension(62, 32));
        toggleButton.addActionListener(e -> {
            alarmManager.toggleAlarm(alarm.getId());
            refreshAlarmList();
            updateClockDisplay(LocalDateTime.now());
        });

        JButton deleteButton = createStyledButton("Delete", BG_INPUT, ACCENT_RED);
        deleteButton.setPreferredSize(new Dimension(76, 32));
        deleteButton.addActionListener(e -> {
            alarmManager.removeAlarm(alarm.getId());
            syncRingingState();
            refreshAlarmList();
            updateClockDisplay(LocalDateTime.now());
        });

        right.add(toggleButton);
        right.add(deleteButton);

        row.add(left, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private void shutdown() {
        if (tickTimer != null) {
            tickTimer.stop();
        }
        soundPlayer.stopRinging();
    }
}
