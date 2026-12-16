package org.example.algorithm;

import org.example.algorithm.trace.TraceEvent;
import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

import java.util.List;
import java.util.Objects;

import static org.example.algorithm.SolverResult.Status;

/** Estado privado de uma execução, incluindo o melhor tour entregue até o momento. */
final class Search {
    final Graph graph;
    final int n;
    final int origin;
    final SolverOptions options;
    final CancellationToken token;
    final TraceSink trace;
    final long start = System.nanoTime();
    TourDistances distances;
    List<Integer> best = List.of();
    long bestCost = Graph.INF;
    long evaluated;
    long recursion;
    long falls;
    long expanded;
    int peakQueue;
    long bytes;
    String note = "";

    Search(Graph graph, int origin, SolverOptions options, CancellationToken token, TraceSink trace) {
        this.graph = graph;
        this.n = graph.size();
        this.origin = Objects.checkIndex(origin, n);
        this.options = options;
        this.token = token;
        this.trace = trace;
    }

    SolverResult run(java.util.function.Supplier<Status> solve) {
        Status status;
        String message;
        try {
            token.check();
            distances = new TourDistances(graph, options.mode(), token, trace);
            int lowDegree = options.mode() == TourMode.STRICT ? graph.lowDegreeVertex() : -1;
            if (n == 1) {
                improve(List.of(origin, origin), 0);
                status = Status.OPTIMAL;
                message = "A missão inteira cabe na toca!";
            } else if (lowDegree >= 0) {
                status = Status.NO_TOUR;
                message = "O ponto " + graph.vertex(lowDegree).name() + " tem grau menor que dois. Cadê a outra estrada?";
            } else {
                status = solve.get();
                message = switch (status) {
                    case OPTIMAL -> "Missão cumprida! Menor custo comprovado.";
                    case HEURISTIC -> "Rota heurística encontrada.";
                    case NO_TOUR -> "O mapa não permite um ciclo neste modo.";
                    case MEMORY_LIMIT -> "O espaço de estados excede o limite da busca exata.";
                    case STUCK -> "Ops! Fiquei sem estrada para avançar ou voltar à toca.";
                    default -> throw new IllegalStateException(status.toString());
                };
            }
        } catch (CancellationToken.InterruptedSearch interrupted) {
            status = interrupted.reason() == CancellationToken.Stop.TIMEOUT ? Status.TIMEOUT : Status.CANCELLED;
            message = (status == Status.TIMEOUT ? "Tempo esgotado." : "Execução cancelada.")
                    + (best.isEmpty() ? " Nenhum ciclo encontrado." : " Melhor rota encontrada até agora, sem prova de ótimo.");
        } catch (OutOfMemoryError error) {
            status = Status.MEMORY_LIMIT;
            message = "O Coiote ficou sem memória para o plano.";
        }
        if (!note.isEmpty()) message += " " + note;
        if (options.mode() == TourMode.METRIC && distances != null) bytes += 12L * n * n;
        var route = best.isEmpty() ? best : distances.expand(best);
        long elapsed = System.nanoTime() - start;
        emit(TraceEvent.Type.DONE, -1, origin, bestCost, 0);
        return new SolverResult(status, bestCost, best, route, elapsed, evaluated, recursion,
                falls, expanded, peakQueue, bytes, message);
    }

    void improve(List<Integer> tour, long cost) {
        if (cost >= bestCost) return;
        best = List.copyOf(tour);
        bestCost = cost;
        emit(TraceEvent.Type.NEW_BEST, tour.get(tour.size() - 2), origin, cost, 0);
    }

    void emit(TraceEvent.Type type, int from, int to, long value, int queue) {
        emit(type, from, to, value, queue, -1);
    }

    void emit(TraceEvent.Type type, int from, int to, long value, int queue, int mask) {
        if (trace != TraceSink.NONE && trace.ready(type)) {
            trace.accept(new TraceEvent(type, from, to, value, falls, evaluated, expanded, queue, mask));
        }
    }
}
