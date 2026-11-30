package com.rideo.controller;

import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.service.ServiceRegistry;
import com.rideo.ui.*;
import com.rideo.util.Anim;
import com.rideo.util.Nav;
import com.rideo.util.Session;
import javafx.animation.*;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the main application shell (sidebar + topbar + content area).
 * Manages navigation between all major views and displays contextual topbar info.
 *
 * <p>Nav keys: {@code dashboard}, {@code find}, {@code bookings}, {@code driver},
 * {@code admin}, {@code wallet}, {@code reviews}.</p>
 *
 * @author Rideo Team
 */
public class ShellController {

    /* ── FXML bindings ──────────────────────────────────────────────── */

    @FXML private VBox       side;
    @FXML private HBox       topBar;
    @FXML private StackPane  content;

    /* ── State ──────────────────────────────────────────────────────── */

    private User              currentUser;
    private String            currentKey  = "";
    private final List<Button> navButtons  = new ArrayList<>();
    private Label              screenTitle;
    private Label              notifBadge;

    /* ── FXML lifecycle ─────────────────────────────────────────────── */

    /**
     * Called by FXMLLoader after all @FXML fields are injected.
     * Builds the sidebar for the currently-logged-in user and navigates to dashboard.
     */
    @FXML
    public void initialize() {
        currentUser = Session.get();
        buildSidebar(currentUser);
        buildTopBar();
        navigate("dashboard");
    }

    /* ── Sidebar ────────────────────────────────────────────────────── */

    /**
     * Constructs the full sidebar: brand, user chip, navigation buttons, and logout.
     *
     * @param u the currently logged-in user
     */
    private void buildSidebar(User u) {
        side.getChildren().clear();
        side.setSpacing(0);
        side.setPadding(new Insets(0));
        side.getStyleClass().add("sidebar");

        // ── brand ──
        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(28, 20, 24, 20));
        brand.getStyleClass().add("sidebar-brand");

        FontIcon logo = new FontIcon("fth-navigation");
        logo.setIconSize(26);
        logo.getStyleClass().add("brand-icon");

        Label appName = new Label("Rideo");
        appName.getStyleClass().add("brand-name");

        // ambient pulse on the logo dot
        Circle dot = new Circle(4);
        dot.getStyleClass().add("brand-dot");
        Anim.drift(dot, 3, 6, 4000);

        brand.getChildren().addAll(logo, appName, dot);
        side.getChildren().add(brand);

        // ── user chip ──
        VBox chip = buildUserChip(u);
        side.getChildren().add(chip);

        // ── separator ──
        Region sep = new Region();
        sep.getStyleClass().add("sidebar-sep");
        sep.setPrefHeight(1);
        VBox.setMargin(sep, new Insets(4, 16, 12, 16));
        side.getChildren().add(sep);

        // ── nav section label ──
        Label navLabel = new Label("NAVIGATE");
        navLabel.getStyleClass().add("sidebar-section-label");
        VBox.setMargin(navLabel, new Insets(0, 20, 6, 20));
        side.getChildren().add(navLabel);

        // ── nav buttons ──
        List<Node> navItems = new ArrayList<>();

        navItems.add(navBtn("dashboard", "Dashboard",    "fth-home"));
        navItems.add(navBtn("find",      "Find Rides",   "fth-search"));
        navItems.add(navBtn("bookings",  "My Bookings",  "fth-bookmark"));

        if (u.getRole() == Role.DRIVER || u.getRole() == Role.ADMIN) {
            navItems.add(navBtn("driver", "Driver Hub", "fth-truck"));
        }
        if (u.getRole() == Role.ADMIN) {
            navItems.add(navBtn("admin", "Admin Panel", "fth-sliders"));
        }

        navItems.add(navBtn("wallet",  "Wallet & Savings",  "fth-credit-card"));
        navItems.add(navBtn("reviews", "Reviews & Inbox",   "fth-star"));

        side.getChildren().addAll(navItems);

        // ── spacer ──
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        side.getChildren().add(spacer);

        // ── logout ──
        Button logout = new Button("Log Out");
        logout.getStyleClass().addAll("nav-btn", "nav-btn-logout");
        FontIcon logoutIcon = new FontIcon("fth-log-out");
        logoutIcon.setIconSize(16);
        logoutIcon.getStyleClass().add("nav-icon");
        logout.setGraphic(logoutIcon);
        logout.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(logout, new Insets(0, 12, 20, 12));
        logout.setOnAction(e -> doLogout());
        side.getChildren().add(logout);

