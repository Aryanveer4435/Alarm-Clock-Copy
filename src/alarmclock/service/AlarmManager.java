package com.alarmclock.service;

import com.alarmclock.model.Alarm;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Manages the collection of alarms, active ringing state, snoozing, and countdowns.
 */
public class AlarmManager {

    private final List<Alarm> alarms = new ArrayList<>();
    private final List<Alarm> ringingQueue = new ArrayList<>();

    public Alarm addAlarm(LocalTime time, String label, boolean repeatDaily) {
        Alarm alarm = new Alarm(time, label, repeatDaily);
        alarms.add(alarm);
        alarms.sort(Comparator.comparing(Alarm::getTime));
        return alarm;
    }

    public boolean removeAlarm(String id) {
        ringingQueue.removeIf(alarm -> alarm.getId().equals(id));
        return alarms.removeIf(alarm -> alarm.getId().equals(id));
    }

    public Optional<Alarm> toggleAlarm(String id) {
        for (Alarm alarm : alarms) {
            if (alarm.getId().equals(id)) {
                alarm.setEnabled(!alarm.isEnabled());
                return Optional.of(alarm);
            }
        }
        return Optional.empty();
    }

    public List<Alarm> getAlarms() {
        return Collections.unmodifiableList(new ArrayList<>(alarms));
    }

    /**
     * Evaluates all alarms against the current timestamp and queues any newly triggered alarms.
     *
     * @return list of alarms that newly triggered during this tick
     */
    public List<Alarm> evaluateAlarms(LocalDateTime now) {
        List<Alarm> newlyTriggered = new ArrayList<>();
        for (Alarm alarm : alarms) {
            if (alarm.shouldTrigger(now)) {
                if (!ringingQueue.contains(alarm)) {
                    ringingQueue.add(alarm);
                }
                newlyTriggered.add(alarm);
            }
        }
        return newlyTriggered;
    }

    public boolean isRinging() {
        return !ringingQueue.isEmpty();
    }

    public Optional<Alarm> getActiveRingingAlarm() {
        return ringingQueue.isEmpty() ? Optional.empty() : Optional.of(ringingQueue.get(0));
    }

    /**
     * Dismisses the currently active ringing alarm (or all queued ringing alarms).
     */
    public void dismissActiveAlarm() {
        if (!ringingQueue.isEmpty()) {
            Alarm dismissed = ringingQueue.remove(0);
            dismissed.clearSnooze();
        }
    }

    /**
     * Snoozes the currently active ringing alarm for the given number of minutes.
     */
    public void snoozeActiveAlarm(LocalDateTime now, int minutes) {
        if (!ringingQueue.isEmpty()) {
            Alarm snoozed = ringingQueue.remove(0);
            snoozed.snooze(now, minutes);
        }
    }

    /**
     * Returns a human-readable summary of when the next alarm will ring.
     */
    public String getNextAlarmSummary(LocalDateTime now) {
        LocalDateTime earliest = null;
        Alarm earliestAlarm = null;

        for (Alarm alarm : alarms) {
            LocalDateTime next = alarm.getNextTriggerTime(now);
            if (next != null && (earliest == null || next.isBefore(earliest))) {
                earliest = next;
                earliestAlarm = alarm;
            }
        }

        if (earliest == null || earliestAlarm == null) {
            return "No active alarms";
        }

        Duration remaining = Duration.between(now, earliest);
        long totalSeconds = Math.max(0, remaining.getSeconds());
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        String countdown;
        if (hours > 0) {
            countdown = String.format("%dh %dm", hours, minutes);
        } else if (minutes > 0) {
            countdown = String.format("%dm %ds", minutes, seconds);
        } else {
            countdown = String.format("%ds", seconds);
        }

        return String.format("Next alarm: \"%s\" in %s", earliestAlarm.getLabel(), countdown);
    }
}
