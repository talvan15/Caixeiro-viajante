package org.example.algorithm.trace;

/** Destino de eventos. A interface usa amostragem; testes podem receber todos. */
@FunctionalInterface
public interface TraceSink {
    TraceSink NONE = event -> {};

    void accept(TraceEvent event);

    default boolean ready(TraceEvent.Type type) { return true; }
}
