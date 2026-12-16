package org.example.algorithm.trace;

import java.util.function.Consumer;

/** Amostra eventos no produtor, preservando a conclusão e permitindo uma sequência inicial. */
public final class SampledTrace implements TraceSink {
    private final Consumer<TraceEvent> target;
    private int initial;
    private long last = System.nanoTime() - 17_000_000;

    public SampledTrace(int initial, Consumer<TraceEvent> target) {
        this.initial = initial;
        this.target = target;
    }

    @Override public boolean ready(TraceEvent.Type type) {
        return type == TraceEvent.Type.DONE || initial > 0 || System.nanoTime() - last >= 17_000_000;
    }

    @Override public void accept(TraceEvent event) {
        if (initial > 0) initial--;
        last = System.nanoTime();
        target.accept(event);
    }
}
