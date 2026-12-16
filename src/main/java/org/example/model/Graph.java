package org.example.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Grafo imutável com pesos inteiros não negativos e coordenadas normalizadas. */
public final class Graph {
    public static final long INF = Long.MAX_VALUE / 4;

    /** Ponto de interesse no mapa. */
    public record Vertex(String name, double x, double y) {
        public Vertex {
            if (name == null || name.isBlank() || !Double.isFinite(x) || !Double.isFinite(y)
                    || x < 0 || x > 1 || y < 0 || y > 1) {
                throw new IllegalArgumentException("Nome ou posição inválida.");
            }
        }
    }

    /** Estrada entre índices de vértices. */
    public record Edge(int from, int to, int weight) {
        public Edge {
            if (from < 0 || to < 0 || from == to || weight < 0) {
                throw new IllegalArgumentException("Estrada inválida.");
            }
        }
    }

    private final List<Vertex> vertices;
    private final List<Edge> edges;
    private final List<List<Edge>> adjacency;
    private final long[][] weights;
    private final boolean directed;

    public Graph(List<Vertex> vertices, List<Edge> edges, boolean directed) {
        this.vertices = List.copyOf(vertices);
        this.directed = directed;
        if (vertices.isEmpty() || vertices.size() > 200
                || vertices.stream().map(Vertex::name).distinct().count() != vertices.size()) {
            throw new IllegalArgumentException("Use de 1 a 200 pontos com nomes únicos.");
        }
        this.edges = List.copyOf(edges);
        weights = new long[size()][size()];
        var outgoing = new ArrayList<List<Edge>>();
        for (int i = 0; i < size(); i++) {
            Arrays.fill(weights[i], INF);
            weights[i][i] = 0;
            outgoing.add(new ArrayList<>());
        }
        for (var edge : this.edges) {
            Objects.checkIndex(edge.from(), size());
            Objects.checkIndex(edge.to(), size());
            if (weights[edge.from()][edge.to()] != INF) {
                throw new IllegalArgumentException("Estrada duplicada.");
            }
            weights[edge.from()][edge.to()] = edge.weight();
            outgoing.get(edge.from()).add(edge);
            if (!directed) {
                weights[edge.to()][edge.from()] = edge.weight();
                outgoing.get(edge.to()).add(new Edge(edge.to(), edge.from(), edge.weight()));
            }
        }
        adjacency = outgoing.stream().map(List::copyOf).toList();
    }

    public int size() { return vertices.size(); }
    public Vertex vertex(int index) { return vertices.get(index); }
    public List<Vertex> vertices() { return vertices; }
    public List<Edge> edges() { return edges; }
    public List<Edge> outgoing(int index) { return adjacency.get(index); }
    public long weight(int from, int to) { return weights[from][to]; }
    public boolean directed() { return directed; }

    public int lowDegreeVertex() {
        if (!directed && size() > 2) {
            for (int i = 0; i < size(); i++) {
                if (outgoing(i).size() < 2) return i;
            }
        }
        return -1;
    }
}
