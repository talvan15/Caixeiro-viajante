package org.example.algorithm;

import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

import java.util.ArrayList;
import java.util.List;

import static org.example.algorithm.SolverResult.Status;
import static org.example.algorithm.trace.TraceEvent.Type.VISIT_NODE;

/** Usa vizinho mais próximo para construir um tour a partir das distâncias disponíveis. */
public final class DijkstraSolver implements TspSolver {
    @Override public SolverResult solve(Graph graph, int origin, SolverOptions options,
                                       CancellationToken token, TraceSink trace) {
        var search = new Search(graph, origin, options, token, trace);
        search.bytes = 16L * graph.size();
        return search.run(() -> nearest(search) ? Status.HEURISTIC : Status.STUCK);
    }

    static boolean nearest(Search search) {
        return nearest(search, true);
    }

    static boolean nearest(Search search, boolean animate) {
        var path = new ArrayList<>(List.of(search.origin));
        var visited = new boolean[search.n];
        visited[search.origin] = true;
        int from = search.origin;
        long cost = 0;
        for (int step = 1; step < search.n; step++) {
            search.token.check();
            int choice = -1;
            long minimum = Graph.INF;
            for (int to = 0; to < search.n; to++) {
                long distance = search.distances.cost(from, to);
                if (!visited[to] && distance < minimum) {
                    minimum = distance;
                    choice = to;
                }
            }
            if (choice < 0) {
                if (animate) search.note = "Do ponto " + search.graph.vertex(from).name()
                        + ", não consigo alcançar nenhum ponto ainda não visitado.";
                return false;
            }
            visited[choice] = true;
            path.add(choice);
            cost += minimum;
            if (animate) search.emit(VISIT_NODE, from, choice, cost, 0);
            from = choice;
        }
        long back = search.distances.cost(from, search.origin);
        if (back == Graph.INF) {
            if (animate) search.note = "O último ponto foi " + search.graph.vertex(from).name()
                    + " e falta uma ligação de volta à toca " + search.graph.vertex(search.origin).name() + ".";
            return false;
        }
        path.add(search.origin);
        search.evaluated++;
        if (animate) search.improve(path, cost + back);
        else {
            search.best = List.copyOf(path);
            search.bestCost = cost + back;
        }
        return true;
    }
}
