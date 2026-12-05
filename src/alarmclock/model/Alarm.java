package com.alarmclock.model;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a configurable alarm with optional daily repeat and snooze support.
 */
public class Alarm {

    private static final DateTimeFormatter TIME_24H = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm a");

    private final String id;
    private LocalTime time;
    private String label;
    private boolean enabled;
    private boolean repeatDaily;
    private LocalDateTime snoozeUntil;
    private LocalDateTime lastTriggeredMinute;

    public Alarm(LocalTime time, String label, boolean repeatDaily) {
        this.id = UUID.randomUUID().toString();
        this.time = Objects.requireNonNull(time, "time must not be null").truncatedTo(ChronoUnit.MINUTES);
        this.label = (label == null || label.isBlank()) ? "Alarm" : label.trim();
        this.enabled = true;
        this.repeatDaily = repeatDaily;
    }

    public String getId() {
        return id;
    }

    public LocalTime getTime() {
        return time;
    }

    public void setTime(LocalTime time) {
        this.time = Objects.requireNonNull(time, "time must not be null").truncatedTo(ChronoUnit.MINUTES);
        this.lastTriggeredMinute = null;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = (label == null || label.isBlank()) ? "Alarm" : label.trim();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            this.snoozeUntil = null;
        }
    }

    public boolean isRepeatDaily() {
        return repeatDaily;
    }

    public void setRepeatDaily(boolean repeatDaily) {
        this.repeatDaily = repeatDaily;
    }

    public LocalDateTime getSnoozeUntil() {
        return snoozeUntil;
    }

    public boolean isSnoozed() {
        return snoozeUntil != null;
    }

    /**
     * Checks whether this alarm should trigger at the given timestamp.
     * Ensures an alarm triggers at most once per minute for its scheduled time,
     * and handles snooze expiration independently.
     */
    public boolean shouldTrigger(LocalDateTime now) {
        LocalDateTime currentMinute = now.truncatedTo(ChronoUnit.MINUTES);

        if (snoozeUntil != null && !now.isBefore(snoozeUntil)) {
            snoozeUntil = null;
            lastTriggeredMinute = currentMinute;
            return true;
        }

        if (!enabled) {
            return false;
        }

        if (currentMinute.toLocalTime().equals(time)
                && !currentMinute.equals(lastTriggeredMinute)) {
            lastTriggeredMinute = currentMinute;
            if (!repeatDaily) {
                enabled = false;
            }
            return true;
        }

        return false;
    }

    /**
     * Schedules a snooze trigger after the specified number of minutes.
     */
    public void snooze(LocalDateTime now, int minutes) {
        if (minutes <= 0) {
            throw new IllegalArgumentException("Snooze duration must be positive");
        }
        this.snoozeUntil = now.plusMinutes(minutes).truncatedTo(ChronoUnit.SECONDS);
    }

    public void clearSnooze() {
        this.snoozeUntil = null;
    }

    /**
     * Computes the next date-time this alarm will fire, or null if inactive and not snoozed.
     */
    public LocalDateTime getNextTriggerTime(LocalDateTime now) {
        if (snoozeUntil != null) {
            return snoozeUntil;
        }
        if (!enabled) {
            return null;
        }
        LocalDateTime candidate = now.toLocalDate().atTime(time);
        if (!candidate.isAfter(now)) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    public String getFormattedTime(boolean use24Hour) {
        return time.format(use24Hour ? TIME_24H : TIME_12H);
    }

    public String getFormattedSnoozeTime(boolean use24Hour) {
        if (snoozeUntil == null) {
            return "";
        }
        return snoozeUntil.toLocalTime().format(use24Hour ? TIME_24H : TIME_12H);
    }
}
