package org.example.ui.view;

import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import org.example.algorithm.trace.TraceEvent;
import org.example.model.Graph;
import org.example.ui.sprites.DesertArt;

import java.util.BitSet;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Mapa com cenário e estradas estáticos e um segundo Canvas para o traço animado. */
public final class DesertMap extends Region {
    private static final List<Double> LABEL_POSITIONS = List.of(.50, .40, .60, .32, .68);
    private static final Color ACTIVE = Color.web("#FFD23F");
    private static final Color BEST = Color.web("#2ECC71");
    private static final Color ERROR = Color.web("#E74C3C");
    private static final Color BLUE = Color.web("#56B4E9");
    private final Canvas base = new Canvas();
    private final Canvas overlay = new Canvas();
    private final DesertArt art = new DesertArt();
    private final BitSet traps = new BitSet();
    private final boolean compact;
    private Graph graph;
    private int origin;
    private boolean night;
    private boolean moving;
    private Color scarf = ACTIVE;
    private double zoom = 1;
    private double panX;
    private double panY;
    private double lastX;
    private double lastY;
    private double downX;
    private double downY;
    private int downVertex = -1;
    private int selection = -1;
    private TraceEvent event;
    private double eventStart;
    private double time;
    private double finish = -30;
    private double lastDraw = Double.NaN;
    private List<Integer> route = List.of();
    private List<Integer> repeated = List.of();
    private boolean optimal;
    private boolean instantRoute;
    private boolean doubt;
    private String ending = "";
    private Consumer<Point2D> click;
    private BiConsumer<Integer, Integer> road;

    public DesertMap(boolean compact) {
        this.compact = compact;
        setMinSize(180, 160);
        setPrefSize(800, 485);
        setAccessibleText("Mapa do deserto. Use a roda para ampliar e arraste para deslocar.");
        var clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        clip.setArcWidth(22);
        clip.setArcHeight(22);
        setClip(clip);
        getChildren().addAll(base, overlay);
        setOnScroll(event -> {
            double next = Math.clamp(zoom * Math.pow(1.002, event.getDeltaY()), .65, 5);
            panX = event.getX() - (event.getX() - panX) * next / zoom;
            panY = event.getY() - (event.getY() - panY) * next / zoom;
            zoom = next;
            redraw();
            event.consume();
        });
        setOnMousePressed(event -> {
            requestFocus();
            downX = lastX = event.getX();
            downY = lastY = event.getY();
            downVertex = hit(downX, downY);
        });
        setOnMouseDragged(event -> {
            if (road == null || downVertex < 0 || event.isSecondaryButtonDown()) {
                panX += event.getX() - lastX;
                panY += event.getY() - lastY;
                redraw();
            }
            lastX = event.getX();
            lastY = event.getY();
        });
        setOnMouseReleased(event -> {
            if (event.getButton() != MouseButton.PRIMARY) return;
            double distance = Math.hypot(event.getX() - downX, event.getY() - downY);
            if (distance < 5 && click != null) click.accept(new Point2D(event.getX(), event.getY()));
            else if (road != null && downVertex >= 0 && hit(event.getX(), event.getY()) >= 0
                    && hit(event.getX(), event.getY()) != downVertex) {
                road.accept(downVertex, hit(event.getX(), event.getY()));
            }
        });
    }

    public void interactions(Consumer<Point2D> click, BiConsumer<Integer, Integer> road) {
        this.click = click;
        this.road = road;
        setFocusTraversable(click != null);
    }

    public void graph(Graph graph, int origin) {
        this.graph = graph;
        this.origin = origin;
        selection = -1;
        reset();
    }

    public void environment(boolean night) {
        this.night = night;
        redraw();
    }

    public void resetCamera() {
        panX = panY = 0;
        zoom = 1;
        redraw();
    }

    public void reset() {
        traps.clear();
        time = 0;
        event = null;
        moving = false;
        route = List.of();
        repeated = List.of();
        optimal = instantRoute = doubt = false;
        finish = -30;
        ending = "";
        redraw();
    }

    public void scarf(Color color) { scarf = color; }
    public void moving(boolean value) { moving = value; }
    public void highlight(int vertex) { selection = vertex; drawOverlay(); }

    public void event(TraceEvent value) {
        event = value;
        eventStart = time;
        if (event.type() == TraceEvent.Type.VISIT_NODE && event.to() >= 0) traps.set(event.to());
        drawOverlay();
    }

