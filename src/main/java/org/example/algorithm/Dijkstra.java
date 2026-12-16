package org.example.algorithm;

import org.example.algorithm.trace.TraceEvent;
import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/** Caminhos mínimos de uma origem, com fila ou com seleção linear para a tabela. */
public final class Dijkstra {
    private Dijkstra() {}

    /** Distâncias e predecessores depois de fechar um vértice. */
    public record Row(int vertex, long[] distance, int[] predecessor, boolean[] closed) {
        public Row {
            distance = distance.clone();
            predecessor = predecessor.clone();
            closed = closed.clone();
        }
        public long cost(int destination) { return distance[destination]; }
        public int via(int destination) { return predecessor[destination]; }
        public boolean isClosed(int destination) { return closed[destination]; }
        @Override public long[] distance() { return distance.clone(); }
        @Override public int[] predecessor() { return predecessor.clone(); }
        @Override public boolean[] closed() { return closed.clone(); }
    }

    /** Resultado de uma execução a partir de uma origem. */
    public static final class Paths {
        private final int origin;
        private final long[] distance;
        private final int[] predecessor;
        private final List<Row> rows;

        private Paths(int origin, long[] distance, int[] predecessor, List<Row> rows) {
            this.origin = origin;
            this.distance = distance;
            this.predecessor = predecessor;
            this.rows = List.copyOf(rows);
        }

        public long distance(int to) { return distance[to]; }
        public List<Row> rows() { return rows; }

        public List<Integer> path(int to) {
            if (distance[to] == Graph.INF) return List.of();
            var reversed = new ArrayList<Integer>();
            for (int at = to; at != origin; at = predecessor[at]) reversed.add(at);
            reversed.add(origin);
            Collections.reverse(reversed);
            return List.copyOf(reversed);
        }
    }

    private record Entry(int vertex, long distance) {}

    public static Paths shortest(Graph graph, int origin, CancellationToken token, TraceSink trace) {
        return run(graph, origin, token, trace, false);
    }

    public static Paths table(Graph graph, int origin, CancellationToken token) {
        return run(graph, origin, token, TraceSink.NONE, true);
    }

    private static Paths run(Graph graph, int origin, CancellationToken token, TraceSink trace, boolean table) {
        int n = graph.size();
        Objects.checkIndex(origin, n);
        long[] distance = new long[n];
        int[] predecessor = new int[n];
        boolean[] closed = new boolean[n];
        Arrays.fill(distance, Graph.INF);
        Arrays.fill(predecessor, -1);
        distance[origin] = 0;
        var rows = new ArrayList<Row>();
        var queue = new PriorityQueue<>(Comparator.comparingLong(Entry::distance).thenComparingInt(Entry::vertex));
        if (!table) queue.add(new Entry(origin, 0));
        while (true) {
            token.check();
            int vertex;
            if (table) {
                vertex = minimumOpen(distance, closed);
                if (vertex < 0) break;
            } else {
                if (queue.isEmpty()) break;
                vertex = queue.remove().vertex();
                if (closed[vertex]) continue;
            }
            closed[vertex] = true;
            for (var edge : graph.outgoing(vertex)) {
                int to = edge.to();
                long candidate = distance[vertex] + edge.weight();
                if (candidate >= distance[to]) continue;
                distance[to] = candidate;
                predecessor[to] = vertex;
                if (!table) queue.add(new Entry(to, candidate));
                emit(trace, TraceEvent.Type.RELAX_EDGE, vertex, to, candidate, queue.size());
            }
            emit(trace, TraceEvent.Type.CLOSE_NODE, predecessor[vertex], vertex, distance[vertex], queue.size());
            if (table) rows.add(new Row(vertex, distance, predecessor, closed));
        }
        return new Paths(origin, distance, predecessor, rows);
    }

    private static int minimumOpen(long[] distance, boolean[] closed) {
        int vertex = -1;
        long minimum = Graph.INF;
        for (int i = 0; i < distance.length; i++) {
            if (!closed[i] && distance[i] < minimum) {
                minimum = distance[i];
                vertex = i;
            }
        }
        return vertex;
    }

    private static void emit(TraceSink trace, TraceEvent.Type type, int from, int to, long value, int queue) {
        if (trace != TraceSink.NONE && trace.ready(type)) {
            trace.accept(new TraceEvent(type, from, to, value, 0, 0, 0, queue));
        }
    }
}
