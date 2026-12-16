package org.example.ui.view;

import javafx.scene.canvas.Canvas;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import org.example.ui.sprites.DesertArt;

/** Travessia do Papa-Léguas sobre as duas pistas após o pódio. */
public final class RaceFlyover extends Region {
    private final Canvas canvas = new Canvas();
    private final DesertArt art = new DesertArt();
    private double elapsed = 2;

    public RaceFlyover() {
        setMouseTransparent(true);
        getChildren().add(canvas);
    }

    public void start() { elapsed = 0; }

    public void reset() {
        elapsed = 2;
        canvas.getGraphicsContext2D().clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
    }

    public void frame(double seconds) {
        if (elapsed >= 2 || seconds <= 0) return;
        elapsed += seconds;
        var draw = canvas.getGraphicsContext2D();
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        draw.clearRect(0, 0, width, height);
        if (elapsed >= 2) return;
        double x = (width + 130) * Math.min(1, elapsed / 1.64) - 65;
        double y = Math.min(height * .28, 119);
        art.dust(draw, x - 30, y, .2);
        art.bird(draw, x, y, .83, elapsed * 55, true);
        if (x > 60 && x < width - 45) art.badge(draw, x + 15, y - 64, "BIP BIP!", Color.WHITE);
    }

    @Override protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
    }
}