    public void finish(List<Integer> path, boolean isOptimal, String label) {
        setRoute(path, isOptimal);
        moving = false;
        event = null;
        finish = time;
        ending = label;
        drawOverlay();
    }

    private void setRoute(List<Integer> path, boolean isOptimal) {
        route = List.copyOf(path);
        optimal = isOptimal;
        traps.clear();
        BitSet visited = new BitSet();
        BitSet repeat = new BitSet();
        for (int i = 0; i < route.size(); i++) {
            int vertex = route.get(i);
            if (visited.get(vertex) && !(i == route.size() - 1 && vertex == origin)) repeat.set(vertex);
            visited.set(vertex);
            traps.set(vertex);
        }
        repeated = repeat.stream().boxed().toList();
    }

    public void revealRoute() {
        instantRoute = true;
        drawOverlay();
    }

    public void ending(String label) {
        ending = label;
        drawOverlay();
    }

    public void showDoubt() {
        doubt = true;
        drawOverlay();
    }

    public void frame(double seconds) {
        time = seconds;
        if (seconds == lastDraw) return;
        if (moving || finish + 4 > time || event != null && time - eventStart < .7) drawOverlay();
    }

    public int hit(double px, double py) {
        if (graph == null) return -1;
        int result = -1;
        double best = 28 * iconScale();
        for (int i = 0; i < graph.size(); i++) {
            double distance = Math.hypot(px - x(i), py - y(i));
            if (distance < best) {
                result = i;
                best = distance;
            }
        }
        return result;
    }

    public Point2D normalized(double px, double py) {
        return new Point2D(Math.clamp(((px - panX) / zoom / getWidth() - .055) / .89, 0, 1),
                Math.clamp(((py - panY) / zoom / getHeight() - .27) / .65, 0, 1));
    }

    @Override protected void layoutChildren() {
        if (base.getWidth() != getWidth() || base.getHeight() != getHeight()) {
            base.setWidth(getWidth());
            base.setHeight(getHeight());
            overlay.setWidth(getWidth());
            overlay.setHeight(getHeight());
            redraw();
        }
    }

    private double x(int i) { return (.055 + .89 * graph.vertex(i).x()) * getWidth() * zoom + panX; }
    private double y(int i) { return (.27 + .65 * graph.vertex(i).y()) * getHeight() * zoom + panY; }

    private double iconScale() {
        double size = compact ? .62 : 1;
        if (graph.size() > 24) size *= .68;
        return Math.clamp(size * zoom, .4, 1.7);
    }

    private void redraw() {
        if (base.getWidth() < 1 || base.getHeight() < 1) return;
        var g = base.getGraphicsContext2D();
        art.background(g, base.getWidth(), base.getHeight(), night, panX);
        if (graph != null) drawGraph(g);
        drawOverlay();
    }

    private void drawGraph(GraphicsContext g) {
        boolean dense = graph.edges().size() > 100;
        g.setStroke(night ? Color.web("#D4B8A9") : DesertArt.SOIL);
        g.setGlobalAlpha(dense ? .22 : .68);
        g.setLineWidth(dense ? 1 : 2.3);
        g.setLineDashes(7, 6);
        for (var edge : graph.edges()) {
            segment(g, edge.from(), edge.to(), 1, graph.directed());
        }
        g.setLineDashes();
        g.setGlobalAlpha(1);
        if (!dense || zoom >= 2.5) {
            var labels = new java.util.ArrayList<Point2D>();
            for (var edge : graph.edges()) drawWeight(g, edge, labels);
        }
        for (int i = 0; i < graph.size(); i++) drawLandmark(g, i);
    }

    private void drawWeight(GraphicsContext g, Graph.Edge edge, List<Point2D> labels) {
        double[] line = coordinates(edge.from(), edge.to(), graph.directed());
        double scale = Math.clamp(iconScale(), .66, 1.2);
        Point2D location = new Point2D((line[0] + line[2]) / 2, (line[1] + line[3]) / 2);
        for (double fraction : LABEL_POSITIONS) {
            Point2D candidate = new Point2D(lerp(line[0], line[2], fraction), lerp(line[1], line[3], fraction));
            if (labels.stream().noneMatch(point -> point.distance(candidate) < 22 * scale)) {
                location = candidate;
                break;
            }
        }
        labels.add(location);
        g.save();
        g.translate(location.getX(), location.getY());
        g.scale(scale, scale);
        art.badge(g, 0, 0, Integer.toString(edge.weight()), Color.web("#E8C293"));
        g.restore();
    }

