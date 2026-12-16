package org.example.algorithm;

/** Estratégias disponíveis para a missão, corrida e medições. */
public enum SolverKind {
    BRUTE("Bruto", "Força bruta", new BruteForceSolver()),
    GENIUS("Gênio", "Dijkstra adaptado", new AdaptedDijkstraSolver());

    private final String nickname;
    private final String label;
    private final TspSolver solver;

    SolverKind(String nickname, String label, TspSolver solver) {
        this.nickname = nickname;
        this.label = label;
        this.solver = solver;
    }

    public String nickname() { return nickname; }
    public String label() { return label; }
    public TspSolver solver() { return solver; }
    @Override public String toString() { return nickname + " · " + label; }
}
