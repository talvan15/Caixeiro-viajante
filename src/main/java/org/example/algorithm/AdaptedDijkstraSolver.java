package org.example.algorithm;

import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.example.algorithm.SolverResult.Status;
import static org.example.algorithm.trace.TraceEvent.Type.STATE_POP;
import static org.example.algorithm.trace.TraceEvent.Type.VISIT_NODE;

/** Resolve TSP no espaço de estados (máscara de visitados, posição atual). */
public final class AdaptedDijkstraSolver implements TspSolver {
    private static final int MAX_EXACT = 24;

    @Override public SolverResult solve(Graph graph, int origin, SolverOptions options,
                                       CancellationToken token, TraceSink trace) {
        var search = new Search(graph, origin, options, token, trace);
        return search.run(() -> {
            if (search.n > MAX_EXACT) return overExactLimit(search);
            int masks = 1 << (search.n - 1);
            int slots = masks * search.n;
            long maxLeg = 0;
            for (int from = 0; from < search.n; from++) {
                for (int to = 0; to < search.n; to++) {
                    long cost = search.distances.cost(from, to);
                    if (cost != Graph.INF) maxLeg = Math.max(maxLeg, cost);
                }
            }
            boolean compact = maxLeg * search.n < Integer.MAX_VALUE;
            long bytes = (compact ? 5L : 9L) * slots + (options.aStar() ? 8L * masks : 0);
            if (bytes > availableHeap() / 2) return overExactLimit(search);
            search.bytes = bytes;
            return exact(search, masks - 1, slots, compact);
        });
    }

