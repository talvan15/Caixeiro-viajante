package org.example.util;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.Executors;

/** Sintetiza efeitos curtos sem arquivos e sem executar áudio na thread gráfica. */
public final class DesertSounds implements AutoCloseable {
    public enum Effect { BEEP, FALL, VICTORY }

    private final java.util.concurrent.ExecutorService queue = Executors.newSingleThreadExecutor(runnable -> {
        var thread = new Thread(runnable, "sons-do-deserto");
        thread.setDaemon(true);
        return thread;
    });
    private long nextSound;
    private boolean enabled;

    public void enabled(boolean enabled) { this.enabled = enabled; }

    public void play(Effect effect) {
        long now = System.nanoTime();
        if (!enabled || now < nextSound) return;
        nextSound = now + 350_000_000;
        queue.execute(() -> render(effect));
    }

    private void render(Effect effect) {
        var format = new AudioFormat(22050, 8, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();
            switch (effect) {
                case BEEP -> {
                    tone(line, 810, 810, 90);
                    tone(line, 0, 0, 55);
                    tone(line, 990, 990, 100);
                }
                case FALL -> tone(line, 480, 95, 240);
                case VICTORY -> {
                    tone(line, 523, 523, 85);
                    tone(line, 659, 659, 85);
                    tone(line, 784, 784, 135);
                }
            }
            line.drain();
        } catch (javax.sound.sampled.LineUnavailableException | IllegalArgumentException ignored) {
            // A apresentação continua em máquinas sem saída de áudio.
        }
    }

    private void tone(SourceDataLine line, double from, double to, int ms) {
        byte[] pcm = new byte[ms * 22050 / 1000];
        double phase = 0;
        for (int i = 0; i < pcm.length; i++) {
            phase += 2 * Math.PI * (from + (to - from) * i / pcm.length) / 22050;
            double envelope = Math.min(1, Math.min(i, pcm.length - 1 - i) / 150.0);
            pcm[i] = (byte) (Math.sin(phase) * 40 * envelope);
        }
        line.write(pcm, 0, pcm.length);
    }

    @Override public void close() { queue.shutdownNow(); }
}
