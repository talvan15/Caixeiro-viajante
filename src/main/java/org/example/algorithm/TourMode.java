package org.example.algorithm;

/** Interpretação das transições de um tour. */
public enum TourMode {
    STRICT("Estrito"), METRIC("Fecho métrico");

    private final String label;

    TourMode(String label) { this.label = label; }

    @Override public String toString() { return label; }
}
