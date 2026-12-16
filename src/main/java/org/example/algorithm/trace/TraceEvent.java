package org.example.algorithm.trace;

/** Evento didático, com índices negativos quando não há vértice associado. */
public record TraceEvent(Type type, int from, int to, long value, long falls,
                         long evaluated, long expanded, int queue, int mask) {
    public TraceEvent(Type type, int from, int to, long value, long falls,
                      long evaluated, long expanded, int queue) {
        this(type, from, to, value, falls, evaluated, expanded, queue, -1);
    }

    public enum Type { VISIT_NODE, RELAX_EDGE, CLOSE_NODE, TRY_ROUTE, NEW_BEST, PRUNE, STATE_POP, DONE }
}
