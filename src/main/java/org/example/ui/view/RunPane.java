package org.example.ui.view;

import javafx.concurrent.Task;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.algorithm.CancellationToken;
import org.example.algorithm.SolverKind;
import org.example.algorithm.SolverOptions;
import org.example.algorithm.SolverResult;
import org.example.algorithm.trace.SampledTrace;
import org.example.algorithm.trace.TraceEvent;
import org.example.model.Graph;
import org.example.util.DesertSounds;
import org.example.util.Measurements;

import java.math.BigInteger;
import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import static org.example.ui.view.Controls.*;

/** Uma execução e seu reprodutor, usados tanto na Missão quanto na Corrida. */
public final class RunPane {
    private final DesertMap map;
    private final DesertSounds sounds;
    private final Label algorithm = label("", "section-title");
    private final Label status = label("À espera da largada", "eyebrow");
    private final Label cost = label("—", "cost");
    private final Label stopwatch = label("0,000 ms", "mono");
    private final Label summary = label("", "description");
    private final Label counters = label("", "mono");
    private final Label route = label("", "route");
    private final ProgressBar progress = new ProgressBar(0);
    private Graph graph;
    private SolverKind kind;
    private int origin;
    private Task<SolverResult> task;
    private CancellationToken token;
    private ArrayBlockingQueue<TraceEvent> pending = new ArrayBlockingQueue<>(512);
    private SolverResult result;
    private boolean cancelling;
    private boolean displayed;
    private boolean running;
    private double clock;
    private double nextEvent;
    private long start;
    private long lastRefresh;
    private Duration timeout = Duration.ofSeconds(2);
    private BigInteger permutations = BigInteger.ONE;
    private Consumer<SolverResult> onResult = ignored -> {};
    private Consumer<String> narrator = summary::setText;

    public RunPane(boolean compact, DesertSounds sounds) {
        this.sounds = sounds;
        map = new DesertMap(compact);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.setAccessibleText("Progresso do cálculo");
    }

    public DesertMap map() { return map; }
    public SolverResult result() { return result; }
    public SolverKind kind() { return kind; }
    public boolean active() { return running || result != null && !displayed; }
    public void onResult(Consumer<SolverResult> action) { onResult = action; }
    public void narrator(Consumer<String> action) { narrator = action; }

    public VBox metrics() {
        return card(algorithm, toolbar(status, spacer(), stopwatch), cost, progress,
                counters, summary, route);
    }

    public VBox raceColumn() {
        var column = card(algorithm, map, toolbar(status, spacer(), stopwatch), progress, cost,
                counters, summary, route);
        VBox.setVgrow(map, Priority.ALWAYS);
        map.setPrefHeight(365);
        return column;
    }

    public void configure(Graph graph, int origin, SolverKind kind) {
        reset();
        this.graph = graph;
        this.origin = origin;
        this.kind = kind;
        this.permutations = Measurements.permutations(graph.size());
        map.graph(graph, origin);
        map.resetCamera();
        map.scarf(scarf(kind));
        algorithm.setText(kind.toString());
        if (kind == SolverKind.BRUTE) {
            counters.setText("Ordens a testar  " + (graph.size() - 1) + "! ≈ " + Measurements.count(permutations));
            summary.setText(graph.size() >= 12
                    ? "Gero cada ordem inteira antes de conferir as estradas. O tempo pode acabar antes da prova."
                    : "Cada ordem possível começa na mesma toca.");
        } else {
            summary.setText("Fila de busca pronta. Estado = (visitados, ponto atual).");
        }
    }

