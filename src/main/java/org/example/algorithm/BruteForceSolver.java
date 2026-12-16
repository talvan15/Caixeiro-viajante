package org.example.algorithm;

import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

import java.util.Arrays;

import static org.example.algorithm.SolverResult.Status;
import static org.example.algorithm.trace.TraceEvent.Type.*;

/** Enumera tours com DFS e backtracking, mantendo a origem fixa. */
public final class BruteForceSolver implements TspSolver {
    @Override public SolverResult solve(Graph graph, int origin, SolverOptions options,
                                       CancellationToken token, TraceSink trace) {
        var search = new Search(graph, origin, options, token, trace);
        return search.run(() -> {
            int[] path = new int[search.n + 1];
            boolean[] visited = new boolean[search.n];
            path[0] = path[search.n] = origin;
            visited[origin] = true;
            search.bytes = 32L * search.n;
            dfs(search, path, visited, 1, 0);
            return search.best.isEmpty() ? Status.NO_TOUR : Status.OPTIMAL;
        });
    }

    private void dfs(Search search, int[] path, boolean[] visited, int depth, long cost) {
        search.token.check();
        search.recursion++;
        int from = path[depth - 1];
        if (depth == search.n) {
            // Sem poda, a ordem inteira é gerada antes de consultar qualquer estrada.
            search.evaluated++;
            long total = 0;
            for (int i = 1; i <= search.n; i++) {
                long edge = search.distances.cost(path[i - 1], path[i]);
                if (edge == Graph.INF) {
                    fall(search, path[i - 1], path[i], total);
                    return;
                }
                total += edge;
            }
            search.emit(TRY_ROUTE, from, search.origin, total, 0);
            if (total < search.bestCost) search.improve(Arrays.stream(path).boxed().toList(), total);
            else fall(search, from, search.origin, total);
            return;
        }
        for (int to = 0; to < search.n; to++) {
            if (visited[to]) continue;
            long nextCost = cost;
            if (search.options.pruning()) {
                long edge = search.distances.cost(from, to);
                if (edge == Graph.INF || cost + edge >= search.bestCost) {
                    fall(search, from, to, cost);
                    continue;
                }
                nextCost += edge;
            }
            path[depth] = to;
            visited[to] = true;
            if (search.options.pruning()) search.emit(VISIT_NODE, from, to, nextCost, 0);
            dfs(search, path, visited, depth + 1, nextCost);
            visited[to] = false;
        }
    }

    private void fall(Search search, int from, int to, long cost) {
        search.falls++;
        search.emit(PRUNE, from, to, cost, 0);
    }
}
