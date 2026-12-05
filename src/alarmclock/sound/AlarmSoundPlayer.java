package com.alarmclock.sound;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.awt.Toolkit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Synthesizes an audible chime/alarm pattern using javax.sound.sampled
 * with no external audio file dependencies.
 */
public class AlarmSoundPlayer {

    private static final float SAMPLE_RATE = 44100f;
    private static final double TWO_PI = 2.0 * Math.PI;

    private final AtomicBoolean playing = new AtomicBoolean(false);
    private Thread playbackThread;

    /**
     * Starts playing a repeating alarm chime in a background daemon thread.
     */
    public synchronized void startRinging() {
        if (playing.get()) {
            return;
        }
        playing.set(true);
        playbackThread = new Thread(this::ringLoop, "alarm-sound-thread");
        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    /**
     * Stops the active alarm sound immediately.
     */
    public synchronized void stopRinging() {
        playing.set(false);
        if (playbackThread != null) {
            playbackThread.interrupt();
            playbackThread = null;
        }
    }

    /**
     * Plays a brief single chime to test the audio output.
     */
    public void playTestChime() {
        Thread testThread = new Thread(() -> {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format);
                line.start();
                playTone(line, 880.0, 140, 0.45, false);
                playSilence(line, 60, false);
                playTone(line, 1174.66, 200, 0.45, false);
                line.drain();
            } catch (LineUnavailableException e) {
                Toolkit.getDefaultToolkit().beep();
            }
        }, "alarm-test-chime");
        testThread.setDaemon(true);
        testThread.start();
    }

    public boolean isPlaying() {
        return playing.get();
    }

    private void ringLoop() {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();

            while (playing.get() && !Thread.currentThread().isInterrupted()) {
                // Classic 4-pulse digital alarm pattern with a pause
                for (int i = 0; i < 4 && playing.get(); i++) {
                    double freq = (i % 2 == 0) ? 880.0 : 1046.50;
                    playTone(line, freq, 140, 0.50, true);
                    if (!playing.get()) {
                        break;
                    }
                    playSilence(line, 90, true);
                }
                if (!playing.get()) {
                    break;
                }
                playSilence(line, 550, true);
            }

            line.flush();
        } catch (LineUnavailableException e) {
            fallbackBeepLoop();
        }
    }

    private void fallbackBeepLoop() {
        while (playing.get() && !Thread.currentThread().isInterrupted()) {
            Toolkit.getDefaultToolkit().beep();
            try {
                Thread.sleep(700);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void playTone(SourceDataLine line, double frequencyHz, int durationMs, double volume, boolean checkPlaying) {
        int totalSamples = (int) ((durationMs / 1000.0) * SAMPLE_RATE);
        byte[] buffer = new byte[totalSamples * 2];
        int fadeSamples = Math.min(totalSamples / 6, (int) (0.015 * SAMPLE_RATE));

        for (int i = 0; i < totalSamples; i++) {
            double envelope = 1.0;
            if (i < fadeSamples) {
                envelope = (double) i / fadeSamples;
            } else if (i > totalSamples - fadeSamples) {
                envelope = (double) (totalSamples - i) / fadeSamples;
            }

            double angle = TWO_PI * frequencyHz * i / SAMPLE_RATE;
            // Blend fundamental with soft second harmonic for a warmer chime
            double wave = 0.8 * Math.sin(angle) + 0.2 * Math.sin(2.0 * angle);
            short sample = (short) (wave * envelope * volume * Short.MAX_VALUE);

            buffer[2 * i] = (byte) (sample & 0xFF);
            buffer[2 * i + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        writeChunked(line, buffer, checkPlaying);
    }

    private void playSilence(SourceDataLine line, int durationMs, boolean checkPlaying) {
        int totalSamples = (int) ((durationMs / 1000.0) * SAMPLE_RATE);
        byte[] silence = new byte[totalSamples * 2];
        writeChunked(line, silence, checkPlaying);
    }

    private void writeChunked(SourceDataLine line, byte[] data, boolean checkPlaying) {
        int chunkSize = 1024;
        int offset = 0;
        while (offset < data.length && (!checkPlaying || playing.get()) && !Thread.currentThread().isInterrupted()) {
            int toWrite = Math.min(chunkSize, data.length - offset);
            line.write(data, offset, toWrite);
            offset += toWrite;
        }
    }
}
