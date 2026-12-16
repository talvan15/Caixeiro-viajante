package org.example.algorithm;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

/** Sinal de interrupção que pode ser compartilhado entre a interface e o solver. */
public final class CancellationToken {
    public enum Stop { CANCELLED, TIMEOUT }

    private final AtomicBoolean cancelled = new AtomicBoolean();
    private final long start = System.nanoTime();
    private final long budget;

    public CancellationToken(Duration timeout) {
        budget = timeout.toNanos();
        if (budget < 0) throw new IllegalArgumentException("Timeout negativo.");
    }

    public void cancel() { cancelled.set(true); }

    public void check() {
        if (cancelled.get() || Thread.currentThread().isInterrupted()) {
            throw new InterruptedSearch(Stop.CANCELLED);
        }
        if (System.nanoTime() - start >= budget) throw new InterruptedSearch(Stop.TIMEOUT);
    }

    /** Interrupção cooperativa sem a criação de stack trace. */
    public static final class InterruptedSearch extends RuntimeException {
        private final Stop reason;

        private InterruptedSearch(Stop reason) {
            super(null, null, false, false);
            this.reason = reason;
        }

        public Stop reason() { return reason; }
    }
}