    private void drawLandmark(GraphicsContext g, int i) {
        int icon = i == origin ? -1 : (i < origin ? i : i - 1) % 13;
        art.landmark(g, x(i), y(i), iconScale(), icon, graph.vertex(i).name());
    }

    private double[] coordinates(int from, int to, boolean directed) {
        double x0 = x(from);
        double y0 = y(from);
        double x1 = x(to);
        double y1 = y(to);
        if (directed && graph.weight(to, from) != Graph.INF) {
            double length = Math.max(1, Math.hypot(x1 - x0, y1 - y0));
            double dx = (y1 - y0) * 8 / length;
            double dy = -(x1 - x0) * 8 / length;
            return new double[]{x0 + dx, y0 + dy, x1 + dx, y1 + dy};
        }
        return new double[]{x0, y0, x1, y1};
    }

    private void segment(GraphicsContext g, int from, int to, double fraction, boolean arrow) {
        if (from == to || from < 0 || to < 0) return;
        double[] xy = coordinates(from, to, graph.directed());
        g.strokeLine(xy[0], xy[1], lerp(xy[0], xy[2], fraction), lerp(xy[1], xy[3], fraction));
        if (arrow) {
            double angle = Math.atan2(xy[3] - xy[1], xy[2] - xy[0]);
            double px = lerp(xy[0], xy[2], .72);
            double py = lerp(xy[1], xy[3], .72);
            g.strokeLine(px, py, px - 10 * Math.cos(angle - .48), py - 10 * Math.sin(angle - .48));
            g.strokeLine(px, py, px - 10 * Math.cos(angle + .48), py - 10 * Math.sin(angle + .48));
        }
    }

    private void drawOverlay() {
        if (graph == null || overlay.getWidth() < 1) return;
        lastDraw = time;
        var g = overlay.getGraphicsContext2D();
        double w = overlay.getWidth();
        double h = overlay.getHeight();
        g.clearRect(0, 0, w, h);
        double age = time - finish;
        double progress = finish < 0 || instantRoute ? route.size() : Math.min(route.size(), age * Math.max(4, route.size() / 2.0));
        if (!route.isEmpty()) drawRoute(g, progress);
        if (selection >= 0) {
            g.setStroke(ACTIVE);
            g.setLineWidth(4);
            g.strokeOval(x(selection) - 22, y(selection) - 22, 44, 44);
        }
        double size = iconScale();
        for (int i = traps.nextSetBit(0); i >= 0; i = traps.nextSetBit(i + 1)) {
            art.trap(g, x(i) + 24 * size, y(i) + 4 * size, size * .73);
        }
        for (int vertex : repeated) {
            art.badge(g, x(vertex) + 21 * size, y(vertex) - 21 * size, "↻", BLUE);
        }
        if (event != null && moving) drawEvent(g, size);
        if (finish >= 0) drawEnding(g, w, h, age, progress, size);
        else if (moving && time % 5.4 > 4.5) {
            art.bird(g, w * ((time % 5.4 - 4.5) / .9), h * .23, size * .71, time * 50, true);
        } else if (!moving && event == null && route.isEmpty() && click == null) {
            art.coyote(g, Math.min(w - 32, x(origin) + 57 * size), y(origin) - 2, size, 0, false, 0, scarf, true);
        }
    }

    private void drawRoute(GraphicsContext g, double progress) {
        Color highlight = optimal ? BEST : ACTIVE;
        for (int i = 1; i < route.size() && i - 1 < progress; i++) {
            double fraction = Math.min(1, progress - i + 1);
            int from = route.get(i - 1);
            int to = route.get(i);
            g.setStroke(Color.web("#34283A", .75));
            g.setLineWidth(7.5);
            segment(g, from, to, fraction, false);
            g.setStroke(highlight);
            g.setLineWidth(4);
            if (!optimal) g.setLineDashes(8, 3);
            segment(g, from, to, fraction, graph.directed() && fraction == 1);
            g.setLineDashes();
            drawLandmark(g, to);
        }
    }

