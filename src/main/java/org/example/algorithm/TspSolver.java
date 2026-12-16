package org.example.algorithm;

import org.example.algorithm.trace.TraceSink;
import org.example.model.Graph;

/** Contrato de um algoritmo para o problema do caixeiro viajante. */
public interface TspSolver {
    SolverResult solve(Graph graph, int origin, SolverOptions options, CancellationToken token, TraceSink trace);
}
