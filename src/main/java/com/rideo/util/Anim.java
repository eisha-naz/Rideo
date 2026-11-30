package com.rideo.util;

import java.util.List;
import javafx.animation.*;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.*;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Reusable motion design utilities across Rideo, including smooth reveals,
 * toast notifications, and the signature articulated Dustbin suction delete animation.
 */
public final class Anim {

    private static Pane overlayLayer;
    private static VBox toastContainer;
    private static volatile boolean animationsEnabled = true;

    private Anim() {
    }

    /**
     * Registers the top-level overlay pane used for toast alerts and dustbin delete animations.
     *
     * @param overlay transparent overlay pane layered over the active screen
     */
    public static void registerOverlay(Pane overlay) {
        overlayLayer = overlay;
        toastContainer = new VBox(10);
        toastContainer.setPickOnBounds(false);
        toastContainer.setAlignment(Pos.BOTTOM_RIGHT);
        toastContainer.setPadding(new Insets(0, 22, 18, 0));
        if (overlay instanceof StackPane sp) {
            StackPane.setAlignment(toastContainer, Pos.BOTTOM_RIGHT);
        }
        overlay.getChildren().add(toastContainer);
    }

    /**
     * Enables or disables decorative motion transitions (driven by {@code UserSettings}).
     *
     * @param enabled true to play full animations
     */
    public static void setAnimationsEnabled(boolean enabled) {
        animationsEnabled = enabled;
    }

    /**
     * Applies a subtle tactile lift and golden-violet border glow on mouse hover.
     *
     * @param n target node
     * @param scale hover scale factor
     * @param glow shadow tint color
     */
    public static void hover(Node n, double scale, Color glow) {
        Color rest = Color.rgb(6, 4, 12, .45);
        DropShadow ds = new DropShadow(12, 0, 5, rest);
        n.setEffect(ds);
        n.setOnMouseEntered(e -> {
            if (animationsEnabled) {
                hoverTo(n, ds, scale, 24, glow, -2.0);
            }
        });
        n.setOnMouseExited(e -> {
            if (animationsEnabled) {
                hoverTo(n, ds, 1.0, 12, rest, 0.0);
            }
        });
    }

    private static void hoverTo(Node n, DropShadow ds, double s, double r, Color c, double ty) {
        Interpolator ease = Interpolator.EASE_OUT;
        new Timeline(new KeyFrame(Duration.millis(180),
            new KeyValue(n.scaleXProperty(), s, ease),
            new KeyValue(n.scaleYProperty(), s, ease),
            new KeyValue(n.translateYProperty(), ty, ease),
            new KeyValue(ds.radiusProperty(), r, ease),
            new KeyValue(ds.colorProperty(), c))).play();
    }

    /**
     * Staggers child nodes smoothly upward into view.
     *
     * @param nodes ordered nodes to animate
     * @param startMs initial delay in milliseconds
     */
    public static void stagger(List<? extends Node> nodes, int startMs) {
        if (!animationsEnabled) {
            for (Node n : nodes) {
                n.setOpacity(1);
                n.setTranslateY(0);
            }
            return;
        }
        int i = 0;
        for (Node n : nodes) {
            n.setOpacity(0);
            n.setTranslateY(16);
            Duration d = Duration.millis(startMs + Math.min(i, 10) * 55);
            FadeTransition f = new FadeTransition(Duration.millis(340), n);
            f.setToValue(1);
            f.setDelay(d);
            TranslateTransition t = new TranslateTransition(Duration.millis(380), n);
            t.setToY(0);
            t.setDelay(d);
            t.setInterpolator(Interpolator.EASE_OUT);
            f.play();
            t.play();
            i++;
        }
    }

    /**
     * Gentle ambient breathing drift for background accent glows.
     *
     * @param n node to float
     * @param dx horizontal offset
     * @param dy vertical offset
     * @param sec cycle duration in seconds
     */
    public static void drift(Node n, double dx, double dy, double sec) {
        TranslateTransition t = new TranslateTransition(Duration.seconds(sec), n);
        t.setByX(dx);
        t.setByY(dy);
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        t.setInterpolator(Interpolator.EASE_BOTH);

        ScaleTransition s = new ScaleTransition(Duration.seconds(sec * 0.85), n);
        s.setByX(.14);
        s.setByY(.14);
        s.setAutoReverse(true);
        s.setCycleCount(Animation.INDEFINITE);
        s.setInterpolator(Interpolator.EASE_BOTH);

        t.play();
        s.play();
    }

