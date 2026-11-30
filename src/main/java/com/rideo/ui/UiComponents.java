package com.rideo.ui;

import com.rideo.model.BookingStatus;
import com.rideo.model.IncidentStatus;
import com.rideo.model.RideStatus;
import com.rideo.util.Anim;
import com.rideo.util.Nav;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared Purple-and-Gold UI component builders, modal dialog overlay host,
 * status badges, and star-rating controls.
 */
public final class UiComponents {

    /** Consistent readable timestamp formatter used across ride cards and receipts. */
    public static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM • HH:mm");

    private UiComponents() {
    }

    /**
     * Builds a styled KPI card with an animated numeric or formatted headline.
     *
     * @param title metric label
     * @param value initial headline text
     * @param iconLiteral Feather icon code
     * @param valueOut optional single-element array to expose the value label for counter animation
     * @return styled KPI card
     */
    public static VBox statCard(String title, String value, String iconLiteral, Label[] valueOut) {
        Label valLbl = new Label(value);
        valLbl.getStyleClass().add("stat-value");
        if (valueOut != null && valueOut.length > 0) {
            valueOut[0] = valLbl;
        }
        Label titleLbl = new Label(title, new FontIcon(iconLiteral));
        titleLbl.getStyleClass().add("stat-title");
        titleLbl.setGraphicTextGap(8);

        VBox box = new VBox(6, valLbl, titleLbl);
        box.getStyleClass().add("stat");
        box.setMinWidth(205);
        HBox.setHgrow(box, Priority.ALWAYS);
        Anim.hover(box, 1.015, Color.web("#6EE7B7", 0.25));
        return box;
    }

    /**
     * Builds a status pill badge for a {@link RideStatus}.
     *
     * @param status ride status
     * @return styled badge label
     */
    public static Label rideBadge(RideStatus status) {
        String cls = switch (status) {
            case REQUESTED -> "badge-purple";
            case ACCEPTED -> "badge-gold";
            case ONGOING -> "badge-green";
            case COMPLETED -> "badge-green";
            case CANCELLED -> "badge-rose";
        };
        return pill(status.getLabel(), cls);
    }

    /**
     * Builds a status pill badge for a {@link BookingStatus}.
     *
     * @param status booking status
     * @return styled badge label
     */
    public static Label bookingBadge(BookingStatus status) {
        String cls = switch (status) {
            case REQUESTED -> "badge-purple";
            case ACCEPTED -> "badge-gold";
            case ONGOING, COMPLETED -> "badge-green";
            case CANCELLED, REJECTED -> "badge-rose";
        };
        return pill(status.getLabel(), cls);
    }

    /**
     * Builds a status pill badge for an {@link IncidentStatus}.
     *
     * @param status incident status
     * @return styled badge label
     */
    public static Label incidentBadge(IncidentStatus status) {
        String cls = switch (status) {
            case OPEN -> "badge-rose";
            case UNDER_REVIEW -> "badge-gold";
            case RESOLVED -> "badge-green";
            case DISMISSED -> "badge-purple";
        };
        return pill(status.getLabel(), cls);
    }

    /**
     * Creates a generic styled pill badge.
     *
     * @param text badge text
     * @param styleClass semantic CSS class ({@code badge-gold}, {@code badge-purple}, etc.)
     * @return label badge
     */
    public static Label pill(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", styleClass);
        return l;
    }

    /**
     * Creates a button with a leading Feather icon.
     *
     * @param text label text
     * @param icon Feather icon code
     * @param styleClass CSS style class
     * @return styled button
     */
    public static Button iconButton(String text, String icon, String styleClass) {
        Button b = new Button(text, new FontIcon(icon));
        b.getStyleClass().add(styleClass);
        b.setGraphicTextGap(7);
        return b;
    }

    /**
     * Creates an interactive 5-star gold rating selector.
     *
     * @param initial initial star count (1-5)
     * @param onSelect callback receiving chosen rating
     * @return horizontal star selector node
     */
    public static HBox starPicker(int initial, Consumer<Integer> onSelect) {
        HBox box = new HBox(6);
        box.setAlignment(Pos.CENTER_LEFT);
        final int[] current = {Math.max(1, Math.min(5, initial))};
        Button[] stars = new Button[5];

        Runnable paint = () -> {
            for (int i = 0; i < 5; i++) {
                boolean active = (i + 1) <= current[0];
                FontIcon fi = new FontIcon("fth-star");
                fi.setIconSize(18);
                fi.setIconColor(active ? Color.web("#FCD34D") : Color.web("#25324A"));
                stars[i].setGraphic(fi);
            }
        };

        for (int i = 0; i < 5; i++) {
            final int val = i + 1;
            Button s = new Button();
            s.setStyle("-fx-background-color: transparent; -fx-padding: 2; -fx-cursor: hand;");
            s.setOnAction(e -> {
                current[0] = val;
                paint.run();
                if (onSelect != null) {
                    onSelect.accept(val);
                }
            });
            stars[i] = s;
            box.getChildren().add(s);
        }
        paint.run();
        return box;
    }

    /**
     * Creates a subtle empty-state placeholder panel.
     *
     * @param icon Feather icon code
     * @param title headline
     * @param hint helpful instruction
     * @return empty-state container
     */
    public static VBox emptyState(String icon, String title, String hint) {
        FontIcon fi = new FontIcon(icon);
        fi.setIconSize(30);
        fi.setIconColor(Color.web("#6EE7B7", 0.72));
        Label t = new Label(title);
        t.getStyleClass().add("h3");
        Label h = new Label(hint);
        h.getStyleClass().add("sub");
        h.setWrapText(true);
        VBox box = new VBox(8, fi, t, h);
        box.getStyleClass().add("panel");
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(32));
        return box;
    }

    /**
     * Creates a horizontal spacer pushing subsequent controls to the right.
     *
     * @return growing {@link Region}
     */
    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    /**
     * Opens a centered modal dialog on the shared {@link Nav#overlay()} layer.
     *
     * @param title dialog heading
     * @param bodyContent body node
     * @param width preferred modal width
     * @return handle allowing caller to close the modal programmatically
     */
    public static ModalHandle showModal(String title, Node bodyContent, double width) {
        StackPane overlay = Nav.overlay();
        StackPane backdrop = new StackPane();
        backdrop.getStyleClass().add("modal-backdrop");
        backdrop.setAlignment(Pos.CENTER);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("h2");
        Button closeBtn = iconButton("", "fth-x", "ghost-btn");
        HBox header = new HBox(10, titleLbl, spacer(), closeBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        ScrollPane bodyScroll = new ScrollPane(bodyContent);
        bodyScroll.setFitToWidth(true);
        bodyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bodyScroll.setMaxHeight(560);

        VBox card = new VBox(14, header, bodyScroll);
        card.getStyleClass().add("modal-card");
        card.setPrefWidth(width);
        card.setMaxWidth(width);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        backdrop.getChildren().add(card);
        overlay.getChildren().add(backdrop);
        backdrop.toFront();

        ModalHandle handle = () -> overlay.getChildren().remove(backdrop);
        closeBtn.setOnAction(e -> handle.close());
        backdrop.setOnMouseClicked(e -> {
            if (e.getTarget() == backdrop) {
                handle.close();
            }
        });
        Anim.stagger(java.util.List.of(card), 0);
        return handle;
    }

    /**
     * Functional handle for closing an open modal dialog.
     */
    @FunctionalInterface
    public interface ModalHandle {
        /** Closes and detaches the modal from the overlay layer. */
        void close();
    }
}
