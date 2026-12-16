package org.example.algorithm;

import org.example.algorithm.trace.TraceSink;
import org.example.data.Examples;
import org.example.model.Graph;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SolversTest {
    private CancellationToken token() { return new CancellationToken(Duration.ofSeconds(10)); }

    private SolverResult solve(TspSolver solver, Graph graph, int origin, TourMode mode, boolean aStar) {
        return solver.solve(graph, origin, new SolverOptions(mode, false, aStar), token(), TraceSink.NONE);
    }

    @Test void slideTours() {
        var tours = new ArrayList<Long>();
        var result = new BruteForceSolver().solve(Examples.four(), 0,
                new SolverOptions(TourMode.STRICT, false, false), token(), event -> {
                    if (event.type() == org.example.algorithm.trace.TraceEvent.Type.TRY_ROUTE) tours.add(event.value());
                });
        assertEquals(List.of(12L, 11L, 15L, 11L, 15L, 12L), tours);
        assertEquals(11, result.cost());
        assertEquals(15, solve(new BruteForceSolver(), Examples.five(), 0, TourMode.STRICT, false).cost());
        assertEquals(202, solve(new AdaptedDijkstraSolver(), Examples.triangle(), 0, TourMode.STRICT, true).cost());
        var large = Examples.eighteen();
        assertEquals(45, large.edges().size());
        assertEquals(35, large.weight(8, 13));
        assertEquals(35, large.weight(13, 8));
        assertEquals(Graph.INF, large.weight(8, 17));
        for (var mode : TourMode.values()) {
            var plain = solve(new AdaptedDijkstraSolver(), large, 0, mode, false);
            var informed = solve(new AdaptedDijkstraSolver(), large, 0, mode, true);
            assertEquals(SolverResult.Status.OPTIMAL, informed.status());
            assertEquals(398, informed.cost());
            assertEquals(plain.cost(), informed.cost());
            validate(large, 0, informed);
        }
    }

    @Test void classroomEnumeratesEvenInvalidOrders() {
        var small = solve(new BruteForceSolver(), Examples.five(), 0, TourMode.STRICT, false);
        assertEquals(24, small.evaluated());
        assertEquals(15, small.cost());
        for (var graph : List.of(Examples.eighteen(), Examples.denseEighteen())) {
            assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
                var result = new BruteForceSolver().solve(graph, 0, SolverOptions.CLASSROOM,
                        new CancellationToken(Duration.ofMillis(30)), TraceSink.NONE);
                assertEquals(SolverResult.Status.TIMEOUT, result.status());
                if (result.hasTour()) validate(graph, 0, result);
            });
        }
    }

    @Test void exactMethodsAgreeWithIndependentDynamicProgramming() {
        var random = new Random(1092);
        for (int i = 0; i < 200; i++) {
            int n = 3 + i % 7;
            var graph = randomGraph(n, i % 3 == 0, random, (i % 5 + 1) / 5.0);
            int origin = random.nextInt(n);
            for (var mode : TourMode.values()) {
                long expected = heldKarp(graph, origin, mode);
                for (var solver : List.of(new BruteForceSolver(), new AdaptedDijkstraSolver())) {
                    for (boolean option : List.of(false, true)) {
                        var result = solver.solve(graph, origin, new SolverOptions(mode, option, option),
                                token(), TraceSink.NONE);
                        assertEquals(expected, result.cost(), "Instância " + i + " / " + mode);
                        assertEquals(expected == Graph.INF ? SolverResult.Status.NO_TOUR : SolverResult.Status.OPTIMAL,
                                result.status());
                        if (result.hasTour()) validate(graph, origin, result);
                    }
                }
            }
        }
    }

    @Test void dijkstraAgreesWithBellmanFordAndSlide() {
        var graph = Examples.directedSlide();
        var table = Dijkstra.table(graph, 0, token());
        assertArrayEquals(new long[]{0,20,40,50,Graph.INF,30,70,60},
                table.rows().getLast().distance());
        assertEquals(List.of(0,1,5,2,3,6), table.path(6));
        assertTrue(table.path(4).isEmpty());
        var random = new Random(625);
        for (int i = 0; i < 80; i++) {
            var example = randomGraph(3 + i % 12, i % 2 == 0, random, .3);
            for (int from = 0; from < example.size(); from++) {
                var expected = bellmanFord(example, from);
                var queue = Dijkstra.shortest(example, from, token(), TraceSink.NONE);
                var linear = Dijkstra.table(example, from, token());
                for (int to = 0; to < example.size(); to++) {
                    assertEquals(expected[to], queue.distance(to));
                    assertEquals(expected[to], linear.distance(to));
                }
            }
        }
    }

    @Test void greedyFindsAReproducibleCounterexample() {
        assertTrue(java.util.stream.LongStream.range(0, 40).anyMatch(seed -> {
            var graph = Examples.random(5, 1, seed, true);
            var greedy = solve(new DijkstraSolver(), graph, 0, TourMode.STRICT, false);
            var optimal = solve(new BruteForceSolver(), graph, 0, TourMode.STRICT, false);
            return greedy.hasTour() && greedy.cost() > optimal.cost();
        }));
        assertEquals(12, solve(new DijkstraSolver(), Examples.four(), 0, TourMode.STRICT, false).cost());
    }

    @Test void edgesAndInterruption() {
        var edge = new Graph.Edge(0, 1, Integer.MAX_VALUE);
        for (var solver : List.of(new BruteForceSolver(), new DijkstraSolver(), new AdaptedDijkstraSolver())) {
            for (var mode : TourMode.values()) {
                assertEquals(0, solve(solver, new Graph(vertices(1), List.of(), false), 0, mode, true).cost());
                assertEquals(2L * Integer.MAX_VALUE,
                        solve(solver, new Graph(vertices(2), List.of(edge), false), 0, mode, true).cost());
                var disconnected = new Graph(vertices(3), List.of(edge), false);
                assertFalse(solve(solver, disconnected, 0, mode, true).hasTour());
                var oneWay = new Graph(vertices(2), List.of(edge), true);
                assertFalse(solve(solver, oneWay, 0, mode, true).hasTour());
                var zero = new Graph(vertices(3),
                        List.of(new Graph.Edge(0,1,0), new Graph.Edge(1,2,0), new Graph.Edge(0,2,0)), false);
                assertEquals(0, solve(solver, zero, 0, mode, true).cost());
            }
        }
        var cancellation = token();
        var slow = Examples.random(16, 1, 7, false);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            var cancelled = new BruteForceSolver().solve(slow, 0,
                    new SolverOptions(TourMode.STRICT, false, false), cancellation, event -> {
                        if (event.evaluated() == 4) cancellation.cancel();
                    });
            assertEquals(SolverResult.Status.CANCELLED, cancelled.status());
            assertTrue(cancelled.hasTour());
        });
        var timeout = new AdaptedDijkstraSolver().solve(slow, 0, new SolverOptions(TourMode.STRICT, false, true),
                new CancellationToken(Duration.ZERO), TraceSink.NONE);
        assertEquals(SolverResult.Status.TIMEOUT, timeout.status());
    }

    @Test void closureRepeatsVerticesAndLargeFallbackStaysHeuristic() {
        var chain = new Graph(vertices(3), List.of(new Graph.Edge(0,1,1), new Graph.Edge(1,2,2)), false);
        var result = solve(new AdaptedDijkstraSolver(), chain, 0, TourMode.METRIC, true);
        assertEquals(List.of(0,1,2,1,0), result.route());
        assertEquals(6, result.cost());
        var large = Examples.random(26, 1, 0, true);
        var approximate = solve(new AdaptedDijkstraSolver(), large, 0, TourMode.STRICT, true);
        assertEquals(SolverResult.Status.HEURISTIC, approximate.status());
        validate(large, 0, approximate);
        var exactOnly = new AdaptedDijkstraSolver().solve(large, 0, SolverOptions.CLASSROOM, token(), TraceSink.NONE);
        assertEquals(SolverResult.Status.MEMORY_LIMIT, exactOnly.status());

    }

    private void validate(Graph graph, int origin, SolverResult result) {
        assertEquals(origin, result.tour().getFirst());
        assertEquals(origin, result.tour().getLast());
        assertEquals(graph.size() + 1, result.tour().size());
        assertEquals(graph.size(), result.tour().stream().distinct().count());
        long actual = 0;
        for (int i = 1; i < result.route().size(); i++) {
            long edge = graph.weight(result.route().get(i - 1), result.route().get(i));
            assertNotEquals(Graph.INF, edge);
            actual += edge;
        }
        assertEquals(result.cost(), actual);
    }

    private long[] bellmanFord(Graph graph, int origin) {
        long[] distance = new long[graph.size()];
        Arrays.fill(distance, Graph.INF);
        distance[origin] = 0;
        for (int pass = 1; pass < graph.size(); pass++) {
            for (int i = 0; i < graph.size(); i++) {
                for (var edge : graph.outgoing(i)) {
                    distance[edge.to()] = Math.min(distance[edge.to()], distance[i] + edge.weight());
                }
            }
        }
        return distance;
    }

    private long heldKarp(Graph graph, int origin, TourMode mode) {
        int n = graph.size();
        long[][] cost = new long[n][n];
        for (int i = 0; i < n; i++) {
            if (mode == TourMode.METRIC) cost[i] = bellmanFord(graph, i);
            else for (int j = 0; j < n; j++) cost[i][j] = graph.weight(i, j);
        }
        long[][] dp = new long[1 << n][n];
        for (var row : dp) Arrays.fill(row, Graph.INF);
        dp[1 << origin][origin] = 0;
        for (int set = 1; set < dp.length; set++) {
            for (int v = 0; v < n; v++) {
                if (v == origin || (set & (1 << v)) == 0) continue;
                int previous = set ^ (1 << v);
                for (int u = 0; u < n; u++) {
                    dp[set][v] = Math.min(dp[set][v], dp[previous][u] + cost[u][v]);
                }
            }
        }
        long answer = Graph.INF;
        for (int v = 0; v < n; v++) answer = Math.min(answer, dp[dp.length - 1][v] + cost[v][origin]);
        return answer;
    }

    private Graph randomGraph(int n, boolean directed, Random random, double density) {
        var edges = new ArrayList<Graph.Edge>();
        for (int i = 0; i < n; i++) {
            for (int j = directed ? 0 : i + 1; j < n; j++) {
                if (i != j && random.nextDouble() < density) edges.add(new Graph.Edge(i, j, random.nextInt(30)));
            }
        }
        return new Graph(vertices(n), edges, directed);
    }

    private List<Graph.Vertex> vertices(int n) {
        return java.util.stream.IntStream.range(0, n)
                .mapToObj(i -> new Graph.Vertex(Integer.toString(i), .1, .1)).toList();
    }
}
