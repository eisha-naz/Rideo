package com.rideo.controller;

import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.service.ServiceRegistry;
import com.rideo.ui.HudFrame;
import com.rideo.util.Anim;
import com.rideo.util.HudSound;
import com.rideo.util.Nav;
import com.rideo.util.Session;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

/**
 * Landing + authentication screen ("DICH"-style 2D HUD viewport).
 *
 * <p>The whole scene is built here in code on top of {@code login.fxml}'s root pane.
 * Authentication still goes through {@code ServiceRegistry.auth()} and then
 * {@code Nav.go("shell")}, exactly like the previous screen.
 */
public class LoginController {

    private static final double M = HudFrame.M;
    private static final double DRAWER_W = 430;
    private static final double DRAWER_HIDDEN_X = DRAWER_W + M + 40;

    private static final Color SAPPHIRE = Color.web("#93B4FF");
    private static final Color MINT = Color.web("#6EE7B7");
    private static final Color INK = Color.web("#EAF2FF");

    static {
        for (String f : new String[] {"Orbitron", "ShareTechMono", "SpaceGrotesk"}) {
            try (InputStream in = LoginController.class.getResourceAsStream("/fonts/" + f + ".ttf")) {
                if (in != null) {
                    Font.loadFont(in, 12);
                }
            } catch (IOException ignored) {
                // falls back to system fonts
            }
        }
    }

    @FXML private StackPane root;

    // animated background colours (Timeline drives these two Color properties)
    private final ObjectProperty<Color> baseColor = new SimpleObjectProperty<>(Color.web("#0B192C"));
    private final ObjectProperty<Color> glowColor = new SimpleObjectProperty<>(Color.web("#1D4ED8"));
    private final Region bg = new Region();
    private Timeline bgLoop;

    // drawer
    private VBox drawer;
    private Region scrim;
    private Label drawerKicker;
    private Label drawerTitle;
    private Label drawerCopy;
    private ToggleButton tabLogin;
    private ToggleButton tabSignup;
    private VBox loginForm;
    private VBox signupForm;
    private VBox demoBox;
    private Label err;
    private TextField lEmail;
    private PasswordField lPass;
    private TextField rName;
    private TextField rEmail;
    private TextField rDepartment;
    private TextField rPhone;
    private PasswordField rPass;
    private ToggleButton roleRider;
    private ToggleButton roleDriver;
    private boolean drawerOpen;
    private boolean signupMode;
    private TranslateTransition slideAnim;
    private FadeTransition scrimAnim;
    private ParallelTransition drawerTransition;

    private Label soundLabel;