    public void start(int origin, SolverOptions options, Duration timeout, Executor executor) {
        configure(graph, origin, kind);
        this.timeout = timeout;
        var buffer = pending;
        var runGraph = graph;
        var solver = kind.solver();
        // O token existe antes do despacho para aceitar cancelamento imediato.
        var cancellation = new CancellationToken(timeout);
        token = cancellation;
        var run = new Task<SolverResult>() {
            @Override protected SolverResult call() {
                var sampler = new SampledTrace(18, event -> {
                    while (!buffer.offer(event)) buffer.poll();
                });
                return solver.solve(runGraph, origin, options, cancellation, sampler);
            }
        };
        task = run;
        run.setOnSucceeded(event -> {
            if (task != event.getSource()) return;
            result = task.getValue();
            running = false;
            status.setText("REPRODUZINDO");
            stopwatch.setText(Measurements.milliseconds(result.elapsedNanos()));
            progress.setProgress(1);
            showCounters(result);
            onResult.accept(result);
            if (cancelling || pending.isEmpty()) complete();
        });
        run.setOnFailed(event -> {
            if (task != event.getSource()) return;
            running = false;
            displayed = true;
            status.setText("ERRO");
            map.moving(false);
            String error = event.getSource().getException() instanceof OutOfMemoryError
                    ? "O Coiote ficou sem memória para o plano." : "O cálculo foi interrompido por um erro.";
            summary.setText(error);
            narrator.accept(error);
        });
        running = true;
        map.moving(true);
        start = System.nanoTime();
        status.setText("CALCULANDO");
        narrator.accept(kind == SolverKind.GENIUS
                ? "Vou tirar o estado de menor custo da fila e testar as próximas estradas."
                : "Armadilhas prontas. Lá vou eu!");
        executor.execute(run);
    }

    public void reset() {
        if (token != null) token.cancel();
        task = null;
        pending = new ArrayBlockingQueue<>(512);
        result = null;
        cancelling = displayed = running = false;
        clock = nextEvent = 0;
        lastRefresh = 0;
        cost.setText("—");
        summary.setText("");
        counters.setText("");
        route.setText("");
        status.setText("À ESPERA DA LARGADA");
        stopwatch.setText("0,000 ms");
        progress.setProgress(0);
        map.reset();
    }

    public void cancel() {
        if (!running) return;
        cancelling = true;
        token.cancel();
        pending.clear();
        status.setText("CANCELANDO");
    }


    public void frame(long now, double delta, double speed) {
        clock += delta * speed;
        if (running && now - lastRefresh >= 80_000_000) {
            lastRefresh = now;
            stopwatch.setText(Measurements.milliseconds(now - start));
            progress.setProgress(Math.clamp((now - start) / (double) timeout.toNanos(), 0, .98));
        }
        if (!displayed && !cancelling && clock >= nextEvent && active()) {
            renderNext();
            nextEvent = clock + (pending.size() > 42 ? .048 : .15);
        }
        map.frame(clock);
    }

    private void renderNext() {
        var event = pending.poll();
        if (event == null || event.type() == TraceEvent.Type.DONE) {
            if (result != null) complete();
            return;
        }
        map.event(event);
        if (result == null) showLiveCounters(event);
        if (event.type() == TraceEvent.Type.NEW_BEST) cost.setText(event.value() + "  km");
        String point = event.to() >= 0 ? graph.vertex(event.to()).name() : "—";
        String speech = switch (event.type()) {
            case PRUNE -> "Ai! Ordem descartada. Queda nº " + event.falls() + ".";
            case NEW_BEST -> "Uma luz! Minha melhor rota até aqui custa " + event.value() + ".";
            case TRY_ROUTE -> "Voltei à toca. Este ciclo custa " + event.value() + ".";
            case STATE_POP -> "Visitei " + visited(event.mask()) + ", estou em " + point + ". Custo acumulado: "
                    + event.value() + ". Fila: " + event.queue() + ".";
            case RELAX_EDGE -> "Achei um acesso de custo " + event.value() + " até " + point + ".";
            case CLOSE_NODE -> "Fecho " + point + " com menor distância " + event.value() + ".";
            default -> "Ponto " + point + ". Hora de montar a próxima armadilha.";
        };
        if (event.type() == TraceEvent.Type.PRUNE) sounds.play(DesertSounds.Effect.FALL);
        narrator.accept(speech);
    }

