package org.example.data;

import org.example.model.Graph;
import org.example.model.Graph.Edge;
import org.example.model.Graph.Vertex;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Instâncias dos slides e gerador conectado com semente. */
public final class Examples {
    private Examples() {}

    public static Graph triangle() {
        return graph(circle(3), false, "1-2:48 1-3:91 2-3:63");
    }

    public static Graph four() {
        return graph(List.of(new Vertex("1", .21, .27), new Vertex("2", .72, .23),
                new Vertex("3", .77, .76), new Vertex("4", .28, .79)), false,
                "1-2:1 1-3:4 1-4:6 2-3:2 2-4:3 3-4:3");
    }

    public static Graph five() {
        return graph(List.of(new Vertex("1", .12, .50), new Vertex("2", .47, .16),
                new Vertex("3", .85, .49), new Vertex("4", .29, .82), new Vertex("5", .67, .82)),
                false, "1-2:2 2-3:4 1-4:3 2-4:3 3-4:7 3-5:3 4-5:3 1-5:6");
    }

    /** Reproduz o mapa da página 7 com peso 35 adotado para 9–14. */
    public static Graph eighteen() {
        int[][] coordinates = {
                {948,787}, {995,639}, {1184,596}, {1393,572}, {1640,693}, {1646,571},
                {1750,508}, {1142,815}, {1323,745}, {1505,787}, {1723,780}, {1036,961},
                {1262,965}, {1435,979}, {1568,901}, {1336,1077}, {1547,1057}, {1673,1036}
        };
        var vertices = new ArrayList<Vertex>();
        for (int i = 0; i < coordinates.length; i++) {
            vertices.add(new Vertex(Integer.toString(i + 1), .08 + .84 * (coordinates[i][0] - 948) / 802,
                    .10 + .80 * (coordinates[i][1] - 508) / 569));
        }
        return graph(vertices, false, """
                1-2:20 1-8:29 1-12:29 1-13:37 2-3:25 2-8:28 2-12:39
                3-4:25 3-8:30 3-13:54 4-5:39 4-6:32 4-7:42 4-9:23 4-10:33 4-14:56
                5-6:12 5-7:26 5-10:19 6-7:17 6-10:35 6-11:30 7-11:38 8-12:25 8-13:22
                9-10:26 9-13:34 9-14:35 9-16:43 10-11:24 10-14:30 10-15:19 11-15:26 11-18:36
                12-13:27 12-16:43 13-14:24 13-16:19 14-15:20 14-16:19 14-17:17
                15-17:18 15-18:21 16-17:26 17-18:15
                """);
    }

    /** Instância completa para comparar com os 18 pontos esparsos do slide. */
    public static Graph denseEighteen() { return random(18, 1, 42, true); }

    public static Graph directedSlide() {
        return graph(List.of(new Vertex("A", .13, .22), new Vertex("B", .41, .13),
                new Vertex("C", .72, .39), new Vertex("D", .43, .54),
                new Vertex("E", .19, .84), new Vertex("F", .74, .13),
                new Vertex("G", .16, .52), new Vertex("H", .88, .75)), true,
                "1-2:20 1-4:80 1-7:90 2-6:10 6-3:10 6-4:40 3-6:50 3-4:10 3-8:20 "
                        + "4-7:20 7-1:20 5-2:50 5-7:30");
    }

    public static Graph random(int n, double density, long seed, boolean euclidean) {
        if (n < 3 || n > 200 || !(density >= 0 && density <= 1)) {
            throw new IllegalArgumentException("Use n entre 3 e 200 e densidade entre 0 e 1.");
        }
        var random = new Random(seed);
        var vertices = new ArrayList<Vertex>();
        var edges = new ArrayList<Edge>();
        var tree = new boolean[n][n];
        for (int i = 0; i < n; i++) {
            vertices.add(new Vertex(Integer.toString(i + 1),
                    .07 + .86 * random.nextDouble(), .08 + .84 * random.nextDouble()));
            if (i > 0) tree[random.nextInt(i)][i] = true;
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (tree[i][j] || random.nextDouble() < density) {
                    var a = vertices.get(i);
                    var b = vertices.get(j);
                    int weight = euclidean ? (int) Math.ceil(100 * Math.hypot(a.x() - b.x(), a.y() - b.y()))
                            : random.nextInt(1, 100);
                    edges.add(new Edge(i, j, weight));
                }
            }
        }
        return new Graph(vertices, edges, false);
    }

    private static List<Vertex> circle(int n) {
        var vertices = new ArrayList<Vertex>();
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            vertices.add(new Vertex(Integer.toString(i + 1), .5 + .37 * Math.cos(angle),
                    .5 + .34 * Math.sin(angle)));
        }
        return vertices;
    }

    private static Graph graph(List<Vertex> vertices, boolean directed, String encoded) {
        var edges = new ArrayList<Edge>();
        for (String entry : encoded.strip().split("\\s+")) {
            var fields = entry.split("[-:]");
            edges.add(new Edge(Integer.parseInt(fields[0]) - 1, Integer.parseInt(fields[1]) - 1,
                    Integer.parseInt(fields[2])));
        }
        return new Graph(vertices, edges, directed);
    }
}