    @FXML
    private void initialize() {
        root.setMinSize(0, 0);
        buildBackground();
        buildDrawer();

        HudFrame frame = new HudFrame();

        root.getChildren().addAll(
            bg,
            dotGrid(),
            archRings(),
            hero(),
            cornerTexts(),
            bottomButtons(),
            scrim,
            drawer,
            frame,
            notchLabels(),
            soundButton());

        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && drawerOpen) {
                closeDrawer();
                e.consume();
            }
        });
        root.sceneProperty().addListener((o, was, now) -> {
            if (now == null && bgLoop != null) {
                bgLoop.stop();
            }
        });

        playIntro();
    }

    // =====================================================================
    // Background: Timeline on two Color properties (Sapphire <-> Emerald)
    // =====================================================================

    private void buildBackground() {
        bg.setMouseTransparent(true);
        baseColor.addListener((o, a, b) -> paintBackground());
        glowColor.addListener((o, a, b) -> paintBackground());
        paintBackground();

        bgLoop = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(baseColor, Color.web("#0B192C"), Interpolator.EASE_BOTH),
                new KeyValue(glowColor, Color.web("#1D4ED8"), Interpolator.EASE_BOTH)),
            new KeyFrame(Duration.seconds(9),
                new KeyValue(baseColor, Color.web("#071F16"), Interpolator.EASE_BOTH),
                new KeyValue(glowColor, Color.web("#047857"), Interpolator.EASE_BOTH)));
        bgLoop.setAutoReverse(true);
        bgLoop.setCycleCount(Timeline.INDEFINITE);
        bgLoop.play();
    }

    private void paintBackground() {
        Color base = baseColor.get();
        Color glow = glowColor.get();
        RadialGradient g = new RadialGradient(0, 0, 0.5, 0.62, 0.95, true, CycleMethod.NO_CYCLE,
            new Stop(0.0, base.interpolate(glow, 0.55)),
            new Stop(0.45, base.interpolate(glow, 0.18)),
            new Stop(1.0, base.darker().darker()));
        bg.setBackground(new Background(new BackgroundFill(g, null, null)));
    }

    private Node dotGrid() {
        Canvas c = new Canvas();
        c.setMouseTransparent(true);
        c.widthProperty().bind(root.widthProperty());
        c.heightProperty().bind(root.heightProperty());
        Runnable draw = () -> {
            GraphicsContext gc = c.getGraphicsContext2D();
            gc.clearRect(0, 0, c.getWidth(), c.getHeight());
            gc.setFill(Color.web("#BFD4FF", 0.10));
            for (double x = 24; x < c.getWidth(); x += 26) {
                for (double y = 24; y < c.getHeight(); y += 26) {
                    gc.fillRect(x, y, 1.4, 1.4);
                }
            }
        };
        c.widthProperty().addListener(o -> draw.run());
        c.heightProperty().addListener(o -> draw.run());
        return c;
    }

    private Node archRings() {
        Pane layer = new Pane();
        layer.setMouseTransparent(true);
        Circle a = ring(layer, 250, Color.web("#93B4FF", 0.22), 1.4, false);
        Circle b = ring(layer, 300, Color.web("#6EE7B7", 0.16), 1, true);
        layer.getChildren().addAll(a, b);
        return layer;
    }

    private Circle ring(Pane layer, double r, Color stroke, double sw, boolean dashed) {
        Circle c = new Circle(r);
        c.setFill(Color.TRANSPARENT);
        c.setStroke(stroke);
        c.setStrokeWidth(sw);
        if (dashed) {
            c.getStrokeDashArray().addAll(3.0, 9.0);
        }
        c.centerXProperty().bind(layer.widthProperty().divide(2));
        c.centerYProperty().bind(layer.heightProperty().multiply(0.66));
        return c;
    }

    // =====================================================================
    // Hero (title / subtitle / 3-step guide)
    // =====================================================================

    private VBox hero;

    private Node hero() {
        Label kicker = new Label("+++  CAMPUS TRANSIT PROTOCOL  +++");
        kicker.getStyleClass().add("hud-kicker");

        Label title = new Label(spaced("RIDEO"));
        title.getStyleClass().add("hud-hero-title");
        title.setEffect(new DropShadow(36, Color.web("#6EE7B7", 0.28)));

        Label sub = new Label("Verified Campus Carpooling — FAST Lahore");
        sub.getStyleClass().add("hud-subtitle");

        HBox steps = new HBox(16,
            step("01.", "SELECT ROLE"), sep(),
            step("02.", "ENTER CREDENTIALS"), sep(),
            step("03.", "START RIDE"));
        steps.setAlignment(Pos.CENTER);

        hero = new VBox(14, kicker, title, sub, steps);
        hero.setAlignment(Pos.CENTER);
        hero.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        hero.setMouseTransparent(true);
        VBox.setMargin(steps, new Insets(18, 0, 0, 0));
        StackPane.setAlignment(hero, Pos.CENTER);
        StackPane.setMargin(hero, new Insets(0, 0, 70, 0));
        return hero;
    }

    private HBox step(String num, String text) {
        Label n = new Label(num);
        n.getStyleClass().add("hud-step-num");
        Label t = new Label(text);
        t.getStyleClass().add("hud-step");
        HBox b = new HBox(6, n, t);
        b.setAlignment(Pos.CENTER);
        return b;
    }

    private Label sep() {
        Label s = new Label("//");
        s.getStyleClass().add("hud-step-sep");
        return s;
    }

    private static String spaced(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append(s.charAt(i));
            if (i < s.length() - 1) {
                sb.append('\u2009');
            }
        }
        return sb.toString();
    }

    private Node cornerTexts() {
        Pane layer = new Pane();
        layer.setMouseTransparent(true);
        layer.setPickOnBounds(false);

        VBox left = textBlock(Pos.TOP_LEFT, "+++", "SHARE THE RIDE", "SPLIT THE FARE");
        left.setLayoutX(M + 44);
        left.setLayoutY(M + 92);

        VBox right = textBlock(Pos.TOP_RIGHT, "+++", "VERIFIED STUDENTS", "FAST LAHORE");
        right.layoutXProperty().bind(layer.widthProperty().subtract(right.widthProperty()).subtract(M + 44));
        right.setLayoutY(M + 92);

        VBox bl = textBlock(Pos.BOTTOM_LEFT, "+++", "SECURE_LOGIN", "<NU.EDU.PK ONLY>");
        bl.setLayoutX(M + 44);
        bl.layoutYProperty().bind(layer.heightProperty().subtract(bl.heightProperty()).subtract(M + 96));

        VBox br = textBlock(Pos.BOTTOM_RIGHT, "+++", "BUILD 1.0", "STATUS: ONLINE");
        br.layoutXProperty().bind(layer.widthProperty().subtract(br.widthProperty()).subtract(M + 44));
        br.layoutYProperty().bind(layer.heightProperty().subtract(br.heightProperty()).subtract(M + 96));

        layer.getChildren().addAll(left, right, bl, br);
        return layer;
    }

    private VBox textBlock(Pos align, String... lines) {
        VBox v = new VBox(10);
        v.setAlignment(align);
        for (String s : lines) {
            Label l = new Label(s);
            l.getStyleClass().add("hud-corner");
            l.setTextAlignment(align.getHpos() == javafx.geometry.HPos.RIGHT
                ? TextAlignment.RIGHT : TextAlignment.LEFT);
            v.getChildren().add(l);
        }
        return v;
    }

    private Node notchLabels() {
        Label top = new Label("RIDEO");
        top.getStyleClass().add("hud-notch");
        StackPane.setAlignment(top, Pos.TOP_CENTER);
        StackPane.setMargin(top, new Insets(M + 7, 0, 0, 0));

        Label bottom = new Label("X.0012 // Y.0001  //  CAMPUS TRANSIT");
        bottom.getStyleClass().add("hud-notch");
        StackPane.setAlignment(bottom, Pos.BOTTOM_CENTER);
        StackPane.setMargin(bottom, new Insets(0, 0, M + 7, 0));

        StackPane layer = new StackPane(top, bottom);
        layer.setMouseTransparent(true);
        layer.setPickOnBounds(false);
        return layer;
    }

    // =====================================================================
    // Sound toggle (top-left)
    // =====================================================================

    private Node soundButton() {
        Polyline wave = new Polyline(0, 7, 5, 7, 8, 1, 12, 13, 16, 3, 20, 11, 23, 7, 38, 7);
        wave.setStroke(Color.web("#EAF2FF"));
        wave.setStrokeWidth(1.4);
        wave.setFill(null);

        soundLabel = new Label("SOUND: ON");
        soundLabel.getStyleClass().add("hud-mono");

        HBox box = new HBox(10, wave, soundLabel);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setCursor(Cursor.HAND);
        box.setPickOnBounds(true);
        box.setId("soundToggle");
        box.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        box.setOnMouseEntered(e -> {
            soundLabel.setTextFill(MINT);
            HudSound.hover();
        });
        box.setOnMouseExited(e -> soundLabel.setTextFill(INK));
        box.setOnMouseClicked(e -> {
            boolean on = !HudSound.isEnabled();
            HudSound.setEnabled(on);
            soundLabel.setText(on ? "SOUND: ON" : "SOUND: OFF");
            wave.setOpacity(on ? 1 : 0.35);
            HudSound.click();
        });
        StackPane.setAlignment(box, Pos.TOP_LEFT);
        StackPane.setMargin(box, new Insets(M + 20, 0, 0, M + 44));
        return box;
    }

    // =====================================================================
    // Octagonal button
    // =====================================================================

    private static Polygon octagon(double w, double h, double c, double inset) {
        double x0 = inset;
        double y0 = inset;
        double x1 = w - inset;
        double y1 = h - inset;
        return new Polygon(
            x0 + c, y0, x1 - c, y0, x1, y0 + c, x1, y1 - c,
            x1 - c, y1, x0 + c, y1, x0, y1 - c, x0, y0 + c);
    }

    private StackPane octButton(String text, double w, double h, double chamfer,
                                Color accent, Runnable onClick) {
        Polygon outer = octagon(w, h, chamfer, 1);
        outer.setFill(Color.web("#050A12", 0.55));
        outer.setStroke(accent);
        outer.setStrokeWidth(1.4);
        Polygon inner = octagon(w, h, Math.max(chamfer - 3, 3), 6);
        inner.setFill(Color.TRANSPARENT);
        inner.setStroke(accent.deriveColor(0, 1, 1, 0.28));
        inner.setStrokeWidth(1);

        Label label = new Label(text);
        label.getStyleClass().add("hud-btn-label");
        label.setMouseTransparent(true);

        StackPane b = new StackPane(outer, inner, label);
        b.setPrefSize(w, h);
        b.setMinSize(w, h);
        b.setMaxSize(w, h);
        b.setCursor(Cursor.HAND);
        b.setFocusTraversable(true);

        DropShadow glow = new DropShadow(20, accent.deriveColor(0, 1, 1, 0.65));
        b.setOnMouseEntered(e -> {
            outer.setFill(accent.deriveColor(0, 1, 1, 0.22));
            b.setEffect(glow);
            HudSound.hover();
        });
        b.setOnMouseExited(e -> {
            outer.setFill(Color.web("#050A12", 0.55));
            b.setEffect(null);
            b.setScaleX(1);
            b.setScaleY(1);
        });
        b.setOnMousePressed(e -> {
            b.setScaleX(0.97);
            b.setScaleY(0.97);
        });
        b.setOnMouseReleased(e -> {
            b.setScaleX(1);
            b.setScaleY(1);
        });
        b.setOnMouseClicked(e -> {
            HudSound.click();
            onClick.run();
        });
        b.focusedProperty().addListener((o, a, f) -> outer.setStrokeWidth(f ? 2.4 : 1.4));
        b.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                HudSound.click();
                onClick.run();
                e.consume();
            }
        });
        return b;
    }

    private Node bottomButtons() {
        StackPane login = octButton("LOGIN", 230, 56, 14, SAPPHIRE, () -> openDrawer(false));
        login.setId("btnOpenLogin");
        StackPane signup = octButton("SIGN UP", 230, 56, 14, MINT, () -> openDrawer(true));
        signup.setId("btnOpenSignup");
        HBox row = new HBox(26, login, signup);
        row.setAlignment(Pos.CENTER);
        row.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(row, Pos.BOTTOM_CENTER);
        StackPane.setMargin(row, new Insets(0, 0, M + 74, 0));
        return row;
    }

    // =====================================================================
    // Right-hand dark glass drawer
    // =====================================================================

    private void buildDrawer() {
        drawerKicker = new Label("ACCESS // LOGIN");
        drawerKicker.getStyleClass().add("hud-mono");
        Button close = new Button("X");
        close.setAccessibleText("Close drawer");
        close.getStyleClass().addAll("hud-link", "hud-close");
        close.setId("drawerClose");
        close.setCursor(Cursor.HAND);
        close.setOnMouseEntered(e -> HudSound.hover());
        close.setOnAction(e -> {
            HudSound.click();
            closeDrawer();
        });
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox head = new HBox(drawerKicker, grow, close);
        head.setAlignment(Pos.CENTER_LEFT);

        drawerTitle = new Label("LOGIN");
        drawerTitle.getStyleClass().add("hud-drawer-title");
        drawerCopy = new Label();
        drawerCopy.getStyleClass().add("hud-body");
        drawerCopy.setWrapText(true);

        tabLogin = tab("LOGIN");
        tabSignup = tab("SIGN UP");
        ToggleGroup tg = new ToggleGroup();
        tabLogin.setToggleGroup(tg);
        tabSignup.setToggleGroup(tg);
        tg.selectedToggleProperty().addListener((o, was, now) -> {
            if (now == null) {
                was.setSelected(true);
                return;
            }
            setMode(now == tabSignup);
        });
        HBox tabs = new HBox(8, tabLogin, tabSignup);

        buildLoginForm();
        buildSignupForm();
        StackPane forms = new StackPane(loginForm, signupForm);

        err = new Label();
        err.getStyleClass().add("hud-error");
        err.setWrapText(true);
        err.setVisible(false);
        err.setManaged(false);

        Label demoLbl = new Label("// 1-CLICK DEMO LOGIN");
        demoLbl.getStyleClass().add("hud-mono-dim");
        StackPane dAdmin = octButton("ADMIN", 112, 40, 9, SAPPHIRE,
            () -> demoLogin("admin@nu.edu.pk", "admin123"));
        StackPane dDriver = octButton("DRIVER", 112, 40, 9, MINT,
            () -> demoLogin("ali.raza@lhr.nu.edu.pk", "driver123"));
        StackPane dRider = octButton("RIDER", 112, 40, 9, SAPPHIRE,
            () -> demoLogin("zainab.amer@lhr.nu.edu.pk", "rider123"));
        dAdmin.setId("demoAdmin");
        dDriver.setId("demoDriver");
        dRider.setId("demoRider");
        HBox demoRow = new HBox(10, dAdmin, dDriver, dRider);
        demoBox = new VBox(10, demoLbl, demoRow);

        VBox body = new VBox(16, head, drawerTitle, drawerCopy, tabs, forms, err, demoBox);
        body.setPadding(new Insets(26, 32, 26, 32));
        body.setFillWidth(true);

        ScrollPane sp = new ScrollPane(body);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("hud-scroll");
        VBox.setVgrow(sp, Priority.ALWAYS);

        drawer = new VBox(sp);
        drawer.getStyleClass().add("hud-drawer");
        drawer.setPrefWidth(DRAWER_W);
        drawer.setMinWidth(DRAWER_W);
        drawer.setMaxWidth(DRAWER_W);
        drawer.setTranslateX(DRAWER_HIDDEN_X);
        drawer.setVisible(false);
        StackPane.setAlignment(drawer, Pos.CENTER_RIGHT);
        StackPane.setMargin(drawer, new Insets(M, M, M, 0));

        scrim = new Region();
        scrim.setStyle("-fx-background-color: rgba(2,6,12,0.55);");
        scrim.setOpacity(0);
        scrim.setVisible(false);
        scrim.setOnMouseClicked(e -> closeDrawer());

        setMode(false);
    }

    private ToggleButton tab(String text) {
        ToggleButton t = new ToggleButton(text);
        t.getStyleClass().add("hud-chip");
        t.setCursor(Cursor.HAND);
        t.setFocusTraversable(false);
        t.setOnMouseEntered(e -> HudSound.hover());
        t.setOnMousePressed(e -> HudSound.click());
        HBox.setHgrow(t, Priority.ALWAYS);
        t.setMaxWidth(Double.MAX_VALUE);
        return t;
    }

    private TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.getStyleClass().add("hud-field");
        return f;
    }

    private PasswordField passField(String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        f.getStyleClass().add("hud-field");
        return f;
    }

    private void buildLoginForm() {
        lEmail = field("EMAIL:  you@lhr.nu.edu.pk");
        lEmail.setId("lEmail");
        lPass = passField("PASSWORD:");
        lPass.setId("lPass");
        lPass.setOnAction(e -> onLogin());
        StackPane submit = octButton("START RIDE", DRAWER_W - 66, 54, 14, MINT, this::onLogin);
        submit.setId("btnLogin");
        loginForm = new VBox(6, lEmail, lPass, vgap(12), submit);
    }

    private void buildSignupForm() {
        roleRider = tab("RIDER");
        roleDriver = tab("DRIVER");
        ToggleGroup rg = new ToggleGroup();
        roleRider.setToggleGroup(rg);
        roleDriver.setToggleGroup(rg);
        roleRider.setSelected(true);
        rg.selectedToggleProperty().addListener((o, was, now) -> {
            if (now == null) {
                was.setSelected(true);
            }
        });
        Label roleLbl = new Label("01. SELECT ROLE");
        roleLbl.getStyleClass().add("hud-mono-dim");

        rName = field("NAME:");
        rEmail = field("EMAIL:  you@lhr.nu.edu.pk");
        rPass = passField("PASSWORD:  6+ characters");
        rDepartment = field("DEPT:");
        rPhone = field("PHONE:");
        HBox.setHgrow(rDepartment, Priority.ALWAYS);
        HBox.setHgrow(rPhone, Priority.ALWAYS);
        HBox two = new HBox(14, rDepartment, rPhone);

        StackPane submit = octButton("CREATE ACCOUNT", DRAWER_W - 66, 54, 14, MINT, this::onRegister);
        submit.setId("btnRegister");
        signupForm = new VBox(6, roleLbl, new HBox(8, roleRider, roleDriver), vgap(4),
            rName, rEmail, rPass, two, vgap(12), submit);
    }

    private Region vgap(double h) {
        Region r = new Region();
        r.setMinHeight(h);
        r.setPrefHeight(h);
        return r;
    }

    private void setMode(boolean signup) {
        signupMode = signup;
        hideError();
        drawerKicker.setText(signup ? "ACCESS // SIGN UP" : "ACCESS // LOGIN");
        drawerTitle.setText(signup ? "SIGN UP" : "LOGIN");
        drawerCopy.setText(signup
            ? "Pick a role, add your FAST details and join the campus network. "
                + "Institutional email required."
            : "Verified riders and drivers only. Drop your credentials, or jump in "
                + "with a demo account below.");
        tabLogin.setSelected(!signup);
        tabSignup.setSelected(signup);
        loginForm.setVisible(!signup);
        loginForm.setManaged(!signup);
        signupForm.setVisible(signup);
        signupForm.setManaged(signup);
        demoBox.setVisible(!signup);
        demoBox.setManaged(!signup);
    }

    private void openDrawer(boolean signup) {
        setMode(signup);
        if (drawerOpen) {
            return;
        }
        drawerOpen = true;
        HudSound.open();
        drawer.setVisible(true);
        drawer.toFront();
        scrim.setVisible(true);
        if (drawerTransition != null) {
            drawerTransition.stop();
        }
        slideAnim = new TranslateTransition(Duration.millis(420), drawer);
        slideAnim.setToX(0);
        slideAnim.setInterpolator(Interpolator.EASE_BOTH);
        slideAnim.setOnFinished(e -> (signupMode ? rName : lEmail).requestFocus());
        scrimAnim = new FadeTransition(Duration.millis(300), scrim);
        scrimAnim.setToValue(1);
        drawerTransition = new ParallelTransition(slideAnim, scrimAnim);
        drawerTransition.play();
    }

    private void closeDrawer() {
        if (!drawerOpen) {
            return;
        }
        drawerOpen = false;
        if (drawerTransition != null) {
            drawerTransition.stop();
        }
        slideAnim = new TranslateTransition(Duration.millis(340), drawer);
        slideAnim.setToX(DRAWER_HIDDEN_X);
        slideAnim.setInterpolator(Interpolator.EASE_BOTH);
        slideAnim.setOnFinished(e -> {
            if (!drawerOpen) {
                drawer.setVisible(false);
                scrim.setVisible(false);
            }
        });
        scrimAnim = new FadeTransition(Duration.millis(260), scrim);
        scrimAnim.setToValue(0);
        drawerTransition = new ParallelTransition(slideAnim, scrimAnim);
        drawerTransition.play();
        root.requestFocus();
    }

    // =====================================================================
    // Intro animation
    // =====================================================================

    private void playIntro() {
        Node[] items = hero.getChildren().toArray(new Node[0]);
        int d = 120;
        for (Node n : items) {
            n.setOpacity(0);
            n.setTranslateY(16);
            FadeTransition f = new FadeTransition(Duration.millis(520), n);
            f.setToValue(1);
            f.setDelay(Duration.millis(d));
            TranslateTransition t = new TranslateTransition(Duration.millis(520), n);
            t.setToY(0);
            t.setDelay(Duration.millis(d));
            t.setInterpolator(Interpolator.EASE_OUT);
            new ParallelTransition(f, t).play();
            d += 110;
        }
    }

    // =====================================================================
    // Authentication (unchanged flow: AuthService -> Session -> ShellController)
    // =====================================================================

    private void demoLogin(String email, String password) {
        lEmail.setText(email);
        lPass.setText(password);
        onLogin();
    }

    private void onLogin() {
        hideError();
        try {
            Optional<User> user = ServiceRegistry.get().auth()
                .login(lEmail.getText(), lPass.getText());
            if (user.isEmpty()) {
                fail("Invalid credentials or account suspended.");
                return;
            }
            Session.set(user.get());
            Nav.go("shell");
        } catch (Exception ex) {
            fail(ex.getMessage());
        }
    }

    private void onRegister() {
        hideError();
        try {
            Role role = roleDriver.isSelected() ? Role.DRIVER : Role.RIDER;
            User created = ServiceRegistry.get().auth().register(
                rName.getText(),
                rEmail.getText(),
                rPass.getText(),
                role,
                "FAST Lahore",
                rDepartment.getText(),
                rPhone.getText());
            Session.set(created);
            Anim.toast("Welcome to Rideo", "Account created for " + created.getName(), "BOOKING");
            Nav.go("shell");
        } catch (Exception ex) {
            fail(ex.getMessage());
        }
    }

    private void fail(String msg) {
        err.setText(msg == null ? "Something went wrong." : msg);
        err.setVisible(true);
        err.setManaged(true);
        Anim.shake(drawer);
    }

    private void hideError() {
        if (err != null) {
            err.setVisible(false);
            err.setManaged(false);
        }
    }
}
