package com.rideo.ui;

import com.rideo.model.CampusLocation;
import com.rideo.model.Ride;
import com.rideo.model.RideComment;
import com.rideo.model.User;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Anim;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Ride discovery, multi-criteria filtering, seat booking with live cost-sharing preview,
 * ride comments Q&amp;A thread, and incident reporting.
 */
public final class FindRidesView {

    private FindRidesView() {
    }

    /**
     * Builds the Find &amp; Book Rides screen.
     *
     * @param user logged-in user (Student/Faculty or Driver)
     * @return screen root node
     */
    public static Node build(User user) {
        ServiceRegistry reg = ServiceRegistry.get();

        Label title = new Label("Discover Campus Rides");
        title.getStyleClass().add("h1");
        Label sub = new Label("Filter by corridor, time, seats, and fare. Cost shares adapt dynamically via Strategy rules.");
        sub.getStyleClass().add("sub");

        // Filter Bar
        TextField originFld = new TextField();
        originFld.setPromptText("Origin (e.g. Johar Town, DHA)");
        originFld.getStyleClass().add("field");
        HBox.setHgrow(originFld, Priority.ALWAYS);

        TextField destFld = new TextField();
        destFld.setPromptText("Destination (e.g. FAST Lahore)");
        destFld.getStyleClass().add("field");
        HBox.setHgrow(destFld, Priority.ALWAYS);

        ComboBox<Integer> minSeatsBox = new ComboBox<>();
        minSeatsBox.getItems().addAll(1, 2, 3, 4);
        var userPrefs = reg.governance().loadUserSettings(user.getId());
        minSeatsBox.setValue(Math.max(1, Math.min(4, userPrefs.getDefaultMinSeats())));
        minSeatsBox.setPrefWidth(105);

        TextField maxFareFld = new TextField();
        maxFareFld.setPromptText("Max PKR");
        maxFareFld.getStyleClass().add("field");
        maxFareFld.setPrefWidth(105);

        Button searchBtn = UiComponents.iconButton("Filter", "fth-search", "primary");
        Button resetBtn = UiComponents.iconButton("Reset", "fth-refresh-cw", "ghost-btn");

        HBox filterBar = new HBox(10, originFld, destFld, minSeatsBox, maxFareFld, searchBtn, resetBtn);
        filterBar.getStyleClass().add("panel");
        filterBar.setAlignment(Pos.CENTER_LEFT);

        VBox resultsList = new VBox(12);

        Runnable reload = () -> {
            resultsList.getChildren().clear();
            double maxFare = 0;
            try {
                if (!maxFareFld.getText().isBlank()) {
                    maxFare = Double.parseDouble(maxFareFld.getText().trim());
                }
            } catch (NumberFormatException ignored) {
            }
            List<Ride> rides = reg.rides().searchRides(
                originFld.getText(), destFld.getText(),
                minSeatsBox.getValue() != null ? minSeatsBox.getValue() : 1,
                maxFare
            );
            if (rides.isEmpty()) {
                resultsList.getChildren().add(UiComponents.emptyState(
                    "fth-map-pin",
                    "No Matching Rides",
                    "Adjust your origin, destination, or max fare filters to see more rides."));
            } else {
                for (Ride ride : rides) {
                    resultsList.getChildren().add(buildRideCard(user, ride, () -> searchBtn.fire()));
                }
                Anim.stagger(resultsList.getChildren(), 20);
            }
        };

        searchBtn.setOnAction(e -> reload.run());
        resetBtn.setOnAction(e -> {
            originFld.clear();
            destFld.clear();
            minSeatsBox.setValue(1);
            maxFareFld.clear();
            reload.run();
        });

        reload.run();
        return new VBox(16, title, sub, filterBar, resultsList);
    }

