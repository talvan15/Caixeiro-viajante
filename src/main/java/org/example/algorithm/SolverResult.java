package org.example.algorithm;

import java.util.List;

/** Tour lógico, rota física e métricas finais da execução. */
public record SolverResult(Status status, long cost, List<Integer> tour, List<Integer> route,
                           long elapsedNanos, long evaluated, long recursion, long falls,
                           long expanded, int peakQueue, long approximateBytes, String message) {
    /** Tipo de conclusão e validade da prova. */
    public enum Status { OPTIMAL, HEURISTIC, NO_TOUR, STUCK, TIMEOUT, CANCELLED, MEMORY_LIMIT }

    public SolverResult {
        tour = List.copyOf(tour);
        route = List.copyOf(route);
    }

    public boolean hasTour() { return !tour.isEmpty(); }
}
