package smartstudyplanner.util;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.swing.SwingUtilities;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class MeowSound {
    private static final int SAMPLE_RATE = 22050;
    private static final double DURATION_SECONDS = 1.0;
    private static final int CHUNK_BYTES = SAMPLE_RATE / 10 * 2;

    private MeowSound() {
    }

    public static void play(Runnable onUnavailable) {
        Thread player = new Thread(() -> {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            SourceDataLine line = null;
            try {
                line = AudioSystem.getSourceDataLine(format);
                line.open(format);
                line.start();
                byte[] audio = createMeow();
                line.write(audio, 0, audio.length);
                line.drain();
            } catch (LineUnavailableException | IllegalArgumentException e) {
                SwingUtilities.invokeLater(onUnavailable);
            } finally {
                if (line != null) {
                    line.close();
                }
            }
        }, "focus-session-meow");
        player.setDaemon(true);
        player.start();
    }

    public static Playback startLoop(Runnable onUnavailable) {
        Playback playback = new Playback();
        Thread player = new Thread(() -> playLoop(playback, onUnavailable), "focus-session-meow-loop");
        player.setDaemon(true);
        player.start();
        return playback;
    }

    private static void playLoop(Playback playback, Runnable onUnavailable) {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        SourceDataLine line = null;
        try {
            line = AudioSystem.getSourceDataLine(format);
            line.open(format, CHUNK_BYTES * 4);
            line.start();
            playback.line = line;
            byte[] audio = createMeow();
            byte[] silence = new byte[CHUNK_BYTES];

            while (playback.isRunning()) {
                if (!playback.isEnabled()) {
                    line.write(silence, 0, silence.length);
                    continue;
                }
                for (int offset = 0; offset < audio.length && playback.isRunning() && playback.isEnabled();
                     offset += CHUNK_BYTES) {
                    int length = Math.min(CHUNK_BYTES, audio.length - offset);
                    line.write(audio, offset, length);
                }
                if (playback.isRunning() && playback.isEnabled()) {
                    line.write(silence, 0, silence.length);
                }
            }
        } catch (LineUnavailableException | IllegalArgumentException e) {
            if (playback.isRunning()) {
                SwingUtilities.invokeLater(onUnavailable);
            }
        } finally {
            playback.line = null;
            if (line != null) {
                line.close();
            }
            playback.finish();
        }
    }

    public static final class Playback {
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final AtomicBoolean enabled = new AtomicBoolean(true);
        private final AtomicBoolean finished = new AtomicBoolean();
        private final AtomicReference<Runnable> afterStop = new AtomicReference<>();
        private volatile SourceDataLine line;

        private Playback() {
        }

        public void pause() {
            enabled.set(false);
            flushLine();
        }

        public void resume() {
            if (running.get()) {
                enabled.set(true);
            }
        }

        public void stop() {
            stop(null);
        }

        public void stop(Runnable callback) {
            if (callback != null) {
                afterStop.set(callback);
            }
            running.set(false);
            flushLine();
            if (finished.get()) {
                runAfterStop();
            }
        }

        private boolean isRunning() {
            return running.get();
        }

        private boolean isEnabled() {
            return enabled.get();
        }

        private void flushLine() {
            SourceDataLine activeLine = line;
            if (activeLine != null) {
                activeLine.flush();
            }
        }

        private void finish() {
            finished.set(true);
            runAfterStop();
        }

        private void runAfterStop() {
            Runnable callback = afterStop.getAndSet(null);
            if (callback != null) {
                SwingUtilities.invokeLater(callback);
            }
        }
    }

    private static byte[] createMeow() {
        int sampleCount = (int) (SAMPLE_RATE * DURATION_SECONDS);
        byte[] audio = new byte[sampleCount * 2];
        double[] waveform = new double[sampleCount];
        double phase = 0.0;
        double peak = 0.0;

        for (int i = 0; i < sampleCount; i++) {
            double time = i / (double) SAMPLE_RATE;
            double progress = time / DURATION_SECONDS;
            double pitch = progress < 0.27
                    ? 520.0 + 520.0 * progress / 0.27
                    : 1040.0 - 540.0 * (progress - 0.27) / 0.73;
            double vibrato = 7.0 * Math.sin(2.0 * Math.PI * 5.2 * time);
            phase += 2.0 * Math.PI * (pitch + vibrato) / SAMPLE_RATE;

            double attack = Math.min(1.0, time / 0.04);
            double release = Math.min(1.0, (DURATION_SECONDS - time) / 0.20);
            double envelope = attack * release;
            double voice = Math.sin(phase)
                    + 0.52 * Math.sin(2.0 * phase)
                    + 0.28 * Math.sin(3.0 * phase)
                    + 0.14 * Math.sin(4.0 * phase);
            waveform[i] = voice * envelope;
            peak = Math.max(peak, Math.abs(waveform[i]));
        }

        for (int i = 0; i < sampleCount; i++) {
            short sample = (short) (waveform[i] / peak * 0.92 * Short.MAX_VALUE);
            audio[i * 2] = (byte) sample;
            audio[i * 2 + 1] = (byte) (sample >> 8);
        }
        return audio;
    }
}