    private static VBox buildRideCard(User user, Ride ride, Runnable refreshParent) {
        ServiceRegistry reg = ServiceRegistry.get();
        boolean isOwnRide = ride.getDriver().getId().equals(user.getId());

        Label route = new Label(ride.getOrigin() + "  →  " + ride.getDestination());
        route.getStyleClass().add("h2");
        Label timeLbl = new Label(UiComponents.DT_FMT.format(ride.getDepartureTime())
            + " • " + String.format("%.1f km", ride.getRouteDistanceKm()));
        timeLbl.getStyleClass().add("muted");

        String vehicleInfo = ride.getVehicle() != null
            ? ride.getVehicle().getDisplayTitle() + (ride.getVehicle().isAirConditioned() ? " • AC" : "")
            : "Registered Campus Vehicle";
        Label driverLbl = new Label("Driver: " + ride.getDriver().getName()
            + "  ★ " + ride.getDriver().getRatingAverage()
            + " (" + ride.getDriver().getRatingCount() + " reviews)  •  " + vehicleInfo);
        driverLbl.getStyleClass().add("sub");

        Label notesLbl = new Label(ride.getNotes() == null || ride.getNotes().isBlank()
            ? "No extra pickup notes."
            : ride.getNotes());
        notesLbl.setWrapText(true);
        notesLbl.getStyleClass().add("muted");

        double sampleFare = reg.bookings().estimateFare(ride, 1, ride.getRouteDistanceKm());
        Label fareLbl = new Label("Est. PKR " + Math.round(sampleFare) + " / seat");
        fareLbl.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #6EE7B7;");

        Label seatsBadge = UiComponents.pill(
            ride.getAvailableSeats() + " / " + ride.getTotalSeats() + " seats free",
            ride.getAvailableSeats() > 0 ? "badge-purple" : "badge-rose");
        Label stratBadge = UiComponents.pill(ride.getCostStrategy().getLabel(), "badge-gold");

        int commentCount = reg.community().getComments(ride.getId()).size();
        Button commentsBtn = UiComponents.iconButton("Comments (" + commentCount + ")", "fth-message-square", "secondary");
        commentsBtn.setOnAction(e -> openCommentsModal(user, ride, refreshParent));

        Button reportBtn = UiComponents.iconButton("Report", "fth-flag", "ghost-btn");
        reportBtn.setOnAction(e -> openReportModal(user, ride));

        Button bookBtn = UiComponents.iconButton(
            isOwnRide ? "Your Ride" : "Request Seat",
            isOwnRide ? "fth-user" : "fth-check",
            isOwnRide ? "ghost-btn" : "primary");
        bookBtn.setDisable(isOwnRide || ride.getAvailableSeats() < 1);
        bookBtn.setOnAction(e -> openBookingModal(user, ride, refreshParent));

        HBox topRow = new HBox(10, route, UiComponents.spacer(), UiComponents.rideBadge(ride.getStatus()), stratBadge, seatsBadge);
        topRow.setAlignment(Pos.CENTER_LEFT);

        HBox bottomRow = new HBox(10, fareLbl, UiComponents.spacer(), reportBtn, commentsBtn, bookBtn);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(8, topRow, timeLbl, driverLbl, notesLbl, bottomRow);
        card.getStyleClass().add("card");
        Anim.hover(card, 1.008, javafx.scene.paint.Color.web("#1D4ED8", 0.28));
        return card;
    }