    private String visited(int mask) {
        if (mask < 0) return "…";
        StringBuilder names = new StringBuilder("{");
        int bit = 0;
        for (int i = 0; i < graph.size(); i++) {
            if (i == origin || (mask & (1 << bit++)) != 0) {
                if (names.length() > 1) names.append(", ");
                names.append(graph.vertex(i).name());
            }
        }
        return names.append('}').toString();
    }

    private void complete() {
        if (displayed || result == null) return;
        displayed = true;
        var statusText = switch (result.status()) {
            case OPTIMAL -> "ÓTIMO COMPROVADO";
            case HEURISTIC -> "HEURÍSTICO";
            case NO_TOUR -> "SEM CICLO";
            case STUCK -> "FICOU PRESO";
            case TIMEOUT -> "TEMPO ESGOTADO";
            case CANCELLED -> "CANCELADO";
            case MEMORY_LIMIT -> "LIMITE DE MEMÓRIA";
        };
        status.setText(statusText);
        cost.setText(result.hasTour() ? result.cost() + "  km" : "—");
        summary.setText(result.message());
        if (result.hasTour()) {
            String physical = path(graph, result.route());
            route.setText(result.tour().equals(result.route()) ? physical
                    : "Tour  " + path(graph, result.tour()) + "\nEstradas  " + physical);
        }
        String ending = switch (result.status()) {
            case OPTIMAL -> kind == SolverKind.GENIUS ? "Missão cumprida!" : "Ufa! Cheguei à toca.";
            case HEURISTIC -> "Rota aproximada";
            case STUCK -> "OPS! Cadê a estrada?";
            case NO_TOUR -> "Onde foi parar a saída?";
            case TIMEOUT -> "O relógio venceu!";
            case CANCELLED -> "Missão interrompida";
            case MEMORY_LIMIT -> "Sem memória para o plano";
        };
        map.finish(result.route(), result.status() == SolverResult.Status.OPTIMAL, ending);
        if (cancelling) map.revealRoute();
        if (result.status() == SolverResult.Status.NO_TOUR) map.showDoubt();
        sounds.play(result.status() == SolverResult.Status.OPTIMAL
                ? DesertSounds.Effect.VICTORY : DesertSounds.Effect.BEEP);
        narrator.accept(result.message());
    }

    private void showLiveCounters(TraceEvent event) {
        String common = (kind == SolverKind.BRUTE ? "Ordens testadas  " : "Ciclos avaliados  ") + Measurements.count(event.evaluated()) + "  ·  Quedas  "
                + Measurements.count(event.falls()) + "\nEstados  " + Measurements.count(event.expanded())
                + "  ·  Fila  " + Measurements.count(event.queue());
        if (kind == SolverKind.BRUTE) {
            double seconds = (System.nanoTime() - start) / 1e9;
            common += "\n" + (graph.size() - 1) + "! ≈ " + Measurements.count(permutations)
                    + (event.evaluated() == 0 ? "" : "\nProjeção nominal  "
                    + Measurements.projection(permutations.doubleValue() * seconds / event.evaluated()));
        }
        counters.setText(common);
    }

    private void showCounters(SolverResult value) {
        String common = (kind == SolverKind.BRUTE ? "Ordens testadas  " : "Ciclos avaliados  ") + Measurements.count(value.evaluated()) + "  ·  Quedas  "
                + Measurements.count(value.falls()) + "\nEstados  " + Measurements.count(value.expanded())
                + "  ·  Pico fila  " + Measurements.count(value.peakQueue());
        if (kind == SolverKind.BRUTE) {
            common += "\nNós DFS  " + Measurements.count(value.recursion())
                    + "\n" + (graph.size() - 1) + "! ≈ " + Measurements.count(permutations);
            if (value.evaluated() > 0) {
                common += "\nProjeção nominal  " + Measurements.projection(
                        permutations.doubleValue() * (value.elapsedNanos() / 1e9) / value.evaluated());
            }
        }
        counters.setText(common + "\nMemória aprox.  "
                + Measurements.decimal(value.approximateBytes() / 1024.0, 1) + " KiB");
    }

}