    /**
     * Quick horizontal shake feedback for validation errors.
     *
     * @param n node to shake
     */
    public static void shake(Node n) {
        double[] xs = {-10, 10, -7, 7, -3, 3, 0};
        Timeline tl = new Timeline();
        for (int i = 0; i < xs.length; i++) {
            tl.getKeyFrames().add(new KeyFrame(
                Duration.millis(45 * (i + 1)),
                new KeyValue(n.translateXProperty(), xs[i])));
        }
        tl.play();
    }

    /**
     * Cross-slides two panels inside a form container.
     *
     * @param out exiting panel
     * @param in entering panel
     * @param dir direction (+1 or -1)
     */
    public static void slide(Node out, Node in, double dir) {
        in.setVisible(true);
        in.setOpacity(0);
        in.setTranslateX(38 * dir);
        FadeTransition fi = new FadeTransition(Duration.millis(260), in);
        fi.setToValue(1);
        TranslateTransition ti = new TranslateTransition(Duration.millis(300), in);
        ti.setToX(0);
        ti.setInterpolator(Interpolator.EASE_OUT);

        FadeTransition fo = new FadeTransition(Duration.millis(180), out);
        fo.setToValue(0);
        fo.setOnFinished(e -> out.setVisible(false));
        TranslateTransition to = new TranslateTransition(Duration.millis(200), out);
        to.setToX(-38 * dir);
        new ParallelTransition(fi, ti, fo, to).play();
    }

    /**
     * Counts a numeric label smoothly from 0 to a target integer.
     *
     * @param l target label
     * @param target final integer value
     */
    public static void counter(Labeled l, int target) {
        if (!animationsEnabled) {
            l.setText(String.valueOf(target));
            return;
        }
        SimpleDoubleProperty p = new SimpleDoubleProperty(0);
        p.addListener((o, a, b) -> l.setText(String.valueOf(b.intValue())));
        new Timeline(new KeyFrame(Duration.millis(750),
            new KeyValue(p, target, Interpolator.EASE_OUT))).play();
    }

