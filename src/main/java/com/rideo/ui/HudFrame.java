package com.rideo.ui;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.PathElement;
import javafx.scene.shape.Circle;
import java.util.ArrayList;
import java.util.List;

/**
 * Full-window obsidian HUD frame: a dark ring with a chamfered inner viewport,
 * top/bottom centre notches, corner crosshairs and side tick rails.
 * Purely decorative and mouse-transparent.
 */
public final class HudFrame extends Pane {

    /** Ring thickness. */
    public static final double M = 14;
    /** Chamfer size of the inner corners. */
    public static final double C = 30;
    /** Top notch width / bottom notch width / notch depth / slant. */
    public static final double TOP_W = 230;
    public static final double BOTTOM_W = 400;
    public static final double DEPTH = 28;
    public static final double SLANT = 18;

    private static final Color OBSIDIAN = Color.web("#03060B");
    private static final Color EDGE = Color.web("#9DB8E8", 0.38);
    private static final Color MARK = Color.web("#B9C9E6", 0.85);

    private final Path ring = new Path();
    private final Path edge = new Path();
    private final Pane marks = new Pane();

    public HudFrame() {
        setMouseTransparent(true);
        setPickOnBounds(false);
        ring.setFillRule(FillRule.EVEN_ODD);
        ring.setFill(OBSIDIAN);
        ring.setStroke(null);
        edge.setFill(null);
        edge.setStroke(EDGE);
        edge.setStrokeWidth(1);
        marks.setMouseTransparent(true);
        getChildren().addAll(ring, edge, marks);
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double h = getHeight();
        List<PathElement> outer = new ArrayList<>(List.of(
            new MoveTo(0, 0), new LineTo(w, 0), new LineTo(w, h), new LineTo(0, h), new ClosePath()));
        List<PathElement> inner = inner(w, h);
        List<PathElement> both = new ArrayList<>(outer);
        both.addAll(inner);
        ring.getElements().setAll(both);
        edge.getElements().setAll(inner);
        drawMarks(w, h);
    }

    private static List<PathElement> inner(double w, double h) {
        double cx = w / 2;
        double tl = cx - TOP_W / 2;
        double tr = cx + TOP_W / 2;
        double bl = cx - BOTTOM_W / 2;
        double br = cx + BOTTOM_W / 2;
        List<PathElement> p = new ArrayList<>();
        p.add(new MoveTo(M + C, M));
        p.add(new LineTo(tl, M));
        p.add(new LineTo(tl + SLANT, M + DEPTH));
        p.add(new LineTo(tr - SLANT, M + DEPTH));
        p.add(new LineTo(tr, M));
        p.add(new LineTo(w - M - C, M));
        p.add(new LineTo(w - M, M + C));
        p.add(new LineTo(w - M, h - M - C));
        p.add(new LineTo(w - M - C, h - M));
        p.add(new LineTo(br, h - M));
        p.add(new LineTo(br - SLANT, h - M - DEPTH));
        p.add(new LineTo(bl + SLANT, h - M - DEPTH));
        p.add(new LineTo(bl, h - M));
        p.add(new LineTo(M + C, h - M));
        p.add(new LineTo(M, h - M - C));
        p.add(new LineTo(M, M + C));
        p.add(new ClosePath());
        return p;
    }

    private void drawMarks(double w, double h) {
        marks.getChildren().clear();
        double o = 5;
        double L = 11;
        // outer corner crosshair brackets
        corner(o, o, L, 1, 1);
        corner(w - o, o, L, -1, 1);
        corner(o, h - o, L, 1, -1);
        corner(w - o, h - o, L, -1, -1);
        // little plus marks at the inner chamfer corners
        plus(M + C + 10, M + 10);
        plus(w - M - C - 10, M + 10);
        plus(M + C + 10, h - M - 10);
        plus(w - M - C - 10, h - M - 10);
        // side rails with end dots
        rail(M + 9, h * 0.38, h * 0.62);
        rail(w - M - 9, h * 0.38, h * 0.62);
    }

    private void corner(double x, double y, double len, int dx, int dy) {
        marks.getChildren().addAll(line(x, y, x + dx * len, y), line(x, y, x, y + dy * len));
    }

    private void plus(double x, double y) {
        marks.getChildren().addAll(line(x - 4, y, x + 4, y), line(x, y - 4, x, y + 4));
    }

    private void rail(double x, double y1, double y2) {
        marks.getChildren().addAll(line(x, y1, x, y2), dot(x, y1), dot(x, y2));
    }

    private Line line(double x1, double y1, double x2, double y2) {
        Line l = new Line(x1, y1, x2, y2);
        l.setStroke(MARK);
        l.setStrokeWidth(1);
        return l;
    }

    private Circle dot(double x, double y) {
        Circle c = new Circle(x, y, 2, MARK);
        return c;
    }
}