    private static long availableHeap() {
        var runtime = Runtime.getRuntime();
        return runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory());
    }

    /** Usa int quando todos os custos possíveis cabem e long para pesos muito grandes. */
    private static final class StateCosts {
        private final int[] compact;
        private final long[] wide;

        StateCosts(int slots, boolean useInt) {
            compact = useInt ? new int[slots] : null;
            wide = useInt ? null : new long[slots];
            if (useInt) Arrays.fill(compact, Integer.MAX_VALUE);
            else Arrays.fill(wide, Graph.INF);
        }

        long get(int index) {
            if (compact == null) return wide[index];
            return compact[index] == Integer.MAX_VALUE ? Graph.INF : compact[index];
        }

        void set(int index, long cost) {
            if (compact == null) wide[index] = cost;
            else compact[index] = (int) cost;
        }
    }

    private Status exact(Search search, int full, int slots, boolean compact) {
        int n = search.n;
        if (search.options.aStar()) DijkstraSolver.nearest(search, false);
        int[] vertexByBit = new int[n - 1];
        for (int v = 0, bit = 0; v < n; v++) {
            if (v != search.origin) vertexByBit[bit++] = v;
        }
        var distance = new StateCosts(slots, compact);
        byte[] parent = new byte[slots];
        var heuristic = search.options.aStar() ? new LowerBound(search, vertexByBit, full + 1) : null;
        var queue = new StateQueue();
        distance.set(search.origin, 0);
        queue.add(search.origin, 0, 0);
        search.peakQueue = 1;
        while (queue.size() > 0) {
            search.token.check();
            queue.remove();
            if (queue.priority() >= search.bestCost) break;
            if (queue.cost() != distance.get(queue.state())) continue;
            int at = queue.state() % n;
            int mask = queue.state() / n;
            int remaining = full ^ mask;
            search.expanded++;
            search.emit(STATE_POP, mask == 0 ? -1 : parent[queue.state()], at, queue.cost(), queue.size(), mask);
            if (remaining == 0) {
                long back = search.distances.cost(at, search.origin);
                if (back != Graph.INF) {
                    search.evaluated++;
                    long total = queue.cost() + back;
                    if (total < search.bestCost) {
                        search.improve(reconstruct(search, mask, at, parent), total);
                    }
                }
                continue;
            }
            for (int choices = remaining; choices != 0; choices &= choices - 1) {
                int bit = choices & -choices;
                int to = vertexByBit[Integer.numberOfTrailingZeros(bit)];
                long edge = search.distances.cost(at, to);
                if (edge == Graph.INF) continue;
                int state = (mask | bit) * n + to;
                long cost = queue.cost() + edge;
                if (cost >= distance.get(state)) continue;
                long estimate = heuristic == null ? 0 : heuristic.estimate(remaining ^ bit, to);
                if (estimate == Graph.INF || cost + estimate >= search.bestCost) continue;
                distance.set(state, cost);
                parent[state] = (byte) at;
                queue.add(state, cost, cost + estimate);
                search.emit(VISIT_NODE, at, to, cost, queue.size());
            }
            search.peakQueue = Math.max(search.peakQueue, queue.size());
        }
        search.bytes += queue.approximateBytes();
        return search.best.isEmpty() ? Status.NO_TOUR : Status.OPTIMAL;
    }

    private List<Integer> reconstruct(Search search, int mask, int at, byte[] parent) {
        var path = new ArrayList<Integer>();
        path.add(search.origin);
        while (mask != 0) {
            path.add(at);
            int previous = parent[mask * search.n + at];
            mask ^= 1 << (at < search.origin ? at : at - 1);
            at = previous;
        }
        path.add(search.origin);
        Collections.reverse(path);
        return path;
    }

    private static final class LowerBound {
        private final Search search;
        private final int[] vertices;
        private final long[] cachedTree;
        private final long[] connection;

        LowerBound(Search search, int[] vertices, int masks) {
            this.search = search;
            this.vertices = vertices;
            cachedTree = new long[masks];
            Arrays.fill(cachedTree, -1);
            connection = new long[vertices.length];
        }

        long estimate(int remaining, int at) {
            if (remaining == 0) return search.distances.cost(at, search.origin);
            long tree = cachedTree[remaining];
            if (tree < 0) tree = cachedTree[remaining] = minimumTree(remaining);
            if (tree == Graph.INF) return Graph.INF;
            long leave = Graph.INF;
            long home = Graph.INF;
            for (int bits = remaining; bits != 0; bits &= bits - 1) {
                int vertex = vertices[Integer.numberOfTrailingZeros(bits)];
                leave = Math.min(leave, search.distances.cost(at, vertex));
                home = Math.min(home, search.distances.cost(vertex, search.origin));
            }
            return leave == Graph.INF || home == Graph.INF ? Graph.INF : tree + leave + home;
        }

        private long minimumTree(int remaining) {
            Arrays.fill(connection, Graph.INF);
            int next = Integer.numberOfTrailingZeros(remaining);
            long total = 0;
            while (true) {
                remaining ^= 1 << next;
                if (remaining == 0) return total;
                int from = vertices[next];
                long minimum = Graph.INF;
                for (int bits = remaining; bits != 0; bits &= bits - 1) {
                    int index = Integer.numberOfTrailingZeros(bits);
                    int to = vertices[index];
                    // Para grafos direcionados, relaxa cada par para a menor direção.
                    long edge = Math.min(search.distances.cost(from, to), search.distances.cost(to, from));
                    connection[index] = Math.min(connection[index], edge);
                    if (connection[index] < minimum) {
                        next = index;
                        minimum = connection[index];
                    }
                }
                if (minimum == Graph.INF) return Graph.INF;
                total += minimum;
            }
        }
    }

    private Status overExactLimit(Search search) {
        if (search.options.allowApproximation()) return approximate(search);
        return Status.MEMORY_LIMIT;
    }

    private Status approximate(Search search) {
        search.note = "Limite exato de vértices ou memória. Vizinho mais próximo + 2-opt + Or-opt.";
        if (!DijkstraSolver.nearest(search)) return Status.STUCK;
        // Primeira melhoria, com orçamento de rodadas e checagem de todos os arcos dirigidos.
        for (int pass = 0; pass < 30; pass++) {
            if (!improveLocally(search, true) && !improveLocally(search, false)) break;
        }
        return Status.HEURISTIC;
    }

    private boolean improveLocally(Search search, boolean reverse) {
        var trial = new ArrayList<>(search.best);
        for (int i = 1; i < search.n; i++) {
            for (int j = reverse ? i + 1 : 1; j < search.n; j++) {
                search.token.check();
                if (i == j) continue;
                if (reverse) Collections.reverse(trial.subList(i, j + 1));
                else trial.add(j, trial.remove(i));
                long cost = search.distances.cost(trial);
                search.evaluated++;
                if (cost < search.bestCost) {
                    search.improve(trial, cost);
                    return true;
                }
                if (reverse) Collections.reverse(trial.subList(i, j + 1));
                else trial.add(i, trial.remove(j));
            }
        }
        return false;
    }
}