    /**
     * Screen transition: old slips slightly left while new eases into place.
     *
     * @param root root stack pane
     * @param old previous screen node (nullable)
     * @param next incoming screen node
     */
    public static void swap(StackPane root, Node old, Node next) {
        next.setOpacity(0);
        next.setScaleX(.98);
        next.setScaleY(.98);
        next.setTranslateX(40);
        root.getChildren().add(next);
        if (toastContainer != null && toastContainer.getParent() == root) {
            toastContainer.toFront();
        }
        FadeTransition f = new FadeTransition(Duration.millis(320), next);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(360), next);
        t.setToX(0);
        t.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition s = new ScaleTransition(Duration.millis(360), next);
        s.setToX(1);
        s.setToY(1);
        ParallelTransition in = new ParallelTransition(f, t, s);
        if (old == null) {
            in.play();
            return;
        }
        FadeTransition fo = new FadeTransition(Duration.millis(210), old);
        fo.setToValue(0);
        TranslateTransition to = new TranslateTransition(Duration.millis(210), old);
        to.setToX(-40);
        ParallelTransition out = new ParallelTransition(fo, to);
        out.setOnFinished(e -> root.getChildren().remove(old));
        out.play();
        in.play();
    }

    /**
     * Displays a sleek animated Purple & Gold toast notification in the bottom-right corner.
     *
     * @param title toast heading
     * @param message toast body
     * @param accentType category tag (SUCCESS, BOOKING, RIDE, ERROR, etc.)
     */
    public static void toast(String title, String message, String accentType) {
        if (toastContainer == null) {
            return;
        }
        String iconCode = switch (accentType == null ? "" : accentType.toUpperCase()) {
            case "ERROR", "DISPUTE" -> "fth-alert-triangle";
            case "BOOKING" -> "fth-check-circle";
            case "COMMENT" -> "fth-message-circle";
            case "DELETE" -> "fth-trash-2";
            default -> "fth-bell";
        };
        Color iconColor = switch (accentType == null ? "" : accentType.toUpperCase()) {
            case "ERROR", "DISPUTE" -> Color.web("#FCA5A5");
            case "DELETE" -> Color.web("#6EE7B7");
            default -> Color.web("#6EE7B7");
        };

        FontIcon icon = new FontIcon(iconCode);
        icon.setIconColor(iconColor);
        icon.setIconSize(18);

        Label tLbl = new Label(title);
        tLbl.setStyle("-fx-text-fill: #F2F7FF; -fx-font-weight: 700; -fx-font-size: 12.5px;");
        Label mLbl = new Label(message);
        mLbl.setWrapText(true);
        mLbl.setMaxWidth(270);
        mLbl.setStyle("-fx-text-fill: #9FB4D6; -fx-font-size: 11.5px;");

        VBox textCol = new VBox(2, tLbl, mLbl);
        HBox box = new HBox(11, icon, textCol);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("toast");
        box.setMaxWidth(330);

        box.setOpacity(0);
        box.setTranslateX(50);
        toastContainer.getChildren().add(0, box);
        toastContainer.toFront();

        ParallelTransition enter = new ParallelTransition(
            fadeTo(box, 1, 240),
            translateXTo(box, 0, 280)
        );
        PauseTransition hold = new PauseTransition(Duration.seconds(3.6));
        ParallelTransition exit = new ParallelTransition(
            fadeTo(box, 0, 260),
            translateXTo(box, 40, 260)
        );
        exit.setOnFinished(e -> toastContainer.getChildren().remove(box));
        new SequentialTransition(enter, hold, exit).play();
    }

    /**
     * Signature Rideo Dustbin Suction Animation:
     * Opens an articulated gold-and-violet dustbin at the bottom of the screen,
     * flies a snapshot of the deleted card along a curved Bezier arc straight inside,
     * snaps the lid shut with golden-violet dust sparkles, collapses the original card,
     * and invokes {@code onDeleted}.
     *
     * @param cardNode UI node being deleted
     * @param onDeleted callback executed after the item lands in the dustbin
     */
    public static void trashDelete(Node cardNode, Runnable onDeleted) {
        if (!animationsEnabled || overlayLayer == null || cardNode.getScene() == null) {
            if (onDeleted != null) {
                onDeleted.run();
            }
            return;
        }

        // 1. Capture live visual snapshot of the card before modifying layout
        WritableImage snap = cardNode.snapshot(null, null);
        ImageView ghost = new ImageView(snap);
        Bounds cardSceneBounds = cardNode.localToScene(cardNode.getBoundsInLocal());
        Point2D startInOverlay = overlayLayer.sceneToLocal(
            cardSceneBounds.getMinX() + cardSceneBounds.getWidth() / 2.0,
            cardSceneBounds.getMinY() + cardSceneBounds.getHeight() / 2.0
        );

        // Position ghost centered on its original screen location (using Pane/StackPane coordinates)
        Pane animCanvas = new Pane();
        animCanvas.setPickOnBounds(false);
        animCanvas.prefWidthProperty().bind(overlayLayer.widthProperty());
        animCanvas.prefHeightProperty().bind(overlayLayer.heightProperty());
        overlayLayer.getChildren().add(animCanvas);
        animCanvas.toFront();

        ghost.setLayoutX(startInOverlay.getX() - snap.getWidth() / 2.0);
        ghost.setLayoutY(startInOverlay.getY() - snap.getHeight() / 2.0);
        ghost.setEffect(new DropShadow(24, Color.web("#6EE7B7", 0.45)));

        // 2. Build articulated vector Dustbin at bottom-center of canvas
        DustbinRig bin = createDustbinRig();
        double canvasW = overlayLayer.getWidth() > 0 ? overlayLayer.getWidth() : 1080;
        double canvasH = overlayLayer.getHeight() > 0 ? overlayLayer.getHeight() : 720;
        double binTargetX = canvasW / 2.0;
        double binTargetY = canvasH - 86.0;

        bin.root.setLayoutX(binTargetX);
        bin.root.setLayoutY(binTargetY + 46);
        bin.root.setOpacity(0);
        bin.root.setScaleX(0.75);
        bin.root.setScaleY(0.75);

        animCanvas.getChildren().addAll(ghost, bin.root);
        cardNode.setOpacity(0.18);

        // 3. Stage A: Dustbin springs up and lid swings open (-44 deg)
        Timeline binAppear = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(bin.root.opacityProperty(), 0),
                new KeyValue(bin.root.layoutYProperty(), binTargetY + 46),
                new KeyValue(bin.root.scaleXProperty(), 0.72),
                new KeyValue(bin.root.scaleYProperty(), 0.72),
                new KeyValue(bin.lid.rotateProperty(), 0)),
            new KeyFrame(Duration.millis(230),
                new KeyValue(bin.root.opacityProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(bin.root.layoutYProperty(), binTargetY, Interpolator.EASE_OUT),
                new KeyValue(bin.root.scaleXProperty(), 1.05, Interpolator.EASE_OUT),
                new KeyValue(bin.root.scaleYProperty(), 0.96, Interpolator.EASE_OUT),
                new KeyValue(bin.lid.rotateProperty(), -44, Interpolator.EASE_OUT)),
            new KeyFrame(Duration.millis(310),
                new KeyValue(bin.root.scaleXProperty(), 1.0),
                new KeyValue(bin.root.scaleYProperty(), 1.0))
        );

        // 4. Stage B: Curved Bezier flight from card position straight into dustbin mouth
        double startX = snap.getWidth() / 2.0;
        double startY = snap.getHeight() / 2.0;
        double endX = binTargetX - ghost.getLayoutX();
        double endY = (binTargetY - 22) - ghost.getLayoutY();
        double ctrlX = (startX + endX) / 2.0;
        double ctrlY = Math.min(startY, endY) - 110.0;

        Path arc = new Path(
            new MoveTo(startX, startY),
            new QuadCurveTo(ctrlX, ctrlY, endX, endY)
        );
        PathTransition fly = new PathTransition(Duration.millis(430), arc, ghost);
        fly.setInterpolator(Interpolator.EASE_IN);

        ScaleTransition shrink = new ScaleTransition(Duration.millis(430), ghost);
        shrink.setToX(0.12);
        shrink.setToY(0.12);

        RotateTransition spin = new RotateTransition(Duration.millis(430), ghost);
        spin.setByAngle(22);

        FadeTransition fadeGhost = new FadeTransition(Duration.millis(120), ghost);
        fadeGhost.setDelay(Duration.millis(310));
        fadeGhost.setToValue(0);

        ParallelTransition suction = new ParallelTransition(fly, shrink, spin, fadeGhost);

        // 5. Stage C: Lid snaps shut, bin wobbles with squash-stretch, sparkles pop
        Timeline lidSnap = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(bin.lid.rotateProperty(), -44)),
            new KeyFrame(Duration.millis(130),
                new KeyValue(bin.lid.rotateProperty(), 6, Interpolator.EASE_IN),
                new KeyValue(bin.root.scaleXProperty(), 1.14),
                new KeyValue(bin.root.scaleYProperty(), 0.86)),
            new KeyFrame(Duration.millis(250),
                new KeyValue(bin.lid.rotateProperty(), 0, Interpolator.EASE_OUT),
                new KeyValue(bin.root.scaleXProperty(), 0.96),
                new KeyValue(bin.root.scaleYProperty(), 1.05)),
            new KeyFrame(Duration.millis(340),
                new KeyValue(bin.root.scaleXProperty(), 1.0),
                new KeyValue(bin.root.scaleYProperty(), 1.0))
        );

        suction.setOnFinished(e -> {
            emitSparkles(animCanvas, binTargetX, binTargetY - 18);
            collapseAndCommit(cardNode, onDeleted);
        });

        // 6. Stage D: Hold briefly and dismiss bin
        PauseTransition hold = new PauseTransition(Duration.millis(260));
        Timeline binExit = new Timeline(
            new KeyFrame(Duration.millis(260),
                new KeyValue(bin.root.opacityProperty(), 0, Interpolator.EASE_IN),
                new KeyValue(bin.root.layoutYProperty(), binTargetY + 42, Interpolator.EASE_IN),
                new KeyValue(bin.root.scaleXProperty(), 0.8),
                new KeyValue(bin.root.scaleYProperty(), 0.8))
        );

        SequentialTransition fullSeq = new SequentialTransition(binAppear, suction, lidSnap, hold, binExit);
        fullSeq.setOnFinished(e -> overlayLayer.getChildren().remove(animCanvas));
        fullSeq.play();
    }

    private static void collapseAndCommit(Node cardNode, Runnable onDeleted) {
        if (cardNode instanceof Region r) {
            double h = r.getHeight() > 0 ? r.getHeight() : r.prefHeight(-1);
            r.setMinHeight(0);
            r.setPrefHeight(h);
            Timeline collapse = new Timeline(
                new KeyFrame(Duration.millis(220),
                    new KeyValue(r.prefHeightProperty(), 0, Interpolator.EASE_IN),
                    new KeyValue(r.maxHeightProperty(), 0, Interpolator.EASE_IN),
                    new KeyValue(r.opacityProperty(), 0))
            );
            collapse.setOnFinished(ev -> {
                if (onDeleted != null) {
                    onDeleted.run();
                }
            });
            collapse.play();
        } else if (onDeleted != null) {
            onDeleted.run();
        }
    }

    private static void emitSparkles(Pane canvas, double cx, double cy) {
        for (int i = 0; i < 8; i++) {
            double angle = (Math.PI * 2.0 * i) / 8.0;
            Color c = (i % 2 == 0) ? Color.web("#6EE7B7") : Color.web("#93B4FF");
            Circle dot = new Circle(cx, cy, 3.2, c);
            canvas.getChildren().add(dot);

            double dx = Math.cos(angle) * 34;
            double dy = Math.sin(angle) * 26 - 10;
            Timeline burst = new Timeline(
                new KeyFrame(Duration.millis(320),
                    new KeyValue(dot.centerXProperty(), cx + dx, Interpolator.EASE_OUT),
                    new KeyValue(dot.centerYProperty(), cy + dy, Interpolator.EASE_OUT),
                    new KeyValue(dot.opacityProperty(), 0),
                    new KeyValue(dot.radiusProperty(), 0.8))
            );
            burst.setOnFinished(e -> canvas.getChildren().remove(dot));
            burst.play();
        }
    }

    private static DustbinRig createDustbinRig() {
        // Outer glow disc
        Circle aura = new Circle(0, 0, 42, Color.web("#0B192C", 0.88));
        aura.setStroke(Color.web("#6EE7B7", 0.55));
        aura.setStrokeWidth(1.5);
        aura.setEffect(new DropShadow(22, Color.web("#1D4ED8", 0.5)));

        // Bin bucket body (trapezoid)
        Polygon body = new Polygon(
            -16, -12,
             16, -12,
             12,  20,
            -12,  20
        );
        body.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#1D4ED8")),
            new Stop(1, Color.web("#0B192C"))));
        body.setStroke(Color.web("#FCD34D"));
        body.setStrokeWidth(1.6);

        // Vertical ribs on bin
        Line r1 = new Line(-6, -6, -5, 14);
        Line r2 = new Line(0, -6, 0, 14);
        Line r3 = new Line(6, -6, 5, 14);
        for (Line l : List.of(r1, r2, r3)) {
            l.setStroke(Color.web("#BFD3FF", 0.72));
            l.setStrokeWidth(1.4);
            l.setStrokeLineCap(StrokeLineCap.ROUND);
        }

        // Articulated hinged lid pivoting around left edge (-18, -14)
        Rectangle lidBar = new Rectangle(-19, -18, 38, 5);
        lidBar.setArcWidth(4);
        lidBar.setArcHeight(4);
        lidBar.setFill(Color.web("#93B4FF"));

        Rectangle lidHandle = new Rectangle(-6, -23, 12, 4);
        lidHandle.setArcWidth(3);
        lidHandle.setArcHeight(3);
        lidHandle.setFill(Color.web("#EAF2FF"));

        Group lid = new Group(lidBar, lidHandle);
        // Pivot trick: wrap in transform-friendly group
        Group root = new Group(aura, body, r1, r2, r3, lid);
        return new DustbinRig(root, lid);
    }

    private record DustbinRig(Group root, Group lid) {}

    private static FadeTransition fadeTo(Node n, double val, double ms) {
        FadeTransition ft = new FadeTransition(Duration.millis(ms), n);
        ft.setToValue(val);
        return ft;
    }

    private static TranslateTransition translateXTo(Node n, double x, double ms) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(ms), n);
        tt.setToX(x);
        tt.setInterpolator(Interpolator.EASE_OUT);
        return tt;
    }
}
