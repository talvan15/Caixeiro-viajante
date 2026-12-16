package org.example.ui.view;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.example.algorithm.SolverKind;
import org.example.model.Graph;

import java.util.HashSet;
import java.util.List;

/** Componentes e convenções visuais compartilhados pelas telas. */
public final class Controls {
    private Controls() {}

    public static Label label(String text, String style) {
        var label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    public static Button button(String text, Runnable action) {
        var button = new Button(text);
        button.setOnAction(event -> action.run());
        return button;
    }

    public static Button primary(String text, Runnable action) {
        var button = button(text, action);
        button.getStyleClass().add("primary");
        return button;
    }

    public static VBox field(String title, Node control) {
        var name = label(title, "field-label");
        name.setLabelFor(control);
        if (control instanceof Region region) region.setMaxWidth(Double.MAX_VALUE);
        return new VBox(4, name, control);
    }

    public static VBox card(Node... contents) {
        var box = new VBox(10, contents);
        box.getStyleClass().add("card");
        return box;
    }

    public static HBox toolbar(Node... contents) {
        var box = new HBox(8, contents);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static Region spacer() {
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static ScrollPane scroller(Node node) {
        var pane = new ScrollPane(node);
        pane.setFitToWidth(true);
        pane.getStyleClass().add("page-scroll");
        return pane;
    }

    public static String path(Graph graph, List<Integer> route) {
        var builder = new StringBuilder();
        var seen = new HashSet<Integer>();
        for (int i = 0; i < route.size(); i++) {
            int vertex = route.get(i);
            if (i > 0) builder.append(" → ");
            builder.append(graph.vertex(vertex).name());
            if (!seen.add(vertex) && !(i == route.size() - 1 && vertex == route.getFirst())) builder.append(" ↻");
        }
        return builder.toString();
    }

    public static Color scarf(SolverKind kind) {
        return switch (kind) {
            case BRUTE -> Color.web("#E88B5A");
            case GENIUS -> Color.web("#F8D061");
        };
    }
}
