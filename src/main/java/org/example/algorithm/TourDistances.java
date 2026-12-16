package org.example.algorithm;

import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

import java.util.ArrayList;
import java.util.List;

/** Arestas originais ou fecho métrico com reconstrução dos caminhos reais. */
public final class TourDistances {
    private final Graph graph;
    private final Dijkstra.Paths[] paths;

    public TourDistances(Graph graph, TourMode mode, CancellationToken token, TraceSink trace) {
        this.graph = graph;
        paths = mode == TourMode.METRIC ? new Dijkstra.Paths[graph.size()] : null;
        if (paths != null) {
            for (int i = 0; i < paths.length; i++) paths[i] = Dijkstra.shortest(graph, i, token, trace);
        }
    }

    public long cost(int from, int to) {
        return paths == null ? graph.weight(from, to) : paths[from].distance(to);
    }

    public long cost(List<Integer> tour) {
        long total = 0;
        for (int i = 1; i < tour.size(); i++) {
            long leg = cost(tour.get(i - 1), tour.get(i));
            if (leg == Graph.INF) return Graph.INF;
            total += leg;
        }
        return total;
    }

    public List<Integer> expand(List<Integer> tour) {
        if (paths == null || tour.isEmpty()) return List.copyOf(tour);
        var route = new ArrayList<Integer>();
        route.add(tour.getFirst());
        for (int i = 1; i < tour.size(); i++) {
            int from = tour.get(i - 1);
            int to = tour.get(i);
            var leg = paths[from].path(to);
            if (leg.isEmpty()) throw new IllegalArgumentException("Trecho inalcançável.");
            if (from == to) route.add(to);
            else route.addAll(leg.subList(1, leg.size()));
        }
        return List.copyOf(route);
    }
}