        // stagger entrance
        Anim.stagger(navItems, 60);
    }

    /**
     * Builds the user chip showing avatar, name, role tag, and rating.
     *
     * @param u the user
     * @return a styled VBox chip
     */
    private VBox buildUserChip(User u) {
        VBox chip = new VBox(4);
        chip.getStyleClass().add("user-chip");
        chip.setPadding(new Insets(14, 20, 14, 20));

        // avatar circle with initials
        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("avatar-circle");
        avatar.setPrefSize(44, 44);
        avatar.setMaxSize(44, 44);
        String initials = getInitials(u.getName());
        Label initLbl = new Label(initials);
        initLbl.getStyleClass().add("avatar-initials");
        avatar.getChildren().add(initLbl);

        // name + role
        Label name = new Label(u.getName());
        name.getStyleClass().add("chip-name");

        HBox roleRow = new HBox(8);
        roleRow.setAlignment(Pos.CENTER_LEFT);

        Label rolePill = new Label(u.getRole().name());
        rolePill.getStyleClass().addAll("chip-role-pill", rolePillClass(u.getRole()));

        double rating = u.getRatingAverage();
        if (rating > 0) {
            Label stars = new Label(String.format("★ %.1f", rating));
            stars.getStyleClass().add("chip-rating");
            roleRow.getChildren().addAll(rolePill, stars);
        } else {
            roleRow.getChildren().add(rolePill);
        }

        chip.getChildren().addAll(avatar, name, roleRow);
        return chip;
    }

    /**
     * Creates a single sidebar navigation button.
     *
     * @param key      internal navigation key
     * @param label    display text
     * @param iconCode Ikonli icon literal
     * @return styled Button
     */
    private Button navBtn(String key, String label, String iconCode) {
        Button btn = new Button(label);
        btn.getStyleClass().addAll("nav-btn");
        btn.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(btn, new Insets(1, 12, 1, 12));

        FontIcon icon = new FontIcon(iconCode);
        icon.setIconSize(16);
        icon.getStyleClass().add("nav-icon");
        btn.setGraphic(icon);

        btn.setOnAction(e -> navigate(key));
        navButtons.add(btn);
        btn.setUserData(key);
        return btn;
    }

    /* ── Top Bar ────────────────────────────────────────────────────── */

    /**
     * Builds the top bar with screen title, search hint, notification badge, and refresh.
     */
    private void buildTopBar() {
        topBar.getChildren().clear();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setSpacing(12);
        topBar.setPadding(new Insets(0, 24, 0, 24));
        topBar.getStyleClass().add("top-bar");

        screenTitle = new Label("Dashboard");
        screenTitle.getStyleClass().add("topbar-title");
        HBox.setHgrow(screenTitle, Priority.ALWAYS);

        // notification bell + badge
        StackPane notifStack = new StackPane();
        notifStack.setAlignment(Pos.TOP_RIGHT);

        Button notifBtn = new Button();
        notifBtn.getStyleClass().add("icon-btn");
        FontIcon bell = new FontIcon("fth-bell");
        bell.setIconSize(18);
        bell.getStyleClass().add("topbar-icon");
        notifBtn.setGraphic(bell);
        notifBtn.setOnAction(e -> navigate("reviews"));

        notifBadge = new Label("0");
        notifBadge.getStyleClass().add("notif-badge");
        notifBadge.setVisible(false);
        StackPane.setAlignment(notifBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(notifBadge, new Insets(0, 0, 0, 0));

        notifStack.getChildren().addAll(notifBtn, notifBadge);

        // refresh button
        Button refresh = new Button();
        refresh.getStyleClass().add("icon-btn");
        FontIcon refreshIcon = new FontIcon("fth-refresh-cw");
        refreshIcon.setIconSize(18);
        refreshIcon.getStyleClass().add("topbar-icon");
        refresh.setGraphic(refreshIcon);
        refresh.setOnAction(e -> {
            Session.refresh();
            currentUser = Session.get();
            buildSidebar(currentUser);
            navigate(currentKey.isEmpty() ? "dashboard" : currentKey);
            Anim.toast("Refreshed", "Data reloaded.", "SUCCESS");
        });

        topBar.getChildren().addAll(screenTitle, notifStack, refresh);

        refreshNotifBadge();
    }

    /**
     * Refreshes the notification badge count from the community repository.
     */
    private void refreshNotifBadge() {
        try {
            CommunityRepository cr = ServiceRegistry.get().communityRepo();
            long unread = cr.findNotificationsForUser(currentUser.getId())
                           .stream().filter(n -> !n.isReadFlag()).count();
            if (unread > 0) {
                notifBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                notifBadge.setVisible(true);
            } else {
                notifBadge.setVisible(false);
            }
        } catch (Exception ignored) {
            notifBadge.setVisible(false);
        }
    }

    /* ── Navigation ─────────────────────────────────────────────────── */

    /**
     * Navigates to a named screen. Clears the content area, builds the target view,
     * marks the active nav button, and runs a stagger animation on the new children.
     *
     * @param key one of: dashboard, find, bookings, driver, admin, wallet, reviews
     */
    public void navigate(String key) {
        if (key.equals(currentKey)) {
            // re-render on same screen for refresh
        }
        currentKey = key;

        // update topbar title
        if (screenTitle != null) {
            screenTitle.setText(screenTitle(key));
        }

        // mark active button
        for (Button b : navButtons) {
            b.getStyleClass().remove("nav-btn-active");
            if (key.equals(b.getUserData())) {
                b.getStyleClass().add("nav-btn-active");
            }
        }

        // build the target view
        Node view;
        try {
            view = switch (key) {
                case "dashboard" -> DashboardView.build(currentUser, this::navigate);
                case "find"      -> FindRidesView.build(currentUser);
                case "bookings"  -> BookingsView.build(currentUser);
                case "driver"    -> DriverView.build(currentUser);
                case "admin"     -> AdminView.build(currentUser);
                case "wallet"    -> WalletView.build(currentUser);
                case "reviews"   -> ReviewsAndNotifView.build(currentUser);
                default          -> DashboardView.build(currentUser, this::navigate);
            };
        } catch (Exception ex) {
            view = fallbackError(key, ex);
        }

        // slide-in transition
        content.getChildren().setAll(view);
        Node finalView = view;
        finalView.setOpacity(0);
        finalView.setTranslateY(18);

        KeyFrame kf1 = new KeyFrame(Duration.ZERO,
                new KeyValue(finalView.opacityProperty(), 0),
                new KeyValue(finalView.translateYProperty(), 18));
        KeyFrame kf2 = new KeyFrame(Duration.millis(280),
                new KeyValue(finalView.opacityProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(finalView.translateYProperty(), 0, Interpolator.EASE_OUT));
        new Timeline(kf1, kf2).play();

        // refresh badge on every navigation
        refreshNotifBadge();
    }

    /* ── Logout ─────────────────────────────────────────────────────── */

    /**
     * Clears the session and returns to the login screen.
     */
    private void doLogout() {
        Session.set(null);
        try {
            Nav.go("login");
        } catch (Exception e) {
            Anim.toast("Error", "Could not load login screen.", "ERROR");
        }
    }

    /* ── Helpers ─────────────────────────────────────────────────────── */

    private String screenTitle(String key) {
        return switch (key) {
            case "dashboard" -> "Dashboard";
            case "find"      -> "Find Rides";
            case "bookings"  -> "My Bookings";
            case "driver"    -> "Driver Hub";
            case "admin"     -> "Admin Panel";
            case "wallet"    -> "Wallet & Savings";
            case "reviews"   -> "Reviews & Inbox";
            default          -> "Rideo";
        };
    }

    private String getInitials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return (parts[0].charAt(0) + "" + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private String rolePillClass(Role r) {
        return switch (r) {
            case ADMIN  -> "pill-admin";
            case DRIVER -> "pill-driver";
            default     -> "pill-rider";
        };
    }

    /**
     * Returns a simple error placeholder when a view fails to build.
     *
     * @param key the nav key that failed
     * @param ex  the exception caught
     * @return a VBox with error details
     */
    private Node fallbackError(String key, Exception ex) {
        VBox box = new VBox(12);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(60));

        FontIcon icon = new FontIcon("fth-alert-triangle");
        icon.setIconSize(48);
        icon.setIconColor(Color.web("#6EE7B7"));

        Label title = new Label("Could not load: " + screenTitle(key));
        title.getStyleClass().add("h2");

        Label msg = new Label(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        msg.getStyleClass().add("body-muted");
        msg.setWrapText(true);

        Button retry = new Button("Retry");
        retry.getStyleClass().add("btn-primary");
        retry.setOnAction(e -> navigate(key));

        box.getChildren().addAll(icon, title, msg, retry);
        return box;
    }
}
