package org.example.ui.sprites;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.Random;

/** Cenário e personagens vetoriais originais, com substituição opcional por PNG. */
public final class DesertArt {
    public static final Color SAND = Color.web("#E9B872");
    public static final Color SOIL = Color.web("#5B3A29");
    public static final Color MESA = Color.web("#A3472B");
    private static final Color CACTUS = Color.web("#4F8A3C");
    private static final Color CLAY = Color.web("#C65D3B");
    private static final Color SKY = Color.web("#6EC1E4");
    private static final Color INK = Color.web("#312120");
    private static final Color CREAM = Color.web("#FFF5DB");
    private static final Color BLUE = Color.web("#227CAD");
    private static final Color GOLD = Color.web("#FFD23F");
    private final Image coyote = load("coiote");
    private final Image bird = load("papa-leguas");

    private Image load(String filename) {
        var url = getClass().getResource("/sprites/" + filename + ".png");
        if (url == null) return null;
        var image = new Image(url.toExternalForm());
        return image.isError() ? null : image;
    }

    public void background(GraphicsContext g, double w, double h, boolean night, double parallax) {
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, night ? Color.web("#151735") : SKY),
                new Stop(.38, night ? Color.web("#675485") : Color.web("#FFCB95")),
                new Stop(.39, night ? Color.web("#514562") : SAND),
                new Stop(1, night ? Color.web("#342B47") : Color.web("#D49B56"))));
        g.fillRect(0, 0, w, h);
        var random = new Random(167);
        if (night) {
            for (int i = 0; i < 64; i++) {
                g.setFill(i % 6 == 0 ? CREAM : Color.rgb(245, 231, 248, .5));
                double radius = i % 6 == 0 ? 2.5 : 1.2;
                g.fillOval(random.nextDouble() * w, random.nextDouble() * h * .32, radius, radius);
            }
        }
        double sun = Math.min(w, h) * .13;
        g.setFill(night ? Color.web("#D1C6EF") : Color.web("#FFD88F"));
        g.fillOval(w * .78, h * .07, sun, sun);
        if (night) {
            g.setFill(Color.web("#252141"));
            g.fillOval(w * .78 + sun * .27, h * .05, sun * .92, sun * .92);
        }
        g.save();
        g.scale(w / 900, h / 550);
        g.translate(parallax * .09, 0);
        polygon(g, night ? Color.web("#514267") : Color.web("#DB9178"),
                -120,218, 35,140, 95,137, 127,152, 170,152, 218,197, 265,177, 300,157,
                410,157, 470,190, 520,197, 547,164, 625,155, 680,190, 780,185, 850,150, 1010,145, 1020,241, -120,241);
        g.translate(parallax * .12, 0);
        polygon(g, night ? Color.web("#412E57") : MESA, -140,240, 32,196, 67,184, 85,153, 164,150,
                200,180, 218,189, 244,229, 563,235, 654,191, 689,133, 765,133, 784,152, 819,149,
                854,180, 926,194, 1030,238);
        polygon(g, night ? Color.web("#554068") : CLAY, 658,211, 689,133, 765,133, 754,161, 724,170, 708,205);
        polygon(g, night ? Color.web("#60466A") : CLAY, 52,215, 85,153, 164,150, 155,175, 112,179, 94,206);
        g.restore();
        g.setFill(night ? Color.web("#675477") : Color.web("#F2C788"));
        g.beginPath();
        g.moveTo(0, h * .44);
        g.bezierCurveTo(w * .33, h * .31, w * .45, h * .55, w, h * .38);
        g.lineTo(w, h * .53);
        g.bezierCurveTo(w * .72, h * .61, w * .31, h * .44, 0, h * .58);
        g.closePath();
        g.fill();
        for (int i = 0; i < 1200; i++) {
            g.setFill(i % 3 == 0 ? Color.rgb(72, 47, 35, .15) : Color.rgb(255, 241, 198, .20));
            g.fillOval(random.nextDouble() * w, (.43 + random.nextDouble() * .57) * h, 1 + i % 3, 1);
        }
        for (int i = 0; i < 19; i++) {
            double x = random.nextDouble() * w;
            double y = (.49 + random.nextDouble() * .5) * h;
            g.setStroke(night ? Color.web("#A18DAB", .52) : Color.web("#A97242", .48));
            g.strokeLine(x, y, x + 10 + i % 5, y - 1);
            g.strokeLine(x + 5, y + 4, x + 12, y + 3);
        }
    }

    public void landmark(GraphicsContext g, double x, double y, double size, int index, String name) {
        g.save();
        g.translate(x, y);
        g.scale(size, size);
        g.setFill(Color.web("#51342A", .24));
        g.fillOval(-26, 5, 52, 12);
        g.setLineWidth(3);
        switch (index) {
            case -1 -> {
                polygon(g, MESA, -26,7, -20,-11, -12,-23, 11,-26, 23,-15, 28,7);
                polygon(g, CLAY, -26,7, -20,-11, -12,-23, 11,-26, 4,-17, -10,-16, -19,7);
                g.setFill(INK);
                g.fillArc(-14, -14, 28, 41, 0, 180, javafx.scene.shape.ArcType.ROUND);
            }
            case 0, 9 -> cactus(g, index == 9);
            case 1 -> {
                polygon(g, MESA, -25,8, -16,-15, 13,-15, 26,8);
                polygon(g, CLAY, -15,-15, 13,-15, 18,-6, -19,-6);
            }
            case 2 -> {
                g.setFill(CLAY);
                g.fillRoundRect(-16, -6, 32, 15, 4, 4);
                g.setFill(INK);
                g.fillOval(-16,-10,32,9);
                g.setStroke(SOIL);
                g.strokePolyline(new double[]{-15,-15,0,15,15}, new double[]{3,-22,-29,-22,3}, 5);
                g.strokeLine(0,-22,0,-6);
            }
            case 3 -> {
                g.setStroke(SOIL);
                g.strokePolyline(new double[]{-13,0,13,-8,8},
                        new double[]{8,-28,8,-2,-2}, 5);
                g.setFill(CREAM);
                for (int blade = 0; blade < 4; blade++) {
                    g.save();
                    g.translate(0,-24);
                    g.rotate(blade * 90 + 22);
                    g.fillRect(2,-2,15,5);
                    g.restore();
                }
            }
            case 4 -> {
                g.setStroke(MESA);
                g.setLineWidth(8);
                g.strokeArc(-18,-22,36,40,0,180,javafx.scene.shape.ArcType.OPEN);
                g.strokeLine(-18,-3,-18,8);
                g.strokeLine(18,-3,18,8);
            }
            case 5 -> {
                g.setFill(CLAY);
                g.fillRoundRect(-12,-26,24,34,5,5);
                g.setFill(CREAM);
                g.fillRect(-8,-21,16,11);
                g.setStroke(INK);
                g.strokeArc(10,-23,15,26,-100,190,javafx.scene.shape.ArcType.OPEN);
            }
            case 6 -> {
                polygon(g, MESA, -27,8, -22,-8, -14,-8, -8,8);
                polygon(g, MESA, 9,8, 16,-8, 22,-8, 27,8);
                g.setStroke(SOIL);
                g.strokeLine(-23,-9,23,-9);
                g.strokeLine(-23,0,23,0);
                for (int i = -21; i <= 21; i += 7) g.strokeLine(i,-9,i,1);
            }
            case 7 -> {
                g.setFill(CLAY);
                g.fillRect(-21,-21,42,29);
                g.setFill(SOIL);
                g.fillRect(-24,-24,48,8);
                g.fillRect(-6,-8,12,16);
                g.setFill(CREAM);
                g.fillRect(-17,-10,7,7);
                g.fillRect(10,-10,7,7);
            }
            case 8 -> {
                g.setFill(CREAM);
                g.fillRoundRect(-13,-17,26,21,12,12);
                polygon(g, CREAM, -11,-10, -25,-15, -21,-6, -10,-3);
                polygon(g, CREAM, 11,-10, 25,-15, 21,-6, 10,-3);
                g.setFill(INK);
                g.fillOval(-9,-10,6,6);
                g.fillOval(3,-10,6,6);
            }
            case 10 -> {
                g.setStroke(SOIL);
                g.strokeLine(0,-22,0,8);
                polygon(g, CLAY, -18,-19, 14,-19, 22,-12, 14,-5, -18,-5);
            }
            case 11 -> {
                g.setStroke(MESA);
                for (int i = 0; i < 3; i++) g.strokeOval(-11 + i * 2,-15 - i * 2,22 - i * 3,24);
            }
            default -> {
                g.setFill(BLUE);
                g.fillOval(-24,-5,48,13);
                g.setStroke(CACTUS);
                g.strokePolyline(new double[]{-12,-10,-7,0,-7,-19}, new double[]{1,-16,-24,-19,-24,-19},6);
            }
        }
        badge(g, 0, 13, index == -1 ? "TOCA · " + name : name, index == -1 ? GOLD : CREAM);
        g.restore();
    }

    private void cactus(GraphicsContext g, boolean tall) {
        g.setStroke(CACTUS);
        g.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        g.setLineWidth(tall ? 12 : 9);
        g.strokeLine(0,5,0,tall ? -32 : -25);
        g.setLineWidth(6);
        g.strokePolyline(new double[]{0,-12,-14}, new double[]{-6,-9,-21}, 3);
        g.strokePolyline(new double[]{0,12,14}, new double[]{-2,-7,-17}, 3);
    }

    public void badge(GraphicsContext g, double x, double y, String text, Color paper) {
        double width = Math.max(21, 8 + text.length() * 7.4);
        g.setFill(INK);
        g.fillRoundRect(x - width / 2 - 1, y - 10, width + 2, 20, 5, 5);
        g.setFill(paper);
        g.fillRoundRect(x - width / 2, y - 10, width, 18, 4, 4);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(INK);
        g.setFont(Font.font("Monospaced", FontWeight.BOLD, 12));
        g.fillText(text, x, y + 4, width - 3);
    }

    public void trap(GraphicsContext g, double x, double y, double size) {
        g.save();
        g.translate(x, y);
        g.scale(size, size);
        g.setFill(SOIL);
        g.fillRect(-22,-15,44,24);
        g.setStroke(SAND);
        g.setLineWidth(2);
        g.strokeRect(-20,-13,40,20);
        g.strokeLine(-19,5,19,-11);
        g.setFill(CREAM);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(Font.font("System", FontWeight.BOLD, 7));
        g.fillText("CIA. DESERTO",0,1,40);
        g.restore();
    }

    public void coyote(GraphicsContext g, double x, double y, double size, double phase, boolean left,
                       double tilt, Color scarf, boolean look) {
        g.save();
        g.translate(x, y);
        g.rotate(tilt);
        g.scale(left ? -size : size, size);
        if (coyote != null) {
            g.drawImage(coyote, -47,-69,94,78);
        } else {
            double stride = Math.sin(phase) * 13;
            g.setStroke(INK);
            g.setLineWidth(6);
            g.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
            g.strokePolyline(new double[]{-11,-16+stride*.5,-20+stride}, new double[]{-15,-7,4}, 3);
            g.strokePolyline(new double[]{5,9-stride*.6,14-stride},new double[]{-14,-6,5},3);
            polygon(g, MESA, -16,-18, -35,-17, -51,-32, -45,-18, -31,-10, -12,-10);
            g.setFill(CLAY);
            g.fillOval(-20,-36,39,27);
            polygon(g, MESA, -7,-44, -19,-69, -9,-67, 3,-49);
            polygon(g, MESA, 4,-48, 6,-73, 13,-63, 14,-44);
            polygon(g, SAND, -9,-48, -15,-64, -8,-56, 0,-48);
            g.setFill(CLAY);
            g.fillOval(-10,-53,37,29);
            polygon(g, SAND, -4,-44, 16,-43, 40,-35, 33,-28, 1,-29);
            g.setFill(INK);
            g.fillOval(33,-38,11,8);
            g.setFill(CREAM);
            g.fillOval(4,-50,10,14);
            g.fillOval(13,-49,10,13);
            g.setFill(INK);
            g.fillOval(look ? 7 : 9,-45,4,7);
            g.fillOval(look ? 16 : 19,-45,4,7);
            polygon(g, scarf, -15,-33, 7,-29, 12,-23, -9,-24, -29,-16, -25,-22, -35,-24);
            g.setStroke(SOIL);
            g.setLineWidth(2);
            g.strokeLine(16,-30,28,-30);
        }
        g.restore();
    }

    public void bird(GraphicsContext g, double x, double y, double size, double phase, boolean blur) {
        g.save();
        g.translate(x, y);
        g.scale(size, size);
        if (blur) {
            g.setStroke(Color.web("#2D8BBE", .53));
            g.setLineWidth(3);
            g.strokeLine(-87,-18,-29,-18);
            g.strokeLine(-70,-30,-21,-30);
            g.strokeLine(-100,-9,-38,-9);
        }
        if (bird != null) {
            g.drawImage(bird,-58,-62,116,72);
        } else {
            polygon(g, BLUE, -11,-31, -54,-48, -45,-33, -62,-33, -36,-19, -12,-17);
            g.setFill(Color.web("#39AED8"));
            g.fillOval(-28,-37,49,25);
            g.fillOval(1,-55,29,27);
            polygon(g, BLUE, 0,-49, -8,-68, 8,-61, 1,-71, 16,-64, 18,-52);
            polygon(g, GOLD, 25,-47, 47,-40, 24,-34);
            g.setFill(CREAM);
            g.fillOval(15,-51,11,12);
            g.setFill(INK);
            g.fillOval(21,-49,5,7);
            g.setStroke(Color.web("#F8A238"));
            g.setLineWidth(4);
            double stride = Math.sin(phase) * 13;
            g.strokePolyline(new double[]{-7,-8+stride,-4+stride},new double[]{-19,-3,3},3);
            g.strokePolyline(new double[]{7,7-stride,12-stride},new double[]{-20,-5,3},3);
        }
        g.restore();
    }

    public void dust(GraphicsContext g, double x, double y, double time) {
        Color dust = Color.rgb(255, 226, 180, Math.max(0, .65 - time * .5));
        g.setFill(dust);
        for (int i = 0; i < 6; i++) {
            double r = 5 + i + time * 12;
            g.fillOval(x - i * (5 + time * 4) - r / 2, y - i % 3 * 5 - time * 11, r, r * .7);
        }
    }

    public void polygon(GraphicsContext g, Color fill, double... points) {
        g.setFill(fill);
        g.beginPath();
        g.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) g.lineTo(points[i], points[i + 1]);
        g.closePath();
        g.fill();
    }
}
