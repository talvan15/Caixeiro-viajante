package org.example.ui.view;

import javafx.geometry.Point2D;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.model.Graph;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.example.ui.view.Controls.*;

/** Editor de estradas com seleção por clique. */
public final class EditorView extends VBox {
    private final DesertMap map = new DesertMap(false);
    private final Label info = label("", "description");
    private Graph graph;
    private int selected = -1;

    public EditorView(Consumer<Graph> apply) {
        super(12);
        getStyleClass().add("screen");
        map.interactions(this::point, this::road);
        var blank = button("Novo mapa", this::newMap);
        var remove = button("Remover ponto", this::remove);
        var use = primary("Usar na missão", () -> apply.accept(graph));
        var toolbar = new javafx.scene.layout.FlowPane(8, 8, blank, remove, use);
        VBox.setVgrow(map, Priority.ALWAYS);
        getChildren().setAll(label("Editor de estradas", "page-title"),
                label("Clique no chão para criar um ponto. Arraste entre pontos para traçar uma estrada. "
                        + "Delete remove o ponto selecionado.", "description"),
                toolbar, map, info);
        map.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DELETE) remove();
        });
        newMap();
    }

    private void newMap() {
        selected = -1;
        update(new Graph(List.of(new Graph.Vertex("1", .35, .52)), List.of(), false));
        map.resetCamera();
    }

    private void update(Graph graph) {
        this.graph = graph;
        map.graph(graph, 0);
        map.highlight(selected);
        updateInfo();
    }

    private void updateInfo() {
        info.setText(graph.size() + " pontos · " + graph.edges().size()
                + (graph.directed() ? " arcos" : " estradas")
                + (selected < 0 ? "" : " · ponto " + graph.vertex(selected).name() + " selecionado"));
    }

    private void point(Point2D screen) {
        int hit = map.hit(screen.getX(), screen.getY());
        if (hit >= 0) {
            selected = hit;
            map.highlight(selected);
            updateInfo();
            return;
        }
        if (graph.size() == 200) {
            info.setText("O mapa já tem o limite de 200 pontos.");
            return;
        }
        var at = map.normalized(screen.getX(), screen.getY());
        var vertices = new ArrayList<>(graph.vertices());
        var names = vertices.stream().map(Graph.Vertex::name).collect(java.util.stream.Collectors.toSet());
        int id = 1;
        while (names.contains(Integer.toString(id))) id++;
        vertices.add(new Graph.Vertex(Integer.toString(id), at.getX(), at.getY()));
        selected = vertices.size() - 1;
        update(new Graph(vertices, graph.edges(), graph.directed()));
    }

    private void road(int from, int to) {
        long previous = graph.weight(from, to);
        var dialog = new TextInputDialog(previous == Graph.INF ? "10" : Long.toString(previous));
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("Peso da estrada");
        dialog.setHeaderText(graph.vertex(from).name() + (graph.directed() ? " → " : " — ") + graph.vertex(to).name());
        dialog.setContentText("Distância em km");
        dialog.showAndWait().ifPresent(input -> {
            try {
                int weight = Integer.parseInt(input.strip());
                var edges = new ArrayList<>(graph.edges());
                edges.removeIf(edge -> edge.from() == from && edge.to() == to
                        || !graph.directed() && edge.from() == to && edge.to() == from);
                edges.add(new Graph.Edge(from, to, weight));
                update(new Graph(graph.vertices(), edges, graph.directed()));
            } catch (IllegalArgumentException error) {
                info.setText("Informe uma distância inteira entre 0 e " + Integer.MAX_VALUE + ".");
            }
        });
    }

    private void remove() {
        if (selected < 0) return;
        if (graph.size() == 1) {
            info.setText("Mantenha pelo menos um ponto para a toca.");
            return;
        }
        var vertices = new ArrayList<>(graph.vertices());
        vertices.remove(selected);
        var edges = new ArrayList<Graph.Edge>();
        for (var edge : graph.edges()) {
            if (edge.from() == selected || edge.to() == selected) continue;
            edges.add(new Graph.Edge(edge.from() - (edge.from() > selected ? 1 : 0),
                    edge.to() - (edge.to() > selected ? 1 : 0), edge.weight()));
        }
        selected = -1;
        update(new Graph(vertices, edges, graph.directed()));
    }


    public void environment(boolean night) { map.environment(night); }
}