    private static void openBookingModal(User user, Ride ride, Runnable onSuccess) {
        ServiceRegistry reg = ServiceRegistry.get();
        int maxAllowed = Math.min(ride.getAvailableSeats(), reg.governance().getPlatformSettings().getMaxSeatsPerBooking());

        ComboBox<Integer> seatsBox = new ComboBox<>();
        for (int i = 1; i <= Math.max(1, maxAllowed); i++) {
            seatsBox.getItems().add(i);
        }
        seatsBox.setValue(1);
        seatsBox.setMaxWidth(Double.MAX_VALUE);

        TextField pickupFld = new TextField();
        pickupFld.setPromptText("Pickup point along route (e.g. Shaukat Khanum Signal)");
        pickupFld.getStyleClass().add("field");
        var prefs = reg.governance().loadUserSettings(user.getId());
        if (prefs.getPreferredPickupHub() != null && !prefs.getPreferredPickupHub().isBlank()) {
            pickupFld.setText(prefs.getPreferredPickupHub());
        }

        Slider distSlider = new Slider(1.0, Math.max(2.0, ride.getRouteDistanceKm()), ride.getRouteDistanceKm());
        distSlider.setShowTickLabels(true);
        Label distLbl = new Label(String.format("Estimated distance: %.1f km", distSlider.getValue()));
        distLbl.getStyleClass().add("muted");

        Label estLbl = new Label();
        estLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #6EE7B7;");
        Runnable updateEst = () -> {
            int s = seatsBox.getValue() != null ? seatsBox.getValue() : 1;
            double d = distSlider.getValue();
            distLbl.setText(String.format("Estimated distance: %.1f km", d));
            double fare = reg.bookings().estimateFare(ride, s, d);
            estLbl.setText("Estimated Share (" + ride.getCostStrategy().getLabel() + "): PKR " + Math.round(fare));
        };
        seatsBox.setOnAction(e -> updateEst.run());
        distSlider.valueProperty().addListener((o, a, b) -> updateEst.run());
        updateEst.run();

        Label errLbl = new Label();
        errLbl.getStyleClass().add("error");
        errLbl.setVisible(false);
        errLbl.setManaged(false);

        Button submit = UiComponents.iconButton("Submit Seat Request", "fth-send", "primary");
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label(ride.getOrigin() + " → " + ride.getDestination()) {{ getStyleClass().add("h3"); }},
            new Label("Seats to Request") {{ getStyleClass().add("muted"); }},
            seatsBox,
            new Label("Pickup Spot") {{ getStyleClass().add("muted"); }},
            pickupFld,
            distLbl,
            distSlider,
            estLbl,
            errLbl,
            submit
        );
        body.setPadding(new Insets(4, 0, 0, 0));

