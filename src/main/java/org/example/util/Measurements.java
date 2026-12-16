package org.example.util;

import org.example.algorithm.CancellationToken;
import org.example.algorithm.SolverKind;
import org.example.algorithm.SolverOptions;
import org.example.algorithm.SolverResult;
import org.example.algorithm.trace.TraceSink;
import org.example.data.Examples;
import org.example.model.Graph;

import java.math.BigInteger;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Medições dos exemplos e formatação das métricas da missão e da corrida. */
public final class Measurements {
    private static final Locale PT = Locale.forLanguageTag("pt-BR");

    private Measurements() {}

    public static String milliseconds(long nanos) { return decimal(nanos / 1_000_000.0, 3) + " ms"; }

    public static String decimal(double number, int precision) {
        return String.format(PT, "%." + precision + "f", number);
    }

    public static BigInteger permutations(int n) {
        BigInteger value = BigInteger.ONE;
        for (int i = 2; i < n; i++) value = value.multiply(BigInteger.valueOf(i));
        return value;
    }

    public static String count(BigInteger number) {
        if (number.compareTo(BigInteger.valueOf(1_000_000)) < 0) return count(number.doubleValue());
        String digits = number.toString();
        return digits.charAt(0) + "," + digits.substring(1, 3) + " × 10^" + (digits.length() - 1);
    }

    public static String count(double number) {
        if (number < 1_000_000) return String.format(PT, "%,.0f", number);
        int exponent = (int) Math.floor(Math.log10(number));
        return decimal(number / Math.pow(10, exponent), 2) + " × 10^" + exponent;
    }

    public static String projection(double seconds) {
        if (!Double.isFinite(seconds)) return "acima da escala";
        if (seconds < 60) return decimal(seconds, 1) + " s";
        if (seconds < 3600) return decimal(seconds / 60, 1) + " min";
        if (seconds < 86400) return decimal(seconds / 3600, 1) + " h";
        if (seconds < 31_557_600) return decimal(seconds / 86400, 1) + " dias";
        return count(seconds / 31_557_600) + " anos";
    }

    /** Mede os mapas da aula no terminal, sem carregar a interface ou a animação. */
    public static void main(String[] args) {
        List<Supplier<Graph>> examples = List.of(Examples::five, Examples::eighteen);
        for (var supplier : examples) {
            var graph = supplier.get();
            for (var kind : SolverKind.values()) {
                int passes = kind == SolverKind.BRUTE && graph.size() == 18 ? 1 : 5;
                measure(graph, kind, passes);
            }
        }
    }

    private static void measure(Graph graph, SolverKind kind, int passes) {
        long[] durations = new long[passes];
        SolverResult result = null;
        for (int run = 0; run < passes; run++) {
            result = kind.solver().solve(graph, 0, SolverOptions.CLASSROOM,
                    new CancellationToken(Duration.ofSeconds(2)), TraceSink.NONE);
            durations[run] = result.elapsedNanos();
        }
        java.util.Arrays.sort(durations);
        System.out.printf("%d pontos / %d estradas | %s | %s | %s | %s | estados=%d | rotas=%d | quedas=%d%n",
                graph.size(), graph.edges().size(), kind.nickname(), result.status(),
                result.hasTour() ? result.cost() : "—", milliseconds(durations[passes / 2]),
                result.expanded(), result.evaluated(), result.falls());
    }
}