    private void drawEvent(GraphicsContext g, double size) {
        int to = event.to();
        if (to < 0) return;
        int from = event.from() < 0 ? to : event.from();
        double age = time - eventStart;
        double progress = Math.clamp(age * 6, 0, 1);
        double x = lerp(x(from), x(to), progress);
        double y = lerp(y(from), y(to), progress);
        boolean falling = event.type() == TraceEvent.Type.PRUNE;
        if (from != to && graph.weight(from, to) != Graph.INF) {
            g.setStroke(falling ? Color.web("#34283A", .43) : ACTIVE);
            g.setLineDashes(falling ? 2 : 8, falling ? 7 : 5);
            g.setLineWidth(falling ? 3 : 4);
            segment(g, from, to, 1, false);
            g.setLineDashes();
        }
        if (falling) {
            art.polygon(g, DesertArt.MESA, x - 27,y + 3, x + 2,y + 3, x - 3,y + 30, x - 31,y + 30);
            y += Math.min(48, age * age * 430);
            art.badge(g, x + 22, y - 32, "!", ERROR.brighter());
        }
        double tilt = falling ? progress * 38 : Math.sin(progress * Math.PI) * 16;
        art.dust(g, x, y, Math.min(1, age));
        art.coyote(g, x, y, size, time * 40, x(to) < x(from), tilt, scarf, falling);
        if (event.type() == TraceEvent.Type.NEW_BEST) {
            g.setFill(ACTIVE);
            g.fillOval(x - 7, y - 66 * size, 14, 15);
            g.setStroke(Color.WHITE);
            g.strokeLine(x - 6, y - 57 * size, x - 14, y - 63 * size);
        }
    }

    private void drawEnding(GraphicsContext g, double w, double h, double age, double progress, double size) {
        if (progress >= 0 && progress < route.size() - 1 && route.size() > 1) {
            int index = (int) progress;
            double fraction = progress - index;
            int from = route.get(index);
            int to = route.get(index + 1);
            double px = lerp(x(from), x(to), fraction);
            double py = lerp(y(from), y(to), fraction);
            art.dust(g, px, py, fraction * .35);
            art.coyote(g, px, py, size, time * 42, x(to) < x(from), Math.sin(fraction * Math.PI) * 14, scarf, false);
        } else {
            double cx = x(origin) + 30 * size;
            double cy = y(origin);
            if (doubt) {
                art.landmark(g, cx + 8, cy + 21 * size, size, 9, "?");
                art.dust(g, cx + 12, cy - 42 * size, .25);
                art.badge(g, cx + 13, cy - 67 * size, "?", Color.WHITE);
            } else if (ending.startsWith("OPS") || ending.contains("escapou")) {
                art.badge(g, cx + 14, cy - 46 * size, "OPS", Color.web("#FFD7A8"));
            }
            art.coyote(g, cx, cy, size, 0, false, doubt ? -11 : 0, scarf, true);
        }
        double birdTime = age - (route.isEmpty() ? 0 : 1.75);
        if (birdTime >= 0 && birdTime < 1.6) {
            double birdX = (w + 120) * (1 - Math.pow(1 - birdTime / 1.6, 2.0)) - 60;
            art.dust(g, birdX - 20, h * .23, birdTime * .35);
            art.bird(g, birdX, h * .23, size * .85, time * 50, birdTime < 1.15);
            art.badge(g, Math.clamp(birdX + 6, 42, Math.max(42, w - 42)), h * .09, "BIP BIP!", Color.WHITE);
        }
        if (optimal && birdTime > .45 && birdTime < 2.1) {
            for (int i = 0; i < 25; i++) {
                g.setFill(switch (i % 3) { case 0 -> ACTIVE; case 1 -> BLUE; default -> BEST; });
                double cx = w * (.15 + (i * 37 % 71) / 100.0) + Math.sin(birdTime * 4 + i) * 13;
                g.fillRect(cx, h * .06 + birdTime * (12 + i % 9 * 6) + i % 3 * 8, 4, 7);
            }
        }
        if (!ending.isBlank()) {
            double boxWidth = Math.min(w - 14, ending.length() * 9.5 + 20);
            g.setFill(Color.web("#322124", .92));
            g.fillRoundRect((w - boxWidth) / 2, h - 37, boxWidth, 28, 11, 11);
            g.setFill(Color.web("#FFF4DA"));
            g.setFont(Font.font("System", FontWeight.BOLD, 13));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(ending, w / 2, h - 18, boxWidth - 8);
        }
    }

    private double lerp(double a, double b, double fraction) { return a + (b - a) * fraction; }
}
