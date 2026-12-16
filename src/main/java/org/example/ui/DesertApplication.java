package org.example.ui;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.algorithm.SolverKind;
import org.example.algorithm.SolverOptions;
import org.example.algorithm.SolverResult;
import org.example.data.Examples;
import org.example.model.Graph;
import org.example.ui.view.EditorView;
import org.example.ui.view.LessonView;
import org.example.ui.view.RunPane;
import org.example.ui.view.RaceFlyover;
import org.example.util.DesertSounds;
import org.example.util.Measurements;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.example.ui.view.Controls.*;

/** Janela principal e coordenação entre as telas da apresentação. */
public final class DesertApplication extends Application {
    private enum Example {
        FIVE("5 vértices"), EIGHTEEN("18 vértices"), RANDOM("Gerador aleatório"), EDITED("Mapa do editor");

        private final String label;

        Example(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    private final DesertSounds sounds = new DesertSounds();
    private final ExecutorService workers = Executors.newFixedThreadPool(7, runnable -> {
        var thread = new Thread(runnable, "cálculo-do-deserto");
        thread.setDaemon(true);
        return thread;
    });
    private final BorderPane root = new BorderPane();
    private final TabPane tabs = new TabPane();
    private final ComboBox<Example> examples = new ComboBox<>();
    private final ComboBox<String> origins = new ComboBox<>();
    private final ComboBox<SolverKind> algorithms = new ComboBox<>();
    private final CheckBox night = new CheckBox("Noite");
    private final CheckBox audio = new CheckBox("Som");
    private final Slider speed = new Slider(.25, 4, 1);
    private final Spinner<Integer> timeout = new Spinner<>(1, 120, 2);
    private final Label narrator = label("", "narrator");
    private final Label mapInfo = label("", "muted");
    private final Label raceInfo = label("", "description");
    private final Label podium = label("Largada simultânea. O menor custo válido lidera o pódio.", "comparison");
    private final RaceFlyover flyover = new RaceFlyover();
    private final RunPane mission = new RunPane(false, sounds);
    private final List<RunPane> racers = new ArrayList<>();
    private Graph graph = Examples.five();
    private Graph randomGraph = Examples.random(7, .65, 42, true);
    private Graph edited = graph;
    private int origin;
    private int fontSize = 14;
    private Stage stage;
    private AnimationTimer timer;
    private EditorView editor;
    private Tab missionTab;
    private Tab raceTab;
    private boolean configuring;

    @Override public void start(Stage stage) {
        this.stage = stage;
        configureControls();
        var lesson = new LessonView();
        editor = new EditorView(this::applyEditor);
        missionTab = tab("Missão", missionPage());
        raceTab = tab("Corrida", racePage());
        tabs.getTabs().setAll(missionTab, raceTab, tab("Resumo", scroller(lesson)), tab("Editor", editor));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        root.setTop(header());
        root.setCenter(tabs);
        root.getStyleClass().add("desert-app");
        var scene = new Scene(root, 1280, 810);
        scene.getStylesheets().add(getClass().getResource("/desert.css").toExternalForm());
        scene.setOnKeyPressed(event -> {
            KeyCode key = event.getCode();
            if (key == KeyCode.F11) stage.setFullScreen(!stage.isFullScreen());
            if (event.isShortcutDown() && (key == KeyCode.PLUS || key == KeyCode.EQUALS || key == KeyCode.ADD
                    || key == KeyCode.MINUS || key == KeyCode.SUBTRACT)) {
                fontSize = Math.clamp(fontSize + (key == KeyCode.MINUS || key == KeyCode.SUBTRACT ? -1 : 1), 11, 22);
                root.setStyle("-fx-font-size: " + fontSize + "px;");
                event.consume();
            }
        });
        stage.setTitle("Operação Toca · IFRN");
        stage.setMinWidth(980);
        stage.setMinHeight(650);
        stage.setScene(scene);
        updateGraph(graph);
        updateTheme();
        stage.show();
        startTimer();
    }

    private Node header() {
        var identity = new VBox(1, label("OPERAÇÃO TOCA", "brand"),
                label("O Coiote e o Papa-Léguas  /  Estrutura de Dados Não Linear · IFRN", "subtitle"));
        var full = button("Tela cheia", () -> stage.setFullScreen(!stage.isFullScreen()));
        full.setTooltip(new javafx.scene.control.Tooltip("F11"));
        var display = new FlowPane(11, 6, night, audio, full);
        display.setAlignment(Pos.CENTER_RIGHT);
        var header = toolbar(identity, spacer(), display);
        header.getStyleClass().add("header");
        return header;
    }

    private void configureControls() {
        examples.getItems().setAll(Example.FIVE, Example.EIGHTEEN, Example.RANDOM);
        examples.setValue(Example.FIVE);
        origins.setAccessibleText("Escolher origem da missão");
        algorithms.getItems().setAll(SolverKind.values());
        algorithms.setValue(SolverKind.GENIUS);
        timeout.setPrefWidth(80);
        speed.setPrefWidth(118);
        speed.setShowTickLabels(false);
        audio.selectedProperty().addListener((property, before, after) -> sounds.enabled(after));
        night.setOnAction(event -> updateTheme());
        examples.setOnAction(event -> {
            if (!configuring && examples.getValue() != null) updateGraph(exampleGraph(examples.getValue()));
        });
        origins.setOnAction(event -> {
            if (!configuring && origins.getSelectionModel().getSelectedIndex() >= 0) {
                origin = origins.getSelectionModel().getSelectedIndex();
                refreshRuns();
            }
        });
        algorithms.setOnAction(event -> refreshMission());
    }

    private Tab tab(String name, Node content) { return new Tab(name, content); }

    private Node missionPage() {
        var map = mission.map();
        mission.narrator(narrator::setText);
        var input = new GridPane();
        input.setHgap(9);
        input.setVgap(7);
        var graphField = field("Mapa do deserto", examples);
        var originField = field("Toca", origins);
        input.add(graphField, 0, 0, 2, 1);
        input.add(originField, 0, 1);
        input.add(field("Coiote", algorithms), 1, 1);
        input.add(field("Timeout (s)", timeout), 0, 2);
        var speedLabel = label("Velocidade ×1,00", "field-label");
        speedLabel.setLabelFor(speed);
        speed.valueProperty().addListener((property, before, after) ->
                speedLabel.setText("Velocidade ×" + Measurements.decimal(after.doubleValue(), 2)));
        input.add(new VBox(5, speedLabel, speed), 1, 2);
        javafx.scene.layout.ColumnConstraints left = new javafx.scene.layout.ColumnConstraints();
        javafx.scene.layout.ColumnConstraints right = new javafx.scene.layout.ColumnConstraints();
        left.setPercentWidth(41);
        right.setPercentWidth(59);
        input.getColumnConstraints().addAll(left, right);
        var run = primary("Executar", this::startMission);
        var buttons = new FlowPane(7, 7, run, button("Cancelar", mission::cancel),
                button("Reiniciar", this::refreshMission));
        var setup = card(label("Preparar missão", "section-title"), input,
                buttons, button("Configurar gerador", this::randomDialog));
        var sidebar = new VBox(10, setup, mission.metrics());
        var scroll = scroller(sidebar);
        scroll.setPrefWidth(345);
        scroll.setMinWidth(310);
        scroll.setMaxWidth(388);
        var mapHeader = toolbar(label("Mapa da missão", "page-title"), spacer(), button("Centralizar", map::resetCamera));
        var notes = card(label("Diário do Coiote", "eyebrow"), narrator);
        var footer = toolbar(mapInfo, spacer(), label("Roda para zoom · arraste para mover", "muted"));
        var canvasPane = new VBox(9, mapHeader, map, footer, notes);
        VBox.setVgrow(map, Priority.ALWAYS);
        HBox.setHgrow(canvasPane, Priority.ALWAYS);
        var columns = new HBox(14, canvasPane, scroll);
        columns.getStyleClass().add("screen");
        return columns;
    }

    private Node racePage() {
        var columns = new HBox(12);
        for (var kind : SolverKind.values()) {
            var racer = new RunPane(true, sounds);
            racers.add(racer);
            racer.onResult(result -> raceResult());
            var column = racer.raceColumn();
            column.setMinWidth(276);
            column.setPrefWidth(385);
            column.setMaxWidth(Double.MAX_VALUE);
            columns.getChildren().add(column);
            HBox.setHgrow(column, Priority.ALWAYS);
        }
        var toolbar = toolbar(primary("LARGAR", this::startRace),
                button("Cancelar", () -> racers.forEach(RunPane::cancel)),
                button("Reiniciar", this::refreshRace));
        var strip = new StackPane(columns, flyover);
        var page = new VBox(12, label("Corrida dos 2 Coiotes", "page-title"), raceInfo, toolbar, strip,
                card(label("Pódio", "section-title"), podium));
        page.getStyleClass().add("screen");
        VBox.setVgrow(strip, Priority.ALWAYS);
        return page;
    }

    private void startMission() {
        refreshMission();
        mission.start(origin, SolverOptions.CLASSROOM, deadline(), workers);
    }

    private void startRace() {
        refreshRace();
        var limit = deadline();
        for (var racer : racers) racer.start(origin, SolverOptions.CLASSROOM, limit, workers);
        podium.setText("Os dois Coiotes já estão na estrada.");
    }

    private void raceResult() {
        var exact = racers.stream().map(RunPane::result)
                .filter(result -> result != null && result.status() == SolverResult.Status.OPTIMAL)
                .findFirst().orElse(null);
        if (racers.stream().anyMatch(racer -> racer.result() == null)) return;
        flyover.start();
        var ranked = racers.stream().filter(racer -> racer.result().hasTour())
                .sorted(Comparator.comparingLong((RunPane racer) -> racer.result().cost())
                        .thenComparingLong(racer -> racer.result().elapsedNanos())).toList();
        if (ranked.isEmpty()) {
            podium.setText("Nenhum dos dois voltou com um ciclo completo.");
            return;
        }
        var text = new ArrayList<String>();
        for (int i = 0; i < ranked.size(); i++) {
            var racer = ranked.get(i);
            var result = racer.result();
            String quality = result.status() == SolverResult.Status.OPTIMAL ? "ótimo comprovado"
                    : exact != null && exact.cost() == result.cost() ? "igual ao ótimo" : "sem prova";
            text.add((i + 1) + "º " + racer.kind().nickname() + "  " + result.cost() + " km  ·  "
                    + Measurements.milliseconds(result.elapsedNanos()) + "  ·  " + quality);
        }
        podium.setText(String.join("     /     ", text));
    }

    private Graph exampleGraph(Example example) {
        return switch (example) {
            case FIVE -> Examples.five();
            case EIGHTEEN -> Examples.eighteen();
            case RANDOM -> randomGraph;
            case EDITED -> edited;
        };
    }

    private void applyEditor(Graph graph) {
        edited = graph;
        configuring = true;
        examples.setValue(Example.EDITED);
        configuring = false;
        updateGraph(graph);
        tabs.getSelectionModel().select(missionTab);
    }

    private void updateGraph(Graph updated) {
        graph = updated;
        configuring = true;
        origin = 0;
        origins.getItems().setAll(graph.vertices().stream().map(Graph.Vertex::name).toList());
        origins.getSelectionModel().selectFirst();
        configuring = false;
        refreshRuns();
    }

    private void refreshRuns() {
        refreshMission();
        refreshRace();
    }

    private void refreshMission() {
        mission.configure(graph, origin, algorithms.getValue());
        int low = graph.lowDegreeVertex();
        mapInfo.setText(graph.size() + " pontos · " + graph.edges().size() + " estradas");
        narrator.setText(low >= 0
                ? "O ponto " + graph.vertex(low).name() + " tem grau menor que dois. Faltam estradas para fechar um ciclo."
                : "Saio da toca " + graph.vertex(origin).name() + ", armo uma caixa em cada ponto e volto para esperar o Papa-Léguas.");
    }

    private void refreshRace() {
        flyover.reset();
        for (var kind : SolverKind.values()) {
            if (racers.size() > kind.ordinal()) racers.get(kind.ordinal()).configure(graph, origin, kind);
        }
        raceInfo.setText(examples.getValue() + "  ·  Toca " + graph.vertex(origin).name()
                + "  ·  apenas estradas do mapa");
        podium.setText("Largada simultânea. O menor custo válido lidera o pódio.");
    }

    private Duration deadline() { return Duration.ofSeconds(timeout.getValue()); }

    private void randomDialog() {
        var dialog = new Dialog<Graph>();
        dialog.initOwner(stage);
        dialog.setTitle("Gerador de mapas conectados");
        var count = new Spinner<Integer>(3, 200, 7);
        var density = new Slider(0, 1, .65);
        density.setShowTickLabels(true);
        density.setMajorTickUnit(.25);
        var seed = new TextField("42");
        var euclidean = new CheckBox("Pesos euclidianos");
        euclidean.setSelected(true);
        var body = new VBox(12, field("Número de pontos", count), field("Densidade de estradas extras", density),
                field("Semente (inteiro)", seed), euclidean);
        body.setPadding(new Insets(14));
        dialog.getDialogPane().setContent(body);
        var accept = new javafx.scene.control.ButtonType("Gerar mapa", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(accept, javafx.scene.control.ButtonType.CANCEL);
        seed.textProperty().addListener((property, before, after) -> {
            boolean invalid;
            try { Long.parseLong(after.strip()); invalid = false; }
            catch (NumberFormatException error) { invalid = true; }
            dialog.getDialogPane().lookupButton(accept).setDisable(invalid);
        });
        dialog.setResultConverter(button -> button == accept
                ? Examples.random(count.getValue(), density.getValue(), Long.parseLong(seed.getText().strip()),
                        euclidean.isSelected()) : null);
        dialog.showAndWait().ifPresent(value -> {
            randomGraph = value;
            configuring = true;
            examples.setValue(Example.RANDOM);
            configuring = false;
            updateGraph(value);
        });
    }

    private void updateTheme() {
        boolean dark = night.isSelected();
        if (dark && !root.getStyleClass().contains("night")) root.getStyleClass().add("night");
        if (!dark) root.getStyleClass().remove("night");
        useAtlanta(dark);
        mission.map().environment(dark);
        for (var racer : racers) racer.map().environment(dark);
        if (editor != null) editor.environment(dark);
    }

    private void useAtlanta(boolean dark) {
        try {
            var theme = Class.forName("atlantafx.base.theme.Primer" + (dark ? "Dark" : "Light"));
            String sheet = (String) theme.getMethod("getUserAgentStylesheet").invoke(theme.getConstructor().newInstance());
            Application.setUserAgentStylesheet(sheet);
        } catch (ReflectiveOperationException ignored) {
            Application.setUserAgentStylesheet(Application.STYLESHEET_MODENA);
        }
    }

    private void startTimer() {
        timer = new AnimationTimer() {
            private long previous;

            @Override public void handle(long now) {
                double delta = previous == 0 ? 0 : Math.min(.06, (now - previous) / 1e9);
                previous = now;
                var selected = tabs.getSelectionModel().getSelectedItem();
                double rate = speed.getValue();
                mission.frame(now, selected == missionTab ? delta : 0, rate);
                for (var racer : racers) racer.frame(now, selected == raceTab ? delta : 0, rate);
                if (selected == raceTab) flyover.frame(delta * rate);
            }
        };
        timer.start();
    }

    @Override public void stop() {
        if (timer != null) timer.stop();
        sounds.close();
        workers.shutdownNow();
    }
}