        UiComponents.ModalHandle modal = UiComponents.showModal("Reserve Ride Seat", body, 460);
        submit.setOnAction(e -> {
            try {
                reg.bookings().requestSeats(ride.getId(), user, seatsBox.getValue(),
                    pickupFld.getText(), distSlider.getValue());
                modal.close();
                Anim.toast("Seat Requested", "Your request was sent to " + ride.getDriver().getName(), "BOOKING");
                onSuccess.run();
            } catch (Exception ex) {
                errLbl.setText(ex.getMessage());
                errLbl.setVisible(true);
                errLbl.setManaged(true);
                Anim.shake(body);
            }
        });
    }

    /**
     * Opens the Ride Comments Q&amp;A modal where users post questions and delete own comments
     * with the signature Dustbin Suction animation.
     *
     * @param user logged-in user
     * @param ride target ride
     * @param onClosed callback after comments change
     */
    public static void openCommentsModal(User user, Ride ride, Runnable onClosed) {
        ServiceRegistry reg = ServiceRegistry.get();
        VBox threadBox = new VBox(8);

        Runnable[] loadComments = new Runnable[1];
        loadComments[0] = () -> {
            threadBox.getChildren().clear();
            List<RideComment> comments = reg.community().getComments(ride.getId());
            if (comments.isEmpty()) {
                threadBox.getChildren().add(new Label("No comments yet. Ask about pickup points or timing!") {{
                    getStyleClass().add("sub");
                }});
            } else {
                for (RideComment c : comments) {
                    Label who = new Label(c.getAuthor().getName() + " (" + c.getAuthor().getRole().getLabel() + ")");
                    who.getStyleClass().add("gold-text");
                    Label when = new Label(UiComponents.DT_FMT.format(c.getCreatedAt()));
                    when.getStyleClass().add("muted");
                    Label text = new Label(c.getContent());
                    text.setWrapText(true);
                    text.setStyle("-fx-text-fill: #EAF2FF; -fx-font-size: 13px;");

                    HBox head = new HBox(8, who, UiComponents.spacer(), when);
                    head.setAlignment(Pos.CENTER_LEFT);
                    VBox card = new VBox(5, head, text);
                    card.getStyleClass().add("card");

                    boolean canDelete = c.getAuthor().getId().equals(user.getId())
                        || user.getRole() == com.rideo.model.Role.ADMIN;
                    if (canDelete) {
                        Button del = UiComponents.iconButton("", "fth-trash-2", "danger-btn");
                        del.setOnAction(ev -> Anim.trashDelete(card, () -> {
                            reg.community().deleteComment(c.getId());
                            loadComments[0].run();
                            if (onClosed != null) onClosed.run();
                            Anim.toast("Comment Trashed", "Comment moved to dustbin and deleted.", "DELETE");
                        }));
                        head.getChildren().add(del);
                    }
                    threadBox.getChildren().add(card);
                }
            }
        };
        loadComments[0].run();

        TextField input = new TextField();
        input.setPromptText("Ask driver about pickup gate or route...");
        input.getStyleClass().add("field");
        HBox.setHgrow(input, Priority.ALWAYS);

        Button postBtn = UiComponents.iconButton("Post", "fth-send", "primary");
        Runnable submitComment = () -> {
            if (input.getText().isBlank()) return;
            reg.community().postComment(ride.getId(), user, input.getText());
            input.clear();
            loadComments[0].run();
            if (onClosed != null) onClosed.run();
            Anim.toast("Comment Posted", "Participants notified.", "COMMENT");
        };
        postBtn.setOnAction(e -> submitComment.run());
        input.setOnAction(e -> submitComment.run());

        HBox composer = new HBox(8, input, postBtn);
        VBox body = new VBox(12, threadBox, composer);
        UiComponents.showModal("Ride Discussion • " + ride.getOrigin() + " → " + ride.getDestination(), body, 560);
    }

    /**
     * Opens the Incident Reporting modal linked to a specific ride.
     *
     * @param reporter reporting user
     * @param ride associated ride (nullable)
     */
    public static void openReportModal(User reporter, Ride ride) {
        ComboBox<String> catBox = new ComboBox<>();
        catBox.getItems().addAll(
            "Late Arrival / No-Show",
            "Fare or Cost-Sharing Dispute",
            "Pickup Coordination Issue",
            "Safety / Conduct Concern",
            "Other"
        );
        catBox.setValue("Pickup Coordination Issue");
        catBox.setMaxWidth(Double.MAX_VALUE);

        TextArea desc = new TextArea();
        desc.setPromptText("Describe what happened with clear details...");
        desc.setPrefRowCount(4);
        desc.setWrapText(true);

        Button submit = UiComponents.iconButton("Submit Incident Report", "fth-flag", "danger-btn");
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(10,
            new Label(ride != null ? "Ride: " + ride.getOrigin() + " → " + ride.getDestination() : "General Platform Report") {{
                getStyleClass().add("h3");
            }},
            new Label("Category") {{ getStyleClass().add("muted"); }},
            catBox,
            new Label("Details") {{ getStyleClass().add("muted"); }},
            desc,
            submit
        );
        UiComponents.ModalHandle modal = UiComponents.showModal("Report Incident / Dispute", body, 460);
        submit.setOnAction(e -> {
            if (desc.getText().isBlank()) {
                Anim.shake(body);
                return;
            }
            Long againstId = (ride != null && !ride.getDriver().getId().equals(reporter.getId()))
                ? ride.getDriver().getId()
                : null;
            ServiceRegistry.get().community().reportIncident(
                ride != null ? ride.getId() : null,
                reporter,
                againstId,
                catBox.getValue(),
                desc.getText()
            );
            modal.close();
            Anim.toast("Incident Reported", "An administrator will review your dispute.", "DISPUTE");
        });
    }
}
