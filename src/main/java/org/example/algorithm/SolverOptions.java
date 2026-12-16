package org.example.algorithm;

/** Opções de busca independentes da interface. */
public record SolverOptions(TourMode mode, boolean pruning, boolean aStar, boolean allowApproximation) {
    public static final SolverOptions CLASSROOM = new SolverOptions(TourMode.STRICT, false, false, false);

    public SolverOptions(TourMode mode, boolean pruning, boolean aStar) {
        this(mode, pruning, aStar, true);
    }

    public SolverOptions {
        java.util.Objects.requireNonNull(mode);
    }
}
